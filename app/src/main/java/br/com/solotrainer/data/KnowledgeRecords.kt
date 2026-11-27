package br.com.solotrainer.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "effect_requests")
data class EffectRequestRecord(@PrimaryKey val id: String, val requestId: String?, val batchId: String?,
    val evidence: String, val digest: String, val createdAt: Long)
@Entity(tableName = "effect_imports")
data class EffectImportRecord(@PrimaryKey val id: String, val requestKey: String, val payload: String,
    val origin: String, val status: String, val definitionCount: Int, val createdAt: Long)
@Entity(tableName = "effect_revisions")
data class EffectRevisionRecord(@PrimaryKey val id: String, val effectKey: String, val version: Int,
    val cardKey: String, val definition: String, val contentDigest: String, val referenceDigest: String,
    val mechanicsDigest: String, val program: String, val packageId: String, val validationStatus: String,
    val reviewNote: String, val reviewedAt: Long)
@Entity(tableName = "effect_heads")
data class EffectHeadRecord(@PrimaryKey val effectKey: String, val revisionId: String?, val generation: Long)
@Entity(tableName = "effect_changes")
data class EffectChangeRecord(@PrimaryKey val id: String, val effectKey: String, val beforeId: String?, val afterId: String?,
    val generation: Long, val kind: String, val packageId: String?, val revertsId: String?, val note: String, val createdAt: Long)

/** Immutable records only have INSERT ABORT. Heads are the sole mutable projection. */
@Dao interface KnowledgeDao {
    @Insert suspend fun insertRequest(record: EffectRequestRecord)
    @Query("SELECT * FROM effect_requests WHERE id = :id") suspend fun request(id: String): EffectRequestRecord?
    @Query("SELECT * FROM effect_requests ORDER BY createdAt, id") suspend fun requests(): List<EffectRequestRecord>
    @Insert suspend fun insertImport(record: EffectImportRecord)
    @Query("SELECT * FROM effect_imports WHERE id = :id") suspend fun imported(id: String): EffectImportRecord?
    @Query("SELECT * FROM effect_imports ORDER BY createdAt, id") suspend fun imports(): List<EffectImportRecord>
    @Insert suspend fun insertRevision(record: EffectRevisionRecord)
    @Query("SELECT * FROM effect_revisions WHERE id = :id") suspend fun revision(id: String): EffectRevisionRecord?
    @Query("SELECT * FROM effect_revisions ORDER BY effectKey, version") suspend fun revisions(): List<EffectRevisionRecord>
    @Query("SELECT * FROM effect_heads WHERE effectKey = :key") suspend fun head(key: String): EffectHeadRecord?
    @Query("SELECT * FROM effect_heads ORDER BY effectKey") suspend fun heads(): List<EffectHeadRecord>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putHead(record: EffectHeadRecord)
    @Query("SELECT r.* FROM effect_revisions r INNER JOIN effect_heads h ON h.revisionId = r.id ORDER BY r.id")
    fun activeRevisions(): Flow<List<EffectRevisionRecord>>
    @Insert suspend fun insertChange(record: EffectChangeRecord)
    @Query("SELECT * FROM effect_changes WHERE id = :id") suspend fun change(id: String): EffectChangeRecord?
    @Query("SELECT * FROM effect_changes ORDER BY createdAt, generation, id") suspend fun changes(): List<EffectChangeRecord>
}
