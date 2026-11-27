package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class TableCorrectionTest {
    private fun id(n: String) = CardId("MEG", n)
    private fun deck() = Deck("deck", "Lucario", DeckImporter.parse(javaClass.getResourceAsStream("/decks/mega-lucario-usuario.txt")!!.bufferedReader().use { it.readText() }).entries)
    private fun fixture(): GameState {
        val deck = deck()
        val bot = PlayerBoard(PokemonInPlay("bot", id("76"), 0), bench = listOf(PokemonInPlay("bench", id("72"), 0)))
        val hand = listOf(id("75"))
        var rest = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(bot) + hand).forEach { rest = VirtualBot.remove(rest, it) }
        return GameState("correction", PlayerBoard(PokemonInPlay("human", id("76"), 0), knownDeckCount = 47, handCount = 6),
            bot.copy(knownDeckCount = rest.size - 6), hand, TurnState(3, PlayerId.HUMAN, drawPending = false),
            botDeckEntries = deck.entries, humanDeckEntries = deck.entries, ruleset = CardCatalog.REAL_RULESET,
            humanHandCountKnown = true, virtualBot = VirtualBotZones(rest.dropLast(6), rest.takeLast(6), 123L)).also(VirtualBot::validate)
    }
    @Test fun `human identity and damage correction preserves attachments private zones and turn`() {
        val initial = fixture()
        val next = TableCorrection.replacePokemon(initial, PlayerId.HUMAN, "human", id("72"), 10)
        assertEquals(id("72"), next.human.active!!.cardId); assertEquals(10, next.human.active!!.damage)
        assertEquals(initial.human.active!!.instanceId, next.human.active!!.instanceId)
        assertEquals(initial.turn, next.turn); assertEquals(initial.botPrivateHand, next.botPrivateHand)
        assertEquals(initial.virtualBot, next.virtualBot); assertEquals(initial.human.handCount, next.human.handCount)
    }
    @Test fun `bot correction swaps only an existing hand copy and conserves all sixty`() {
        val initial = fixture()
        for (instance in listOf("bot", "bench")) {
            val old = RulesSupport.inPlay(initial.bot).first { it.instanceId == instance }
            val next = TableCorrection.replacePokemon(initial, PlayerId.BOT, instance, id("75"), 0)
            assertEquals(listOf(old.cardId), next.botPrivateHand)
            assertEquals(initial.virtualBot, next.virtualBot)
            assertEquals(id("75"), RulesSupport.inPlay(next.bot).first { it.instanceId == instance }.cardId)
            VirtualBot.validate(next)
        }
    }
    @Test fun `cannot retrieve correction from hidden deck or prizes`() {
        assertThrows(IllegalArgumentException::class.java) { TableCorrection.replacePokemon(fixture(), PlayerId.BOT, "bot", id("74"), 0) }
    }
    @Test fun `wrong stage invalid damage foreign card and missing slot are rejected`() {
        val s = fixture()
        for ((card, damage) in listOf(id("77") to 0, id("72") to -1, id("72") to 1000))
            assertThrows(IllegalArgumentException::class.java) { TableCorrection.replacePokemon(s, PlayerId.HUMAN, "human", card, damage) }
        assertThrows(IllegalStateException::class.java) { TableCorrection.replacePokemon(s, PlayerId.HUMAN, "absent", id("72"), 0) }
        assertThrows(IllegalStateException::class.java) { TableCorrection.replacePokemon(s, PlayerId.HUMAN, "human", CardId("TWM", "128"), 0) }
    }
    @Test fun `pending resolutions block correction without mutation`() {
        val s = fixture().copy(pendingEffectDraws = 1)
        assertThrows(IllegalArgumentException::class.java) { TableCorrection.replacePokemon(s, PlayerId.HUMAN, "human", id("72"), 0) }
        assertEquals(id("76"), s.human.active!!.cardId)
    }
    @Test fun `correction respects registered copy limit`() {
        val s = fixture().let { it.copy(human = it.human.copy(bench = List(3) { i -> PokemonInPlay("other-$i", id("72"), 0) })) }
        assertThrows(IllegalArgumentException::class.java) { TableCorrection.replacePokemon(s, PlayerId.HUMAN, "human", id("72"), 0) }
    }
    @Test fun `undo restores correction and retains audit history`() {
        val s = fixture()
        val corrected = TableCorrection.replacePokemon(s, PlayerId.HUMAN, "human", id("72"), 0)
        val audit = GameEvent("audit", s.turn.number, 1, InformationOrigin.USER_REPORTED, "Correction", "Wrong card")
        val session = TrainingSession(s, deck(), deck(), Difficulty.APPRENTICE, 1, 1)
        val saved = SessionSetup.commit(session, corrected.copy(events = listOf(audit)), 2)
        val undone = SessionSetup.undo(saved, 3)
        assertEquals(s.human, undone.state.human); assertEquals(s.virtualBot, undone.state.virtualBot)
        assertTrue(undone.state.events.contains(audit)); assertEquals(2, undone.state.events.size)
    }
    @Test fun `remove extra bot bench to deck conserves sixty shuffles and never moves prizes`() {
        val s = fixture()
        val next = TableCorrection.removePokemon(s, PlayerId.BOT, "bench", TableCorrection.Destination.DECK)
        assertTrue(next.bot.bench.isEmpty()); assertEquals(s.bot.active, next.bot.active)
        assertEquals(s.bot.knownDeckCount!! + 1, next.bot.knownDeckCount)
        assertEquals(s.virtualBot!!.prizes, next.virtualBot!!.prizes)
        assertEquals(s.virtualBot!!.shuffles + 1, next.virtualBot!!.shuffles)
        assertEquals(next, TableCorrection.removePokemon(s, PlayerId.BOT, "bench", TableCorrection.Destination.DECK))
        assertEquals(s.turn, next.turn); assertEquals(s.pendingPrizeClaims, next.pendingPrizeClaims)
        VirtualBot.validate(next)
    }
    @Test fun `bot removal to hand or discard preserves deck order and copies`() {
        val s = fixture()
        for (destination in listOf(TableCorrection.Destination.HAND, TableCorrection.Destination.DISCARD)) {
            val next = TableCorrection.removePokemon(s, PlayerId.BOT, "bench", destination)
            assertEquals(s.virtualBot, next.virtualBot)
            if (destination == TableCorrection.Destination.HAND) assertEquals(s.botPrivateHand + id("72"), next.botPrivateHand)
            else assertEquals(s.bot.discard + id("72"), next.bot.discard)
            VirtualBot.validate(next)
        }
    }
    @Test fun `human removal updates only destination count without exposing private identities`() {
        val s = fixture().let { it.copy(human = it.human.copy(bench = listOf(PokemonInPlay("extra", id("72"), 0)), knownDeckCount = 46)) }
        for (destination in TableCorrection.Destination.entries) {
            val next = TableCorrection.removePokemon(s, PlayerId.HUMAN, "extra", destination)
            assertTrue(next.human.bench.isEmpty()); assertEquals(s.botPrivateHand, next.botPrivateHand); assertEquals(s.virtualBot, next.virtualBot)
            assertEquals(if (destination == TableCorrection.Destination.HAND) 7 else 6, next.human.handCount)
            assertEquals(if (destination == TableCorrection.Destination.DECK) 47 else 46, next.human.knownDeckCount)
            assertEquals(if (destination == TableCorrection.Destination.DISCARD) listOf(id("72")) else emptyList<CardId>(), next.human.discard)
        }
    }
    @Test fun `active removal leaves promotion pending without knockout or victory`() {
        val s = fixture()
        val next = TableCorrection.removePokemon(s, PlayerId.BOT, "bot", TableCorrection.Destination.HAND)
        assertNull(next.bot.active); assertEquals(s.bot.bench, next.bot.bench)
        assertEquals(PlayerId.BOT, next.actingPlayer); assertNull(next.result)
        assertEquals(s.bot.prizesRemaining, next.bot.prizesRemaining); assertEquals(s.lastKnockoutTurn, next.lastKnockoutTurn)
    }
    @Test fun `entire pile with evolution energy and tool is conserved during removal`() {
        val initial = fixture()
        val pile = PokemonInPlay("bot", id("77"), 0, evolutionStack = listOf(id("76")),
            energies = listOf(AttachedEnergy("energy", CardId("SVE", "6"))), tool = CardId("BLK", "79"))
        val board = initial.bot.copy(active = pile)
        var rest = deck().entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(board) + initial.botPrivateHand).forEach { rest = VirtualBot.remove(rest, it) }
        val s = initial.copy(bot = board.copy(knownDeckCount = rest.size - 6), virtualBot = VirtualBotZones(rest.dropLast(6), rest.takeLast(6), 123)).also(VirtualBot::validate)
        val next = TableCorrection.removePokemon(s, PlayerId.BOT, "bot", TableCorrection.Destination.HAND)
        assertEquals(s.botPrivateHand + pile.evolutionStack + pile.cardId + pile.energies.map { it.cardId } + pile.tool!!, next.botPrivateHand)
        VirtualBot.validate(next)
    }
    @Test fun `last pokemon pending effects and ended matches cannot be removed`() {
        val s = fixture()
        assertThrows(IllegalArgumentException::class.java) { TableCorrection.removePokemon(s, PlayerId.HUMAN, "human", TableCorrection.Destination.HAND) }
        for (blocked in listOf(s.copy(pendingEffectDraws = 1), s.copy(pendingPrizeClaims = mapOf(PlayerId.BOT to 1)),
            s.copy(pendingManualEffect = "Unresolved"), s.copy(result = GameResult(PlayerId.HUMAN, "Finished")))) {
            assertThrows(IllegalArgumentException::class.java) { TableCorrection.removePokemon(blocked, PlayerId.BOT, "bench", TableCorrection.Destination.DECK) }
        }
    }
    @Test fun `undo restores removed pile shuffled deck and counts`() {
        val s = fixture()
        val next = TableCorrection.removePokemon(s, PlayerId.BOT, "bench", TableCorrection.Destination.DECK)
        val session = TrainingSession(s, deck(), deck(), Difficulty.APPRENTICE, 1, 1)
        val restored = SessionSetup.undo(SessionSetup.commit(session, next, 2), 3).state
        assertEquals(s.bot, restored.bot); assertEquals(s.virtualBot, restored.virtualBot)
        assertEquals(s.botPrivateHand, restored.botPrivateHand); assertEquals(s.turn, restored.turn)
    }
}
