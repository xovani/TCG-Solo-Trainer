package br.com.solotrainer.data

import androidx.room.withTransaction
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Reserved metadata rows reuse effect_requests, without changing legacy evidence payloads or schema 3. */
class EffectAssistanceStore(private val knowledge: KnowledgeRepository) {
    private val db get() = knowledge.database
    private val dao get() = db.knowledgeDao()
    suspend fun generate(report: DeckEffectReport, maxChars: Int = 60_000, maxComponents: Int = 20,
        generator: EffectPromptGenerator = EffectPromptGenerator()): List<EffectPromptBatch> = withContext(Dispatchers.Default) {
        db.withTransaction {
            val versions = dao.revisions().groupBy { it.effectKey }.mapValues { (_, rs) -> rs.maxOf { it.version } + 1 }
            val batches = generator.generate(report, maxChars, maxComponents, versions)
            batches.forEach { batch ->
                knowledge.rememberRequest(batch.requestId, batch.batchId, batch.components.map { it.reference })
                putMetadata("@prompt:${batch.requestKey}", batch.requestId, batch.batchId, Json.encodeToString(batch))
            }
            batches
        }
    }
    suspend fun batches(): List<EffectPromptBatch> = withContext(Dispatchers.Default) {
        dao.requests().filter { it.id.startsWith("@prompt:") }.map { readBatch(it) }.sortedWith(compareBy({ it.createdAt }, { it.requestId }, { it.batchId }))
    }
    suspend fun batch(key: String): EffectPromptBatch = readBatch(requireNotNull(dao.request("@prompt:$key")) { "Solicitação não encontrada; gere ou retome um lote salvo." })
    private suspend fun readBatch(record: EffectRequestRecord): EffectPromptBatch {
        require(record.evidence.toByteArray().size <= EffectPackageLimits.MAX_BYTES && record.digest == EffectPackageCodec.sha256(record.evidence)) { "Solicitação persistida corrompida." }
        val batch = Json.decodeFromString<EffectPromptBatch>(record.evidence)
        require(record.id == "@prompt:${batch.requestKey}" && record.requestId == batch.requestId && record.batchId == batch.batchId)
        val evidence = knowledge.requestEvidence(batch.requestKey)
        require(evidence == EffectValidationEvidence(batch.components.map { it.reference }, batch.requestId, batch.batchId)) { "Evidência independente da solicitação divergente." }
        return batch
    }
    internal suspend fun putMetadata(key: String, request: String, batch: String?, payload: String) {
        require(key.startsWith("@") && payload.toByteArray().size <= EffectPackageLimits.MAX_BYTES)
        val old = dao.request(key)
        if (old != null) require(old.evidence == payload && old.digest == EffectPackageCodec.sha256(payload)) { "Metadados imutáveis da solicitação divergentes." }
        else dao.insertRequest(EffectRequestRecord(key, request, batch, payload, EffectPackageCodec.sha256(payload), System.currentTimeMillis()))
    }
    suspend fun resolvedBatchKeys(): Set<String> = dao.imports().map { it.requestKey }.toSet()
    suspend fun history(): List<EffectImportRecord> = dao.imports()
}
