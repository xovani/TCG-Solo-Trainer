package br.com.solotrainer.data

import androidx.room.withTransaction
import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class EffectReviewStatus { REQUIRES_REVIEW, INCOMPATIBLE, DUPLICATE, CONFLICT, INVALID }
data class EffectDefinitionReview(val definition: ExternalEffectDefinition, val summary: String, val capabilities: List<String>)
class EffectResponseReview internal constructor(val status: EffectReviewStatus, val rows: List<EffectDefinitionReview>,
    val diagnostics: List<EffectDiagnostic>, val conflicts: List<KnowledgeConflictItem>, internal val plan: KnowledgeImportPreview?) {
    val packageId get() = plan?.packageId
    val definitionDigests get() = plan?.definitionDigests.orEmpty()
}

/** Only locally cached, independently obtained provider evidence can authorize an imported interpretation. */
internal suspend fun requireCurrentEvidence(catalog: CardCatalogRepository, references: List<EffectReference>) {
    val identities = catalog.identities.first()
    references.forEach { ref ->
        val identity = identities[catalogKey(CardId(ref.card.setCode, ref.card.number))]
        val expected = identity?.let { cached -> runCatching {
            EffectPackageCodec.referenceObject(requireNotNull(cached.english.rulesJson))
            CardEffectReferences.from(cached)
        }.getOrDefault(emptyList()) }.orEmpty()
        require(ref in expected) { "Referência independente ausente ou atualizada: ${ref.card.setCode} ${ref.card.number}, ${ref.effect.key}. Baixe/confira as cartas e gere nova análise; o pacote não serve como evidência." }
    }
}

class EffectResponseImporter(private val knowledge: KnowledgeRepository, private val catalog: CardCatalogRepository) {
    suspend fun preview(text: String, requestKey: String): EffectResponseReview = withContext(Dispatchers.Default) {
        try { previewNormalized(EffectResponseText.normalize(text), requestKey) }
        catch (e: IllegalArgumentException) { invalid(e.message) }
        catch (_: java.nio.charset.CharacterCodingException) { invalid("Resposta não é UTF-8 válido.") }
    }
    suspend fun preview(bytes: ByteArray, requestKey: String): EffectResponseReview = withContext(Dispatchers.Default) {
        try { previewNormalized(EffectResponseText.normalize(bytes), requestKey) }
        catch (e: IllegalArgumentException) { invalid(e.message) }
        catch (_: java.nio.charset.CharacterCodingException) { invalid("Resposta não é UTF-8 válido.") }
    }
    private suspend fun previewNormalized(bytes: ByteArray, key: String): EffectResponseReview {
        val plan = knowledge.preview(bytes, key)
        val pkg = runCatching { EffectPackageCodec.decode(bytes) }.getOrNull()
        val evidence = knowledge.requestEvidence(key)
        val complete = pkg != null && pkg.definitions.map { it.reference }.toSet() == evidence.references.toSet() && pkg.definitions.size == evidence.references.size
        val ds = plan.validation.diagnostics.toMutableList()
        if (pkg != null && !complete) ds += EffectDiagnostic(EffectDiagnosticCategory.TECHNICAL,
            EffectDiagnosticCode.INCOMPLETE_TEXT, "definitions", "A resposta deve conter exatamente todos os componentes do lote, inclusive cláusulas não representáveis.")
        val current = if (plan.validation.technicallyCompatible && complete) try { requireCurrentEvidence(catalog, evidence.references); null }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: IllegalArgumentException) { e } else null
        current?.let { ds += EffectDiagnostic(EffectDiagnosticCategory.TECHNICAL, EffectDiagnosticCode.INVALID_REFERENCE, "evidence", it.message.orEmpty()) }
        val duplicate = knowledge.database.knowledgeDao().imported(plan.packageId) != null || plan.validation.candidates.isNotEmpty() &&
            plan.validation.candidates.all { knowledge.database.knowledgeDao().revision(KnowledgeRepository.revisionId(it.definition))?.contentDigest == KnowledgeRepository.definitionDigest(it.definition) }
        val status = when {
            ds.any { it.category == EffectDiagnosticCategory.FORMAT || it.code == EffectDiagnosticCode.REQUEST_MISMATCH } -> EffectReviewStatus.INVALID
            ds.any { it.blocking } -> EffectReviewStatus.INCOMPATIBLE
            plan.conflicts.isNotEmpty() -> EffectReviewStatus.CONFLICT
            duplicate -> EffectReviewStatus.DUPLICATE
            else -> EffectReviewStatus.REQUIRES_REVIEW
        }
        return EffectResponseReview(status, pkg?.definitions.orEmpty().map(::definitionReview), ds, plan.conflicts, plan)
    }
    suspend fun approve(review: EffectResponseReview, approval: KnowledgeSemanticApproval): KnowledgeImportResult = withContext(Dispatchers.Default) {
        require(review.status == EffectReviewStatus.REQUIRES_REVIEW) { "Somente uma interpretação compatível aguardando revisão pode ser aprovada." }
        val plan = requireNotNull(review.plan)
        requireCurrentEvidence(catalog, knowledge.requestEvidence(plan.requestKey).references)
        knowledge.commit(plan, approval)
    }
    private fun invalid(message: String?) = EffectResponseReview(EffectReviewStatus.INVALID, emptyList(), listOf(
        EffectDiagnostic(EffectDiagnosticCategory.FORMAT, EffectDiagnosticCode.INVALID_JSON, "$", message ?: "JSON inválido.")), emptyList(), null)
}

internal fun definitionReview(def: ExternalEffectDefinition): EffectDefinitionReview {
    val context = EffectContext.entries.firstOrNull { it.name == def.reference.effect.kind }
    val p = def.program
    val compiled = if (p != null && context != null) EffectCapabilities.compile(p, context, def.reference.text, "program").first else null
    val summary = if (p == null) "Sem programa integral; não pode ser ativado." else buildString {
        if (p.cost.amount > 0) append("Custo: descartar ${p.cost.amount} carta(s) da mão. ")
        if (p.requirements.isNotEmpty()) append("Condições: ${p.requirements.joinToString { when (it) {
            "RECENT_OWN_KNOCKOUT" -> "um Pokémon seu foi nocauteado no turno anterior do oponente"
            "BEHIND_IN_PRIZES" -> "você tem mais Prêmios restantes que o oponente"
            else -> it
        } }}. ")
        if (p.oncePerTurn) append("Uma vez por Pokémon/turno. ")
        p.instructions.forEachIndexed { index, step ->
            val op = EffectOpcode.entries.firstOrNull { it.name == step.opcode }
            val label = when (op) {
                EffectOpcode.DRAW -> "Comprar cartas"; EffectOpcode.DRAW_TO -> "Comprar até completar a mão"
                EffectOpcode.SEARCH -> "Buscar cartas"; EffectOpcode.RECOVER -> "Recuperar cartas"; EffectOpcode.SWITCH -> "Trocar o Ativo"
                EffectOpcode.GUST -> "Trazer Pokémon adversário"; EffectOpcode.HEAL -> "Curar dano"; EffectOpcode.ATTACH_DISCARD -> "Ligar Energias do descarte"
                EffectOpcode.RETURN_ENERGY_BONUS -> "Devolver Energias com bônus de dano"; EffectOpcode.SELF_DAMAGE -> "Causar dano ao próprio atacante"
                null -> "Operação desconhecida"
            }
            val selector = when (step.selector.kind) {
                "ANY" -> "qualquer carta"; "POKEMON" -> "Pokémon"; "BASIC_POKEMON" -> "Pokémon Básico"; "BASIC_ENERGY" -> "Energia Básica"
                "POKEMON_OR_ENERGY" -> "Pokémon ou Energia"; "ITEM" -> "Item"; "TOOL" -> "Ferramenta"; "SUPPORTER" -> "Apoiador"; "STADIUM" -> "Estádio"; else -> "seletor desconhecido"
            }
            val destination = when (step.destination) { "HAND" -> "mão"; "DECK" -> "baralho"; "BENCH" -> "Banco"; "FIELD" -> "campo"; else -> "destino desconhecido" }
            append("${index + 1}. $label: ${step.amount}; $selector")
            step.selector.type?.let { append(" do tipo $it") }; step.selector.maxHp?.let { append(" com até $it PV") }
            append("; destino: $destination")
            if (step.optional) append("; escolha opcional")
            step.targetType?.let { append("; alvo do tipo $it") }; if (step.sameTarget) append("; mesmo alvo")
            append(". ")
        }
    }
    return EffectDefinitionReview(def, summary, compiled?.let { EffectCapabilities.requiredFor(it, context!!).sorted() }.orEmpty())
}
