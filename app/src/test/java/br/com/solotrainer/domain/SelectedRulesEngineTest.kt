package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SelectedRulesEngineTest {
    private val engine = TrainingRulesEngine({ 100L }, { java.util.UUID.randomUUID().toString() })
    private val magnemite = CardId("SVI", "063")
    private val magneton = CardId("SVI", "064")
    private val charmander = CardId("OBF", "026")
    private val charmeleon = CardId("OBF", "027")
    private val potion = CardId("SVI", "188")
    private val switch = CardId("SVI", "194")
    private val nemona = CardId("SVI", "180")
    private val fire = CardId("SVE", "002")
    private val lightning = CardId("SVE", "004")
    private fun deck(id: String) = Deck(id, "Treino livre $id", DeckImporter.parse(CardCatalog.referenceList).entries)
    private fun session() = SessionSetup.create("real", deck("a"), deck("b"), Difficulty.COMPETITIVE, PlayerId.BOT,
        charmander, magnemite, listOf(magneton, potion, switch, nemona, lightning, fire), SessionSetup.checklist.indices.toSet(), 0)
    private fun state(actor: PlayerId = PlayerId.BOT, turn: Int = 3): GameState = session().state.copy(turn = TurnState(turn, actor, PlayerId.BOT, drawPending = false))
    private fun energy(id: CardId, instance: String = java.util.UUID.randomUUID().toString()) = AttachedEnergy(instance, id)
    private fun apply(state: GameState, action: GameAction): GameState {
        val result = engine.apply(state, action)
        assertTrue("$action -> $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).state
    }
    private fun action(state: GameState, predicate: (GameAction) -> Boolean): GameAction = engine.legalActions(state, state.actingPlayer).first { predicate(it.action) }.action
    private fun withBotEnergy(state: GameState, card: CardId = lightning) = state.copy(bot = state.bot.copy(active = state.bot.active!!.copy(energies = listOf(energy(card)))))

    @Test fun `curated identities preserve printed numbers and resolve only known effects`() {
        val result = DeckImporter.parse("4 Magnemite SVI 063\n4 Magneton SVI 64\n4 Carta desconhecida XYZ 002")
        assertEquals(listOf("063", "64", "002"), result.entries.map { it.card.id.number })
        assertEquals(60, result.entries[0].card.hp)
        assertEquals("Magnemite", result.entries[1].card.evolvesFrom)
        assertFalse(result.entries[2].card.validated)
    }
    @Test fun `reference deck has sixty cards and basic energy exception`() {
        val deck = deck("a")
        assertEquals(60, deck.total)
        assertTrue(DeckValidator.validate(deck).readyForValidatedGame)
        assertEquals(16, deck.entries.filter { it.card.category == CardCategory.POKEMON }.sumOf { it.quantity })
        assertEquals(32, deck.entries.filter { it.card.category == CardCategory.ENERGY }.sumOf { it.quantity })
        assertFalse(deck.demonstration)
    }
    @Test fun `explicit Portuguese aliases and Live energy notation preserve original names`() {
        val result = DeckImporter.parse(CardCatalog.referenceList.replace("Potion", "Poção").replace("Switch", "Substituição").replace("Nemona", "Noêmia").replace("Basic Fire Energy", "Basic {R} Energy"))
        assertTrue(DeckValidator.validate(Deck("pt", "Português", result.entries)).readyForValidatedGame)
        assertEquals("Noêmia", result.entries.first { it.card.id == nemona }.card.originalName)
        assertEquals("Nemona", result.entries.first { it.card.id == nemona }.card.identityName)
    }
    @Test fun `validation catches cross printing duplicates and name conflicts`() {
        val extra = DeckImporter.parse("5 Magnemite SVI 63\n55 Basic Fire Energy SVE 002").entries
        assertFalse(DeckValidator.validate(Deck("bad", "bad", extra)).readyForValidatedGame)
        val mismatch = DeckImporter.parse("4 Pikachu SVI 063\n56 Basic Fire Energy SVE 002").entries
        assertTrue(DeckValidator.validate(Deck("bad", "bad", mismatch)).errors.any { it.contains("Nome") })
        assertFalse(CardCatalog.supports(Deck("bad", "bad", DeckImporter.parse("60 Carta ABC 002").entries)))
    }
    @Test fun `resolved real deck starts without pretending competitive format validation`() {
        val session = session()
        assertTrue(session.state.realRules)
        assertFalse(session.state.demonstrated)
        assertEquals(47, session.state.bot.knownDeckCount)
        assertTrue(session.state.events.single().description.contains("Sem validação de formato"))
    }
    @Test fun `typed energy cannot pay an unrelated typed cost but can pay colorless`() {
        val state = withBotEnergy(state(), fire)
        val attacks = engine.legalActions(state, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.Attack>()
        assertTrue(attacks.any { it.attackId == "magnetic-switch" })
        assertFalse(attacks.any { it.attackId == "electro-ball" })
        assertTrue(RulesSupport.pays(listOf(energy(lightning), energy(fire)), listOf(EnergyType.LIGHTNING, EnergyType.COLORLESS)))
        assertFalse(RulesSupport.pays(listOf(energy(fire), energy(fire)), listOf(EnergyType.LIGHTNING, EnergyType.COLORLESS)))
    }
    @Test fun `manual energy remains once per turn and human hand stays unknown`() {
        val state = state(PlayerId.HUMAN)
        val next = apply(state, GameAction.ReportEnergy("human-active", fire))
        assertEquals(fire, next.human.active!!.energies.single().cardId)
        assertEquals(state.botPrivateHand, next.botPrivateHand)
        assertTrue(engine.apply(next, GameAction.ReportEnergy("human-active", fire)) is ApplyResult.Rejected)
        assertEquals(InformationOrigin.USER_REPORTED, next.events.last().origin)
    }
    @Test fun `evolution blocks both first turns and same turn entry`() {
        for (turn in 1..2) {
            val state = state(turn = turn)
            assertFalse(engine.legalActions(state, PlayerId.BOT).any { it.action is GameAction.Evolve })
        }
        val entered = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(enteredOnTurn = 3)))
        assertFalse(engine.legalActions(entered, PlayerId.BOT).any { it.action is GameAction.Evolve })
    }
    @Test fun `evolution preserves damage energy and stack while clearing special conditions`() {
        val base = withBotEnergy(state())
        val state = base.copy(bot = base.bot.copy(active = base.bot.active!!.copy(damage = 20, conditions = setOf(SpecialCondition.ASLEEP))))
        val next = apply(state, GameAction.Evolve("bot-active", magneton, 0))
        assertEquals(magneton, next.bot.active!!.cardId)
        assertEquals(listOf(magnemite), next.bot.active!!.evolutionStack)
        assertEquals(20, next.bot.active!!.damage)
        assertEquals(base.bot.active!!.energies, next.bot.active!!.energies)
        assertTrue(next.bot.active!!.conditions.isEmpty())
        assertEquals(3, next.bot.active!!.lastEvolvedOnTurn)
        assertEquals(5, next.botPrivateHand.size)
    }
    @Test fun `wrong evolution and unsupported trainer are rejected`() {
        assertTrue(engine.apply(state(), GameAction.Evolve("bot-active", charmeleon, 0)) is ApplyResult.Rejected)
        assertTrue(engine.apply(state(), GameAction.PlayTrainer(CardId("XYZ", "002"))) is ApplyResult.Rejected)
    }
    @Test fun `potion needs a damaged own target and does not overheal`() {
        assertFalse(engine.legalActions(state(), PlayerId.BOT).any { (it.action as? GameAction.PlayTrainer)?.cardId == potion })
        val injured = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(damage = 10)))
        val next = apply(injured, GameAction.PlayTrainer(potion, "bot-active", 1))
        assertEquals(0, next.bot.active!!.damage)
        assertEquals(listOf(potion), next.bot.discard)
        assertFalse(next.botPrivateHand.contains(potion))
        assertTrue(engine.apply(injured, GameAction.PlayTrainer(potion, "human-active", 1)) is ApplyResult.Rejected)
    }
    @Test fun `switch clears sleep without paying retreat or consuming retreat limit`() {
        val state = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(damage = 10, conditions = setOf(SpecialCondition.ASLEEP)), bench = listOf(PokemonInPlay("reserve", charmander, 0))))
        val next = apply(state, GameAction.PlayTrainer(switch, "reserve", 2))
        assertEquals("reserve", next.bot.active!!.instanceId)
        assertTrue(next.bot.bench.single().conditions.isEmpty())
        assertEquals(10, next.bot.bench.single().damage)
        assertFalse(next.turn.retreated)
    }
    @Test fun `supporter restriction differs between first and second player`() {
        val first = state(turn = 1)
        assertTrue(engine.apply(first, GameAction.PlayTrainer(nemona, handIndex = 3)) is ApplyResult.Rejected)
        val second = state(turn = 2)
        assertTrue(engine.apply(second, GameAction.PlayTrainer(nemona, handIndex = 3)) is ApplyResult.Applied)
    }
    @Test fun `Nemona draws only available cards and does not cause effect deck out`() {
        val state = state().copy(bot = state().bot.copy(knownDeckCount = 2))
        var next = apply(state, GameAction.PlayTrainer(nemona, handIndex = 3))
        assertEquals(2, next.pendingEffectDraws)
        assertTrue(next.turn.supporterPlayed)
        assertTrue(engine.legalActions(next, PlayerId.BOT).isEmpty())
        next = apply(next, GameAction.RecordDraw(fire))
        next = apply(next, GameAction.RecordDraw(lightning))
        assertEquals(0, next.bot.knownDeckCount)
        assertEquals(0, next.pendingEffectDraws)
        assertNull(next.result)
        assertFalse(engine.legalActions(next, PlayerId.BOT).any { (it.action as? GameAction.PlayTrainer)?.cardId == nemona })
    }
    @Test fun `damage applies weakness then resistance and never below zero`() {
        val attacker = CardCatalog.find(charmander)!!
        val defender = CardCatalog.find(magnemite)!!.copy(weakness = EnergyType.FIRE, resistance = EnergyType.FIRE, resistanceAmount = 30)
        assertEquals(30, RulesSupport.damage(AttackDefinition("x", "x", emptyList(), 30), attacker, defender))
        assertEquals(0, RulesSupport.damage(AttackDefinition("x", "x", emptyList(), 10), attacker, defender))
    }
    @Test fun `confusion requires disclosed coin and tails do counters instead of attack damage`() {
        val energized = withBotEnergy(state())
        val state = energized.copy(bot = energized.bot.copy(active = energized.bot.active!!.copy(conditions = setOf(SpecialCondition.CONFUSED))))
        val attack = GameAction.Attack("bot-active", "electro-ball")
        assertTrue(engine.apply(state, attack) is ApplyResult.PendingValidation)
        val tails = apply(state, attack.copy(confusionHeads = false))
        assertEquals(30, tails.bot.active!!.damage)
        assertEquals(0, tails.human.active!!.damage)
        assertEquals(PlayerId.HUMAN, tails.turn.actor)
        val heads = apply(state, attack.copy(confusionHeads = true))
        assertEquals(10, heads.human.active!!.damage)
    }
    @Test fun `sleep and paralysis block attacks retreat but poison burn and confusion do not block retreat`() {
        val base = withBotEnergy(state()).copy(bot = withBotEnergy(state()).bot.copy(bench = listOf(PokemonInPlay("reserve", charmander, 0))))
        for (condition in listOf(SpecialCondition.ASLEEP, SpecialCondition.PARALYZED)) {
            val s = base.copy(bot = base.bot.copy(active = base.bot.active!!.copy(conditions = setOf(condition))))
            assertFalse(engine.legalActions(s, PlayerId.BOT).any { it.action is GameAction.Attack || it.action is GameAction.Retreat })
        }
        for (condition in listOf(SpecialCondition.POISONED, SpecialCondition.BURNED, SpecialCondition.CONFUSED)) {
            val s = base.copy(bot = base.bot.copy(active = base.bot.active!!.copy(conditions = setOf(condition))))
            assertTrue(engine.legalActions(s, PlayerId.BOT).any { it.action is GameAction.Retreat })
        }
    }
    @Test fun `retreat records selected payment and preserves other energy and damage`() {
        val state = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(damage = 10, energies = listOf(energy(lightning, "keep"), energy(fire, "pay")), conditions = setOf(SpecialCondition.CONFUSED)), bench = listOf(PokemonInPlay("reserve", charmander, 0))))
        val next = apply(state, GameAction.Retreat("reserve", listOf("pay")))
        assertEquals(listOf(fire), next.bot.discard)
        assertEquals("keep", next.bot.bench.single().energies.single().instanceId)
        assertEquals(10, next.bot.bench.single().damage)
        assertTrue(next.bot.bench.single().conditions.isEmpty())
        assertTrue(next.turn.retreated)
    }
    private fun fullBench(actor: PlayerId): GameState {
        val initial = state(actor).copy(humanHandCountKnown = true)
        val board = initial.board(actor)
        val configured = initial.withBoard(actor, board.copy(active = board.active!!.copy(damage = 10,
            conditions = setOf(SpecialCondition.CONFUSED), energies = listOf(energy(fire, "pay"), energy(lightning, "keep"))),
            bench = List(5) { PokemonInPlay("slot-$it", charmander, 0, damage = it * 10) }))
        val count = CardAccounting.count(configured, actor)
        return configured.withBoard(actor, configured.board(actor).copy(knownDeckCount = 60 - count.table - count.hand!!))
    }
    @Test fun `retreat exchanges the exact bench slot for either player and conserves sixty cards`() {
        for (actor in PlayerId.entries) for (slot in 0..4) {
            val before = fullBench(actor)
            val board = before.board(actor)
            val target = board.bench[slot]
            val next = apply(before, GameAction.Retreat(target.instanceId, listOf("pay")))
            assertEquals(target, next.board(actor).active)
            assertEquals(board.bench.mapIndexed { index, p -> if (index == slot) board.active!!.copy(
                energies = listOf(energy(lightning, "keep")), conditions = emptySet()) else p }, next.board(actor).bench)
            assertEquals(listOf(fire), next.board(actor).discard)
            assertEquals(before.otherBoard(actor), next.otherBoard(actor))
            assertEquals(before.botPrivateHand, next.botPrivateHand)
            assertTrue(next.turn.retreated)
            CardAccounting.requireComplete(next, actor)
        }
    }
    @Test fun `switch card retains all five bench positions without spending retreat`() {
        for (actor in PlayerId.entries) for (slot in 0..4) {
            val before = fullBench(actor)
            val board = before.board(actor)
            val next = apply(before, GameAction.PlayTrainer(switch, board.bench[slot].instanceId, if (actor == PlayerId.BOT) 2 else null))
            assertEquals(board.bench[slot], next.board(actor).active)
            assertEquals(board.bench.mapIndexed { i, p -> if (i == slot) board.active!!.copy(conditions = emptySet()) else p }, next.board(actor).bench)
            assertFalse(next.turn.retreated)
            CardAccounting.requireComplete(next, actor)
        }
    }
    @Test fun `retreat position survives session serialization and undo restores original order`() {
        val before = fullBench(PlayerId.BOT)
        val next = apply(before, GameAction.Retreat("slot-1", listOf("pay")))
        val committed = SessionSetup.commit(session().copy(state = before), next, 1)
        val restored = Json.decodeFromString<TrainingSession>(Json.encodeToString(committed))
        assertEquals(next.bot, restored.state.bot)
        val undone = SessionSetup.undo(restored, 2).state
        assertEquals(before.bot, undone.bot)
        assertEquals(before.human, undone.human)
        assertEquals(before.turn, undone.turn)
        assertEquals(before.botPrivateHand, undone.botPrivateHand)
        CardAccounting.requireComplete(undone, PlayerId.BOT)
    }
    @Test fun `checkup waits for all actual coins and applies poison burn then sleep`() {
        val base = state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(conditions = setOf(SpecialCondition.POISONED, SpecialCondition.BURNED, SpecialCondition.ASLEEP))))
        val waiting = apply(base, GameAction.EndTurn)
        assertTrue(waiting.betweenTurns && waiting.checkupPending)
        assertEquals(setOf("BOT:BURNED", "BOT:ASLEEP"), RulesSupport.checkupCoins(waiting).toSet())
        assertTrue(engine.apply(waiting, GameAction.ResolveCheckup(mapOf("BOT:BURNED" to false))) is ApplyResult.Rejected)
        val next = apply(waiting, GameAction.ResolveCheckup(mapOf("BOT:BURNED" to false, "BOT:ASLEEP" to true)))
        assertEquals(30, next.bot.active!!.damage)
        assertEquals(setOf(SpecialCondition.POISONED, SpecialCondition.BURNED), next.bot.active!!.conditions)
        assertEquals(PlayerId.HUMAN, next.turn.actor)
    }
    @Test fun `paralysis expires after affected owner next turn and rotational statuses replace each other`() {
        var s = apply(state(), GameAction.SetCondition(PlayerId.HUMAN, SpecialCondition.PARALYZED, "Estado físico informado"))
        s = apply(s, GameAction.EndTurn)
        assertEquals(PlayerId.HUMAN, s.turn.actor)
        assertTrue(SpecialCondition.PARALYZED in s.human.active!!.conditions)
        s = apply(s, GameAction.RecordDraw(null))
        s = apply(s, GameAction.EndTurn)
        assertFalse(SpecialCondition.PARALYZED in s.human.active!!.conditions)
        s = apply(s, GameAction.SetCondition(PlayerId.HUMAN, SpecialCondition.POISONED, "Informado"))
        s = apply(s, GameAction.SetCondition(PlayerId.HUMAN, SpecialCondition.ASLEEP, "Informado"))
        s = apply(s, GameAction.SetCondition(PlayerId.HUMAN, SpecialCondition.CONFUSED, "Informado"))
        assertEquals(setOf(SpecialCondition.POISONED, SpecialCondition.CONFUSED), s.human.active!!.conditions)
    }
    @Test fun `simultaneous knockouts discard evolution stack and require both prize claims before promotions`() {
        val base = state()
        val s = base.copy(bot = base.bot.copy(active = base.bot.active!!.copy(cardId = magneton, evolutionStack = listOf(magnemite), energies = listOf(energy(lightning), energy(lightning))), bench = listOf(PokemonInPlay("bot-reserve", magnemite, 0))),
            human = base.human.copy(bench = listOf(PokemonInPlay("human-reserve", charmander, 0))))
        var next = apply(s, GameAction.Attack("bot-active", "explosion"))
        assertNull(next.bot.active); assertNull(next.human.active)
        assertEquals(1, next.pendingPrizeClaims[PlayerId.BOT]); assertEquals(1, next.pendingPrizeClaims[PlayerId.HUMAN])
        assertTrue(next.bot.discard.containsAll(listOf(magnemite, magneton)))
        next = apply(next, GameAction.TakePrize(lightning))
        assertNull(next.result)
        assertEquals(PlayerId.HUMAN, next.actingPlayer)
        next = apply(next, GameAction.TakePrize(null))
        assertEquals(PlayerId.HUMAN, next.actingPlayer) // Next turn's owner promotes first.
        next = apply(next, GameAction.Promote("human-reserve"))
        next = apply(next, GameAction.Promote("bot-reserve"))
        assertEquals(PlayerId.HUMAN, next.turn.actor)
        assertTrue(next.turn.drawPending)
    }
    @Test fun `simultaneous victories compare win conditions only after physical prizes`() {
        val base = state()
        val s = base.copy(bot = base.bot.copy(prizesRemaining = 1, active = base.bot.active!!.copy(cardId = magneton, energies = listOf(energy(lightning), energy(lightning)))))
        var next = apply(s, GameAction.Attack("bot-active", "explosion"))
        next = apply(next, GameAction.TakePrize(lightning))
        assertNull(next.result)
        next = apply(next, GameAction.TakePrize(null))
        assertEquals(PlayerId.BOT, next.result!!.winner) // Both prizes + no enemy Pokemon beats only no enemy Pokemon.
        val tie = s.copy(human = s.human.copy(prizesRemaining = 1))
        var tied = apply(tie, GameAction.Attack("bot-active", "explosion"))
        tied = apply(tied, GameAction.TakePrize(lightning)); tied = apply(tied, GameAction.TakePrize(null))
        assertNull(tied.result!!.winner)
        assertTrue(tied.result!!.reason.contains("desempate"))
    }
    @Test fun `real snapshot preserves pending resolutions without exposing deck or audit to policy`() {
        val initial = session()
        val waiting = apply(state().copy(bot = state().bot.copy(active = state().bot.active!!.copy(conditions = setOf(SpecialCondition.ASLEEP)))), GameAction.EndTurn)
        val snapshot = SessionSetup.commit(initial, waiting, 100)
        val restored = Json.decodeFromString<TrainingSession>(Json.encodeToString(snapshot))
        assertEquals(snapshot, restored)
        val view = BotViewProjector.project(waiting.copy(events = listOf(GameEvent("e", 1, 0, InformationOrigin.USER_REPORTED, "SEGREDO"))))
        assertFalse(view.toString().contains("SEGREDO"))
        assertEquals(CardCatalog.REAL_RULESET, view.ruleset)
        val ready = withBotEnergy(state())
        val legal = engine.legalActions(ready, PlayerId.BOT)
        Difficulty.entries.forEach { difficulty -> assertTrue(legal.any { it.id == OfflinePolicy(D6(Random(4))).choose(BotViewProjector.project(ready), legal, difficulty).actionId }) }
    }
    @Test fun `competitive policy prioritizes available evolution before supporter and weak attacks`() {
        val state = withBotEnergy(state())
        val actions = engine.legalActions(state, PlayerId.BOT)
        val decision = OfflinePolicy(D6(Random(4))).choose(BotViewProjector.project(state), actions, Difficulty.COMPETITIVE)
        assertTrue(actions.first { it.id == decision.actionId }.action is GameAction.Evolve)
    }
}
