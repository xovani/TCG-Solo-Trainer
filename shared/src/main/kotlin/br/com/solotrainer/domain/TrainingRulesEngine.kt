package br.com.solotrainer.domain

import java.util.UUID

/** Limited synthetic demonstration rules; never interprets an official card's text. */
class TrainingRulesEngine(
    private val clock: () -> Long = System::currentTimeMillis,
    private val nextId: () -> String = { UUID.randomUUID().toString() },
) : RulesEngine {
    private val selected = SelectedRulesEngine(clock, nextId)
    fun searchCandidates(state: GameState) = selected.searchCandidates(state)
    override fun legalActions(state: GameState, actor: PlayerId): List<LegalAction> {
        if (state.realRules) return selected.legalActions(state, actor)
        if (!state.demonstrated || state.result != null || actor != state.turn.actor || state.pendingManualEffect != null) return emptyList()
        val board = state.board(actor)
        if (state.pendingPrizes > 0) return emptyList() // User must identify physical BOT prize before proceeding.
        if (board.active == null) return board.bench.map {
            LegalAction("promote:${it.instanceId}", GameAction.Promote(it.instanceId), "Promova ${name(it.cardId)} do Banco a Ativo.")
        }
        if (state.turn.drawPending) return emptyList() // Drawing must be reported, never inferred.
        val actions = mutableListOf<LegalAction>()
        if (actor == PlayerId.BOT) {
            state.botPrivateHand.forEachIndexed { index, id ->
                val card = DemoCatalog.find(id) ?: return@forEachIndexed
                if (card.basic && board.bench.size < 5) actions += LegalAction(
                    "basic:$index", GameAction.PlayBasic(index.toString()), "Baixe ${card.originalName} no Banco.")
                if (card.category == CardCategory.ENERGY && !state.turn.energyAttached) {
                    (listOfNotNull(board.active) + board.bench).forEach { target ->
                        actions += LegalAction("energy:$index:${target.instanceId}", GameAction.AttachEnergy(index.toString(), target.instanceId),
                            "Ligue ${card.originalName} a ${name(target.cardId)}.")
                    }
                }
            }
        }
        val active = board.active
        val definition = DemoCatalog.find(active.cardId)
        if (!state.turn.retreated && active.conditions.isEmpty() && definition?.retreatCost != null && active.energies.size >= definition.retreatCost) {
            board.bench.forEach { reserve -> actions += LegalAction("retreat:${reserve.instanceId}", GameAction.Retreat(reserve.instanceId),
                "Recue o Ativo, descarte ${definition.retreatCost} Energia fictícia e promova ${name(reserve.cardId)}.") }
        }
        if (state.turn.number != 1 && state.otherBoard(actor).active != null && active.conditions.isEmpty() &&
            definition?.attackCost != null && active.energies.size >= definition.attackCost) {
            actions += LegalAction("attack:${active.instanceId}", GameAction.Attack(active.instanceId, "demo-attack"),
                "Ataque com ${definition.originalName}: ${definition.attackDamage} de dano fictício; encerra o turno.")
        }
        actions += LegalAction("end", GameAction.EndTurn, "Encerre o turno sem atacar.")
        return actions
    }

    override fun apply(state: GameState, action: GameAction): ApplyResult {
        if (state.realRules) return selected.apply(state, action)
        if (!state.demonstrated) return ApplyResult.PendingValidation("Efeito pendente de validação: cartas reais não são suportadas pelo motor inicial.")
        if (state.result != null) return ApplyResult.Rejected("A partida já terminou.")
        if (state.pendingManualEffect != null) return ApplyResult.PendingValidation("Resolva o registro assistido pendente antes de prosseguir.")
        val actor = state.turn.actor
        val board = state.board(actor)
        if (action is GameAction.RecordDraw) {
            if (!state.turn.drawPending || state.pendingPrizes > 0 || board.active == null) return ApplyResult.Rejected("Compra não disponível agora.")
            if (board.knownDeckCount == 0) return accepted(state.copy(result = GameResult(actor.opponent(), "Incapacidade de comprar no início do turno.")), "Sem carta para comprar; partida encerrada.", InformationOrigin.USER_REPORTED)
            if (actor == PlayerId.BOT && (action.cardId == null || !availableForBot(state, action.cardId))) {
                return ApplyResult.Rejected("Informe uma carta comprada do BOT compatível com as quantidades conhecidas.")
            }
            if (actor == PlayerId.HUMAN && action.cardId != null) return ApplyResult.Rejected("Não informe a mão privada do jogador.")
            val updated = state.withBoard(actor, board.copy(knownDeckCount = board.knownDeckCount?.minus(1)))
                .copy(turn = state.turn.copy(drawPending = false),
                    botPrivateHand = if (actor == PlayerId.BOT) state.botPrivateHand + action.cardId!! else state.botPrivateHand)
            return accepted(updated, if (actor == PlayerId.BOT) "Compra física do BOT registrada; identidade mantida na área privada." else "Compra física do jogador confirmada sem revelar a carta.", InformationOrigin.USER_REPORTED)
        }
        if (action is GameAction.TakePrize) {
            if (state.pendingPrizes <= 0) return ApplyResult.Rejected("Não há Prêmio pendente.")
            if (actor == PlayerId.BOT && (action.revealedCard == null || !availableForBot(state, action.revealedCard))) return ApplyResult.Rejected("Identifique o Prêmio do BOT somente após pegá-lo fisicamente.")
            if (actor == PlayerId.HUMAN && action.revealedCard != null) return ApplyResult.Rejected("O Prêmio privado do jogador deve permanecer desconhecido.")
            var updated = state.withBoard(actor, board.copy(prizesRemaining = board.prizesRemaining - 1)).copy(
                pendingPrizes = state.pendingPrizes - 1,
                botPrivateHand = if (actor == PlayerId.BOT) state.botPrivateHand + action.revealedCard!! else state.botPrivateHand)
            if (updated.board(actor).prizesRemaining == 0) updated = updated.copy(result = GameResult(actor, "Todos os Prêmios pegos."))
            else if (updated.pendingPrizes == 0) updated = nextTurn(updated)
            return accepted(updated, "Prêmio físico registrado sem inferir cartas ocultas.", InformationOrigin.USER_REPORTED, state.turn.number)
        }
        // The human declares possession only when physically playing a card. Never enumerate their hidden hand.
        if (action is GameAction.ReportPlayBasic || action is GameAction.ReportAttachEnergy) {
            if (actor != PlayerId.HUMAN || state.turn.drawPending || state.pendingPrizes != 0 || board.active == null) return ApplyResult.Rejected("Registro de carta do jogador indisponível agora.")
            if (action is GameAction.ReportPlayBasic) {
                if (board.bench.size >= 5 || DemoCatalog.find(action.revealedCard)?.basic != true || !availablePublicHuman(state, action.revealedCard)) return ApplyResult.Rejected("Básico incompatível com deck ou Banco cheio.")
                return accepted(state.copy(human = board.copy(bench = board.bench + PokemonInPlay(nextId(), action.revealedCard, state.turn.number))),
                    "Jogador informou possuir e baixou ${name(action.revealedCard)} da mão física ao Banco; posse declarada, mão não revelada.", InformationOrigin.USER_REPORTED)
            }
            action as GameAction.ReportAttachEnergy
            if (state.turn.energyAttached || !availablePublicHuman(state, DemoCatalog.energy.id)) return ApplyResult.Rejected("Ligação manual indisponível: limite ou quantidade excedido.")
            if ((listOfNotNull(board.active) + board.bench).none { it.instanceId == action.pokemonId }) return ApplyResult.Rejected("Alvo de Energia não encontrado.")
            val energy = AttachedEnergy(nextId(), DemoCatalog.energy.id)
            fun attach(pokemon: PokemonInPlay) = if (pokemon.instanceId == action.pokemonId) pokemon.copy(energies = pokemon.energies + energy) else pokemon
            return accepted(state.copy(human = board.copy(active = board.active?.let(::attach), bench = board.bench.map(::attach)), turn = state.turn.copy(energyAttached = true)),
                "Jogador informou possuir e ligou uma Energia fictícia da mão física; limite manual utilizado.", InformationOrigin.USER_REPORTED)
        }
        if (legalActions(state, actor).none { it.action == action }) return ApplyResult.Rejected("Ação indisponível no estado atual.")
        return when (action) {
            GameAction.EndTurn -> accepted(nextTurn(state), "Turno encerrado.", turnNumber = state.turn.number)
            is GameAction.Promote -> {
                val selected = board.bench.first { it.instanceId == action.pokemonId }
                accepted(state.withBoard(actor, board.copy(active = selected, bench = board.bench - selected)), "Novo Ativo promovido do Banco.")
            }
            is GameAction.PlayBasic -> {
                val index = action.handInstanceId.toInt()
                val id = state.botPrivateHand[index]
                accepted(state.withBoard(actor, board.copy(bench = board.bench + PokemonInPlay(nextId(), id, state.turn.number)))
                    .copy(botPrivateHand = state.botPrivateHand.removeIndex(index)), "${name(id)} colocado no Banco.")
            }
            is GameAction.AttachEnergy -> {
                val index = action.handInstanceId.toInt()
                val energy = AttachedEnergy(nextId(), state.botPrivateHand[index])
                fun attach(pokemon: PokemonInPlay): PokemonInPlay = if (pokemon.instanceId == action.pokemonId) pokemon.copy(energies = pokemon.energies + energy) else pokemon
                accepted(state.withBoard(actor, board.copy(active = board.active?.let(::attach), bench = board.bench.map(::attach)))
                    .copy(botPrivateHand = state.botPrivateHand.removeIndex(index), turn = state.turn.copy(energyAttached = true)), "Energia manual ligada; limite do turno utilizado.")
            }
            is GameAction.Attack -> {
                val opponent = actor.opponent()
                val target = state.board(opponent).active!!
                val damage = DemoCatalog.find(board.active!!.cardId)!!.attackDamage!!
                val hit = target.copy(damage = target.damage + damage)
                val ko = hit.damage >= DemoCatalog.find(hit.cardId)!!.hp!!
                var updated = state.withBoard(opponent, state.board(opponent).copy(active = hit))
                if (ko) {
                    val defender = updated.board(opponent)
                    updated = updated.withBoard(opponent, defender.copy(active = null,
                        discard = defender.discard + hit.cardId + hit.energies.map { it.cardId }))
                    updated = if (defender.bench.isEmpty()) updated.copy(result = GameResult(actor, "Adversário sem Pokémon em jogo."))
                    else updated.copy(pendingPrizes = DemoCatalog.find(hit.cardId)!!.prizeValue!!)
                } else updated = nextTurn(updated)
                accepted(updated, "Ataque fictício: $damage de dano${if (ko) "; nocaute confirmado pelo motor" else ""}.", turnNumber = state.turn.number)
            }
            is GameAction.Retreat -> {
                val old = board.active!!
                val cost = DemoCatalog.find(old.cardId)!!.retreatCost!!
                val replacement = board.bench.first { it.instanceId == action.pokemonId }
                val updatedBoard = board.swapActiveWithBench(replacement.instanceId, old.copy(energies = old.energies.drop(cost))).copy(
                    discard = board.discard + old.energies.take(cost).map { it.cardId })
                accepted(state.withBoard(actor, updatedBoard).copy(turn = state.turn.copy(retreated = true)), "Recuo normal confirmado; $cost Energia fictícia descartada.")
            }
            else -> ApplyResult.Rejected("Ação não implementada.")
        }
    }

    fun availableForBot(state: GameState, id: CardId): Boolean {
        if (state.realRules) return RulesSupport.remaining(state, PlayerId.BOT, id) > 0
        val board = state.bot
        val inPlay = listOfNotNull(board.active) + board.bench
        val known = state.botPrivateHand + board.discard + board.lostZone + inPlay.map { it.cardId } + inPlay.flatMap { it.energies }.map { it.cardId }
        return known.count { it == id } < state.botDeckEntries.filter { it.card.id == id }.sumOf { it.quantity }
    }

    fun reportedHumanActions(state: GameState): List<LegalAction> = if (state.realRules) selected.reportedHumanActions(state) else emptyList()

    private fun availablePublicHuman(state: GameState, id: CardId): Boolean {
        val board = state.human
        val inPlay = listOfNotNull(board.active) + board.bench
        val public = board.discard + board.lostZone + inPlay.map { it.cardId } + inPlay.flatMap { it.energies }.map { it.cardId }
        return public.count { it == id } < state.humanDeckEntries.filter { it.card.id == id }.sumOf { it.quantity }
    }

    private fun accepted(state: GameState, description: String, origin: InformationOrigin = InformationOrigin.ENGINE_VERIFIED, turnNumber: Int = state.turn.number): ApplyResult.Applied {
        val event = GameEvent(nextId(), turnNumber, clock(), origin, description)
        return ApplyResult.Applied(state.copy(events = state.events + event), listOf(event))
    }
    private fun nextTurn(state: GameState) = state.copy(turn = TurnState(state.turn.number + 1, state.turn.actor.opponent(), state.turn.startingPlayer))
    private fun name(id: CardId) = DemoCatalog.find(id)?.originalName ?: "Carta não resolvida"
}

fun PlayerId.opponent(): PlayerId = if (this == PlayerId.HUMAN) PlayerId.BOT else PlayerId.HUMAN
fun GameState.board(player: PlayerId): PlayerBoard = if (player == PlayerId.HUMAN) human else bot
fun GameState.otherBoard(player: PlayerId): PlayerBoard = board(player.opponent())
fun GameState.withBoard(player: PlayerId, board: PlayerBoard): GameState = if (player == PlayerId.HUMAN) copy(human = board) else copy(bot = board)
private fun <T> List<T>.removeIndex(index: Int): List<T> = filterIndexed { i, _ -> i != index }
