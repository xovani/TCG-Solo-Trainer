package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.file.Path
import java.nio.file.Files
import java.sql.Connection
import java.sql.DriverManager
import java.security.MessageDigest

/** Local-only SQLite. No destructive migrations, user DB is never a test fixture. */
class DesktopStore(path: Path) : AutoCloseable {
    private val db: Connection
    private val json = Json { ignoreUnknownKeys = true }
    init {
        Files.createDirectories(path.toAbsolutePath().parent)
        Class.forName("org.sqlite.JDBC")
        db = DriverManager.getConnection("jdbc:sqlite:" + path.toAbsolutePath())
        db.createStatement().use { st ->
            st.execute("PRAGMA busy_timeout=5000")
            st.execute("PRAGMA foreign_keys=ON")
            val version = st.executeQuery("PRAGMA user_version").use { it.next(); it.getInt(1) }
            require(version in 0..2) { "Banco Desktop de uma versão futura; atualização necessária." }
            if (version == 0) transaction {
                st.execute("CREATE TABLE sessions(id TEXT PRIMARY KEY,payload TEXT NOT NULL,digest TEXT NOT NULL,updatedAt INTEGER NOT NULL)")
                st.execute("CREATE TABLE decks(id TEXT PRIMARY KEY,payload TEXT NOT NULL)")
                st.execute("CREATE TABLE preferences(key TEXT PRIMARY KEY,value TEXT NOT NULL)")
                st.execute("CREATE TABLE imports(digest TEXT PRIMARY KEY,sessionId TEXT NOT NULL,createdAt INTEGER NOT NULL)")
                st.execute("PRAGMA user_version=1")
            }
            if (version < 2) transaction {
                st.execute("CREATE TABLE knowledge_revisions(id TEXT PRIMARY KEY,effectKey TEXT NOT NULL,payload TEXT NOT NULL,digest TEXT NOT NULL)")
                st.execute("CREATE TABLE knowledge_heads(effectKey TEXT PRIMARY KEY,revisionId TEXT)")
                st.execute("CREATE TABLE knowledge_history(id TEXT PRIMARY KEY,effectKey TEXT NOT NULL,beforeId TEXT,afterId TEXT,createdAt INTEGER NOT NULL)")
                st.execute("PRAGMA user_version=2")
            }
        }
    }
    @Synchronized internal fun <T> read(block:(Connection)->T):T=block(db)
    @Synchronized fun <T> transaction(block: () -> T): T {
        check(db.autoCommit) { "Transação aninhada não permitida." }
        db.autoCommit = false
        try { val result = block(); db.commit(); return result }
        catch (e: Throwable) { db.rollback(); throw e }
        finally { db.autoCommit = true }
    }
    @Synchronized fun save(session: TrainingSession) {
        SessionTransfer.validate(session)
        val payload = json.encodeToString(session)
        db.prepareStatement("INSERT INTO sessions VALUES(?,?,?,?) ON CONFLICT(id) DO UPDATE SET payload=excluded.payload,digest=excluded.digest,updatedAt=excluded.updatedAt").use {
            it.setString(1,session.state.id); it.setString(2,payload); it.setString(3,digest(payload)); it.setLong(4,session.updatedAt); it.executeUpdate()
        }
    }
    @Synchronized fun saveNext(previous:TrainingSession,next:TrainingSession) {
        require(previous.state.id==next.state.id)
        SessionTransfer.validate(next)
        val payload=json.encodeToString(next)
        val expected=digest(json.encodeToString(previous))
        db.prepareStatement("UPDATE sessions SET payload=?,digest=?,updatedAt=? WHERE id=? AND digest=?").use {
            it.setString(1,payload);it.setString(2,digest(payload));it.setLong(3,next.updatedAt);it.setString(4,next.state.id);it.setString(5,expected)
            require(it.executeUpdate()==1){"A partida mudou em outra ação/janela. Reabra a versão salva antes de continuar; nenhuma jogada foi substituída."}
        }
    }
    @Synchronized fun sessions(): List<TrainingSession> = db.createStatement().use { st ->
        st.executeQuery("SELECT payload,digest FROM sessions ORDER BY updatedAt DESC,id").use { rows -> buildList {
            while (rows.next()) {
                val text=rows.getString(1)
                check(digest(text)==rows.getString(2)) { "Partida corrompida; banco preservado para recuperação." }
                add(json.decodeFromString<TrainingSession>(text))
            }
        } }
    }
    /** Explicit deletion removes only this session and its import receipt, preserving decks/knowledge/preferences. */
    @Synchronized fun deleteSession(expected:TrainingSession) = transaction {
        db.prepareStatement("DELETE FROM sessions WHERE id=? AND digest=?").use {
            it.setString(1,expected.state.id);it.setString(2,digest(json.encodeToString(expected)))
            require(it.executeUpdate()==1){"A partida mudou em outra janela. Atualize a lista antes de excluir."}
        }
        db.prepareStatement("DELETE FROM imports WHERE sessionId=?").use {it.setString(1,expected.state.id);it.executeUpdate()}
    }
    @Synchronized fun saveDeck(deck: Deck) {
        require(deck.total==60)
        db.prepareStatement("INSERT INTO decks VALUES(?,?) ON CONFLICT(id) DO UPDATE SET payload=excluded.payload").use {
            it.setString(1,deck.id);it.setString(2,json.encodeToString(deck));it.executeUpdate()
        }
    }
    @Synchronized fun decks(): List<Deck> = db.createStatement().use { st -> st.executeQuery("SELECT payload FROM decks ORDER BY id").use { rows -> buildList { while(rows.next()) add(json.decodeFromString<Deck>(rows.getString(1))) } } }
    @Synchronized fun preference(key: String, fallback: String): String = db.prepareStatement("SELECT value FROM preferences WHERE key=?").use {
        it.setString(1,key);it.executeQuery().use { row -> if(row.next())row.getString(1) else fallback }
    }
    @Synchronized fun preference(key: String, value: String, write: Boolean) {
        require(write)
        db.prepareStatement("INSERT INTO preferences VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value").use {it.setString(1,key);it.setString(2,value);it.executeUpdate()}
    }
    /** Import never silently replaces an existing session. Repeated identical packages are no-ops. */
    @Synchronized fun importSession(text: String): Boolean {
        val session=SessionTransfer.decode(text);val hash=digest(text)
        return transaction {
            val existing=sessions().firstOrNull { it.state.id==session.state.id }
            if(existing!=null) {
                require(existing==session) { "Conflito: já existe outra revisão desta partida. Preserve-a ou importe com outra identidade em um dispositivo separado." }
                false
            } else {
                save(session)
                db.prepareStatement("INSERT INTO imports VALUES(?,?,?)").use { it.setString(1,hash);it.setString(2,session.state.id);it.setLong(3,System.currentTimeMillis());it.executeUpdate() }
                true
            }
        }
    }
    @Synchronized override fun close() = db.close()
    companion object {
        fun defaultPath(): Path = Path.of(System.getenv("LOCALAPPDATA") ?: System.getProperty("user.home"),"PokemonTCGSoloTrainer","trainer-desktop.db")
        fun digest(text:String):String=MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
