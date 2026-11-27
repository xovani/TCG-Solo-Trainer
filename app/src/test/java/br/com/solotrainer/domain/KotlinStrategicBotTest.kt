package br.com.solotrainer.domain

import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class KotlinStrategicBotTest {
    private val engine = TrainingRulesEngine()
    private val mega = CardId("MEG", "77")
    private val riolu = CardId("MEG", "76")
    private val fighting = CardId("SVE", "6")
    private val psychic = CardId("SVE", "5")
    private fun energy(id: CardId, n: Int) = List(n) { AttachedEnergy("${catalogKey(id)}-$it", id) }
    private fun state(): GameState {
        val entries = listOf(DeckEntry(CardCatalog.find(mega)!!, 3), DeckEntry(CardCatalog.find(riolu)!!, 4),
            DeckEntry(CardCatalog.find(fighting)!!, 20), DeckEntry(CardCatalog.find(psychic)!!, 20))
        return GameState("strategic-test",
            PlayerBoard(PokemonInPlay("human", mega, 0, energies = emptyList()), bench = listOf(PokemonInPlay("human-bench", riolu, 0)), knownDeckCount = 40),
            PlayerBoard(PokemonInPlay("bot", mega, 0, energies = energy(fighting, 1)), knownDeckCount = 40),
            listOf(fighting), TurnState(3, PlayerId.BOT, drawPending = false), botDeckEntries = entries, humanDeckEntries = entries,
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true)
    }
    private fun request(s: GameState, level: Difficulty = Difficulty.COMPETITIVE,
        actions: List<LegalAction> = engine.legalActions(s, PlayerId.BOT), budget: BotSearchBudget = BotSearchBudget(2048, 500, 4)) =
        BotDecisionRequest(BotViewProjector.project(s), actions, level, strategy = BotStrategyConfig(), budget = budget)
    private fun decision(request: BotDecisionRequest, seed: Int = 42) = runBlocking {
        val result = KotlinStrategicBot(D6(Random(seed)), { 0L }).decide(request)
        assertTrue(result.toString(), result is BotDecisionResult.Selected)
        (result as BotDecisionResult.Selected).explanation
    }
    private fun chosen(request: BotDecisionRequest): GameAction = decision(request).let { d -> request.legalActions.single { it.id == d.actionId }.action }

    @Test fun `all levels return an action from the actual rules engine`() {
        val s = state()
        Difficulty.entries.forEach { level ->
            val r = request(s, level)
            val result = decision(r)
            assertTrue(r.legalActions.any { it.id == result.actionId })
            assertNotNull(result.score)
            assertTrue(engine.apply(s, r.legalActions.single { it.id == result.actionId }.action) is ApplyResult.Applied)
        }
    }
    @Test fun `empty actions return unavailable instead of fabricating end turn`() = runBlocking {
        val result = KotlinStrategicBot().decide(request(state(), actions = emptyList()))
        assertTrue(result is BotDecisionResult.Unavailable)
    }
    @Test fun `duplicate or blank action ids are rejected`() = runBlocking {
        val end = LegalAction("end", GameAction.EndTurn, "encerrar")
        assertTrue(KotlinStrategicBot().decide(request(state(), actions = listOf(end, end))) is BotDecisionResult.Unavailable)
        assertTrue(KotlinStrategicBot().decide(request(state(), actions = listOf(end.copy(id = "")))) is BotDecisionResult.Unavailable)
    }
    @Test fun `unsupported physical guide and unimplemented cards do not become legal through strategy`() = runBlocking {
        val actions = listOf(LegalAction("end", GameAction.EndTurn, "encerrar"))
        assertTrue(KotlinStrategicBot().decide(request(state().copy(ruleset = PhysicalTraining.RULESET), actions = actions)) is BotDecisionResult.Unavailable)
        assertTrue(KotlinStrategicBot().decide(request(state().copy(botPrivateHand = listOf(CardId("MEG", "95"))), actions = actions)) is BotDecisionResult.Unavailable)
    }
    @Test fun `human audit unknown prize notes and undisclosed deck lists cannot affect a decision`() {
        val original = state()
        val secret = original.copy(events = listOf(GameEvent("secret", 3, 0, InformationOrigin.USER_REPORTED, "PRIVATE_HAND_SECRET")),
            knownInformation = listOf(KnownInformation(InformationOrigin.UNKNOWN, "PRIZE_ORDER_SECRET")),
            humanDeckEntries = listOf(DeckEntry(CardDefinition(CardId("SECRET", "1"), "HUMAN_DECK_SECRET"), 1)))
        assertEquals(BotViewProjector.project(original), BotViewProjector.project(secret))
        assertEquals(decision(request(original)), decision(request(secret)))
        assertFalse(request(secret).toString().contains("SECRET"))
    }
    @Test fun `first turn blocked attacks and supporters stay absent from provider choices`() {
        val s = state().copy(turn = TurnState(1, PlayerId.BOT, PlayerId.BOT, drawPending = false),
            botPrivateHand = listOf(fighting, CardId("SVI", "180")))
        val actions = engine.legalActions(s, PlayerId.BOT)
        assertTrue(actions.none { it.action is GameAction.Attack || (it.action as? GameAction.PlayTrainer)?.cardId == CardId("SVI", "180") })
        Difficulty.entries.forEach { assertTrue(actions.any { a -> a.id == decision(request(s, it)).actionId }) }
    }
    @Test fun `wrong energy type is not valued as finishing an attack`() {
        val s = state().copy(bot = state().bot.copy(active = PokemonInPlay("bot", riolu, 0)), botPrivateHand = listOf(psychic, fighting))
        val actions = engine.legalActions(s, PlayerId.BOT).filter { it.action is GameAction.AttachEnergy }
        val selected = chosen(request(s, actions = actions)) as GameAction.AttachEnergy
        assertEquals(fighting, s.botPrivateHand[selected.handInstanceId.toInt()])
    }
    @Test fun `intermediate prepares a reserve instead of attaching surplus energy to a ready active`() {
        val reserve = PokemonInPlay("reserve", riolu, 0)
        val s = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(energies = energy(fighting, 2)), bench = listOf(reserve)))
        val actions = engine.legalActions(s, PlayerId.BOT).filter { it.action is GameAction.AttachEnergy }
        val selected = chosen(request(s, Difficulty.INTERMEDIATE, actions)) as GameAction.AttachEnergy
        assertEquals("reserve", selected.pokemonId)
    }
    @Test fun `available knockout is preferred over unnecessary setup at higher levels`() {
        val s = state().copy(human = state().human.copy(active = PokemonInPlay("human", riolu, 0)))
        listOf(Difficulty.INTERMEDIATE, Difficulty.COMPETITIVE).forEach { level ->
            val move = chosen(request(s, level))
            assertTrue("$level chose $move", move is GameAction.Attack)
        }
    }
    @Test fun `competitive chooses prize winning knockout among snipe targets`() {
        val fez = CardId("SFA", "38")
        val s = state().copy(bot = state().bot.copy(active = PokemonInPlay("bot", fez, 0, energies = energy(fighting, 3)), prizesRemaining = 3),
            human = PlayerBoard(PokemonInPlay("human", riolu, 0), bench = listOf(PokemonInPlay("three-prizes", mega, 0, damage = 250))), botPrivateHand = emptyList())
        val actions = engine.legalActions(s, PlayerId.BOT).filter { it.action is GameAction.Attack }
        val move = chosen(request(s, actions = actions)) as GameAction.Attack
        assertEquals("three-prizes", move.targetId)
    }
    @Test fun `competitive avoids sacrificing its last pokemon without a knockout`() {
        val charmander = CardId("OBF", "026")
        val s = state().copy(bot = PlayerBoard(PokemonInPlay("bot", charmander, 0, damage = 50, energies = energy(CardId("SVE", "002"), 1)), knownDeckCount = 30), botPrivateHand = emptyList())
        assertEquals(GameAction.EndTurn, chosen(request(s)))
    }
    @Test fun `retreat evaluates actual ready opponent damage and pays resource cost`() {
        val s = state().copy(bot = PlayerBoard(PokemonInPlay("bot", riolu, 0, damage = 50, energies = energy(fighting, 2)),
            bench = listOf(PokemonInPlay("reserve", mega, 0, energies = energy(fighting, 2))), knownDeckCount = 30),
            human = state().human.copy(active = state().human.active!!.copy(energies = energy(fighting, 2))), botPrivateHand = emptyList())
        assertTrue(engine.legalActions(s, PlayerId.BOT).any { it.action is GameAction.Retreat })
        val move = chosen(request(s))
        assertTrue(move.toString(), move is GameAction.Retreat)
    }
    @Test fun `opponent printed attack without attached energy is not treated as a certain immediate knockout`() {
        val s = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(damage = 100, energies = energy(fighting, 2)),
            bench = listOf(PokemonInPlay("reserve", riolu, 0, energies = energy(fighting, 1)))), botPrivateHand = emptyList())
        val withEnergy = s.copy(human = s.human.copy(active = s.human.active!!.copy(energies = energy(fighting, 2))))
        fun options(state: GameState) = engine.legalActions(state, PlayerId.BOT).filter { it.action is GameAction.Retreat || it.action == GameAction.EndTurn }
        assertTrue(options(s).any { it.action is GameAction.Retreat })
        assertEquals(GameAction.EndTurn, chosen(request(s, actions = options(s))))
        assertTrue(chosen(request(withEnergy, actions = options(withEnergy))) is GameAction.Retreat)
    }
    @Test fun `own turn forecasts are zero one and two without sampling hidden draws`() {
        val s = state()
        val actions = engine.legalActions(s, PlayerId.BOT).filter { it.action == GameAction.EndTurn }
        assertEquals(0, decision(request(s, Difficulty.APPRENTICE, actions)).projectedOwnTurns)
        assertEquals(1, decision(request(s, Difficulty.INTERMEDIATE, actions)).projectedOwnTurns)
        assertEquals(2, decision(request(s, Difficulty.COMPETITIVE, actions)).projectedOwnTurns)
    }
    @Test fun `pending information stops search instead of inventing a purchased or searched card`() {
        val s = state().copy(botPrivateHand = listOf(CardId("SVI", "180")))
        val actions = engine.legalActions(s, PlayerId.BOT).filter { it.action is GameAction.PlayTrainer }
        val d = decision(request(s, actions = actions))
        assertEquals(0, d.projectedOwnTurns)
        assertEquals(s.botPrivateHand, listOf(CardId("SVI", "180")))
    }
    @Test fun `resource payment prefers spare card over the main attacker or ace spec`() {
        val box = CardId("TWM", "163")
        val s = state().copy(botPrivateHand = listOf(mega, box, psychic),
            effects = listOf(EffectStep("discard", PlayerId.BOT)))
        val actions = engine.legalActions(s, PlayerId.BOT)
        val r = request(s, actions = actions).copy(strategy = BotStrategyConfig(primaryAttackerName = "Mega Lucario ex"))
        assertEquals(psychic, (chosen(r) as GameAction.ResolveEffect).cardId)
    }
    @Test fun `seeded tie breaking is reproducible and only uses d6 for equal scores`() {
        val s = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(energies = energy(fighting, 2)),
            bench = listOf(PokemonInPlay("reserve-a", riolu, 0), PokemonInPlay("reserve-b", riolu, 0))))
        val actions = engine.legalActions(s, PlayerId.BOT).filter { it.action is GameAction.AttachEnergy && (it.action as GameAction.AttachEnergy).pokemonId != "bot" }
        val a = decision(request(s, Difficulty.APPRENTICE, actions), 71)
        val b = decision(request(s, Difficulty.APPRENTICE, actions), 71)
        assertEquals(a, b); assertTrue(a.diceRolls.isNotEmpty())
    }
    @Test fun `hard node budget caps work with thousands of legal candidates`() = runBlocking {
        val s = state(); val end = engine.legalActions(s, PlayerId.BOT).first { it.action == GameAction.EndTurn }
        val actions = List(6000) { end.copy(id = "legal-$it") }
        val start = System.nanoTime()
        val d = (KotlinStrategicBot(D6(Random(7))).decide(request(s, actions = actions, budget = BotSearchBudget(24, 100, 2))) as BotDecisionResult.Selected).explanation
        val millis = (System.nanoTime() - start) / 1_000_000
        assertTrue(actions.any { it.id == d.actionId }); assertTrue(d.searchedNodes <= 24)
        assertTrue(d.budgetLimited); assertTrue("Took $millis ms", millis < 2000)
    }
    @Test fun `expired clock still returns a legal fallback with an explicit limit`() = runBlocking {
        var time = 0L
        val r = request(state(), budget = BotSearchBudget(4, 1, 1))
        val result = KotlinStrategicBot(nanoTime = { time += 10_000_000; time }).decide(r) as BotDecisionResult.Selected
        assertEquals(r.legalActions.first().id, result.explanation.actionId)
        assertTrue(result.explanation.budgetLimited)
    }
    @Test fun `typed history and strategy survive snapshots and undo without free audit input`() {
        val original = TrainingSession(state(), Deck("h", "h", emptyList()), Deck("b", "b", emptyList()), Difficulty.COMPETITIVE, 1, 1,
            botStrategy = BotStrategyConfig("Mega Lucario ex", riskAversion = 150))
        val next = original.state.copy(botDecisionHistory = listOf(BotDecisionRecord.from(3, GameAction.Retreat("reserve"))))
        val committed = SessionSetup.commit(original, next, 2)
        assertEquals(committed, Json.decodeFromString<TrainingSession>(Json.encodeToString(committed)))
        assertTrue(SessionSetup.undo(committed, 3).state.botDecisionHistory.isEmpty())
    }
    @Test fun `energy enabling damaging attack is preferred over a spare colorless zero damage attack`() {
        val lightning = CardId("SVE", "004"); val fire = CardId("SVE", "002")
        val s = state().copy(bot = PlayerBoard(PokemonInPlay("bot", CardId("SVI", "063"), 0), knownDeckCount = 40),
            human = PlayerBoard(PokemonInPlay("human", CardId("OBF", "026"), 0), bench = state().human.bench), botPrivateHand = listOf(fire, lightning))
        val move = chosen(request(s)) as GameAction.AttachEnergy
        assertEquals(lightning, s.botPrivateHand[move.handInstanceId.toInt()])
    }
    @Test fun `temporary power bonus is preserved when no known resource can enable an attack this turn`() {
        val s = state().copy(bot = PlayerBoard(PokemonInPlay("bot", riolu, 0), knownDeckCount = 40),
            botPrivateHand = listOf(CardId("MEG", "124")), turn = state().turn.copy(energyAttached = true))
        assertEquals(GameAction.EndTurn, chosen(request(s)))
    }
    @Test fun `switch item is not spent to exchange equally unprepared pokemon for no benefit`() {
        val s = state().copy(bot = PlayerBoard(PokemonInPlay("bot", riolu, 0), bench = listOf(PokemonInPlay("reserve", riolu, 0)), knownDeckCount = 40),
            botPrivateHand = listOf(CardId("SVI", "194")), turn = state().turn.copy(energyAttached = true))
        assertEquals(GameAction.EndTurn, chosen(request(s)))
    }
}
