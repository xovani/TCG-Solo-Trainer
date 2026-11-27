package br.com.solotrainer.domain

/** Counts physical cards, not energy units or only the top card of an evolution. */
object CardAccounting {
    data class Counts(val pokemon: Int, val evolutions: Int, val energies: Int, val tools: Int,
        val prizes: Int, val discard: Int, val lost: Int, val stadium: Int, val hand: Int?, val deck: Int?) {
        val field get() = pokemon + evolutions + energies + tools
        val table get() = field + prizes + discard + lost + stadium
        val total: Int? get() = if (hand == null || deck == null) null else table + hand + deck
    }
    fun count(state: GameState, player: PlayerId): Counts {
        val board = state.board(player); val field = RulesSupport.inPlay(board)
        return Counts(field.size, field.sumOf { it.evolutionStack.size }, field.sumOf { it.energies.size }, field.count { it.tool != null },
            board.prizesRemaining, board.discard.size, board.lostZone.size, if (state.stadium?.owner == player) 1 + if(state.stadium.otherHalf != null)1 else 0 else 0,
            if (player == PlayerId.BOT) state.botPrivateHand.size else board.handCount.takeIf { state.humanHandCountKnown }, board.knownDeckCount)
    }
    fun requireComplete(state: GameState, player: PlayerId) {
        val total = count(state, player).total ?: return
        val label = if (player == PlayerId.HUMAN) "Jogador" else "BOT"
        require(total == 60) { "$label: a correção soma $total cartas, mas o deck tem 60. Confira mão, baralho, Prêmios, descarte, evoluções e anexos; não ajuste uma zona isolada." }
    }
    fun correctedBoard(state: GameState, player: PlayerId, board: PlayerBoard, botHand: List<CardId>? = null): GameState {
        val result = state.copy(human = if (player == PlayerId.HUMAN) board else state.human,
            bot = if (player == PlayerId.BOT) board else state.bot,
            botPrivateHand = if (player == PlayerId.BOT) botHand ?: state.botPrivateHand else state.botPrivateHand)
        requireComplete(result, player)
        VirtualBot.validate(result)
        return result
    }
    /** Physical stadium editor is one transfer: new stadium from hand, previous to its owner's discard. */
    fun correctedStadium(state: GameState, replacement: StadiumCard?): GameState {
        require(state.physicalBot != null)
        if (state.stadium == replacement) return state
        var result = state
        state.stadium?.let { old ->
            val board = result.board(old.owner).let { it.copy(discard = it.discard + listOfNotNull(old.cardId, old.otherHalf)) }
            result = if (old.owner == PlayerId.HUMAN) result.copy(human = board) else result.copy(bot = board)
        }
        replacement?.let { next ->
            if (next.owner == PlayerId.BOT) {
                val hand = VirtualBot.remove(result.botPrivateHand, next.cardId)
                result = result.copy(botPrivateHand = hand, bot = result.bot.copy(handCount = hand.size))
            } else {
                require(result.humanHandCountKnown && result.human.handCount > 0) { "Confira a mão antes de colocar o Estádio." }
                result = result.copy(human = result.human.copy(handCount = result.human.handCount - 1))
            }
        }
        result = result.copy(stadium = replacement)
        PlayerId.entries.forEach { requireComplete(result, it) }
        return result
    }
}
