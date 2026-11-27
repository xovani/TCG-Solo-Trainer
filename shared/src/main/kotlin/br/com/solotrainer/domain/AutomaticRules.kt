package br.com.solotrainer.domain

import java.security.MessageDigest
import kotlinx.serialization.Serializable
import br.com.solotrainer.domain.effects.EffectContext
import br.com.solotrainer.domain.effects.AdditionalPrograms
import kotlinx.serialization.json.*

@Serializable
data class AutomaticRuleMetadata(val digest: String, val compiler: Int = 1,
    val operation: String = "", val amount: Int = 0, val discardCost: Int = 0, val filter: String = "any", val program: EffectProgram? = null)

/** Whole-card recognition. Unknown text/metadata blocks the entire card; no partial effects or scripts. */
object AutomaticRules {
    const val VERSION = 2
    data class Result(val card: CardDefinition?, val reason: String)
    private val json = Json
    private val keys = setOf("id", "localId", "set", "name", "category", "rarity", "regulationMark", "effect", "trainerType", "energyType",
        "hp", "types", "stage", "evolveFrom", "suffix", "abilities", "attacks", "weaknesses", "resistances", "retreat", "description")
    fun normalized(text: String) = text.replace('’', '\'').trim().replace(Regex("\\s+"), " ")
    private fun JsonObject.str(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.int(key: String): Int? = (get(key) as? JsonPrimitive)?.intOrNull
    private fun JsonObject.array(key: String): JsonArray = when (val v = get(key)) {
        null, JsonNull -> JsonArray(emptyList())
        is JsonArray -> v
        else -> throw IllegalArgumentException("Campo $key inválido.")
    }
    private fun type(value: String): EnergyType = EnergyType.entries.firstOrNull { it.name.equals(value, true) }
        ?: throw IllegalArgumentException("Tipo de Energia não reconhecido: $value.")
    fun recognize(identity: CardIdentity, additions: AdditionalPrograms? = null): Result = try {
        val source = identity.english.rulesJson ?: throw IllegalArgumentException("Atualize os dados desta carta para obter os campos de regras.")
        require(source.length <= 30_000) { "Dados de regras excedem o limite." }
        val r = json.parseToJsonElement(source).jsonObject
        require(r.keys.all { it in keys }) { "Há campos de regras ainda não reconhecidos." }
        require(r.str("id") == identity.providerId && catalogNumber(r.str("localId") ?: "") == catalogNumber(identity.id.number) &&
            r["set"]?.jsonObject?.str("id")?.let { identity.providerId.startsWith("$it-") } == true && r.str("name") == identity.english.name) { "Identidade estruturada divergente." }
        require(r.str("regulationMark")?.matches(Regex("[A-Z]")) == true || identity.english.category == CardCategory.ENERGY) { "Carta sem marca de regras reconhecida; exceções históricas não inferidas." }
        require(r.str("suffix").isNullOrBlank()) { "Regra especial ainda não reconhecida integralmente." }
        val canonical = JsonObject(r.toSortedMap()).toString()
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
        require(additions == null || additions.mechanicsDigest == "sha256:$digest") { "Additional effects do not match mechanical data." }
        val meta = AutomaticRuleMetadata(digest, compiler = VERSION)
        val base = CardDefinition(identity.id, identity.english.name, identity.english.category, copyLimit = 4,
            validated = true, identityName = identity.english.name, source = identity.source, automaticRule = meta)
        val card = when (identity.english.category) {
            CardCategory.ENERGY -> {
                require(r.array("abilities").isEmpty())
                require(r.str("category") == "Energy" && r.str("energyType") in setOf("Normal", "Basic") && r.str("effect").isNullOrBlank()) { "Energia especial ou texto adicional não suportado." }
                require(r.keys.none { it in setOf("attacks", "hp", "types", "stage", "trainerType", "evolveFrom", "weaknesses", "resistances", "retreat") })
                val energy = EnergyType.entries.filter { it !in setOf(EnergyType.COLORLESS, EnergyType.DRAGON) }.firstOrNull {
                    identity.english.name == "${it.name.lowercase().replaceFirstChar(Char::uppercase)} Energy" ||
                        identity.english.name == "Basic ${it.name.lowercase().replaceFirstChar(Char::uppercase)} Energy"
                } ?: throw IllegalArgumentException("Identidade da Energia Básica não reconhecida.")
                base.copy(copyLimit = 60, energyType = energy, automaticRule = meta.copy(operation = "energy"))
            }
            CardCategory.POKEMON -> pokemon(r, base, additions)
            CardCategory.TRAINER -> trainer(r, base, additions)
            else -> throw IllegalArgumentException("Categoria não reconhecida.")
        }
        Result(card, "Reconhecida automaticamente pelo interpretador local v$VERSION.")
    } catch (e: IllegalArgumentException) { Result(null, e.message ?: "Texto ou campos não reconhecidos integralmente.") }
      catch (_: IllegalStateException) { Result(null, "Dados estruturados incompletos ou inválidos.") }

    private fun pokemon(r: JsonObject, base: CardDefinition, additions: AdditionalPrograms?): CardDefinition {
        require(r.str("rarity") in setOf("Common", "Uncommon", "Rare", "Illustration Rare")) { "Raridade/regra especial do Pokémon não reconhecida." }
        require(!Regex("(?i)(.* (ex|gx|v|vmax|vstar|break)|radiant .*|shining .*|.*[☆◇♢].*)").matches(base.identityName)) { "Regra especial do Pokémon não suportada automaticamente." }
        require(r.str("category") == "Pokemon" && r.str("effect").isNullOrBlank() && r.str("trainerType") == null && r.str("energyType") == null)
        val stage = when (r.str("stage")) { "Basic" -> 0; "Stage1" -> 1; "Stage2" -> 2; else -> throw IllegalArgumentException("Estágio não reconhecido.") }
        val from = r.str("evolveFrom")
        require((stage == 0 && from == null) || (stage > 0 && !from.isNullOrBlank())) { "Evolução incompleta." }
        val types = r.array("types"); require(types.size == 1) { "Tipo ausente ou múltiplo ainda não suportado." }
        val hp = r.int("hp") ?: 0; val retreat = r.int("retreat") ?: -1
        require(hp in 10..500 && hp % 10 == 0 && retreat in 0..8) { "PV ou recuo ausente/inválido." }
        val attacks = r.array("attacks"); require(attacks.size in 1..4) { "Ataques ausentes ou em quantidade não reconhecida." }
        val compiled = attacks.mapIndexed { i, element ->
            val a = element.jsonObject
            require(a.keys.all { it in setOf("name", "cost", "damage", "effect") }) { "Campo de ataque não reconhecido." }
            val effectText = a.str("effect").orEmpty()
            val program = if (effectText.isBlank()) null else CardTextCompiler.attack(effectText).let {
                it.program ?: additions?.program("attack:$i", effectText, EffectContext.ATTACK) ?: throw IllegalArgumentException(it.reason)
            }
            val name = a.str("name"); val damage = a.str("damage")
            val optionalBonus = program?.instructions?.any { it.opcode == EffectOpcode.RETURN_ENERGY_BONUS } == true
            require(!name.isNullOrBlank() && damage?.matches(Regex(if (optionalBonus) "[0-9]{1,3}\\+?" else "[0-9]{1,3}")) == true && damage.removeSuffix("+").toInt() <= 500 && a["cost"] is JsonArray) { "Nome, custo ou dano de ataque variável/ausente." }
            val cost = a.array("cost").map { type(it.jsonPrimitive.content) }; require(cost.size <= 8)
            AttackDefinition("auto-attack-$i", name, cost, damage.removeSuffix("+").toInt(), program = program)
        }
        val abilities = r.array("abilities"); require(abilities.size <= 1) { "Múltiplas habilidades ainda não suportadas." }
        val abilityProgram = abilities.firstOrNull()?.jsonObject?.let { a ->
            require(a.keys.all { it in setOf("name", "type", "effect") } && a.str("type") == "Ability" && !a.str("name").isNullOrBlank()) { "Metadados de habilidade não reconhecidos." }
            CardTextCompiler.ability(a.str("effect").orEmpty()).let { it.program ?: additions?.program("ability:0", a.str("effect").orEmpty(), EffectContext.ABILITY) ?: throw IllegalArgumentException(it.reason) }
        }
        fun modifier(key: String, values: Set<String>): Pair<EnergyType, Int>? {
            val list = r.array(key); require(list.size <= 1) { "Múltiplos modificadores ainda não suportados." }
            return list.firstOrNull()?.jsonObject?.let { m ->
                require(m.keys == setOf("type", "value") && m.str("value") in values) { "Modificador não reconhecido." }
                type(m.str("type")!!) to if (key == "weaknesses") 2 else 30
            }
        }
        val weak = modifier("weaknesses", setOf("×2", "x2")); val resist = modifier("resistances", setOf("-30"))
        return base.copy(prizeValue = 1, basic = stage == 0, stage = stage, evolvesFrom = from, type = type(types.single().jsonPrimitive.content), hp = hp,
            retreatCost = retreat, attacks = compiled, weakness = weak?.first, resistance = resist?.first,
            automaticRule = base.automaticRule!!.copy(operation = "pokemon"))
            .copy(ability = if (abilityProgram == null) null else "auto-ability", abilityProgram = abilityProgram)
    }
    private fun trainer(r: JsonObject, base: CardDefinition, additions: AdditionalPrograms?): CardDefinition {
        require(r.array("abilities").isEmpty())
        require(r.str("category") == "Trainer" && r.keys.none { it in setOf("attacks", "hp", "types", "stage", "energyType", "evolveFrom", "weaknesses", "resistances", "retreat") })
        val kind = r.str("trainerType") ?: ""
        val text = normalized(r.str("effect") ?: "")
        require(text.isNotBlank() && r.str("description").isNullOrBlank()) { "Texto de efeito ausente ou adicional não reconhecido." }
        // Reviewed complete-text templates also recognize reprints; no substring/name-only matching.
        val template = AutomaticTrainerTemplates.entries.firstOrNull { it.name == base.identityName && it.kind == kind && normalized(it.text) == text }
        val ordinaryRarities = setOf("Common", "Uncommon", "Rare", "Ultra Rare", "Illustration Rare", "Special Illustration Rare", "Hyper Rare")
        val compiled = CardTextCompiler.trainer(text)
        val supportedProgram = compiled.program ?: additions?.program("trainer", text, EffectContext.TRAINER)
        val aceSpec = r.str("rarity") == "ACE SPEC Rare"
        if (kind in setOf("Item", "Supporter") && (r.str("rarity") in ordinaryRarities || aceSpec) && supportedProgram != null) {
            val p = supportedProgram
            val single = p.instructions.singleOrNull()
            val operation = when (single?.opcode) { EffectOpcode.DRAW -> "draw"; EffectOpcode.DRAW_TO -> "draw-to"; EffectOpcode.SEARCH -> "search"; else -> "compiled" }
            return base.copy(effect = "auto-program", trainerKind = kind, supporter = kind == "Supporter", aceSpec = aceSpec,
                automaticRule = base.automaticRule!!.copy(operation = operation, amount = single?.amount ?: 0, discardCost = p.discardCost, program = p))
        }
        if (template != null) {
            require(if (template.aceSpec) r.str("rarity") == "ACE SPEC Rare" else r.str("rarity") in ordinaryRarities) { "Regra especial de raridade não reconhecida." }
            return base.copy(effect = template.effect, trainerEffect = template.legacy, trainerKind = kind, supporter = kind == "Supporter", aceSpec = template.aceSpec)
        }
        require(kind in setOf("Item", "Supporter") && r.str("rarity") in ordinaryRarities) { "Subtipo ou regra especial de Treinador não reconhecido." }
        throw IllegalArgumentException(compiled.reason)
    }
    fun mismatch(state: GameState): Boolean = if (state.effectKnowledge != null) !state.effectKnowledge.usable || !state.effectKnowledge.matches(state) else (state.botDeckEntries + state.humanDeckEntries).any { entry ->
        val saved = entry.card.automaticRule
        saved != null && saved != CardCatalog.find(entry.card.id)?.automaticRule
    }
}
