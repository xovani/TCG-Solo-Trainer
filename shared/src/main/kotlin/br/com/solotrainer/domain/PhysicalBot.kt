package br.com.solotrainer.domain

import kotlinx.serialization.Serializable

@Serializable
enum class PhysicalPhase { DRAW, ACTIONS, CHECKUP }
@Serializable
enum class PhysicalMove {
    BASIC, EVOLVE, ENERGY, TRAINER, ABILITY, RETREAT, ATTACK, PROMOTE, END
}
@Serializable
data class PhysicalProposal(
    val id: String, val move: PhysicalMove, val instruction: String,
    val cardId: CardId? = null, val targetId: String? = null, val attackIndex: Int? = null,
    val score: Int = 0, val reason: String = "", val rolls: List<Int> = emptyList(),
)
@Serializable
data class PhysicalBotState(
    val phase: PhysicalPhase = PhysicalPhase.DRAW,
    val proposal: PhysicalProposal? = null,
    val excluded: Set<String> = emptySet(),
    val usedAbilities: Set<String> = emptySet(),
    val pendingResolution: String? = null,
    val primaryAttacker: String? = null,
    val soloGuided: SoloGuidedTurn? = null,
)

data class PhysicalAttack(val name: String, val text: String, val damage: Int?, val cost: Int?)
/** Reference facts for recommendations only: never promoted to validated executable effects. */
data class PhysicalCard(
    val id: CardId, val name: String, val category: CardCategory, val basic: Boolean,
    val hp: Int?, val evolvesFrom: String?, val trainerKind: String?, val basicEnergy: Boolean,
    val knownPrizeValue: Int?,
    val attacks: List<PhysicalAttack>, val abilities: List<String>, val text: String,
) {
    companion object {
        fun from(card: CardDefinition, identities: Map<String, CardIdentity>): PhysicalCard {
            val text = identities[catalogKey(card.id)]?.english
            val lines = text?.lines.orEmpty()
            fun field(label: String) = lines.firstOrNull { it.startsWith("$label: ") }?.substringAfter(": ")
            val attacks = lines.filter { it.startsWith("Ataque: ") }.map { line ->
                val details = line.removePrefix("Ataque: ").split(" · ")
                val printedDamage = details.firstOrNull { it.startsWith("Dano: ") }?.removePrefix("Dano: ")
                val cost = details.firstOrNull { it.startsWith("Custo: ") }?.removePrefix("Custo: ")?.split(", ")?.size
                PhysicalAttack(details.first(), line, printedDamage?.toIntOrNull(), cost)
            }.ifEmpty { card.attacks.map { PhysicalAttack(it.name, "${it.name}: base ${it.damage}; confira custos e efeitos na carta.", if (it.effect == null) it.damage else null, it.cost.size) } }
            val abilities = lines.filter { it.startsWith("Habilidade: ") }
            val category = text?.category ?: card.category
            return PhysicalCard(card.id, text?.name ?: card.identityName, category,
                if (text != null) text.category == CardCategory.POKEMON && text.stage == "Basic" else card.basic,
                text?.hp ?: card.hp, field("Evolui de") ?: card.evolvesFrom,
                field("Treinador") ?: card.trainerKind ?: if (card.supporter) "Supporter" else null,
                category == CardCategory.ENERGY && (field("Energia") == "Normal" || card.energyType != null || card.id.setCode.equals("SVE", true)),
                card.prizeValue.takeIf { card.validated },
                attacks, abilities, lines.joinToString("\n"))
        }
    }
}

/** Decision input contains public board, own hand and public card facts; no human hand or deck order. */
data class PhysicalBotView(
    val bot: PlayerBoard, val opponent: PlayerBoard, val hand: List<CardId>, val turn: TurnState,
    val facts: Map<String, PhysicalCard>, val progress: PhysicalBotState,
) {
    fun card(id: CardId) = facts.getValue(catalogKey(id))
    companion object {
        fun project(state: GameState, identities: Map<String, CardIdentity>): PhysicalBotView {
            val visible = state.botDeckEntries.map { it.card } + RulesSupport.inPlay(state.human).mapNotNull { pokemon ->
                state.humanDeckEntries.firstOrNull { catalogKey(it.card.id) == catalogKey(pokemon.cardId) }?.card
            }
            return PhysicalBotView(state.bot, state.human, state.botPrivateHand, state.turn,
                visible.distinctBy { catalogKey(it.id) }.associate { catalogKey(it.id) to PhysicalCard.from(it, identities) },
                state.physicalBot ?: error("Abra uma partida de mesa física."))
        }
    }
}

class PhysicalBotPolicy(private val dice: D6 = D6()) {
    /** Recommendations require physical eligibility checks. This is not a legal-action enumerator. */
    fun candidates(v: PhysicalBotView, level: Difficulty): List<PhysicalProposal> {
        if (v.turn.actor != PlayerId.BOT || v.progress.phase != PhysicalPhase.ACTIONS || v.progress.pendingResolution != null) return emptyList()
        val result = mutableListOf<PhysicalProposal>()
        fun add(id: String, move: PhysicalMove, instruction: String, score: Int, reason: String,
            card: CardId? = null, target: String? = null, attack: Int? = null) {
            result += PhysicalProposal(id, move, instruction, card, target, attack, score, reason)
        }
        val inPlay = RulesSupport.inPlay(v.bot)
        val active = v.bot.active
        if (active == null) {
            v.bot.bench.forEach { p -> add("promote:${p.instanceId}", PhysicalMove.PROMOTE,
                "Promova ${v.card(p.cardId).name} a Ativo.", v.card(p.cardId).hp ?: 0,
                "Escolha de novo Ativo pela referência de PV; confira o plano do deck.", p.cardId, p.instanceId) }
            return result.filterNot { it.id in v.progress.excluded }
        }
        val primary = v.progress.primaryAttacker
        v.hand.distinctBy(::catalogKey).forEach { id ->
            val c = v.card(id)
            if (c.basic && v.bot.bench.size < 5) add("basic:${catalogKey(id)}", PhysicalMove.BASIC,
                "Baixe ${c.name} no Banco, se contribuir para o plano do deck e for permitido.",
                if (v.bot.bench.isEmpty()) 150 else if (level == Difficulty.COMPETITIVE && v.bot.bench.size >= 3) 5 else 70,
                "Desenvolver o Banco sem oferecer alvos desnecessários.", id)
            if (c.evolvesFrom != null && v.turn.number > 2) inPlay.filter { p ->
                v.card(p.cardId).name.equals(c.evolvesFrom, true) && p.enteredOnTurn < v.turn.number && p.lastEvolvedOnTurn != v.turn.number
            }.forEach { p -> add("evolve:${catalogKey(id)}:${p.instanceId}", PhysicalMove.EVOLVE,
                "Evolua ${v.card(p.cardId).name} para ${c.name}; confira restrições e habilidades de evolução.",
                100 + if (p == active || c.name == primary) 20 else 0, "Priorizar a evolução do atacante.", id, p.instanceId) }
            if (c.category == CardCategory.ENERGY && !v.turn.energyAttached) inPlay.forEach { p ->
                val target = v.card(p.cardId)
                val estimate = target.attacks.mapNotNull { it.cost }.minOrNull()
                val needs = estimate == null || p.energies.size < estimate
                val priority = if (level == Difficulty.APPRENTICE) if (p == active) 95 else 40 else
                    if (needs && (p == active || target.name == primary)) 110 else if (needs) 80 else 10
                add("energy:${catalogKey(id)}:${p.instanceId}", PhysicalMove.ENERGY,
                    "Ligue ${c.name} a ${target.name}. Confira o tipo necessário, as Energias especiais e os modificadores de custo.",
                    priority, if (p == active) "Preparar o Ativo." else "Preparar atacante reserva.", id, p.instanceId)
            }
            if (c.category == CardCategory.TRAINER) {
                val supporter = c.trainerKind == "Supporter"
                val stadium = c.trainerKind == "Stadium"
                if ((!supporter || v.turn.number > 1 && !v.turn.supporterPlayed) && (!stadium || !v.turn.stadiumPlayed)) {
                    val draw = c.text.contains("draw", true)
                    val search = c.text.contains("Search your deck", true)
                    val score = if (level == Difficulty.APPRENTICE) if (draw && v.hand.size < 5) 105 else 50 else
                        if (search) 105 else if (draw && v.hand.size < 5) 110 else 45
                    val targets = if (c.trainerKind == "Tool") inPlay.filter { it.tool == null }.map { it.instanceId } else listOf(null)
                    targets.forEach { target -> add("trainer:${catalogKey(id)}:$target", PhysicalMove.TRAINER,
                        "Confira todos os requisitos de ${c.name}; pague os custos e resolva o texto na ordem impressa." +
                            (target?.let { " Anexe a ${v.card(inPlay.first { p -> p.instanceId == it }.cardId).name}." } ?: ""),
                        score, if (search) "Buscar a peça prioritária realmente disponível; embaralhar quando indicado." else if (draw) "Melhorar a mão respeitando os requisitos." else "Usar Treinadores somente se favorecerem o BOT.", id, target) }
                }
            }
        }
        inPlay.forEach { p -> v.card(p.cardId).abilities.forEachIndexed { i, ability ->
            val key = "ability:${p.instanceId}:$i"
            if (key !in v.progress.usedAbilities) add(key, PhysicalMove.ABILITY,
                "Confira se esta habilidade pode ser ativada agora: $ability", 90,
                "A referência pode conter habilidade contínua ou condicional: só ative quando o texto permitir.", p.cardId, p.instanceId)
        } }
        if (!v.turn.retreated && SpecialCondition.ASLEEP !in active.conditions && SpecialCondition.PARALYZED !in active.conditions) {
            v.bot.bench.forEach { p -> add("retreat:${p.instanceId}", PhysicalMove.RETREAT,
                "Confira e pague o custo de recuo; promova ${v.card(p.cardId).name}. Registre as Energias descartadas.",
                if (active.conditions.isNotEmpty()) 115 else if (level == Difficulty.COMPETITIVE && active.damage >= (v.card(active.cardId).hp ?: 10000) / 2) 85 else 5,
                "Recuar apenas para obter vantagem ou preservar recursos.", target = p.instanceId) }
        }
        if (v.turn.number > 1 && SpecialCondition.ASLEEP !in active.conditions && SpecialCondition.PARALYZED !in active.conditions) {
            v.card(active.cardId).attacks.forEachIndexed { i, a ->
                val defender = v.opponent.active
                val hp = defender?.let { v.card(it.cardId).hp }
                val estimateKo = a.damage != null && hp != null && a.damage >= hp - defender.damage
                val prizes = defender?.let { v.card(it.cardId).knownPrizeValue } ?: 0
                val points = when (level) {
                    Difficulty.APPRENTICE -> 30 + (a.damage ?: 0).coerceAtMost(1000) / 10
                    Difficulty.INTERMEDIATE -> 30 + if (estimateKo) 130 else (a.damage ?: 0).coerceAtMost(1000) / 10
                    Difficulty.COMPETITIVE -> 30 + (if (estimateKo) 130 else 0) + (if (estimateKo && prizes >= 2) 20 else 0) +
                        (if (estimateKo && prizes >= v.bot.prizesRemaining) 100 else 0) + (a.damage ?: 0).coerceAtMost(1000) / 10
                }
                add("attack:${active.instanceId}:$i", PhysicalMove.ATTACK,
                    "Confira custo, condições, Fraqueza, Resistência e modificadores; execute ${a.text} Resolva todos os efeitos e encerre o turno.",
                    points, if (estimateKo) "Dano impresso sugere nocaute; confira os modificadores físicos antes de executar." else "Escolha pelo dano impresso conhecido; efeitos variáveis exigem conferência física.", active.cardId, active.instanceId, i)
            }
        }
        add("end", PhysicalMove.END, "Encerre sem atacar e resolva o Checape Pokémon.", -100,
            "Encerrar quando não houver outra opção física útil e permitida.")
        return result.filterNot { it.id in v.progress.excluded }
    }

    fun choose(view: PhysicalBotView, level: Difficulty): PhysicalProposal? {
        val options = candidates(view, level)
        if (options.isEmpty()) return null
        val best = options.maxOf { it.score }; val tied = options.filter { it.score == best }
        val (index, rolls) = dice.select(tied.size)
        return tied[index].copy(rolls = rolls, reason = tied[index].reason +
            if (rolls.isEmpty()) "" else " Desempate D6: ${rolls.joinToString()}.")
    }
}

object PhysicalTraining {
    const val RULESET = "physical-priorities-v1"
    fun ready(deck: Deck, identities: Map<String, CardIdentity>) = !deck.demonstration && deck.total == 60 &&
        deck.entries.all { it.card.identityResolved(identities) } &&
        deck.entries.any { PhysicalCard.from(it.card, identities).basic }

    fun create(id: String, human: Deck, bot: Deck, identities: Map<String, CardIdentity>, difficulty: Difficulty,
        first: PlayerId, humanActive: CardId, botActive: CardId, botHand: List<CardId>, checked: Set<Int>, now: Long,
        humanExtraDraws: Int = 0, botExtraDraws: Int = 0, humanBench: List<CardId> = emptyList(), botBench: List<CardId> = emptyList(),
        primaryAttacker: String? = null): TrainingSession {
        require(ready(human, identities) && ready(bot, identities)) { "Use dois decks reais de 60 cartas identificadas, com Pokémon Básico." }
        require(checked == SessionSetup.checklist.indices.toSet()) { "Confirme toda a preparação física." }
        require(humanExtraDraws in 0..47 && botExtraDraws in 0..47 && humanBench.size <= 5 && botBench.size <= 5)
        fun check(deck: Deck, active: CardId, bench: List<CardId>, hand: List<CardId>) {
            require((bench + active).all { id -> deck.entries.any { it.card.id == id && PhysicalCard.from(it.card, identities).basic } }) { "Ativos e Banco iniciais precisam ser Básicos da lista." }
            require((bench + active + hand).groupingBy(::catalogKey).eachCount().all { (key, count) ->
                count <= deck.entries.filter { catalogKey(it.card.id) == key }.sumOf { it.quantity }
            }) { "Cartas informadas excedem as cópias do deck." }
        }
        require(botHand.size == 6 + botExtraDraws - botBench.size) { "Informe a mão restante do BOT após a preparação." }
        check(human, humanActive, humanBench, emptyList()); check(bot, botActive, botBench, botHand)
        val event = GameEvent("$id-setup", 1, now, InformationOrigin.USER_REPORTED,
            "BOT por prioridades e D6 iniciado. Movimentos e efeitos físicos conferidos pelo usuário. Referências baixadas não certificam efeitos ou limites do deck. Mão humana desconhecida.", actor=PlayerId.HUMAN)
        return TrainingSession(GameState(id,
            PlayerBoard(PokemonInPlay("human-active", humanActive, 0), humanBench.mapIndexed { i, c -> PokemonInPlay("human-bench-$i", c, 0) },
                knownDeckCount = 47 - humanExtraDraws, handCount = 6 + humanExtraDraws - humanBench.size),
            PlayerBoard(PokemonInPlay("bot-active", botActive, 0), botBench.mapIndexed { i, c -> PokemonInPlay("bot-bench-$i", c, 0) },
                knownDeckCount = 47 - botExtraDraws, handCount = botHand.size),
            botHand, TurnState(actor = first, startingPlayer = first), events = listOf(event),
            botDeckEntries = bot.entries, humanDeckEntries = human.entries, ruleset = RULESET, humanHandCountKnown = true,
            physicalBot = PhysicalBotState(primaryAttacker = primaryAttacker)), human, bot, difficulty, now, now)
    }

    fun propose(state: GameState, identities: Map<String, CardIdentity>, difficulty: Difficulty, policy: PhysicalBotPolicy): GameState {
        require(state.ruleset != SoloGuidedTraining.RULESET) { "Solo Guiado exige opções conferidas antes do sorteio." }
        require(state.result == null && state.physicalBot?.proposal == null)
        val chosen = policy.choose(PhysicalBotView.project(state, identities), difficulty) ?: error("Conclua a compra ou resolução pendente antes de decidir.")
        return state.copy(physicalBot = state.physicalBot!!.copy(proposal = chosen))
    }
    fun skip(state: GameState): GameState {
        val progress = state.physicalBot!!; val proposal = progress.proposal ?: error("Não há proposta.")
        return state.copy(physicalBot = progress.copy(proposal = null, excluded = progress.excluded + proposal.id))
    }
    fun confirm(state: GameState, identities: Map<String, CardIdentity>, difficulty: Difficulty): GameState {
        val progress = state.physicalBot!!; val proposal = progress.proposal ?: error("Solicite uma decisão.")
        require(state.result == null && PhysicalBotPolicy().candidates(PhysicalBotView.project(state, identities), difficulty).any { it.id == proposal.id })
        val turn = state.turn.copy(energyAttached = state.turn.energyAttached || proposal.move == PhysicalMove.ENERGY,
            supporterPlayed = state.turn.supporterPlayed || proposal.move == PhysicalMove.TRAINER && proposal.cardId?.let { PhysicalBotView.project(state, identities).card(it).trainerKind } == "Supporter",
            stadiumPlayed = state.turn.stadiumPlayed || proposal.move == PhysicalMove.TRAINER && proposal.cardId?.let { PhysicalBotView.project(state, identities).card(it).trainerKind } == "Stadium",
            retreated = state.turn.retreated || proposal.move == PhysicalMove.RETREAT)
        return state.copy(turn = turn, physicalBot = progress.copy(proposal = null,
            usedAbilities = if (proposal.move == PhysicalMove.ABILITY) progress.usedAbilities + proposal.id else progress.usedAbilities,
            phase = if (proposal.move in setOf(PhysicalMove.ATTACK, PhysicalMove.END)) PhysicalPhase.CHECKUP else PhysicalPhase.ACTIONS,
            pendingResolution = proposal.instruction))
    }
    fun draw(state: GameState, card: CardId?): GameState {
        val progress = state.physicalBot!!; val actor = state.turn.actor; val board = state.board(actor)
        require(state.result == null && progress.phase == PhysicalPhase.DRAW && progress.pendingResolution == null)
        if (board.knownDeckCount == 0) return state.copy(result = GameResult(actor.opponent(), "Incapacidade de comprar no início do turno, informada fisicamente."))
        require(board.knownDeckCount != null) { "Informe a quantidade do deck antes da compra." }
        if (actor == PlayerId.BOT) require(card != null && RulesSupport.remaining(state, actor, card) > 0 && state.botDeckEntries.any { it.card.id == card })
        else require(card == null) { "A mão humana permanece privada." }
        val changed = board.copy(handCount = board.handCount + 1, knownDeckCount = board.knownDeckCount - 1)
        return state.copy(human = if (actor == PlayerId.HUMAN) changed else state.human,
            bot = if (actor == PlayerId.BOT) changed else state.bot,
            botPrivateHand = if (actor == PlayerId.BOT) state.botPrivateHand + card!! else state.botPrivateHand,
            turn = state.turn.copy(drawPending = false), physicalBot = progress.copy(phase = PhysicalPhase.ACTIONS))
    }
    fun acknowledge(state: GameState, note: String): GameState {
        require(state.result == null && state.physicalBot?.pendingResolution != null && note.isNotBlank())
        return state.copy(physicalBot = state.physicalBot!!.copy(pendingResolution = null, excluded = emptySet()))
    }
    fun endHuman(state: GameState): GameState {
        require(state.result == null && state.turn.actor == PlayerId.HUMAN && state.physicalBot?.phase == PhysicalPhase.ACTIONS)
        return state.copy(physicalBot = state.physicalBot!!.copy(phase = PhysicalPhase.CHECKUP))
    }
    fun nextTurn(state: GameState): GameState {
        require(state.result == null && state.physicalBot?.phase == PhysicalPhase.CHECKUP && state.physicalBot.pendingResolution == null)
        return state.copy(turn = TurnState(state.turn.number + 1, state.turn.actor.opponent(), state.turn.startingPlayer),
            physicalBot = PhysicalBotState(primaryAttacker = state.physicalBot.primaryAttacker,
                soloGuided = state.physicalBot.soloGuided?.let { SoloGuidedTurn() }))
    }
    fun updateBoard(state: GameState, player: PlayerId, board: PlayerBoard, hand: List<CardId>?): GameState {
        require(state.result == null && state.physicalBot != null)
        require(board.prizesRemaining in 0..6 && board.handCount in 0..60 && (board.knownDeckCount == null || board.knownDeckCount in 0..60))
        require(board.bench.size <= 60 && RulesSupport.inPlay(board).all { it.damage in 0..10000 && it.energies.size <= 60 })
        require(board.discard.size <= 60 && board.lostZone.size <= 60)
        val known = (state.humanDeckEntries + state.botDeckEntries).map { catalogKey(it.card.id) }.toSet()
        require(RulesSupport.knownCards(board).all { catalogKey(it) in known })
        if (player == PlayerId.BOT) require(hand != null && hand.size == board.handCount && hand.size <= 60 && hand.all { catalogKey(it) in known })
        else require(hand == null) { "Não informe identidades da mão humana." }
        return state.copy(human = if (player == PlayerId.HUMAN) board else state.human,
            bot = if (player == PlayerId.BOT) board else state.bot,
            botPrivateHand = if (player == PlayerId.BOT) hand!! else state.botPrivateHand,
            physicalBot = state.physicalBot.copy(proposal = null, excluded = emptySet()))
    }
    fun updateStadium(state: GameState, card: CardId?, owner: PlayerId, identities: Map<String, CardIdentity>): GameState {
        require(state.result == null && state.physicalBot != null)
        if (card != null) require((state.botDeckEntries + state.humanDeckEntries).any {
            it.card.id == card && PhysicalCard.from(it.card, identities).trainerKind == "Stadium"
        }) { "Escolha um Estádio identificado das listas." }
        return state.copy(stadium = card?.let { StadiumCard(it, owner) },
            physicalBot = state.physicalBot.copy(proposal = null, excluded = emptySet()))
    }
}

data class PhysicalProgress(val completed: Int, val wins: Int, val losses: Int, val draws: Int, val advice: String) {
    companion object {
        fun summarize(sessions: List<TrainingSession>, level: Difficulty): PhysicalProgress {
            val finished = sessions.filter { it.state.physicalBot != null && it.difficulty == level && it.state.result != null && it.state.result.abandoned == false }
            val recent = finished.sortedByDescending { it.updatedAt }.take(5)
            val wins = finished.count { it.state.result?.winner == PlayerId.HUMAN }
            val losses = finished.count { it.state.result?.winner == PlayerId.BOT }
            val advice = when {
                recent.size < 5 -> "Conclua cinco treinos para avaliar a progressão."
                recent.count { it.state.result?.winner == PlayerId.HUMAN } >= 3 && level != Difficulty.COMPETITIVE -> "Sugestão: experimentar o próximo nível."
                recent.count { it.state.result?.winner == PlayerId.BOT } >= 4 && level != Difficulty.APPRENTICE -> "Sugestão: voltar temporariamente um nível."
                else -> "Continue treinando neste nível."
            }
            return PhysicalProgress(finished.size, wins, losses, finished.size - wins - losses, advice)
        }
    }
}
