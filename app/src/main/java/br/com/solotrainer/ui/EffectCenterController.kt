package br.com.solotrainer.ui

import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class EffectCenterState(
    val busy: Boolean = false, val message: String? = null, val report: DeckEffectReport? = null,
    val batches: List<EffectPromptBatch> = emptyList(), val resolved: Set<String> = emptySet(),
    val response: EffectResponseReview? = null, val transfer: KnowledgeTransferReview? = null,
    val history: List<EffectImportRecord> = emptyList(), val activeDefinitions: Int = 0,
    val library: List<EffectLibraryEntry> = emptyList(), val requests: List<EffectRequestProgress> = emptyList(),
    val legality: DeckValidation? = null, val evidence: Map<String, EffectEvidenceComparison> = emptyMap(),
)

data class EffectEvidenceComparison(val cardName: String, val expectedText: String?, val expectedDigest: String?,
    val matches: Boolean)

/** Central workflow for Meus Decks; independent of match/BOT controllers. */
class EffectCenterController(private val local: LocalTrainerRepository, private val catalog: CardCatalogRepository,
    private val knowledge: KnowledgeRepository, private val scope: CoroutineScope) {
    private val analysis = DeckEffectAnalysisService(local, catalog, knowledge)
    private val assistance = EffectAssistanceStore(knowledge)
    private val responses = EffectResponseImporter(knowledge, catalog)
    private val transfers = KnowledgeTransferService(knowledge, catalog)
    private val mutable = MutableStateFlow(EffectCenterState())
    val state = mutable.asStateFlow()
    private var deckId: String? = null
    private fun work(block: suspend () -> Unit) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, message = null) }
        scope.launch {
            try { block() } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(message = e.message ?: "Operação não concluída. Tente novamente.") } }
            finally { mutable.update { it.copy(busy = false) } }
        }
    }
    fun initialize() = work { refresh() }
    private suspend fun refresh() {
        val batches = assistance.batches(); val resolved = assistance.resolvedBatchKeys()
        val history = assistance.history(); val count = knowledge.current().size
        val library = withContext(Dispatchers.Default) { knowledge.libraryEntries() }
        mutable.update { it.copy(batches = batches, resolved = resolved, history = history, activeDefinitions = count,
            library = library, requests = requestProgress(batches, resolved)) }
    }
    fun analyze(id: String) = work {
        val report = analysis.analyze(id); deckId = id
        val legality = legality(id)
        mutable.update { it.copy(report = report, legality = legality, response = null, transfer = null) }
    }
    fun generate(maxChars: Int, maxComponents: Int) = work {
        val report = analysis.analyze(requireNotNull(deckId) { "Selecione e analise um deck primeiro." })
        val batches = assistance.generate(report, maxChars, maxComponents)
        refresh()
        mutable.update { it.copy(report = report, message = if (batches.isEmpty()) "Não há componentes pendentes com evidência suficiente." else "${batches.size} lote(s) salvo(s). Copie e use externamente quando desejar.") }
    }
    fun clearReview() { mutable.update { it.copy(response = null, transfer = null, evidence = emptyMap()) } }
    fun response(text: String, key: String) = work { clearReview(); val r = responses.preview(text, key); val evidence = compare(r.rows); mutable.update { it.copy(response = r, evidence = evidence) } }
    fun response(bytes: ByteArray, key: String) = work { clearReview(); val r = responses.preview(bytes, key); val evidence = compare(r.rows); mutable.update { it.copy(response = r, evidence = evidence) } }
    fun importKnowledge(bytes: ByteArray) = work { clearReview(); val r = transfers.preview(bytes); val evidence = compare(r.rows); mutable.update { it.copy(transfer = r, evidence = evidence) } }
    private suspend fun compare(rows: List<EffectDefinitionReview>): Map<String, EffectEvidenceComparison> = withContext(Dispatchers.Default) {
        val identities = catalog.identities.first()
        rows.associate { row ->
            val ref = row.definition.reference
            val identity = identities[KnowledgeRepository.cardKey(ref)]
            val expected = identity?.let { runCatching { CardEffectReferences.from(it) }.getOrDefault(emptyList()) }
                ?.firstOrNull { it.card == ref.card && it.effect.key == ref.effect.key && it.effect.kind == ref.effect.kind }
            KnowledgeRepository.effectKey(ref) to EffectEvidenceComparison(identity?.portuguese?.name ?: identity?.english?.name ?: ref.effect.name,
                expected?.text, expected?.let(EffectPackageCodec::referenceDigest), expected == ref && expected?.let(EffectPackageCodec::referenceDigest) == row.definition.referenceDigest)
        }
    }
    private suspend fun legality(id: String): DeckValidation = withContext(Dispatchers.Default) {
        val deck = requireNotNull(local.decks.first().firstOrNull { it.id == id }) { "Deck não encontrado." }
        val refs = catalog.identities.first()
        val resolved = KnowledgeCardResolver.resolve(deck, refs, knowledge.current())
        val aliases = refs.mapValues { (_, identity) -> setOfNotNull(identity.english.name, identity.portuguese?.name) }
        DeckValidator.validate(resolved, refs, FixedCardLookup(resolved.entries.map { it.card }, aliases))
    }
    fun approve(note: String) = work {
        val snapshot = mutable.value
        val r = requireNotNull(snapshot.transfer)
        transfers.approve(r, KnowledgeTransferApproval(r.contentDigest, r.definitionDigests, note))
        refresh()
        val report = deckId?.let { analysis.analyze(it) }
        val legality = deckId?.let { legality(it) }
        mutable.update { it.copy(response = null, transfer = null, evidence = emptyMap(), report = report, legality = legality, message = "Definições aprovadas salvas. Partidas já iniciadas mantêm suas revisões.") }
    }
    fun revert(packageId: String) = work {
        knowledge.revertImport(packageId, "Reversão solicitada na Central de Efeitos")
        refreshAfterChange()
    }
    fun setActivation(entry: EffectLibraryEntry, activate: Boolean) = work {
        if (activate) knowledge.activate(entry.record.id, entry.generation, "Ativação explícita na Central; permite retornar à revisão escolhida", allowOlderRevision = true)
        else knowledge.deactivate(entry.record.effectKey, entry.generation, "Desativação explícita na Central de Efeitos")
        refreshAfterChange()
    }
    fun revertChange(id: String) = work {
        knowledge.revert(id, "Reversão explícita na Central de Efeitos")
        refreshAfterChange()
    }
    private suspend fun refreshAfterChange() {
        refresh(); val report = deckId?.let { analysis.analyze(it) }; val legality = deckId?.let { legality(it) }
        mutable.update { it.copy(report = report, legality = legality, response = null, transfer = null, evidence = emptyMap(),
            message = "Biblioteca atualizada. Partidas existentes preservam suas revisões fixadas.") }
    }
    suspend fun exportFile(): ByteArray? {
        if (mutable.value.busy) return null
        mutable.update { it.copy(busy = true, message = null) }
        return try { transfers.export() }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { mutable.update { it.copy(message = e.message ?: "Não foi possível exportar.") }; null }
        finally { mutable.update { it.copy(busy = false) } }
    }
    fun externalError(message: String) { mutable.update { it.copy(message = message) } }
}
