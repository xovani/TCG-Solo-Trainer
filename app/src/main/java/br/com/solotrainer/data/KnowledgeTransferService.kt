package br.com.solotrainer.data

import androidx.room.withTransaction
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable internal data class TransferredOrigin(val definitionDigest: String, val provenance: EffectProvenance)
class KnowledgeTransferReview internal constructor(val status: EffectReviewStatus, val contentDigest: String,
    val rows: List<EffectDefinitionReview>, val diagnostics: List<String>, val conflicts: List<KnowledgeConflictItem>,
    val duplicateDefinitions: Int, internal val plan: KnowledgeImportPreview?, internal val value: SoloKnowledgePackage?) {
    val definitionDigests get() = plan?.definitionDigests.orEmpty()
}
data class KnowledgeTransferApproval(val contentDigest: String, val definitionDigests: Set<String>, val note: String)

/** Portable knowledge is data only. No decks, sessions, review notes, request/deck names or private zones are exported. */
class KnowledgeTransferService(private val knowledge: KnowledgeRepository, private val catalog: CardCatalogRepository,
    private val now: () -> String = { Instant.now().toString() }) {
    private val db get() = knowledge.database
    private val dao get() = db.knowledgeDao()
    private val assistance = EffectAssistanceStore(knowledge)
    suspend fun export(): ByteArray = withContext(Dispatchers.Default) {
        db.withTransaction {
            val approved = knowledge.current()
            require(approved.isNotEmpty()) { "Não há definições adicionais ativas para exportar." }
            require(approved.size <= EffectPackageLimits.MAX_DEFINITIONS) { "Mais de 200 definições ativas; exportação integral excede o formato atual." }
            val definitions = approved.map { revision ->
                val record = requireNotNull(dao.revision(revision.pin.revisionId))
                val imported = requireNotNull(dao.imported(record.packageId))
                val meta = dao.request("@transfer:${imported.requestKey}")
                val provenance = if (meta == null) EffectPackageCodec.decode(imported.payload.toByteArray()).provenance else {
                    require(meta.digest == EffectPackageCodec.sha256(meta.evidence) && meta.evidence.toByteArray().size <= EffectPackageLimits.MAX_BYTES)
                    Json.decodeFromString<List<TransferredOrigin>>(meta.evidence).single { it.definitionDigest == revision.pin.contentDigest }.provenance
                }
                PortableEffect(revision.definition, revision.pin.contentDigest, revision.pin.effectKey, revision.pin.revisionId, provenance)
            }
            KnowledgePackageCodec.encode(KnowledgePackageCodec.create(definitions, now()))
        }
    }
    suspend fun preview(bytes: ByteArray): KnowledgeTransferReview = withContext(Dispatchers.Default) {
        val value = try { KnowledgePackageCodec.decode(bytes) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
            return@withContext KnowledgeTransferReview(EffectReviewStatus.INVALID, "", emptyList(), listOf(e.message ?: "Arquivo inválido."), emptyList(), 0, null, null)
        }
        val rows = value.definitions.map { definitionReview(it.definition) }
        try { requireCurrentEvidence(catalog, value.definitions.map { it.definition.reference }) } catch (e: IllegalArgumentException) {
            return@withContext KnowledgeTransferReview(EffectReviewStatus.INCOMPATIBLE, value.contentDigest, rows, listOf(e.message.orEmpty()), emptyList(), 0, null, value)
        }
        db.withTransaction {
            val request = "transfer-${value.contentDigest.substringAfter(':')}"
            val key = knowledge.rememberRequest(request, null, value.definitions.map { it.definition.reference })
            val plan = knowledge.preview(EffectPackageCodec.encode(KnowledgePackageCodec.asEffectPackage(value, request)).toByteArray(), key)
            assistance.putMetadata("@transfer:$key", request, null, Json.encodeToString(value.definitions.map { TransferredOrigin(it.definitionDigest, it.provenance) }))
            val duplicates = value.definitions.count { dao.revision(it.revisionId)?.contentDigest == it.definitionDigest }
            val localConflicts = value.definitions.mapNotNull { incoming ->
                val head = dao.head(incoming.effectKey)
                if (dao.revision(incoming.revisionId) == null && head != null && head.revisionId == null)
                    KnowledgeConflictItem("LOCAL_DEACTIVATION", incoming.effectKey, "Este efeito foi desativado localmente. Uma transferência não pode reativá-lo com outra revisão.")
                else null
            }
            val conflicts = plan.conflicts + localConflicts
            val status = when {
                !plan.validation.technicallyCompatible -> EffectReviewStatus.INCOMPATIBLE
                conflicts.isNotEmpty() -> EffectReviewStatus.CONFLICT
                duplicates == value.definitions.size -> EffectReviewStatus.DUPLICATE
                else -> EffectReviewStatus.REQUIRES_REVIEW
            }
            KnowledgeTransferReview(status, value.contentDigest, rows, plan.validation.diagnostics.map { it.message }, conflicts, duplicates, plan, value)
        }
    }
    suspend fun approve(review: KnowledgeTransferReview, approval: KnowledgeTransferApproval): KnowledgeImportResult = withContext(Dispatchers.Default) {
        require(review.status == EffectReviewStatus.REQUIRES_REVIEW) { "Arquivo incompatível, duplicado ou conflitante; nenhuma definição ativada." }
        require(review.contentDigest == approval.contentDigest && review.definitionDigests == approval.definitionDigests) { "Aprovação não corresponde exatamente ao arquivo revisado." }
        val plan = requireNotNull(review.plan)
        requireCurrentEvidence(catalog, requireNotNull(review.value).definitions.map { it.definition.reference })
        knowledge.commit(plan, KnowledgeSemanticApproval(plan.packageId, approval.definitionDigests, approval.note))
    }
}
