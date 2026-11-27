package br.com.solotrainer.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class VirtualBotTest {
    private var serial = 0
    private val engine = SelectedRulesEngine({ 1L }, { "v-${serial++}" })
    private fun id(set: String, n: String) = CardId(set, n)
    private val riolu = id("MEG", "76")
    private val f = id("SVE", "6")
    private fun deck(drag: Boolean = false) = Deck("deck", "Test", DeckImporter.parse(javaClass.getResourceAsStream(
        "/decks/${if (drag) "dragapult" else "mega-lucario"}-usuario.txt")!!.bufferedReader().use { it.readText() }).entries)
    private fun fixture(hand: List<CardId> = emptyList(), drag: Boolean = false, active: PokemonInPlay? = null,
        bench: List<PokemonInPlay> = emptyList(), discard: List<CardId> = emptyList()): GameState {
        val d = deck(drag)
        val bot = PlayerBoard(active ?: PokemonInPlay("bot", if (drag) id("TWM", "128") else riolu, 0), bench = bench, discard = discard)
        var rest = d.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(bot) + hand).forEach { rest = VirtualBot.remove(rest, it) }
        val s = GameState("test", PlayerBoard(PokemonInPlay("human", riolu, 0), bench = listOf(PokemonInPlay("human-bench", riolu, 0)), knownDeckCount = 47, handCount = 6),
            bot.copy(knownDeckCount = rest.size - 6), hand, TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false),
            botDeckEntries = d.entries, humanDeckEntries = deck().entries, ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(rest.dropLast(6), rest.takeLast(6), 123L))
        VirtualBot.validate(s)
        return s
    }
    private fun apply(s: GameState, a: GameAction): GameState {
        val r = engine.apply(s, a)
        assertTrue("$a: $r", r is ApplyResult.Applied)
        return (r as ApplyResult.Applied).state.also(VirtualBot::validate)
    }
    private fun resolve(s: GameState, predicate: (GameAction.ResolveEffect) -> Boolean = { it.option != "finish" }): GameState {
        val a = engine.legalActions(s, s.actingPlayer).mapNotNull { it.action as? GameAction.ResolveEffect }.first(predicate)
        return apply(s, a)
    }
    private fun trainer(s: GameState, card: CardId) = apply(s, engine.legalActions(s, PlayerId.BOT).first {
        (it.action as? GameAction.PlayTrainer)?.cardId == card }.action)

    @Test fun `openings conserve every copy and are reproducible for both decks`() {
        for (drag in listOf(false, true)) for (seed in 0L..99L) {
            val d = deck(drag); val opening = VirtualSessionSetup.opening(d, seed)
            assertEquals(opening, VirtualSessionSetup.opening(d, seed))
            val session = VirtualSessionSetup.create("new", deck(), d, Difficulty.COMPETITIVE, PlayerId.HUMAN,
                riolu, emptyList(), opening, VirtualSessionSetup.checklist.indices.toSet(), 1)
            VirtualBot.validate(session.state)
            assertEquals(47, session.state.bot.knownDeckCount)
            assertEquals(6, session.state.virtualBot!!.prizes.size)
            assertTrue(CardCatalog.find(opening.active)!!.basic)
        }
        assertNotEquals(VirtualSessionSetup.opening(deck(), 1), VirtualSessionSetup.opening(deck(), 2))
    }
    @Test fun `compensation follows mulligan difference without exposing human identities`() {
        val d = deck(); val o = VirtualSessionSetup.opening(d, 1)
        val extra = 3
        val session = VirtualSessionSetup.create("new", d, d, Difficulty.APPRENTICE, PlayerId.HUMAN, riolu,
            emptyList(), o, VirtualSessionSetup.checklist.indices.toSet(), 1, o.zones.mulligans + extra)
        assertEquals(44, session.state.bot.knownDeckCount)
        assertEquals(o.hand + o.zones.deck.take(extra), session.state.botPrivateHand)
    }
    @Test fun `turn draws use actual top automatically when human ends turn`() {
        val s = fixture().copy(turn = TurnState(4, PlayerId.HUMAN, PlayerId.BOT, drawPending = false))
        val top = s.virtualBot!!.deck.first()
        val next = apply(s, GameAction.EndTurn)
        assertEquals(PlayerId.BOT, next.turn.actor)
        assertFalse(next.turn.drawPending)
        assertEquals(listOf(top), next.botPrivateHand)
        assertEquals(s.virtualBot!!.deck.drop(1), next.virtualBot!!.deck)
        assertFalse(next.events.any { it.description.contains(CardCatalog.label(top)) })
    }
    @Test fun `fabricated draw and prize identities are rejected`() {
        val s = fixture().copy(turn = TurnState(3, PlayerId.BOT, PlayerId.BOT))
        assertTrue(engine.apply(s, GameAction.RecordDraw(f)) is ApplyResult.Rejected)
        val p = s.copy(turn = s.turn.copy(drawPending = false), pendingPrizeClaims = mapOf(PlayerId.BOT to 1))
        assertTrue(engine.apply(p, GameAction.TakePrize(riolu)) is ApplyResult.Rejected)
    }
    @Test fun `draw effects consume actual cards and never duplicate prizes`() {
        val s = fixture(listOf(id("MEG", "119"), f))
        val next = trainer(s, id("MEG", "119"))
        assertEquals(8, next.botPrivateHand.size)
        assertTrue(next.effects.isEmpty())
        assertEquals(s.virtualBot!!.prizes, next.virtualBot!!.prizes)
        assertEquals(1, next.virtualBot!!.shuffles)
    }
    @Test fun `ultra ball costs two real copies then searches actual deck excluding prizes`() {
        val s = fixture(listOf(id("MEG", "131"), f, f))
        var next = trainer(s, id("MEG", "131"))
        next = resolve(resolve(next))
        assertEquals("search", next.effects.first().kind)
        assertTrue(next.effects.first().candidatesReady)
        assertTrue(next.effects.first().chosen.all { it in next.virtualBot!!.deck })
        assertFalse(next.effects.first().chosen.any { CardCatalog.find(it)!!.category != CardCategory.POKEMON })
        val before = next.virtualBot!!.deck.size
        next = resolve(next)
        assertEquals(before - 1, next.virtualBot!!.deck.size)
        assertEquals(1, next.botPrivateHand.size)
        assertEquals(3, next.bot.discard.size)
    }
    @Test fun `multi search can place basics directly on bench without physical deck reports`() {
        var next = trainer(fixture(listOf(id("TEF", "144")), drag = true), id("TEF", "144"))
        assertEquals("search", next.effects.first().kind)
        next = resolve(next)
        if (next.effects.isNotEmpty()) next = resolve(next)
        assertEquals(2, next.bot.bench.size)
        assertTrue(next.effects.isEmpty())
    }
    @Test fun `arven sequential searches and super rod recovery conserve all copies`() {
        var s = trainer(fixture(listOf(id("SVI", "166")), drag = true), id("SVI", "166"))
        s = resolve(resolve(s))
        assertEquals(2, s.botPrivateHand.size)
        assertTrue(s.effects.isEmpty())
        s = fixture(listOf(id("PAL", "188")), drag = true, discard = listOf(id("TWM", "128"), id("SVE", "5")))
        val count = s.bot.knownDeckCount!!
        s = trainer(s, id("PAL", "188"))
        s = resolve(resolve(s))
        assertEquals(count + 2, s.bot.knownDeckCount)
        assertTrue(s.effects.isEmpty())
        assertEquals(listOf(id("PAL", "188")), s.bot.discard)
    }
    @Test fun `iono preserves original top ahead of randomized returned hand`() {
        val iono = id("PAL", "185")
        val s = fixture(listOf(iono, id("SVE", "5"), id("SVE", "2")), drag = true)
        val top = s.virtualBot!!.deck.take(6)
        var next = trainer(s, iono)
        // Human draws are still reported physically, never supplied by the BOT system.
        while (next.effects.firstOrNull()?.player == PlayerId.HUMAN) next = apply(next, GameAction.RecordDraw(null))
        assertEquals(top, next.botPrivateHand)
        assertEquals(s.virtualBot!!.deck.drop(6), next.virtualBot!!.deck.dropLast(2))
    }
    @Test fun `unfair stamp initiated by human reshuffles bot hand and draws two`() {
        val s = fixture(listOf(f, f, f)).copy(turn = TurnState(4, PlayerId.HUMAN, PlayerId.HUMAN, drawPending = false),
            humanDeckEntries = deck(true).entries, lastKnockoutTurn = mapOf(PlayerId.HUMAN to 3))
        var next = apply(s, GameAction.PlayTrainer(id("TWM", "165")))
        while (next.effects.firstOrNull()?.player == PlayerId.HUMAN) next = apply(next, GameAction.RecordDraw(null))
        assertEquals(2, next.botPrivateHand.size)
        assertTrue(next.effects.isEmpty())
        assertEquals(1, next.virtualBot!!.shuffles)
    }
    @Test fun `recon looks at actual top two and puts unchosen copy on bottom`() {
        val drak = PokemonInPlay("drak", id("TWM", "129"), 0, evolutionStack = listOf(id("TWM", "128")))
        val s = fixture(drag = true, active = drak)
        var next = apply(s, GameAction.UseAbility("drak"))
        assertEquals("pick-top", next.effects.first().kind)
        assertEquals(s.virtualBot!!.deck.take(2), next.effects.first().chosen)
        val picked = next.effects.first().chosen.first()
        val other = next.effects.first().chosen[1]
        next = apply(next, GameAction.ResolveEffect(cardId = picked))
        assertEquals(listOf(picked), next.botPrivateHand)
        assertEquals(s.virtualBot!!.deck.drop(2) + other, next.virtualBot!!.deck)
    }
    @Test fun `customers with no supporter still shuffles looked cards back`() {
        var s = fixture(drag = true, active = PokemonInPlay("tatsu", id("TWM", "131"), 0))
        val z = s.virtualBot!!
        val ordered = z.deck.sortedBy { if (CardCatalog.find(it)!!.supporter) 1 else 0 }
        s = s.copy(virtualBot = z.copy(deck = ordered))
        val next = apply(s, GameAction.UseAbility("tatsu"))
        assertTrue(next.effects.isEmpty())
        assertEquals(1, next.virtualBot!!.shuffles)
        assertTrue(next.botPrivateHand.isEmpty())
    }
    @Test fun `knockout claims virtual prizes automatically and waits for human promotion`() {
        val active = PokemonInPlay("luc", id("MEG", "77"), 0, energies = listOf(AttachedEnergy("f", f)), evolutionStack = listOf(riolu))
        val s = fixture(active = active)
        val next = apply(s, GameAction.Attack("luc", "aura-jab"))
        assertEquals(5, next.bot.prizesRemaining)
        assertEquals(listOf(s.virtualBot!!.prizes.first()), next.botPrivateHand)
        assertNull(next.human.active)
        assertEquals(PlayerId.HUMAN, next.actingPlayer)
        assertNull(next.result)
    }
    @Test fun `deck out loses at mandatory draw without creating a card`() {
        val s = fixture()
        val emptied = s.copy(botPrivateHand = s.virtualBot!!.deck, bot = s.bot.copy(knownDeckCount = 0),
            virtualBot = s.virtualBot!!.copy(deck = emptyList()), turn = s.turn.copy(actor = PlayerId.HUMAN))
        val next = apply(emptied, GameAction.EndTurn)
        assertEquals(PlayerId.HUMAN, next.result!!.winner)
    }
    @Test fun `serialization and undo restore exact order prizes and shuffle counter`() {
        val d = deck(); val o = VirtualSessionSetup.opening(d, 42)
        val session = VirtualSessionSetup.create("new", d, d, Difficulty.COMPETITIVE, PlayerId.HUMAN,
            riolu, emptyList(), o, VirtualSessionSetup.checklist.indices.toSet(), 1)
        val next = apply(session.state.copy(turn = session.state.turn.copy(drawPending = false)), GameAction.EndTurn)
        val changed = SessionSetup.commit(session, next, 2)
        val restored = Json.decodeFromString<TrainingSession>(Json.encodeToString(changed))
        assertEquals(changed, restored)
        val pending = changed.copy(pendingBotChoice = PendingBotChoice("end", DecisionExplanation("end", "Aguardar confirmação física")))
        assertEquals(pending, Json.decodeFromString<TrainingSession>(Json.encodeToString(pending)))
        assertNull(SessionSetup.commit(pending, next, 3).pendingBotChoice)
        assertEquals(session.state.virtualBot, SessionSetup.undo(restored, 3).state.virtualBot)
        assertEquals(next, apply(session.state.copy(turn = session.state.turn.copy(drawPending = false)), GameAction.EndTurn).copy(events = next.events))
    }
    @Test fun `hidden zones and seed never enter bot projection or change legal normal moves`() = runBlocking {
        val s = fixture(listOf(f))
        val z = s.virtualBot!!
        val alternate = s.copy(virtualBot = z.copy(deck = (z.deck + z.prizes).reversed().drop(6), prizes = (z.deck + z.prizes).reversed().take(6), seed = 999))
        VirtualBot.validate(alternate)
        assertEquals(BotViewProjector.project(s), BotViewProjector.project(alternate))
        assertEquals(engine.legalActions(s, PlayerId.BOT), engine.legalActions(alternate, PlayerId.BOT))
        for (level in Difficulty.entries) {
            suspend fun choose(state: GameState) = KotlinStrategicBot(D6(Random(1)), { 0L }).decide(BotDecisionRequest(
                BotViewProjector.project(state), engine.legalActions(state, PlayerId.BOT), level, emptyList(), BotStrategyConfig.forDeck(deck())))
            assertEquals(choose(s), choose(alternate))
        }
    }
    @Test fun `corrupt zones fail closed and legacy snapshots retain physical draw workflow`() {
        val s = fixture()
        assertTrue(engine.apply(s.copy(virtualBot = s.virtualBot!!.copy(deck = emptyList())), GameAction.EndTurn) is ApplyResult.Rejected)
        val legacy = s.copy(virtualBot = null, turn = s.turn.copy(drawPending = true))
        val next = apply(legacy, GameAction.RecordDraw(f))
        assertNull(next.virtualBot)
        assertEquals(listOf(f), next.botPrivateHand)
    }
    @Test fun `unsupported deck remains importable but cannot start virtual play`() {
        val d = Deck("unsupported", "Unknown", DeckImporter.parse("4 Unknown ABC 001\n56 Basic {F} Energy SVE 6").entries)
        assertFalse(RulesCoverage.forDeck(d).ready)
        assertEquals(listOf(id("ABC", "001")), RulesCoverage.forDeck(d).pending)
        assertThrows(IllegalArgumentException::class.java) { VirtualSessionSetup.opening(d, 1) }
    }
    @Test fun `catalog additions require explicit implemented capabilities`() {
        assertTrue(CardCatalog.realCards.filterNot { it.id.setCode in setOf("DLR") || it.id in (TwoNewDeckCatalog.cards + RemainingDeckCatalog.cards).map { c -> c.id } }.all(RulesCoverage::implemented))
        assertTrue((TwoNewDeckCatalog.cards + RemainingDeckCatalog.cards).all(RulesCoverage::implemented))
        val c = CardCatalog.find(riolu)!!
        assertFalse(RulesCoverage.implemented(c.copy(ability = "future-ability")))
        assertFalse(RulesCoverage.implemented(c.copy(attacks = listOf(AttackDefinition("future", "Unknown", emptyList(), 0, effect = "unknown")))))
        assertFalse(RulesCoverage.implemented(c.copy(effect = "future-effect")))
    }
    @Test fun `many legal sequences preserve copies across decks turns and effect chains`() {
        val seen = mutableSetOf<String>()
        for (seed in 0L..39L) {
            val bot = deck(seed % 2 == 0L); val human = deck()
            val opening = VirtualSessionSetup.opening(bot, seed)
            var s = VirtualSessionSetup.create("random-$seed", human, bot, Difficulty.COMPETITIVE, PlayerId.HUMAN,
                riolu, listOf(riolu), opening, VirtualSessionSetup.checklist.indices.toSet(), 1).state
            val random = Random(seed)
            repeat(120) {
                if (s.result != null) return@repeat
                val effect = s.effects.firstOrNull()
                effect?.let { seen += it.kind }
                val action = when {
                    s.prizesDue > 0 -> GameAction.TakePrize(null) // Only human claims remain after automatic operations.
                    effect?.kind == "draw" || effect == null && s.turn.drawPending && !s.betweenTurns && s.board(s.actingPlayer).active != null -> GameAction.RecordDraw(null)
                    effect?.kind == "coin" -> GameAction.ResolveEffect(option = if (random.nextBoolean()) "heads" else "tails")
                    s.betweenTurns && s.checkupPending && RulesSupport.checkupCoins(s).isNotEmpty() -> GameAction.ResolveCheckup(RulesSupport.checkupCoins(s).associateWith { random.nextBoolean() })
                    else -> {
                        val actions = engine.legalActions(s, s.actingPlayer) + if (s.actingPlayer == PlayerId.HUMAN) engine.reportedHumanActions(s) else emptyList()
                        assertTrue("No action at seed=$seed, turn=${s.turn}, effects=${s.effects}", actions.isNotEmpty())
                        actions.random(random).action
                    }
                }
                s = apply(s, if (action is GameAction.Attack) action.copy(confusionHeads = true) else action)
            }
        }
        assertTrue("Effect coverage: $seen", seen.containsAll(listOf("discard", "search", "draw", "pick-top")))
    }
}
