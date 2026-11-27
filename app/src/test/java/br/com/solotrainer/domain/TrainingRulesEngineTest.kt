package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class TrainingRulesEngineTest {
    private val engine = TrainingRulesEngine({ 123L }, { "event" })
    private val decks = DemoCatalog.decks()
    private fun session(first: PlayerId = PlayerId.BOT): TrainingSession = SessionSetup.create(
        "game", decks[0], decks[1], Difficulty.COMPETITIVE, first,
        DemoCatalog.pokemon[0].id, DemoCatalog.pokemon[1].id,
        listOf(DemoCatalog.pokemon[2].id) + List(5) { DemoCatalog.energy.id },
        SessionSetup.checklist.indices.toSet(), 0,
    )
    private fun applied(state: GameState, action: GameAction): GameState = (engine.apply(state, action) as ApplyResult.Applied).state
    private fun ready(): GameState = applied(session().state, GameAction.RecordDraw(DemoCatalog.energy.id))

    @Test fun `requires checklist and exact initial hand before starting`() {
        assertThrows(IllegalArgumentException::class.java) {
            SessionSetup.create("id", decks[0], decks[1], Difficulty.APPRENTICE, PlayerId.BOT,
                DemoCatalog.pokemon[0].id, DemoCatalog.pokemon[0].id, emptyList(), emptySet(), 0)
        }
    }
    @Test fun `rejects imported decks even if marked demonstration`() {
        val unresolved = Deck("bad", "bad", DeckImporter.parse("60 Carta ABC 002").entries, true)
        assertFalse(DemoCatalog.isAuthentic(unresolved))
    }
    @Test fun `does not invent the card drawn by bot`() {
        val state = session().state
        assertTrue(engine.legalActions(state, PlayerId.BOT).isEmpty())
        assertTrue(engine.apply(state, GameAction.RecordDraw(null)) is ApplyResult.Rejected)
        assertTrue(engine.apply(state, GameAction.RecordDraw(CardId("UNKNOWN", "002"))) is ApplyResult.Rejected)
        val next = applied(state, GameAction.RecordDraw(DemoCatalog.energy.id))
        assertEquals(7, next.botPrivateHand.size)
        assertEquals(46, next.bot.knownDeckCount)
        assertFalse(next.turn.drawPending)
    }
    @Test fun `human draw never exposes a private card`() {
        val state = session(PlayerId.HUMAN).state
        assertTrue(engine.apply(state, GameAction.RecordDraw(DemoCatalog.energy.id)) is ApplyResult.Rejected)
        val next = applied(state, GameAction.RecordDraw(null))
        assertEquals(state.botPrivateHand, BotViewProjector.project(next).botPrivateHand)
        assertEquals(46, next.human.knownDeckCount)
    }
    @Test fun `one manual energy each turn and no attack on opening turn`() {
        val state = ready()
        val energy = engine.legalActions(state, PlayerId.BOT).first { it.action is GameAction.AttachEnergy }
        val next = applied(state, energy.action)
        assertTrue(next.turn.energyAttached)
        assertEquals(1, next.bot.active!!.energies.size)
        assertFalse(engine.legalActions(next, PlayerId.BOT).any { it.action is GameAction.AttachEnergy || it.action is GameAction.Attack })
        assertTrue(engine.apply(next, energy.action) is ApplyResult.Rejected)
    }
    @Test fun `bench limit is enforced and replayed action revalidated`() {
        val state = ready().copy(bot = ready().bot.copy(bench = List(5) { PokemonInPlay("b$it", DemoCatalog.pokemon[0].id, 0) }))
        assertFalse(engine.legalActions(state, PlayerId.BOT).any { it.action is GameAction.PlayBasic })
        assertTrue(engine.apply(state, GameAction.PlayBasic("0")) is ApplyResult.Rejected)
    }
    @Test fun `end turn resets limits and requires next draw`() {
        val state = ready().copy(turn = ready().turn.copy(energyAttached = true, supporterPlayed = true, retreated = true))
        val next = applied(state, GameAction.EndTurn)
        assertEquals(PlayerId.HUMAN, next.turn.actor)
        assertTrue(next.turn.drawPending)
        assertFalse(next.turn.energyAttached || next.turn.supporterPlayed || next.turn.retreated)
        assertEquals(1, next.events.last().turn)
    }
    @Test fun `deck out only happens on mandatory draw`() {
        val state = session().state.copy(bot = session().state.bot.copy(knownDeckCount = 0))
        val next = applied(state, GameAction.RecordDraw(null))
        assertEquals(PlayerId.HUMAN, next.result!!.winner)
        assertTrue(engine.legalActions(next, PlayerId.BOT).isEmpty())
    }
    @Test fun `unsupported effects block actions without fabricated outcome`() {
        val state = ready().copy(pendingManualEffect = "Evolução não implementada")
        assertTrue(engine.legalActions(state, PlayerId.BOT).isEmpty())
        assertTrue(engine.apply(state, GameAction.EndTurn) is ApplyResult.PendingValidation)
        assertTrue(engine.apply(ready().copy(demonstrated = false), GameAction.EndTurn) is ApplyResult.PendingValidation)
    }
    @Test fun `knockout takes prize only after physical card is disclosed`() {
        val base = ready()
        val attacker = base.bot.active!!.copy(energies = listOf(AttachedEnergy("e", DemoCatalog.energy.id)))
        val target = base.human.active!!.copy(damage = 60)
        val state = base.copy(turn = base.turn.copy(number = 3), bot = base.bot.copy(active = attacker),
            human = base.human.copy(active = target, bench = listOf(PokemonInPlay("reserve", DemoCatalog.pokemon[1].id, 0))))
        val hit = applied(state, GameAction.Attack(attacker.instanceId, "demo-attack"))
        assertNull(hit.human.active)
        assertEquals(1, hit.pendingPrizes)
        assertEquals(6, hit.bot.prizesRemaining)
        assertTrue(engine.apply(hit, GameAction.TakePrize(null)) is ApplyResult.Rejected)
        val prize = applied(hit, GameAction.TakePrize(DemoCatalog.energy.id))
        assertEquals(5, prize.bot.prizesRemaining)
        assertEquals(PlayerId.HUMAN, prize.turn.actor)
        assertTrue(engine.legalActions(prize, PlayerId.HUMAN).single().action is GameAction.Promote)
        val promoted = applied(prize, GameAction.Promote("reserve"))
        assertEquals("reserve", promoted.human.active!!.instanceId)
        assertTrue(promoted.turn.drawPending)
    }
    @Test fun `no opposing pokemon gives victory on knockout`() {
        val base = ready()
        val attacker = base.bot.active!!.copy(energies = listOf(AttachedEnergy("e", DemoCatalog.energy.id)))
        val state = base.copy(turn = base.turn.copy(number = 3), bot = base.bot.copy(active = attacker), human = base.human.copy(active = base.human.active!!.copy(damage = 60)))
        assertEquals(PlayerId.BOT, applied(state, GameAction.Attack(attacker.instanceId, "demo-attack")).result!!.winner)
    }
    @Test fun `offline policy always returns one of enumerated legal actions at every difficulty`() {
        val state = ready()
        val actions = engine.legalActions(state, PlayerId.BOT)
        Difficulty.entries.forEach { difficulty ->
            val decision = OfflinePolicy(D6(Random(42))).choose(BotViewProjector.project(state), actions, difficulty)
            assertTrue(actions.any { it.id == decision.actionId })
            assertTrue(decision.diceRolls.all { it in 1..6 })
        }
    }
    @Test fun `seeded D6 ties reproduce across more than six options`() {
        val first = D6(Random(12)).select(29)
        assertEquals(first, D6(Random(12)).select(29))
        assertTrue(first.first in 0..28)
        assertTrue(first.second.all { it in 1..6 })
    }
    @Test fun `session snapshot survives serialization with undo and textual card ids`() {
        val original = session()
        val updated = SessionSetup.commit(original, ready(), 123)
        val json = Json
        val restored = json.decodeFromString<TrainingSession>(json.encodeToString(updated))
        assertEquals(updated, restored)
        assertEquals("097", restored.state.botPrivateHand.last().number)
        val undone = SessionSetup.undo(restored, 124)
        assertTrue(undone.state.turn.drawPending)
        assertTrue(undone.state.events.any { it.description.contains("Compra física") })
        assertTrue(undone.state.events.last().description.contains("desfeita"))
    }

    @Test fun `reported human plays respect energy and bench limits without storing private hand`() {
        var state = applied(session(PlayerId.HUMAN).state, GameAction.RecordDraw(null))
        state = applied(state, GameAction.ReportPlayBasic(DemoCatalog.pokemon[1].id))
        assertEquals(1, state.human.bench.size)
        state = applied(state, GameAction.ReportAttachEnergy(state.human.active!!.instanceId))
        assertEquals(1, state.human.active!!.energies.size)
        assertTrue(state.turn.energyAttached)
        assertTrue(engine.apply(state, GameAction.ReportAttachEnergy(state.human.active!!.instanceId)) is ApplyResult.Rejected)
        assertEquals(InformationOrigin.USER_REPORTED, state.events.last().origin)
    }
    @Test fun `retreat pays energy once and preserves damage on old active`() {
        var state = applied(session(PlayerId.HUMAN).state, GameAction.RecordDraw(null))
        state = applied(state, GameAction.ReportPlayBasic(DemoCatalog.pokemon[1].id))
        state = applied(state, GameAction.ReportAttachEnergy(state.human.active!!.instanceId))
        val reserve = state.human.bench.single()
        state = applied(state, GameAction.Retreat(reserve.instanceId))
        assertEquals(reserve.instanceId, state.human.active!!.instanceId)
        assertTrue(state.turn.retreated)
        assertEquals(listOf(DemoCatalog.energy.id), state.human.discard)
        assertEquals(0, state.human.bench.single().energies.size)
        assertFalse(engine.legalActions(state, PlayerId.HUMAN).any { it.action is GameAction.Retreat })
    }
    @Test fun `initial bench and mulligan compensation preserve counts`() {
        val created = SessionSetup.create("game", decks[0], decks[1], Difficulty.APPRENTICE, PlayerId.HUMAN,
            DemoCatalog.pokemon[0].id, DemoCatalog.pokemon[1].id, List(7) { DemoCatalog.energy.id },
            SessionSetup.checklist.indices.toSet(), 0, humanExtraDraws = 1, botExtraDraws = 2,
            humanBench = listOf(DemoCatalog.pokemon[1].id), botBench = listOf(DemoCatalog.pokemon[0].id))
        assertEquals(46, created.state.human.knownDeckCount)
        assertEquals(45, created.state.bot.knownDeckCount)
        assertEquals(7, created.state.botPrivateHand.size)
        assertEquals(1, created.state.bot.bench.size)
    }
    @Test fun `last prize wins without identifying unknown prizes in advance`() {
        val state = ready().copy(pendingPrizes = 1, bot = ready().bot.copy(prizesRemaining = 1))
        val next = applied(state, GameAction.TakePrize(DemoCatalog.energy.id))
        assertEquals(0, next.bot.prizesRemaining)
        assertEquals(PlayerId.BOT, next.result!!.winner)
        assertTrue(engine.legalActions(next, PlayerId.BOT).isEmpty())
    }
    @Test fun `rejects impossible initial quantities and repeated draws`() {
        assertThrows(IllegalArgumentException::class.java) {
            SessionSetup.create("game", decks[0], decks[1], Difficulty.APPRENTICE, PlayerId.HUMAN,
                DemoCatalog.pokemon[0].id, DemoCatalog.pokemon[1].id, List(6) { DemoCatalog.pokemon[1].id },
                SessionSetup.checklist.indices.toSet(), 0)
        }
        assertTrue(engine.apply(ready(), GameAction.RecordDraw(DemoCatalog.energy.id)) is ApplyResult.Rejected)
    }
}
