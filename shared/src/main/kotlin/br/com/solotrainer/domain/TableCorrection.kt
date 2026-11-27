package br.com.solotrainer.domain

/** Audited reconciliation, not an effect or permission to move hidden deck/prize cards. */
object TableCorrection {
    enum class Destination(val label: String) { HAND("Mão"), DECK("Baralho • embaralhar"), DISCARD("Descarte") }

    /** Reconciliation only: move the entire registered pile to an explicit destination, without a KO. */
    fun removePokemon(state: GameState, player: PlayerId, instance: String, destination: Destination): GameState {
        require(state.realRules && state.physicalBot == null && state.result == null) { "Use o editor físico na partida guiada." }
        require(state.effects.isEmpty() && state.pendingPrizeClaims.values.none { it > 0 } && state.pendingEffectDraws == 0 && state.pendingManualEffect == null) {
            "Conclua a resolução pendente ou desfaça a última escolha antes de remover o Pokémon."
        }
        val board = state.board(player)
        val pokemon = RulesSupport.inPlay(board).singleOrNull { it.instanceId == instance } ?: error("Pokémon não encontrado na mesa atual.")
        require(RulesSupport.inPlay(board).size > 1) { "Não remova o último Pokémon do campo. Use Desfazer para refazer a preparação ou registre o encerramento." }
        val cards = pokemon.evolutionStack + pokemon.cardId + pokemon.energies.map { it.cardId } + listOfNotNull(pokemon.tool)
        var corrected = board.copy(active = board.active?.takeUnless { it.instanceId == instance }, bench = board.bench.filterNot { it.instanceId == instance })
        var hand = state.botPrivateHand
        var zones = state.virtualBot
        when (destination) {
            Destination.HAND -> if (player == PlayerId.BOT) {
                hand = hand + cards; corrected = corrected.copy(handCount = hand.size)
            } else {
                require(state.humanHandCountKnown) { "Informe a quantidade da mão do jogador antes de devolver cartas a ela." }
                corrected = corrected.copy(handCount = board.handCount + cards.size)
            }
            Destination.DECK -> {
                corrected = corrected.copy(knownDeckCount = board.knownDeckCount?.plus(cards.size))
                if (player == PlayerId.BOT && zones != null) zones = VirtualBot.shuffled(zones, zones.deck + cards)
            }
            Destination.DISCARD -> corrected = corrected.copy(discard = board.discard + cards)
        }
        require(corrected.handCount in 0..60 && (corrected.knownDeckCount == null || corrected.knownDeckCount in 0..60)) { "A correção excede a contagem de cartas. Confira os registros ou use Desfazer." }
        return state.copy(human = if (player == PlayerId.HUMAN) corrected else state.human,
            bot = if (player == PlayerId.BOT) corrected else state.bot, botPrivateHand = hand, virtualBot = zones).also {
            VirtualBot.validate(it); CardAccounting.requireComplete(it, player)
        }
    }

    fun replacePokemon(state: GameState, player: PlayerId, instance: String, replacement: CardId, damage: Int): GameState {
        require(state.realRules && state.physicalBot == null && state.result == null) { "Use o editor físico na partida guiada." }
        require(state.effects.isEmpty() && state.prizesDue == 0 && state.pendingEffectDraws == 0) {
            "Conclua a resolução pendente ou desfaça a última escolha antes de corrigir o Pokémon."
        }
        val board = state.board(player)
        val original = RulesSupport.inPlay(board).singleOrNull { it.instanceId == instance } ?: error("Pokémon não encontrado na mesa atual.")
        val entries = if (player == PlayerId.HUMAN) state.humanDeckEntries else state.botDeckEntries
        val next = entries.firstOrNull { catalogKey(it.card.id) == catalogKey(replacement) }?.card ?: error("Escolha um Pokémon da lista deste jogador.")
        val old = RulesSupport.definition(state, original.cardId) ?: error("Referência anterior indisponível.")
        require(next.validated && next.category == CardCategory.POKEMON && next.stage == old.stage) { "A correção precisa preservar o estágio. Para refazer uma evolução, use Desfazer." }
        if (original.evolutionStack.isNotEmpty()) {
            val previous = RulesSupport.definition(state, original.evolutionStack.last()) ?: error("Pilha sem referência.")
            val direct = next.evolvesFrom.equals(previous.identityName, true)
            val candy = next.stage == 2 && previous.basic && if (state.effectKnowledge != null)
                state.cardLookup.hasEvolutionBridge(next.evolvesFrom, previous.identityName, ignoreCase = true)
            else CardCatalog.realCards.any { it.identityName.equals(next.evolvesFrom, true) && it.evolvesFrom.equals(previous.identityName, true) }
            require(direct || candy) { "A nova carta não corresponde à pilha de evolução. Use Desfazer para refazer essa evolução." }
        }
        val corrected = original.copy(cardId = next.id, damage = damage)
        var result = state.copy(
            human = if (player == PlayerId.HUMAN) board.copy(active = if (board.active?.instanceId == instance) corrected else board.active,
                bench = board.bench.map { if (it.instanceId == instance) corrected else it }) else state.human,
            bot = if (player == PlayerId.BOT) board.copy(active = if (board.active?.instanceId == instance) corrected else board.active,
                bench = board.bench.map { if (it.instanceId == instance) corrected else it }) else state.bot,
        )
        require(damage >= 0 && damage < RulesSupport.effectiveHp(result, corrected)) { "O dano corrigido precisa ser menor que os PV; registre o nocaute pelo fluxo da partida." }
        if (player == PlayerId.BOT && catalogKey(original.cardId) != catalogKey(replacement)) {
            val index = state.botPrivateHand.indexOfFirst { catalogKey(it) == catalogKey(replacement) }
            require(index >= 0) { "A troca do BOT exige a carta correta já na mão dele. Deck e Prêmios não são editados; use Desfazer se necessário." }
            result = result.copy(botPrivateHand = state.botPrivateHand.mapIndexed { i, card -> if (i == index) original.cardId else card })
        }
        val known = RulesSupport.knownCards(result.board(player)) + listOfNotNull(result.stadium?.takeIf { it.owner == player }?.cardId)
        val quantities = entries.groupBy { catalogKey(it.card.id) }.mapValues { (_, list) -> list.sumOf { it.quantity } }
        require(known.groupingBy(::catalogKey).eachCount().all { (key, quantity) -> quantity <= (quantities[key] ?: 0) }) { "A correção excede as cópias registradas no deck." }
        VirtualBot.validate(result)
        CardAccounting.requireComplete(result, player)
        return result
    }
}
