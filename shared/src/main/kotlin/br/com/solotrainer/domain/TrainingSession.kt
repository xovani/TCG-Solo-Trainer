package br.com.solotrainer.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.Serializable

@Serializable
data class PendingBotChoice(val actionId: String, val explanation: DecisionExplanation, val counterAllocation: Map<String, Int> = emptyMap())

@Serializable
data class TrainingSession(
    val state: GameState,
    val humanDeck: Deck,
    val botDeck: Deck,
    val difficulty: Difficulty,
    val createdAt: Long,
    val updatedAt: Long,
    val undo: List<GameState> = emptyList(),
    val botStrategy: BotStrategyConfig? = null,
    val pendingBotChoice: PendingBotChoice? = null,
    val botAutopilot: Boolean = false,
    val botVirtual: Boolean = false,
    val botAcknowledgement: String? = null,
    val botAutopilotPaused: Boolean = false,
    val botTurnNarration: List<String> = emptyList(),
    val botStepByStep: Boolean = false,
    val botVoiceNarration: Boolean = true,
    val botDeckHidden: Boolean = false,
    val matchClock: MatchClock? = null,
    val matchSeries: MatchSeries? = null,
    val botPolicyVersion: Int = 1,
    // Preserve historical experimental payloads without loading a model or its classes.
    @SerialName("gemma") val retiredGenerativeState: JsonElement? = null,
    @SerialName("gemmaUndo") val retiredGenerativeUndo: JsonElement? = null,
    @SerialName("gemmaPending") val retiredGenerativePending: JsonElement? = null,
    @SerialName("gemmaReferences") val retiredGenerativeReferences: JsonElement? = null,
) {
    val isRetiredGenerative: Boolean get() = state.ruleset == "gemma-v1" ||
        (retiredGenerativeState != null && retiredGenerativeState != JsonNull)
}

object SessionSetup {
    val checklist = listOf(
        "Embaralhei os dois decks físicos de 60 cartas.",
        "Comprei sete cartas por lado; resolvi mulligans e compras de compensação fisicamente.",
        "Escolhi e revelei os Ativos e o Banco, conforme informado abaixo.",
        "Separei seis Prêmios por lado, sem informar identidades ao app.",
        "Resolvi o sorteio e selecionei quem começa.",
    )

    fun create(
        id: String, human: Deck, bot: Deck, difficulty: Difficulty, first: PlayerId,
        humanActive: CardId, botActive: CardId, botHand: List<CardId>, checked: Set<Int>, now: Long,
        humanExtraDraws: Int = 0, botExtraDraws: Int = 0,
        humanBench: List<CardId> = emptyList(), botBench: List<CardId> = emptyList(),
        knowledge: SessionEffectKnowledge? = null,
    ): TrainingSession {
        require(knowledge == null || knowledge.usable)
        val lookup = knowledge?.lookup ?: LiveCardLookup
        val humanDeck = lookup.resolve(human)
        val botDeck = lookup.resolve(bot)
        require(checked == checklist.indices.toSet()) { "Confirme todo o checklist de preparação." }
        require((human.demonstration == bot.demonstration) && lookup.supports(humanDeck) && lookup.supports(botDeck)) {
            "Selecione dois decks de 60 cartas do mesmo conjunto (demonstração ou catálogo real), com identidades, limites e efeitos suportados."
        }
        require(lookup.find(humanActive)?.basic == true && human.entries.any { it.card.id == humanActive })
        require(lookup.find(botActive)?.basic == true && bot.entries.any { it.card.id == botActive })
        require(humanExtraDraws in 0..47 && botExtraDraws in 0..47) { "Compras extras devem estar entre 0 e 47." }
        require(humanBench.size <= 5 && botBench.size <= 5 && (humanBench + botBench).all { lookup.find(it)?.basic == true }) { "Banco inválido: até cinco Pokémon Básicos suportados." }
        require((humanBench + humanActive).groupingBy { it }.eachCount().all { (card, quantity) -> quantity <= human.entries.filter { it.card.id == card }.sumOf { it.quantity } }) { "Ativo e Banco do jogador excedem o deck." }
        require(botHand.size == 6 + botExtraDraws - botBench.size) { "Informe as ${6 + botExtraDraws - botBench.size} cartas restantes na mão do BOT após baixar Ativo/Banco e compensar mulligans." }
        val disclosed = botHand + botActive + botBench
        require(disclosed.groupingBy { it }.eachCount().all { (card, quantity) ->
            quantity <= bot.entries.filter { it.card.id == card }.sumOf { it.quantity }
        }) { "A mão do BOT e seu Ativo excedem as cartas do deck." }
        val event = GameEvent("$id-setup", 1, now, InformationOrigin.USER_REPORTED,
            "${if (human.demonstration) "Demonstração fictícia" else "Treino livre com cartas reais selecionadas"} iniciado. Preparação física informada; mão do jogador desconhecida. Sem validação de formato competitivo.", actor=PlayerId.HUMAN)
        return TrainingSession(
            GameState(id, PlayerBoard(PokemonInPlay("human-active", humanActive, 0), bench = humanBench.mapIndexed { i, card -> PokemonInPlay("human-bench-$i", card, 0) }, knownDeckCount = 47 - humanExtraDraws, handCount = 6 + humanExtraDraws - humanBench.size),
                PlayerBoard(PokemonInPlay("bot-active", botActive, 0), bench = botBench.mapIndexed { i, card -> PokemonInPlay("bot-bench-$i", card, 0) }, knownDeckCount = 47 - botExtraDraws),
                botHand, TurnState(actor = first, startingPlayer = first), listOf(event),
                botDeckEntries = botDeck.entries, humanDeckEntries = humanDeck.entries, demonstrated = human.demonstration,
                ruleset = if (human.demonstration) "demo-v1" else CardCatalog.REAL_RULESET, humanHandCountKnown = true, effectKnowledge = knowledge),
            humanDeck, botDeck, difficulty, now, now,
        )
    }

    fun commit(session: TrainingSession, state: GameState, now: Long): TrainingSession = session.copy(
        state = attributeEvents(session.state,state), updatedAt = now, undo = (session.undo + session.state).takeLast(30),
        pendingBotChoice = null, botAcknowledgement = null,
    )

    private fun attributeEvents(before:GameState,after:GameState):GameState {
        val prior=before.events.map{it.id}.toHashSet()
        return after.copy(events=after.events.map{if(it.actor==null && it.id !in prior)it.copy(actor=before.actingPlayer) else it})
    }
    fun undo(session: TrainingSession, now: Long): TrainingSession {
        require(session.undo.isNotEmpty()) { "Nenhuma ação para desfazer." }
        require(!session.isRetiredGenerative) { "Partida experimental disponível apenas como arquivo." }
        val restored = session.undo.last()
        val audit = GameEvent("undo-$now", restored.turn.number, now, InformationOrigin.USER_REPORTED,
            "Última ação desfeita. Reverta também o movimento nas cartas físicas.", actor=PlayerId.HUMAN)
        // Retain the complete audit trail, including reverted events.
        return session.copy(state = restored.copy(events = session.state.events + audit),
            undo = session.undo.dropLast(1), updatedAt = now, pendingBotChoice = null, botAcknowledgement = null, botTurnNarration = emptyList(), botAutopilotPaused = true)
    }
}
