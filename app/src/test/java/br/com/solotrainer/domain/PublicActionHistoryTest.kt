package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class PublicActionHistoryTest {
    private val secret = CardId("PRIVATE", "999")
    private fun state() = GameState("public-history", PlayerBoard(handCount = 6), PlayerBoard(),
        emptyList(), TurnState(3, PlayerId.BOT), humanHandCountKnown = true)
    @Test fun `draw and private peek history contain counts but no hidden card identities`() {
        val before = state()
        val after = before.copy(botPrivateHand = listOf(secret))
        val draw = PublicActionHistory.describe(before, after, GameAction.RecordDraw(secret), LiveCardLookup)
        assertTrue(draw.contains("0 → 1"))
        assertFalse(draw.contains(secret.setCode))
        val peek = PublicActionHistory.describe(before.copy(effects = listOf(EffectStep("pick-top", PlayerId.BOT))), after,
            GameAction.ResolveEffect(secret), LiveCardLookup)
        assertFalse(peek.contains(secret.setCode))
        assertFalse(peek.contains(secret.number))
    }
    @Test fun `public history names discarded cards attachments damage and positions`() {
        val active = PokemonInPlay("active", CardId("MEG","76"), 0, energies = listOf(AttachedEnergy("energy", CardId("MEE","14"))))
        val target = PokemonInPlay("bench", CardId("MEG","75"), 0)
        val before = state().copy(bot = PlayerBoard(active, listOf(target)))
        val after = before.copy(bot = before.bot.swapActiveWithBench(target.instanceId, active.copy(energies = emptyList())).copy(discard = listOf(CardId("MEE","14"))))
        val text = PublicActionHistory.describe(before, after, GameAction.Retreat("bench", listOf("energy")), LiveCardLookup)
        assertTrue(text.contains("Riolu"))
        assertTrue(text.contains("Solrock"))
        assertTrue(text.contains("Ativo → Banco 1"))
        assertTrue(text.contains("Descarte de BOT"))
        assertFalse(text.contains("PRIVATE"))
    }
}
