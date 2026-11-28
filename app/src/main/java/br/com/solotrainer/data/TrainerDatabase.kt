package br.com.solotrainer.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.solotrainer.domain.Deck
import br.com.solotrainer.domain.TrainingSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "decks")
data class DeckRecord(@PrimaryKey val id: String, val payload: String)
@Entity(tableName = "sessions")
data class SessionRecord(@PrimaryKey val id: String, val payload: String, val updatedAt: Long)
/** Query projection, not a new table/schema. Never put the full session in a CursorWindow. */
data class SessionHeader(val id:String,val updatedAt:Long,val payloadBytes:Int)
@Entity(tableName = "card_catalog")
data class CatalogCacheRecord(@PrimaryKey val key: String, val payload: String, val updatedAt: Long)

@Dao
interface CatalogDao {
    @Query("SELECT * FROM card_catalog ORDER BY `key`") fun records(): Flow<List<CatalogCacheRecord>>
    @Query("SELECT * FROM card_catalog WHERE `key` = :key") suspend fun get(key: String): CatalogCacheRecord?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(record: CatalogCacheRecord)
    @Query("DELETE FROM card_catalog WHERE `key` = :key") suspend fun delete(key: String)
}

class RoomCatalogStore(private val dao: CatalogDao) : CatalogStore {
    override val entries = dao.records()
    override suspend fun get(key: String) = dao.get(key)
    override suspend fun put(record: CatalogCacheRecord) = dao.put(record)
}

@Dao
interface TrainerDao {
    @Query("SELECT * FROM decks ORDER BY id") fun decks(): Flow<List<DeckRecord>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putDeck(record: DeckRecord)
    @Query("DELETE FROM decks WHERE id = :id") suspend fun deleteDeck(id: String)
    @Query("SELECT id, updatedAt, length(CAST(payload AS BLOB)) AS payloadBytes FROM sessions ORDER BY updatedAt DESC") fun sessionHeaders(): Flow<List<SessionHeader>>
    @Query("SELECT id, updatedAt, length(CAST(payload AS BLOB)) AS payloadBytes FROM sessions WHERE id = :id") suspend fun sessionHeader(id:String):SessionHeader?
    @Query("SELECT substr(CAST(payload AS BLOB), :start, :size) FROM sessions WHERE id = :id") suspend fun sessionChunk(id:String,start:Int,size:Int):ByteArray?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSession(record: SessionRecord)
    @Transaction
    suspend fun session(id:String):SessionRecord? {
        val header=sessionHeader(id) ?: return null
        val bytes=ByteArray(header.payloadBytes)
        var offset=0
        while(offset<bytes.size) {
            val count=minOf(256*1024,bytes.size-offset)
            val chunk=requireNotNull(sessionChunk(id,offset+1,count)) { "Partida indisponível durante a leitura." }
            check(chunk.size==count) { "Registro da partida incompleto; dados preservados." }
            chunk.copyInto(bytes,offset);offset+=count
        }
        return SessionRecord(header.id,bytes.toString(Charsets.UTF_8),header.updatedAt)
    }
    @Transaction
    suspend fun putSeriesNext(expectedPayload:String,previous:SessionRecord,next:SessionRecord) {
        require(session(previous.id)?.payload==expectedPayload){"A série mudou. Reabra antes de continuar."}
        require(session(next.id)==null){"A próxima partida já existe."}
        putSession(previous);putSession(next)
    }
    @Query("DELETE FROM sessions WHERE id = :id") suspend fun deleteSession(id: String)
}

@Database(entities = [DeckRecord::class, SessionRecord::class, CatalogCacheRecord::class,
    EffectRequestRecord::class, EffectImportRecord::class, EffectRevisionRecord::class, EffectHeadRecord::class, EffectChangeRecord::class], version = 3, exportSchema = true)
abstract class TrainerDatabase : RoomDatabase() {
    abstract fun dao(): TrainerDao
    abstract fun catalogDao(): CatalogDao
    abstract fun knowledgeDao(): KnowledgeDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `card_catalog` (`key` TEXT NOT NULL, `payload` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `effect_requests` (`id` TEXT NOT NULL, `requestId` TEXT, `batchId` TEXT, `evidence` TEXT NOT NULL, `digest` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `effect_imports` (`id` TEXT NOT NULL, `requestKey` TEXT NOT NULL, `payload` TEXT NOT NULL, `origin` TEXT NOT NULL, `status` TEXT NOT NULL, `definitionCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `effect_revisions` (`id` TEXT NOT NULL, `effectKey` TEXT NOT NULL, `version` INTEGER NOT NULL, `cardKey` TEXT NOT NULL, `definition` TEXT NOT NULL, `contentDigest` TEXT NOT NULL, `referenceDigest` TEXT NOT NULL, `mechanicsDigest` TEXT NOT NULL, `program` TEXT NOT NULL, `packageId` TEXT NOT NULL, `validationStatus` TEXT NOT NULL, `reviewNote` TEXT NOT NULL, `reviewedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `effect_heads` (`effectKey` TEXT NOT NULL, `revisionId` TEXT, `generation` INTEGER NOT NULL, PRIMARY KEY(`effectKey`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `effect_changes` (`id` TEXT NOT NULL, `effectKey` TEXT NOT NULL, `beforeId` TEXT, `afterId` TEXT, `generation` INTEGER NOT NULL, `kind` TEXT NOT NULL, `packageId` TEXT, `revertsId` TEXT, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            }
        }
        @Volatile private var instance: TrainerDatabase? = null
        fun get(context: Context): TrainerDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, TrainerDatabase::class.java, "solo-trainer.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build().also { instance = it }
        }
    }
}

/** Versioned Room schema; snapshots keep complete domain state and bounded undo together atomically. */
class LocalTrainerRepository(private val dao: TrainerDao) {
    private val json = Json { ignoreUnknownKeys = true }
    private val saveMutex=Mutex()
    private val layoutState=MutableStateFlow<Map<String,Map<String,AndroidBenchLayout>>>(emptyMap())
    val benchLayouts=layoutState.asStateFlow()
    private fun decode(record:SessionRecord):TrainingSession {
        val session=json.decodeFromString<TrainingSession>(record.payload)
        val layouts=AndroidBenchPersistence.layouts(session,null,AndroidBenchPersistence.read(record.payload))
        layoutState.update{all->all+(session.state.id to (all[session.state.id].orEmpty()+layouts).entries.toList().takeLast(93).associate{it.toPair()})}
        return session
    }
    fun benchLayout(state:br.com.solotrainer.domain.GameState):AndroidBenchLayout = layoutState.value[state.id]?.get(AndroidBenchPersistence.key(state)) ?: AndroidBenchLayout.initial(state)
    val decks: Flow<List<Deck>> = dao.decks().map { records -> records.map { json.decodeFromString<Deck>(it.payload) } }
    val sessions: Flow<List<TrainingSession>> = dao.sessionHeaders().map { headers -> headers.mapNotNull { header -> dao.session(header.id)?.let(::decode) } }.flowOn(Dispatchers.Default)
    suspend fun save(deck: Deck) = dao.putDeck(DeckRecord(deck.id, json.encodeToString(deck)))
    suspend fun deleteDeck(id: String) = dao.deleteDeck(id)
    suspend fun deleteSession(id: String) { dao.deleteSession(id);layoutState.update{it-id} }
    suspend fun save(session: TrainingSession, humanPlacement: Pair<String,Int>? = null) = saveMutex.withLock {
        val old=dao.session(session.state.id)
        val previous=old?.let{json.decodeFromString<TrainingSession>(it.payload)}
        val layouts=withContext(Dispatchers.Default) {
            val known=old?.let{AndroidBenchPersistence.layouts(previous!!,null,AndroidBenchPersistence.read(it.payload))}.orEmpty()
            val result=AndroidBenchPersistence.layouts(session,previous,known)
            if(humanPlacement==null) result else {
                val before=requireNotNull(previous) { "Partida anterior indisponível." }
                val (instance,slot)=humanPlacement
                val oldLayout=known.getValue(AndroidBenchPersistence.key(before.state))
                require(slot in 0 until br.com.solotrainer.domain.RulesSupport.benchLimit(before.state,br.com.solotrainer.domain.PlayerId.HUMAN) && slot !in oldLayout.human.values) { "A posição escolhida já está ocupada ou não está disponível." }
                require(before.state.human.bench.none{it.instanceId==instance} && session.state.human.bench.any{it.instanceId==instance}) { "A colocação exige um novo Pokémon no Banco." }
                val key=AndroidBenchPersistence.key(session.state)
                val layout=result.getValue(key)
                val changed=layout.copy(human=layout.human+(instance to slot))
                require(changed.valid(session.state)) { "A posição escolhida ficou ocupada. Confira a mesa." }
                result+(key to changed)
            }
        }
        val payload=withContext(Dispatchers.Default){AndroidBenchPersistence.encode(session,layouts)}
        dao.putSession(SessionRecord(session.state.id,payload,session.updatedAt))
        layoutState.update{all->all+(session.state.id to (all[session.state.id].orEmpty()+layouts).entries.toList().takeLast(93).associate{it.toPair()})}
    }
    suspend fun saveSeriesNext(sourceId:String,fresh:TrainingSession):TrainingSession = saveMutex.withLock {
        val raw=requireNotNull(dao.session(sourceId)){"Série não encontrada."}
        val source=json.decodeFromString<TrainingSession>(raw.payload)
        val next=br.com.solotrainer.domain.MatchSeriesRules.next(source,fresh)
        val linked=source.copy(matchSeries=source.matchSeries!!.copy(nextSessionId=next.state.id))
        val priorLayouts=AndroidBenchPersistence.layouts(source,null,AndroidBenchPersistence.read(raw.payload))
        val newLayouts=AndroidBenchPersistence.layouts(next,null,emptyMap())
        val oldRecord=SessionRecord(linked.state.id,AndroidBenchPersistence.encode(linked,priorLayouts),linked.updatedAt)
        val newRecord=SessionRecord(next.state.id,AndroidBenchPersistence.encode(next,newLayouts),next.updatedAt)
        dao.putSeriesNext(raw.payload,oldRecord,newRecord)
        decode(oldRecord);decode(newRecord)
    }
    suspend fun find(id: String): TrainingSession? = dao.session(id)?.let { withContext(Dispatchers.Default) { decode(it) } }
}
