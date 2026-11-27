package br.com.solotrainer.data

import androidx.room.withTransaction
import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable private data class StoredEffectEvidence(val requestId: String, val batchId: String?, val references: List<EffectReference>) {
    fun evidence() = EffectValidationEvidence(references, requestId, batchId)
}
data class KnowledgeConflictItem(val code: String, val effectKey: String?, val message: String)
class KnowledgeConflict(val details: List<KnowledgeConflictItem>) : IllegalArgumentException(details.joinToString(" ") { it.message })
data class KnowledgeSemanticApproval(val packageId: String, val definitionDigests: Set<String>, val note: String)
class KnowledgeImportPreview internal constructor(
    val packageId: String, val requestKey: String, val validation: EffectPackageValidation,
    val definitionDigests: Set<String>, val conflicts: List<KnowledgeConflictItem>,
    internal val heads: List<EffectHeadRecord>, internal val bytes: ByteArray,
)
data class KnowledgeImportResult(val packageId: String, val inserted: Int, val duplicatePackage: Boolean)

/** All library mutations are transactional; old game/catalog/preferences tables are never written here. */
class KnowledgeRepository(private val db: TrainerDatabase, private val clock: () -> Long = System::currentTimeMillis,
    private val nextId: () -> String = { UUID.randomUUID().toString() }) {
    internal val database: TrainerDatabase get() = db
    private val dao get() = db.knowledgeDao()
    private val json = Json { encodeDefaults = true }
    val active: Flow<List<ApprovedEffectRevision>> = dao.activeRevisions().map { current() }

    suspend fun rememberRequest(requestId: String, batchId: String?, references: List<EffectReference>): String = db.withTransaction {
        require(requestId.matches(Regex("[A-Za-z0-9._-]{1,80}")) && (batchId == null || batchId.matches(Regex("[A-Za-z0-9._-]{1,80}"))))
        require(references.size in 1..200 && references.all { it.text.length <= 6000 }) { "Evidência de solicitação excessiva ou vazia." }
        val key = "$requestId|${batchId.orEmpty()}"
        val payload = json.encodeToString(StoredEffectEvidence(requestId, batchId, references.toList()))
        require(payload.toByteArray().size <= EffectPackageLimits.MAX_BYTES) { "Evidência excede 2 MiB." }
        val record = EffectRequestRecord(key, requestId, batchId, payload, EffectPackageCodec.sha256(payload), clock())
        val existing = dao.request(key)
        if (existing == null) dao.insertRequest(record)
        else require(existing.evidence == record.evidence && existing.digest == record.digest) { "Solicitação já existe com evidência diferente; use novo identificador." }
        key
    }
    private suspend fun evidence(key: String): EffectValidationEvidence {
        val record = requireNotNull(dao.request(key)) { "Solicitação/lote não encontrado." }
        require(record.digest == EffectPackageCodec.sha256(record.evidence)) { "Evidência local corrompida." }
        val stored = json.decodeFromString<StoredEffectEvidence>(record.evidence)
        require(record.requestId == stored.requestId && record.batchId == stored.batchId)
        return stored.evidence()
    }
    internal suspend fun requestEvidence(key: String): EffectValidationEvidence = evidence(key)
    suspend fun preview(bytes: ByteArray, requestKey: String): KnowledgeImportPreview = db.withTransaction {
        require(bytes.size <= EffectPackageLimits.MAX_BYTES) { "Pacote excede 2 MiB." }
        val copy = bytes.copyOf()
        val validation = EffectPackageValidator.validate(copy, evidence(requestKey))
        val conflicts = mutableListOf<KnowledgeConflictItem>()
        validation.candidates.forEach { candidate ->
            val def = candidate.definition
            val key = effectKey(def.reference)
            if (CardCatalog.realCards.any { catalogKey(it.id) == cardKey(def.reference) })
                conflicts += KnowledgeConflictItem("NATIVE_PRIORITY", key, "Carta nativa revisada não pode ser sobrescrita: ${cardKey(def.reference)}.")
            val existing = dao.revision(revisionId(def))
            if (existing != null && existing.contentDigest != definitionDigest(def))
                conflicts += KnowledgeConflictItem("REVISION_CONFLICT", key, "Mesma identidade/revisão contém definição diferente.")
            val active = dao.head(key)?.revisionId?.let { dao.revision(it) }
            if (existing == null && active != null && active.version > def.definitionVersion)
                conflicts += KnowledgeConflictItem("OLDER_VERSION", key, "Versão recebida é anterior à ativa. Nada foi substituído.")
        }
        KnowledgeImportPreview(EffectPackageCodec.sha256(copy.toString(Charsets.UTF_8)), requestKey, validation,
            validation.candidates.map { definitionDigest(it.definition) }.toSet(), conflicts, dao.heads(), copy)
    }
    suspend fun commit(preview: KnowledgeImportPreview, approval: KnowledgeSemanticApproval, activate: Boolean = true): KnowledgeImportResult = db.withTransaction {
        require(approval.packageId == preview.packageId && approval.definitionDigests == preview.definitionDigests && approval.note.trim().length in 3..500) {
            "Aprovação semântica explícita deve corresponder exatamente ao pacote e às definições revisadas."
        }
        val checked = this@KnowledgeRepository.preview(preview.bytes, preview.requestKey)
        require(checked.validation.technicallyCompatible) { "Pacote incompatível ou incompleto; nenhum efeito foi salvo." }
        require(checked.packageId == approval.packageId && checked.definitionDigests == approval.definitionDigests)
        val imported = dao.imported(checked.packageId)
        if (imported != null) {
            require(imported.payload == checked.bytes.toString(Charsets.UTF_8) && imported.status == "APPLIED")
            return@withTransaction KnowledgeImportResult(imported.id, 0, true)
        }
        if (checked.heads != preview.heads) throw KnowledgeConflict(listOf(KnowledgeConflictItem("STALE_PREVIEW", null, "Biblioteca mudou desde a prévia; revise novamente.")))
        if (checked.conflicts.isNotEmpty()) throw KnowledgeConflict(checked.conflicts)
        val pkg = EffectPackageCodec.decode(checked.bytes)
        dao.insertImport(EffectImportRecord(checked.packageId, checked.requestKey, checked.bytes.toString(Charsets.UTF_8),
            pkg.provenance.origin, "APPLIED", checked.validation.candidates.size, clock()))
        var inserted = 0
        checked.validation.candidates.forEach { candidate ->
            val def = candidate.definition
            val id = revisionId(def)
            if (dao.revision(id) == null) {
                dao.insertRevision(EffectRevisionRecord(id, effectKey(def.reference), def.definitionVersion, cardKey(def.reference),
                    EffectPackageCodec.json.encodeToString(def), definitionDigest(def), def.referenceDigest, def.reference.mechanicsDigest,
                    json.encodeToString(candidate.program), checked.packageId, "APPROVED_AFTER_REVIEW", approval.note.trim(), clock()))
                inserted++
                if (activate) change(effectKey(def.reference), id, "IMPORT", checked.packageId, null, approval.note.trim())
            }
        }
        KnowledgeImportResult(checked.packageId, inserted, false)
    }

    suspend fun activate(revisionId: String, expectedGeneration: Long, reason: String, allowOlderRevision: Boolean = false) = db.withTransaction {
        val revision = requireNotNull(dao.revision(revisionId)) { "Revisão não encontrada." }
        require(revision.validationStatus == "APPROVED_AFTER_REVIEW")
        verified(listOf(revision))
        val head = dao.head(revision.effectKey)
        require((head?.generation ?: 0) == expectedGeneration) { "Ativação mudou; revise a operação." }
        val previous = head?.revisionId?.let { dao.revision(it) }
        require(allowOlderRevision || previous == null || previous.version <= revision.version) { "Ativar revisão anterior exige autorização explícita de reversão." }
        require(CardCatalog.realCards.none { catalogKey(it.id) == revision.cardKey }) { "Prioridade nativa impede ativação adicional." }
        if (head?.revisionId != revisionId) change(revision.effectKey, revisionId, "ACTIVATE", null, null, reason)
    }
    suspend fun deactivate(effectKey: String, expectedGeneration: Long, reason: String) = db.withTransaction {
        val head = requireNotNull(dao.head(effectKey)) { "Efeito não encontrado." }
        require(head.generation == expectedGeneration) { "Ativação mudou; revise a operação." }
        if (head.revisionId != null) change(effectKey, null, "DEACTIVATE", null, null, reason)
    }
    suspend fun revert(changeId: String, reason: String) = db.withTransaction {
        val event = requireNotNull(dao.change(changeId)) { "Atualização não encontrada." }
        checkRevert(event)
        change(event.effectKey, event.beforeId, "REVERT", null, event.id, reason)
    }
    suspend fun revertImport(packageId: String, reason: String) = db.withTransaction {
        requireNotNull(dao.imported(packageId))
        val events = dao.changes().filter { it.packageId == packageId && it.kind == "IMPORT" }
        require(events.isNotEmpty()) { "Pacote não alterou ativações." }
        events.forEach { checkRevert(it) }
        events.forEach { change(it.effectKey, it.beforeId, "REVERT", null, it.id, reason) }
    }
    private suspend fun checkRevert(event: EffectChangeRecord) {
        val head = requireNotNull(dao.head(event.effectKey))
        require(head.generation == event.generation && head.revisionId == event.afterId) { "Há alterações posteriores; reversão automática bloqueada." }
        event.beforeId?.let { verified(listOf(requireNotNull(dao.revision(it)))) }
    }
    private suspend fun change(key: String, after: String?, kind: String, pkg: String?, reverts: String?, reason: String) {
        require(reason.trim().length in 3..500) { "Informe um motivo de 3 a 500 caracteres." }
        val before = dao.head(key)
        require((before?.generation ?: 0) < Long.MAX_VALUE)
        val generation = (before?.generation ?: 0) + 1
        dao.putHead(EffectHeadRecord(key, after, generation))
        dao.insertChange(EffectChangeRecord(nextId(), key, before?.revisionId, after, generation, kind, pkg, reverts, reason.trim(), clock()))
    }
    suspend fun current(): List<ApprovedEffectRevision> = db.withTransaction {
        verified(dao.heads().mapNotNull { it.revisionId?.let { id -> requireNotNull(dao.revision(id)) { "Ponteiro de revisão inválido." } } })
    }
    private suspend fun verified(records: List<EffectRevisionRecord>): List<ApprovedEffectRevision> {
        val packages = records.map { it.packageId }.distinct().associateWith { id ->
            val imported = requireNotNull(dao.imported(id))
            require(imported.status == "APPLIED" && EffectPackageCodec.sha256(imported.payload) == id)
            val result = EffectPackageValidator.validate(imported.payload.toByteArray(), evidence(imported.requestKey))
            require(result.technicallyCompatible) { "Revisão persistida não é compatível com o executor atual." }
            result.candidates
        }
        return records.map { record ->
            require(record.validationStatus == "APPROVED_AFTER_REVIEW" && record.reviewNote.length in 3..500)
            val candidate = packages.getValue(record.packageId).single { revisionId(it.definition) == record.id }
            val def = candidate.definition
            require(definitionDigest(def) == record.contentDigest && record.definition == EffectPackageCodec.json.encodeToString(def) &&
                record.program == json.encodeToString(candidate.program) && record.referenceDigest == def.referenceDigest &&
                record.mechanicsDigest == def.reference.mechanicsDigest && record.effectKey == effectKey(def.reference) && record.cardKey == cardKey(def.reference) && record.version == def.definitionVersion)
            ApprovedEffectRevision(def, candidate.program, EffectRevisionPin(record.effectKey, record.id, record.contentDigest))
        }
    }
    companion object {
        fun cardKey(reference: EffectReference) = catalogKey(CardId(reference.card.setCode, reference.card.number))
        fun effectKey(reference: EffectReference) = EffectIdentity.key(reference)
        fun revisionId(def: ExternalEffectDefinition) = effectKey(def.reference) + ":" + def.definitionVersion
        fun definitionDigest(def: ExternalEffectDefinition) = EffectPackageCodec.sha256(EffectPackageCodec.json.encodeToString(def))
    }
}
