package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

@Serializable enum class EffectOpcode { DRAW, DRAW_TO, SEARCH, RECOVER, SWITCH, GUST, HEAL, ATTACH_DISCARD, RETURN_ENERGY_BONUS, SELF_DAMAGE }
@Serializable enum class ProgramRequirement { RECENT_OWN_KNOCKOUT, BEHIND_IN_PRIZES }
@Serializable enum class SelectorKind { ANY, POKEMON, BASIC_POKEMON, BASIC_ENERGY, POKEMON_OR_ENERGY, ITEM, TOOL, SUPPORTER, STADIUM }
@Serializable enum class EffectDestination { HAND, DECK, BENCH, FIELD }
@Serializable
data class CardSelector(val kind: SelectorKind = SelectorKind.ANY, val type: EnergyType? = null, val maxHp: Int? = null) {
    fun valid(): Boolean = (type == null || kind in setOf(SelectorKind.BASIC_POKEMON, SelectorKind.BASIC_ENERGY)) &&
        (maxHp == null || kind == SelectorKind.BASIC_POKEMON && maxHp in 10..500)
    fun encoded(): String = when (kind) {
        SelectorKind.ANY -> "any"; SelectorKind.POKEMON -> "pokemon"; SelectorKind.POKEMON_OR_ENERGY -> "recover"
        SelectorKind.BASIC_ENERGY -> type?.let { "energy-type:${it.name}" } ?: "energy"
        SelectorKind.BASIC_POKEMON -> type?.let { "basic-type:${it.name}" } ?: maxHp?.let { "basic-hp:$it" } ?: "basic-pokemon"
        SelectorKind.ITEM -> "Item"; SelectorKind.TOOL -> "Tool"; SelectorKind.SUPPORTER -> "Supporter"; SelectorKind.STADIUM -> "Stadium"
    }
}
@Serializable
data class EffectInstruction(val opcode: EffectOpcode, val amount: Int = 1, val selector: CardSelector = CardSelector(),
    val destination: EffectDestination = EffectDestination.HAND, val optional: Boolean = false,
    val targetType: EnergyType? = null, val sameTarget: Boolean = false)

/** Versioned intermediate representation; source is retained for diagnostics, never evaluated as code. */
@Serializable
data class EffectProgram(val instructions: List<EffectInstruction>, val discardCost: Int = 0,
    val requirements: Set<ProgramRequirement> = emptySet(), val oncePerTurn: Boolean = false,
    val source: String = "", val version: Int = 1) {
    fun valid(): Boolean = version == 1 && instructions.size in 1..12 && discardCost in 0..3 && source.length <= 6000 &&
        instructions.all { i -> i.selector.valid() && i.amount in 1..500 && when (i.opcode) {
            EffectOpcode.DRAW, EffectOpcode.DRAW_TO -> i.amount <= 10 && i.selector == CardSelector() && i.destination == EffectDestination.HAND && !i.optional && i.targetType == null && !i.sameTarget
            EffectOpcode.SEARCH -> i.amount <= 3 && i.selector.kind != SelectorKind.ANY && i.targetType == null && !i.sameTarget &&
                (i.destination == EffectDestination.HAND || i.destination == EffectDestination.BENCH && i.selector.kind == SelectorKind.BASIC_POKEMON)
            EffectOpcode.RECOVER -> i.amount <= 3 && i.selector.kind in setOf(SelectorKind.POKEMON, SelectorKind.BASIC_ENERGY, SelectorKind.POKEMON_OR_ENERGY) &&
                i.destination in setOf(EffectDestination.HAND, EffectDestination.DECK) && i.targetType == null && !i.sameTarget
            EffectOpcode.ATTACH_DISCARD -> i.amount <= 3 && i.selector.kind == SelectorKind.BASIC_ENERGY && i.destination == EffectDestination.FIELD && i.sameTarget && i.targetType != null
            EffectOpcode.SWITCH, EffectOpcode.GUST -> i.amount == 1 && i.selector == CardSelector() && i.destination == EffectDestination.HAND && i.targetType == null && !i.sameTarget && !i.optional
            EffectOpcode.HEAL, EffectOpcode.RETURN_ENERGY_BONUS, EffectOpcode.SELF_DAMAGE -> i.amount % 10 == 0 && i.selector == CardSelector() && i.destination == EffectDestination.HAND && i.targetType == null && !i.sameTarget &&
                (i.optional == (i.opcode == EffectOpcode.RETURN_ENERGY_BONUS))
        } } && !(discardCost > 0 && instructions.any { it.opcode !in setOf(EffectOpcode.DRAW, EffectOpcode.DRAW_TO, EffectOpcode.SEARCH) })
    fun trainerValid() = valid() && !oncePerTurn && instructions.none { it.opcode in setOf(EffectOpcode.RETURN_ENERGY_BONUS, EffectOpcode.SELF_DAMAGE) }
    fun abilityValid() = valid() && oncePerTurn && discardCost == 0 && requirements.isEmpty() && instructions.all { it.opcode == EffectOpcode.DRAW }
    fun attackValid() = valid() && !oncePerTurn && discardCost == 0 && requirements.isEmpty() &&
        instructions.all { it.opcode in setOf(EffectOpcode.DRAW, EffectOpcode.SELF_DAMAGE, EffectOpcode.RETURN_ENERGY_BONUS) } &&
        (instructions.none { it.opcode == EffectOpcode.RETURN_ENERGY_BONUS } || instructions.size == 1)
    fun steps(player: PlayerId): List<EffectStep> {
        require(trainerValid() || abilityValid() || attackValid())
        return (if (discardCost > 0) listOf(EffectStep("discard", player, discardCost)) else emptyList()) + instructions.mapNotNull { i ->
            val kind = when (i.opcode) {
                EffectOpcode.DRAW -> "draw"; EffectOpcode.DRAW_TO -> "draw-to"; EffectOpcode.SEARCH -> "search"
                EffectOpcode.RECOVER -> "recover"; EffectOpcode.SWITCH -> "switch"; EffectOpcode.GUST -> "gust"
                EffectOpcode.HEAL -> "heal"; EffectOpcode.ATTACH_DISCARD -> "attach-discard"
                else -> return@mapNotNull null
            }
            EffectStep(kind, player, if (i.opcode == EffectOpcode.HEAL) 1 else i.amount, i.selector.encoded(),
                when (i.destination) { EffectDestination.BENCH -> "bench"; EffectDestination.DECK -> "deck"; else -> "hand" },
                i.optional, amount = if (i.opcode == EffectOpcode.HEAL) i.amount else 0,
                targetEnergyType = i.targetType, sameTarget = i.sameTarget)
        }
    }
}

/** Grammar consumes every clause. A recognized prefix never enables an unrecognized suffix. */
object CardTextCompiler {
    data class Compilation(val program: EffectProgram?, val remaining: String, val reason: String)
    private class Cursor(text: String) {
        var rest = text
        fun take(pattern: String): MatchResult? = Regex("^(?:$pattern)(?= |$)").find(rest)?.also {
            rest = rest.substring(it.value.length).trimStart()
        }
    }
    private val energySymbols = mapOf("G" to EnergyType.GRASS, "R" to EnergyType.FIRE, "W" to EnergyType.WATER,
        "L" to EnergyType.LIGHTNING, "P" to EnergyType.PSYCHIC, "F" to EnergyType.FIGHTING, "D" to EnergyType.DARKNESS, "M" to EnergyType.METAL, "Y" to EnergyType.FAIRY)
    fun trainer(text: String): Compilation = compile(text, ability = false, attack = false)
    fun ability(text: String): Compilation = compile(text, ability = true, attack = false)
    fun attack(text: String): Compilation = compile(text, ability = false, attack = true)
    private fun compile(text: String, ability: Boolean, attack: Boolean): Compilation {
        val normalized = AutomaticRules.normalized(text)
        if (normalized.isBlank() || normalized.length > 6000) return Compilation(null, normalized.take(120), "Texto ausente ou excessivo.")
        val c = Cursor(normalized); var discard = 0; var once = false
        val requirements = mutableSetOf<ProgramRequirement>()
        if (ability) {
            if (c.take("Once during your turn, you may") == null) return Compilation(null, c.rest, "Gatilho/limite da habilidade não reconhecido.")
            c.rest = c.rest.replaceFirstChar { it.uppercase() }; once = true
        }
        if (!attack && !ability) {
            c.take("You can use this card only if any of your Pokémon were Knocked Out during your opponent's last turn\\.")?.let { requirements += ProgramRequirement.RECENT_OWN_KNOCKOUT }
            c.take("You can use this card only if you have more Prize cards remaining than your opponent\\.")?.let { requirements += ProgramRequirement.BEHIND_IN_PRIZES }
            c.take("You can use this card only if you discard ([1-3]) other cards from your hand\\.")?.let { discard = it.groupValues[1].toInt() }
            if (c.take("You can use this card only if you discard another card from your hand\\.") != null) discard = 1
        }
        val instructions = mutableListOf<EffectInstruction>()
        while (c.rest.isNotEmpty() && instructions.size < 12) {
            val before = c.rest
            if (instructions.isNotEmpty() && c.take("Then,") != null) c.rest = c.rest.replaceFirstChar { it.uppercase() }
            fun add(op: EffectOpcode, n: Int = 1, selector: CardSelector = CardSelector(), destination: EffectDestination = EffectDestination.HAND,
                optional: Boolean = false, target: EnergyType? = null, oneTarget: Boolean = false) {
                instructions += EffectInstruction(op, n, selector, destination, optional, target, oneTarget)
            }
            val recognized = when {
                c.take("Draw (?:a|1) card\\.") != null -> { add(EffectOpcode.DRAW); true }
                else -> {
                    val draw = c.take("Draw ([2-9]|10) cards\\.")
                    val to = if (draw == null) c.take("Draw cards until you have ([1-9]|10) cards in your hand\\.") else null
                    if (draw != null || to != null) { add(if (draw != null) EffectOpcode.DRAW else EffectOpcode.DRAW_TO, (draw ?: to)!!.groupValues[1].toInt()); true }
                    else false
                }
            }
            if (recognized) continue
            if (attack) {
                c.take("You may shuffle all Energy attached to this Pokémon into your deck and have this attack do ([1-9][0-9]0?) more damage\\.")?.let {
                    add(EffectOpcode.RETURN_ENERGY_BONUS, it.groupValues[1].toInt(), optional = true)
                } ?: c.take("This attack also does ([1-9][0-9]0?) damage to this Pokémon\\.")?.let { add(EffectOpcode.SELF_DAMAGE, it.groupValues[1].toInt()) }
            } else {
                when {
                    c.take("Switch your Active Pokémon with 1 of your Benched Pokémon\\.") != null -> add(EffectOpcode.SWITCH)
                    c.take("Switch in 1 of your opponent's Benched Pokémon to the Active Spot\\.") != null -> add(EffectOpcode.GUST)
                    else -> {
                        val heal = c.take("Heal ([1-9][0-9]0?) damage from 1 of your Pokémon\\.")
                        if (heal != null) add(EffectOpcode.HEAL, heal.groupValues[1].toInt())
                        else parseZones(c, ::add)
                    }
                }
            }
            if (c.rest == before || (before.startsWith("Then, ") && c.rest == before.removePrefix("Then, "))) break
        }
        val p = EffectProgram(instructions, discard, requirements, once, normalized)
        val valid = c.rest.isEmpty() && when { attack -> p.attackValid(); ability -> p.abilityValid(); else -> p.trainerValid() }
        return if (valid) Compilation(p, "", "Programa integral compilado e validado.")
            else Compilation(null, c.rest, "Cláusula ou combinação não suportada: ${c.rest.take(180).ifBlank { normalized.take(180) }}")
    }
    private fun parseZones(c: Cursor, add: (EffectOpcode, Int, CardSelector, EffectDestination, Boolean, EnergyType?, Boolean) -> Unit) {
        val searchEnd = " Then, shuffle your deck\\."
        val pokemon = c.take("Search your deck for a Pokémon, reveal it, and put it into your hand\\.$searchEnd")
        if (pokemon != null) { add(EffectOpcode.SEARCH, 1, CardSelector(SelectorKind.POKEMON), EffectDestination.HAND, true, null, false); return }
        val energies = c.take("Search your deck for up to ([1-3]) Basic Energy cards, reveal them, and put them into your hand\\.$searchEnd")
        if (energies != null) { add(EffectOpcode.SEARCH, energies.groupValues[1].toInt(), CardSelector(SelectorKind.BASIC_ENERGY), EffectDestination.HAND, true, null, false); return }
        val basics = c.take("Search your deck for up to ([1-3]) Basic Pokémon with ([1-9][0-9]0?) HP or less and put them onto your Bench\\.$searchEnd")
        if (basics != null) { add(EffectOpcode.SEARCH, basics.groupValues[1].toInt(), CardSelector(SelectorKind.BASIC_POKEMON, maxHp = basics.groupValues[2].toInt()), EffectDestination.BENCH, true, null, false); return }
        val typed = c.take("Search your deck for up to ([1-3]) Basic \\{([GRWLPFDMY])\\} Energy cards, reveal them, and put them into your hand\\.$searchEnd")
        if (typed != null) { add(EffectOpcode.SEARCH, typed.groupValues[1].toInt(), CardSelector(SelectorKind.BASIC_ENERGY, energySymbols.getValue(typed.groupValues[2])), EffectDestination.HAND, true, null, false); return }
        val recover = c.take("Put (a Pokémon|a Basic Energy card|a Pokémon or a Basic Energy card) from your discard pile into your hand\\.")
        if (recover != null) { add(EffectOpcode.RECOVER, 1, CardSelector(when (recover.groupValues[1]) { "a Pokémon" -> SelectorKind.POKEMON; "a Basic Energy card" -> SelectorKind.BASIC_ENERGY; else -> SelectorKind.POKEMON_OR_ENERGY }), EffectDestination.HAND, false, null, false); return }
        val rod = c.take("Shuffle up to ([1-3]) in any combination of Pokémon and Basic Energy cards from your discard pile into your deck\\.")
        if (rod != null) { add(EffectOpcode.RECOVER, rod.groupValues[1].toInt(), CardSelector(SelectorKind.POKEMON_OR_ENERGY), EffectDestination.DECK, true, null, false); return }
        val attach = c.take("Attach up to ([1-3]) Basic \\{([GRWLPFDMY])\\} Energy cards from your discard pile to 1 of your \\{([GRWLPFDMY])\\} Pokémon\\.")
        if (attach != null) add(EffectOpcode.ATTACH_DISCARD, attach.groupValues[1].toInt(), CardSelector(SelectorKind.BASIC_ENERGY, energySymbols.getValue(attach.groupValues[2])), EffectDestination.FIELD, true, energySymbols.getValue(attach.groupValues[3]), true)
    }
}

/** Performs state-dependent preflight; the actual transitions still use the authoritative engine. */
object EffectProgramRuntime {
    fun allowed(p: EffectProgram, s: GameState, actor: PlayerId, consumesCard: Boolean): Boolean {
        if (!(p.trainerValid() || p.abilityValid())) return false
        val board = s.board(actor)
        if (ProgramRequirement.RECENT_OWN_KNOCKOUT in p.requirements && s.lastKnockoutTurn[actor] != s.turn.number - 1) return false
        if (ProgramRequirement.BEHIND_IN_PRIZES in p.requirements && board.prizesRemaining <= s.otherBoard(actor).prizesRemaining) return false
        val hand = (if (actor == PlayerId.BOT) s.botPrivateHand.size else board.handCount) - if (consumesCard) 1 else 0
        if (hand < p.discardCost) return false
        var useful = false
        for (i in p.instructions) {
            val possible = when (i.opcode) {
                EffectOpcode.DRAW, EffectOpcode.SEARCH -> (board.knownDeckCount ?: 0) > 0 && (i.destination != EffectDestination.BENCH || board.bench.size < 5)
                EffectOpcode.DRAW_TO -> (board.knownDeckCount ?: 0) > 0 && hand - p.discardCost < i.amount
                EffectOpcode.RECOVER -> board.discard.any { matches(s.cardLookup.find(it)!!, i.selector) }
                EffectOpcode.SWITCH -> board.bench.isNotEmpty()
                EffectOpcode.GUST -> s.otherBoard(actor).bench.isNotEmpty()
                EffectOpcode.HEAL -> RulesSupport.inPlay(board).any { it.damage > 0 }
                EffectOpcode.ATTACH_DISCARD -> board.discard.any { matches(s.cardLookup.find(it)!!, i.selector) } && RulesSupport.inPlay(board).any { i.targetType == null || s.cardLookup.find(it.cardId)?.type == i.targetType }
                else -> false
            }
            useful = useful || possible
            if (!possible && !i.optional && i.opcode !in setOf(EffectOpcode.DRAW, EffectOpcode.DRAW_TO)) return false
        }
        return useful
    }
    fun matches(c: CardDefinition, s: CardSelector): Boolean {
        if (!s.valid()) return false
        val category = when (s.kind) {
            SelectorKind.ANY -> true; SelectorKind.POKEMON -> c.category == CardCategory.POKEMON
            SelectorKind.BASIC_POKEMON -> c.basic; SelectorKind.BASIC_ENERGY -> c.category == CardCategory.ENERGY && c.copyLimit == 60 && c.energyType != null
            SelectorKind.POKEMON_OR_ENERGY -> c.category == CardCategory.POKEMON || c.category == CardCategory.ENERGY && c.copyLimit == 60 && c.energyType != null
            else -> c.trainerKind == when (s.kind) { SelectorKind.ITEM -> "Item"; SelectorKind.TOOL -> "Tool"; SelectorKind.SUPPORTER -> "Supporter"; else -> "Stadium" }
        }
        return category && (s.type == null || (if (s.kind == SelectorKind.BASIC_ENERGY) c.energyType else c.type) == s.type) && (s.maxHp == null || c.hp != null && c.hp <= s.maxHp)
    }
}
