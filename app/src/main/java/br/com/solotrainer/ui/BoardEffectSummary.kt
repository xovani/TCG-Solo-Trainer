package br.com.solotrainer.ui

import br.com.solotrainer.domain.*

internal fun stadiumEffectDescription(state: GameState, referenceLines: List<String>): String? {
    val stadium = state.stadium ?: return null
    val reference = referenceLines.filter { it.startsWith("Efeito:", ignoreCase = true) || it.startsWith("Effect:", ignoreCase = true) }.joinToString("\n")
    if (reference.isNotBlank()) return reference
    val summary = RulesSupport.definition(state, stadium.cardId)?.effect?.let(EffectDescriptions::trainer).orEmpty()
    return summary.ifBlank { "Texto do Estádio indisponível na referência local. Consulte a carta; o aplicativo não presume seu efeito." }
}

/** Public field only; no hands, deck order or Prize identities. Mirrors the implemented predicates. */
internal fun boardEffectSummary(s: GameState, owner: PlayerId, name: (CardId) -> String): List<String> = buildList {
    val own = RulesSupport.inPlay(s.board(owner))
    if (s.itemLocks[owner] == s.turn.number) add("Bloqueio de Itens neste turno: não é permitido jogar Itens da mão.")
    own.filter { s.attackShields[it.instanceId] == s.turn.number }.forEach { add("${name(it.cardId)}: proteção contra dano e efeitos de ataques neste turno, após Cara na moeda.") }
    fun definition(p: PokemonInPlay) = RulesSupport.definition(s, p.cardId)
    fun location(side: PlayerId, p: PokemonInPlay): String =
        if (s.board(side).active?.instanceId == p.instanceId) "Ativo" else "Banco ${s.board(side).bench.indexOfFirst { it.instanceId == p.instanceId } + 1}"
    fun source(side: PlayerId, p: PokemonInPlay) = "${name(p.cardId)} (${if (side == owner) "sua mesa" else "adversário"}, ${location(side, p)})"
    fun targets(ps: List<PokemonInPlay>) = ps.joinToString { "${name(it.cardId)} (${location(owner, it)})" }
    own.forEach { p ->
        if (definition(p)?.effect == "skull-fossil") add("${name(p.cardId)}: não pode recuar nem receber Condições Especiais; pode ser descartado voluntariamente durante seu turno.")
        when (definition(p)?.ability) {
            "spiny-skull" -> if (p == s.board(owner).active && RulesSupport.abilityEnabled(s,p)) add("${source(owner, p)}: se receber dano de ataque adversário, coloca três marcadores no atacante, mesmo se este Fóssil for nocauteado.")
            "repelling-veil" -> {
                val protected = own.filter { RulesSupport.protectedFromAttackEffects(s, owner, it) }
                if (protected.isNotEmpty()) add("${source(owner, p)}: protege ${targets(protected)} dos efeitos de ataques adversários, incluindo marcadores. Não impede o dano dos ataques.")
            }
            "protective-bell" -> add("${source(owner, p)}: seus Pokémon recebem 10 de dano a menos de ataques adversários; não reduz marcadores.")
            "metal-bridge" -> {
                val affected = own.filter { q -> q.energies.any { RulesSupport.energyType(it, s.cardLookup) == EnergyType.METAL } }
                if (affected.isNotEmpty()) add("${source(owner, p)}: recuo sem custo para ${targets(affected)}, por terem Energia Metal ligada.")
            }
            "power-saver" -> if (p == s.board(owner).active) {
                val count = own.count { RulesSupport.rocket(it.cardId, s.cardLookup) }
                if (count < 4) add("${source(owner, p)}: não pode atacar; há $count de 4 Pokémon da Equipe Rocket necessários em jogo.")
            }
            "seasoned" -> if (RulesSupport.abilityEnabled(s, p)) {
                val reduction = 6 - s.otherBoard(owner).prizesRemaining
                if (reduction > 0) add("${source(owner, p)}: custo de Lua Sangrenta reduzido em $reduction Energia(s) Incolor pelos Prêmios já conquistados pelo adversário.")
            }
            "supreme-overlord" -> if (p == s.board(owner).active) {
                val bonus = 30 * (6 - s.otherBoard(owner).prizesRemaining)
                if (bonus > 0) add("${source(owner, p)}: +$bonus de dano dos seus ataques ao Ativo adversário, conforme os Prêmios conquistados pelo adversário.")
            }
        }
    }
    RulesSupport.inPlay(s.otherBoard(owner)).forEach { p ->
        val tool = p.tool
        if (definition(p)?.ability == "ace-nullifier" && tool != null && RulesSupport.abilityEnabled(s, p))
            add("${source(owner.opponent(), p)} com ${name(tool)}: impede jogar cartas ACE SPEC da sua mão.")
        if (definition(p)?.ability == "fairy-zone" && RulesSupport.abilityEnabled(s, p)) {
            val affected = own.filter { definition(it)?.type == EnergyType.DRAGON }
            if (affected.isNotEmpty()) add("${source(owner.opponent(), p)}: ${targets(affected)} recebem Fraqueza Psíquica ×2 contra os ataques desse adversário.")
        }
    }
    s.stadium?.let { stadium -> when (RulesSupport.definition(s, stadium.cardId)?.effect) {
        "battle-cage" -> if (s.board(owner).bench.isNotEmpty()) add("${name(stadium.cardId)}: protege o Banco de marcadores causados por ataques e habilidades adversários; não impede dano de ataques.")
        "rocket-watchtower" -> {
            val affected = own.filter { definition(it)?.ability != null && !RulesSupport.abilityEnabled(s, it) }
            if (affected.isNotEmpty()) add("${name(stadium.cardId)}: habilidades desativadas em ${targets(affected)}.")
        }
        "metal-lab" -> if (own.any { definition(it)?.type == EnergyType.METAL }) add("${name(stadium.cardId)}: seus Pokémon Metal recebem 30 de dano a menos de ataques.")
        "gravity" -> {
            val affected = own.filter { definition(it)?.stage == 2 }
            if (affected.isNotEmpty()) add("${name(stadium.cardId)}: ${targets(affected)} têm 30 PS a menos.")
        }
        else -> Unit
    } }
    val defenses = s.ironDefense[owner].orEmpty().count { it == s.turn.number }
    if (defenses > 0 && own.any { definition(it)?.type == EnergyType.METAL })
        add("Defesa de Ferro: seus Pokémon Metal recebem ${defenses * 30} de dano a menos de ataques neste turno ${s.turn.number}.")
}
