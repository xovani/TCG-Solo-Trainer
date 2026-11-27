package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class BotConductionTest {
    private fun session(): TrainingSession {
        val d = Deck("conductor", "Fixture", DeckImporter.parse(CardCatalog.referenceList).entries)
        val initial = VirtualSessionSetup.create("conductor", d, d, Difficulty.INTERMEDIATE, PlayerId.BOT,
            CardId("SVI", "063"), emptyList(), VirtualSessionSetup.opening(d, 91), VirtualSessionSetup.checklist.indices.toSet(), 1)
        val advanced = SelectedRulesEngine({ 1 }, { "fixture" }).advanceVirtual(initial.state)
        return initial.copy(state = advanced, botAutopilot = true)
    }
    @Test fun `only enabled virtual supported sessions can be conducted`() {
        val s = session()
        assertEquals(BotConduction.Status.READY, BotConduction.status(s))
        assertEquals(BotConduction.Status.DISABLED, BotConduction.status(s.copy(botAutopilot = false)))
        assertEquals(BotConduction.Status.DISABLED, BotConduction.status(s.copy(state = s.state.copy(virtualBot = null))))
        assertEquals(BotConduction.Status.DISABLED, BotConduction.status(s.copy(state = s.state.copy(ruleset = "gemma-v1"))))
    }
    @Test fun `pause finish and confirmation stop the next proposal without changing cards`() {
        val s = session(); val before = Json.encodeToString(s.state)
        assertEquals(BotConduction.Status.PAUSED, BotConduction.status(s.copy(botAutopilotPaused = true)))
        assertEquals(BotConduction.Status.WAITING_CONFIRMATION, BotConduction.status(s.copy(pendingBotChoice = PendingBotChoice("legal", DecisionExplanation("legal", "ready")))))
        assertEquals(BotConduction.Status.FINISHED, BotConduction.status(s.copy(state = s.state.copy(result = GameResult(PlayerId.BOT, "done")))))
        assertEquals(before, Json.encodeToString(s.state))
    }
    @Test fun `human turn hidden hand and unsupported effect are never automated`() {
        val s = session()
        assertEquals(BotConduction.Status.HUMAN_TURN, BotConduction.status(s.copy(state = s.state.copy(turn = s.state.turn.copy(actor = PlayerId.HUMAN)))))
        assertEquals(BotConduction.Status.INPUT_REQUIRED, BotConduction.status(s.copy(state = s.state.copy(humanHandCountKnown = false))))
        assertEquals(BotConduction.Status.INPUT_REQUIRED, BotConduction.status(s.copy(state = s.state.copy(pendingManualEffect = "unknown"))))
    }
    @Test fun `coins and checkup require external input instead of an invented result`() {
        val s = session()
        assertEquals(BotConduction.Status.INPUT_REQUIRED, BotConduction.status(s.copy(state = s.state.copy(effects = listOf(EffectStep("coin", PlayerId.BOT, 3))))))
        assertEquals(BotConduction.Status.INPUT_REQUIRED, BotConduction.status(s.copy(state = s.state.copy(betweenTurns = true, checkupPending = true))))
        assertEquals(BotConduction.Status.HUMAN_TURN, BotConduction.status(s.copy(state = s.state.copy(effects = listOf(EffectStep("draw", PlayerId.HUMAN, 2))))))
    }
    @Test fun `bot promotions and virtual draws can proceed while human choices cannot`() {
        val s = session()
        assertEquals(BotConduction.Status.READY, BotConduction.status(s.copy(state = s.state.copy(turn = s.state.turn.copy(drawPending = true)))))
        val b = s.state.bot
        val promotion = s.copy(state = s.state.copy(bot = b.copy(active = null, bench = listOf(b.active!!)), betweenTurns = true))
        assertEquals(BotConduction.Status.READY, BotConduction.status(promotion))
        assertEquals(BotConduction.Status.READY, BotConduction.status(s.copy(state = s.state.copy(effects = listOf(EffectStep("search", PlayerId.BOT, filter = "pokemon"))))))
    }
    @Test fun `settings survive persistence and old sessions default to manual conduction`() {
        val s = session().copy(botAutopilotPaused = true)
        assertEquals(s, Json.decodeFromString<TrainingSession>(Json.encodeToString(s)))
        val root = Json.parseToJsonElement(Json.encodeToString(s)).jsonObject
        val old = Json.decodeFromString<TrainingSession>(JsonObject(root - "botAutopilot" - "botAutopilotPaused").toString())
        assertFalse(old.botAutopilot); assertFalse(old.botAutopilotPaused)
    }
    @Test fun `new virtual presentation settings are optional in old saved sessions`() {
        val fresh = session().copy(botVirtual = true, botTurnNarration = listOf("BOT jogou Item Ultra Bola."), botStepByStep = true)
        assertEquals(fresh, Json.decodeFromString<TrainingSession>(Json.encodeToString(fresh)))
        val root = Json.parseToJsonElement(Json.encodeToString(fresh)).jsonObject
        val old = Json.decodeFromString<TrainingSession>(JsonObject(root - "botTurnNarration" - "botStepByStep" - "botVoiceNarration").toString())
        assertTrue(old.botTurnNarration.isEmpty())
        assertFalse(old.botStepByStep)
        assertEquals(fresh.state, old.state)
    }
    @Test fun `attack choices continue before checkup while coins and human choices still wait`() {
        val s = session()
        for (kind in listOf("rocket-erasure", "rocket-return", "counters", "attach-discard")) {
            val pending = s.copy(state = s.state.copy(betweenTurns = true, checkupPending = true,
                effects = listOf(EffectStep(kind, PlayerId.BOT))))
            assertEquals(kind, BotConduction.Status.READY, BotConduction.status(pending))
            assertEquals(BotConduction.Status.INPUT_REQUIRED, BotConduction.status(pending.copy(state = pending.state.copy(effects = emptyList()))))
            assertEquals(BotConduction.Status.HUMAN_TURN, BotConduction.status(pending.copy(state = pending.state.copy(effects = listOf(EffectStep(kind, PlayerId.HUMAN))))))
        }
        val coin = s.copy(state = s.state.copy(betweenTurns = true, checkupPending = true, effects = listOf(EffectStep("coin", PlayerId.BOT))))
        assertEquals(BotConduction.Status.INPUT_REQUIRED, BotConduction.status(coin))
    }
}
