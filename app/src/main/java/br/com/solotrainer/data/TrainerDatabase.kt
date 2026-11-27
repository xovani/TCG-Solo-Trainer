package br.com.solotrainer.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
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
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "decks")
data class DeckRecord(@PrimaryKey val id: String, val payload: String)
@Entity(tableName = "sessions")
data class SessionRecord(@PrimaryKey val id: String, val payload: String, val updatedAt: Long)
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
    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC") fun sessions(): Flow<List<SessionRecord>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSession(record: SessionRecord)
    @Query("SELECT * FROM sessions WHERE id = :id") suspend fun session(id: String): SessionRecord?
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
    val decks: Flow<List<Deck>> = dao.decks().map { records -> records.map { json.decodeFromString<Deck>(it.payload) } }
    val sessions: Flow<List<TrainingSession>> = dao.sessions().map { records -> records.map { json.decodeFromString<TrainingSession>(it.payload) } }.flowOn(Dispatchers.Default)
    suspend fun save(deck: Deck) = dao.putDeck(DeckRecord(deck.id, json.encodeToString(deck)))
    suspend fun deleteDeck(id: String) = dao.deleteDeck(id)
    suspend fun deleteSession(id: String) = dao.deleteSession(id)
    suspend fun save(session: TrainingSession) {
        val payload = withContext(Dispatchers.Default) { json.encodeToString(session) }
        dao.putSession(SessionRecord(session.state.id, payload, session.updatedAt))
    }
    suspend fun find(id: String): TrainingSession? = dao.session(id)?.let { withContext(Dispatchers.Default) { json.decodeFromString<TrainingSession>(it.payload) } }
}
