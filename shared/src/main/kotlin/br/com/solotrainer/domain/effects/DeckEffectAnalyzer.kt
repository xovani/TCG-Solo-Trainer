package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.util.Locale

/** Read-only, deterministic whole-card coverage. Never trusts flags/programs on imported DeckEntry. */
class DeckEffectAnalyzer {
    fun analyze(deck: Deck, identities: Map<String, CardIdentity>, active: List<ApprovedEffectRevision> = emptyList()): DeckEffectReport {
        require(deck.entries.size <= 600 && deck.total <= 36_000) { "Deck excede o limite de análise." }
        val library = active.sortedWith(compareBy({ it.pin.effectKey }, { it.pin.revisionId }, { it.pin.contentDigest }))
        val queue = mutableListOf<PendingEffectEvidence>()
        val cards = deck.entries.groupBy { catalogKey(it.card.id) }.toSortedMap().map { (_, entries) ->
            val id = entries.first().card.id.let { CardId(it.setCode.uppercase(Locale.ROOT), catalogNumber(it.number)) }
            analyzeCard(id, entries, identities[catalogKey(id)], library, queue)
        }
        val diagnostics = buildList {
            if (deck.total != 60) add(diag("DECK_SIZE", "deck", "Deck possui ${deck.total} cartas; são necessárias 60."))
            if (deck.demonstration) add(diag("DEMONSTRATION", "deck", "Deck demonstrativo não é um deck autônomo real."))
        }
        // Readiness is coverage, not a replacement for DeckValidator's copy/evolution legality checks.
        return DeckEffectReport(deck.id, deck.name, deck.total, cards.size,
            DeckReferenceStatus.entries.associateWith { s -> cards.count { it.status == s } }, cards, queue,
            diagnostics, diagnostics.isEmpty() && cards.all { it.status.supported },
            EffectPackageCodec.sha256(library.joinToString("\n") { Json.encodeToString(it.definition) + ":" + Json.encodeToString(it.pin) }),
            EffectPackageCodec.sha256(EffectCapabilities.catalog().toString()), AutomaticRules.VERSION, RulesCoverage.VERSION)
    }

    private fun analyzeCard(id: CardId, entries: List<DeckEntry>, identity: CardIdentity?, active: List<ApprovedEffectRevision>,
        queue: MutableList<PendingEffectEvidence>): DeckReferenceCoverage {
        val names = entries.map { it.card.originalName }.distinct().sorted()
        val copies = entries.sumOf { it.quantity }
        fun result(status: DeckReferenceStatus, ds: List<CoverageDiagnostic>, components: List<EffectComponentCoverage> = emptyList(),
            digest: String? = null, verified: Boolean = false) = DeckReferenceCoverage(
            DeckReferenceKey(id.setCode, id.number, if (verified) "default" else null, if (verified) identity?.providerId else null),
            names, copies, status, components, ds, digest)

        val native = CardCatalog.realCards.firstOrNull { catalogKey(it.id) == catalogKey(id) }
        if (native != null) {
            if (!RulesCoverage.implemented(native)) return result(DeckReferenceStatus.INCOMPATIBLE,
                listOf(diag("NATIVE_INCOMPLETE", "card", "Definição nativa não possui cobertura integral; não pode ser substituída.")))
            val validNames = entries.all { CardCatalog.matchesName(native.copy(originalName = it.card.originalName)) ||
                identity?.takeIf { catalogKey(it.id) == catalogKey(id) }?.accepts(it.card.originalName) == true }
            if (!validNames) return result(DeckReferenceStatus.MISSING_REFERENCE,
                listOf(diag("NAME_MISMATCH", "identity", "Nome declarado não corresponde à impressão nativa.")))
            val refs = identity?.takeIf { catalogKey(it.id) == catalogKey(id) }?.let {
                runCatching { EffectPackageCodec.referenceObject(it.english.rulesJson ?: ""); CardEffectReferences.from(it) }.getOrDefault(emptyList())
            }.orEmpty()
            val cs = refs.map { component(it, ComponentCoverage.NATIVE) }
            return result(DeckReferenceStatus.SUPPORTED_NATIVE,
                listOf(diag("NATIVE_PRIORITY", "card", "Conhecimento nativo revisado é a autoridade; cache não o substitui.")), cs,
                verified = true)
        }
        if (identity == null) return result(DeckReferenceStatus.MISSING_REFERENCE,
            listOf(diag("NO_CACHED_REFERENCE", "identity", "Não há referência mecânica local para esta impressão.")))
        if (!id.setCode.matches(Regex("[A-Z0-9-]{1,20}")) || !id.number.matches(Regex("[A-Za-z0-9/-]{1,20}")) ||
            !identity.providerId.matches(Regex("[A-Za-z0-9._-]{1,80}")))
            return result(DeckReferenceStatus.MISSING_REFERENCE, listOf(diag("INVALID_PRINTING_ID", "identity", "Identificador da impressão fora do formato verificável.")))
        if (catalogKey(identity.id) != catalogKey(id) || entries.any { !identity.accepts(it.card.originalName) })
            return result(DeckReferenceStatus.MISSING_REFERENCE, listOf(diag("IDENTITY_MISMATCH", "identity", "Referência e coleção/número/nome do deck divergem.")))
        val raw = identity.english.rulesJson ?: return result(DeckReferenceStatus.MISSING_REFERENCE,
            listOf(diag("NO_MECHANICAL_TEXT", "mechanics", "Nome ou descrição não substituem metadados de regras completos.")))
        val mechanics = try { EffectPackageCodec.referenceObject(raw) } catch (e: IllegalArgumentException) {
            return result(DeckReferenceStatus.MISSING_REFERENCE, listOf(diag("INVALID_REFERENCE", "mechanics", "Metadados inválidos: ${e.message.orEmpty().take(160)}")))
        }
        fun str(o: JsonObject, key: String) = (o[key] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val setId = (mechanics["set"] as? JsonObject)?.let { str(it, "id") }
        if (str(mechanics, "id") != identity.providerId || str(mechanics, "localId")?.let(::catalogNumber) != id.number ||
            setId.isNullOrBlank() || !identity.providerId.startsWith("$setId-") || str(mechanics, "name") != identity.english.name ||
            str(mechanics, "category") != when (identity.english.category) {
                CardCategory.POKEMON -> "Pokemon"; CardCategory.TRAINER -> "Trainer"; CardCategory.ENERGY -> "Energy"; else -> null
            }) return result(DeckReferenceStatus.MISSING_REFERENCE, listOf(diag("STRUCTURED_IDENTITY_MISMATCH", "mechanics", "Identidade estruturada divergente ou incompleta.")))
        val missing = mutableListOf<CoverageDiagnostic>()
        fun need(condition: Boolean, field: String) { if (!condition) missing += diag("MISSING_METADATA", field, "Campo necessário ausente ou insuficiente: $field.") }
        if (identity.english.category != CardCategory.ENERGY) {
            need(!str(mechanics, "rarity").isNullOrBlank(), "rarity"); need(!str(mechanics, "regulationMark").isNullOrBlank(), "regulationMark")
        }
        val slots = mutableListOf<Triple<EffectComponentKey, EffectContext, String?>>()
        if (identity.english.category == CardCategory.TRAINER) {
            need(!str(mechanics, "trainerType").isNullOrBlank(), "trainerType")
            slots += Triple(EffectComponentKey("TRAINER", "trainer", identity.english.name), EffectContext.TRAINER, str(mechanics, "effect"))
        }
        if (identity.english.category == CardCategory.POKEMON) {
            listOf("stage", "hp", "types", "retreat", "attacks").forEach { need(mechanics[it] != null && mechanics[it] != JsonNull, it) }
            need((mechanics["attacks"] as? JsonArray)?.isNotEmpty() == true, "attacks")
            if (str(mechanics, "stage") in setOf("Stage1", "Stage2")) need(!str(mechanics, "evolveFrom").isNullOrBlank(), "evolveFrom")
            listOf("attacks" to EffectContext.ATTACK, "abilities" to EffectContext.ABILITY).forEach { (field, context) ->
                (mechanics[field] as? JsonArray)?.forEachIndexed { index, element ->
                    val o = element as? JsonObject
                    val key = "${if (context == EffectContext.ATTACK) "attack" else "ability"}:$index"
                    need(o != null, key)
                    if (o != null) {
                        need(!str(o, "name").isNullOrBlank(), "$key.name")
                        if (context == EffectContext.ATTACK) {
                            need(o["cost"] is JsonArray, "$key.cost")
                            need(!(o["damage"] as? JsonPrimitive)?.contentOrNull.isNullOrBlank(), "$key.damage")
                        } else need(!str(o, "type").isNullOrBlank(), "$key.type")
                        slots += Triple(EffectComponentKey(context.name, key, str(o, "name").orEmpty()), context, str(o, "effect"))
                    }
                }
            }
        }
        if (missing.isNotEmpty()) return result(DeckReferenceStatus.MISSING_REFERENCE, missing, verified = true)
        val digest = CardEffectReferences.mechanicsDigest(identity)!!
        val refs = try { CardEffectReferences.from(identity).associateBy { it.effect.key } } catch (_: IllegalArgumentException) {
            return result(DeckReferenceStatus.MISSING_REFERENCE, listOf(diag("INVALID_COMPONENT_METADATA", "mechanics", "Metadados de ataque/habilidade inválidos.")), digest = digest, verified = true)
        }
        val additions = mutableMapOf<String, EffectProgram>()
        val probe = mutableMapOf<String, EffectProgram>()
        val extraDiagnostics = mutableListOf<CoverageDiagnostic>()
        val cs = slots.map { (key, context, text) ->
            if (text.isNullOrBlank()) {
                if (context != EffectContext.ATTACK || (mechanics["attacks"] as? JsonArray)?.getOrNull(key.key.substringAfter(':').toInt())?.jsonObject?.get("effect")?.let { it != JsonNull && (it as? JsonPrimitive)?.isString != true } == true) {
                    missing += diag("MISSING_TEXT", key.key, "Texto de efeito necessário ausente ou inválido.")
                    EffectComponentCoverage(key, ComponentCoverage.MISSING_REFERENCE)
                } else EffectComponentCoverage(key, ComponentCoverage.LOCAL) // Numeric, effectless attacks need no inferred text.
            } else {
                val ref = refs.getValue(key.key)
                val local = when (context) { EffectContext.TRAINER -> CardTextCompiler.trainer(text); EffectContext.ATTACK -> CardTextCompiler.attack(text); EffectContext.ABILITY -> CardTextCompiler.ability(text) }
                val ds = mutableListOf<CoverageDiagnostic>()
                val candidates = active.filter { catalogKey(CardId(it.definition.reference.card.setCode, it.definition.reference.card.number)) == catalogKey(id) }
                candidates.filter { it.definition.reference != ref }.forEach { revision ->
                    val other = revision.definition.reference
                    val code = when {
                        other.card.variant != ref.card.variant -> "IMPORTED_VARIANT_MISMATCH"
                        other.card.providerId != ref.card.providerId || other.card.provider != ref.card.provider -> "IMPORTED_PRINTING_MISMATCH"
                        other.effect.key != ref.effect.key || other.effect.kind != ref.effect.kind -> "IMPORTED_COMPONENT_MISMATCH"
                        other.mechanicsDigest != ref.mechanicsDigest -> "IMPORTED_MECHANICS_MISMATCH"
                        else -> "IMPORTED_REFERENCE_MISMATCH"
                    }
                    ds += diag(code, key.key, "Revisão ${revision.pin.revisionId} não corresponde à referência atual.")
                }
                val exact = candidates.filter { it.definition.reference == ref }
                val chosen = exact.singleOrNull()?.takeIf { it.definition.referenceDigest == EffectPackageCodec.referenceDigest(ref) &&
                    it.program.source == AutomaticRules.normalized(text) && when (context) {
                        EffectContext.TRAINER -> it.program.trainerValid(); EffectContext.ATTACK -> it.program.attackValid(); EffectContext.ABILITY -> it.program.abilityValid()
                    } }
                if (exact.size > 1 || exact.size == 1 && chosen == null) {
                    extraDiagnostics += diag("IMPORTED_CONFLICT", key.key, "Revisões ativas conflitantes ou divergentes; nenhuma foi utilizada.")
                }
                val program = local.program ?: chosen?.program
                if (local.program == null && chosen != null && exact.size == 1) additions[key.key] = chosen.program
                // Shape-only probe uses the EXACT original source and existing validators. It is never returned,
                // installed or executed, and cannot mark a card supported. It isolates metadata blockers.
                probe[key.key] = program ?: EffectProgram(listOf(EffectInstruction(EffectOpcode.DRAW)),
                    oncePerTurn = context == EffectContext.ABILITY, source = AutomaticRules.normalized(text))
                val status = when { local.program != null -> ComponentCoverage.LOCAL; chosen != null -> ComponentCoverage.IMPORTED; else -> ComponentCoverage.PENDING }
                if (program == null) ds += diag("UNRECOGNIZED_TEXT", key.key, local.reason)
                EffectComponentCoverage(key, status, ref, EffectPackageCodec.referenceDigest(ref),
                    program?.let { EffectCapabilities.requiredFor(it, context).sorted() }.orEmpty(),
                    if (status == ComponentCoverage.IMPORTED) listOf(chosen!!.pin) else emptyList(), ds.distinct())
            }
        }
        if (missing.isNotEmpty()) return result(DeckReferenceStatus.MISSING_REFERENCE, missing, cs, digest, true)
        val local = AutomaticRules.recognize(identity)
        if (local.card?.let(RulesCoverage::implemented) == true)
            return result(DeckReferenceStatus.SUPPORTED_LOCAL, emptyList(), cs.map { it.copy(status = ComponentCoverage.LOCAL, revisions = emptyList()) }, digest, true)
        val merged = if (additions.isNotEmpty()) AutomaticRules.recognize(identity, AdditionalPrograms(digest, additions)) else local
        if (extraDiagnostics.isEmpty() && merged.card?.let(RulesCoverage::implemented) == true)
            return result(if (local.card != null) DeckReferenceStatus.SUPPORTED_LOCAL else DeckReferenceStatus.SUPPORTED_IMPORTED,
                emptyList(), cs, digest, true)
        val shape = AutomaticRules.recognize(identity, AdditionalPrograms(digest, probe))
        if (shape.card == null)
            return result(DeckReferenceStatus.INCOMPATIBLE, extraDiagnostics + diag("EXECUTOR_METADATA_BLOCK", "card", shape.reason), cs, digest, true)
        if (extraDiagnostics.isNotEmpty() || cs.none { it.status == ComponentCoverage.PENDING })
            return result(DeckReferenceStatus.INCOMPATIBLE, extraDiagnostics.ifEmpty {
                listOf(diag("WHOLE_CARD_BLOCK", "card", merged.reason)) }, cs, digest, true)
        val status = if (extraDiagnostics.isEmpty()) DeckReferenceStatus.PENDING else DeckReferenceStatus.INCOMPATIBLE
        if (status == DeckReferenceStatus.PENDING) cs.filter { it.status == ComponentCoverage.PENDING }.forEach { c ->
            val ref = c.reference!!
            if (ref.text.length <= EffectPackageLimits.MAX_TEXT_CHARS) queue += PendingEffectEvidence(ref, c.referenceDigest!!, mechanics,
                c.diagnostics, EffectCapabilities.knownCapabilities.sorted())
        }
        return result(status, extraDiagnostics, cs, digest, true)
    }
    private fun component(ref: EffectReference, status: ComponentCoverage) = EffectComponentCoverage(ref.effect, status, ref, EffectPackageCodec.referenceDigest(ref))
    private fun diag(code: String, path: String, message: String) = CoverageDiagnostic(code, path, message)
}
