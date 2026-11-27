package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class BotViewProjectorTest {
    @Test fun `decision view excludes free text that can contain private information`() {
        val state = GameState(
            id = "game", human = PlayerBoard(), bot = PlayerBoard(),
            botPrivateHand = listOf(CardId("BOT", "002")), turn = TurnState(),
            events = listOf(GameEvent("event", 1, 0, InformationOrigin.USER_REPORTED, "SEGREDO_DO_JOGADOR")),
            knownInformation = listOf(KnownInformation(InformationOrigin.UNKNOWN, "PREMIO_DESCONHECIDO")),
        )
        val projected = BotViewProjector.project(state)
        assertEquals(listOf(CardId("BOT", "002")), projected.botPrivateHand)
        assertFalse(projected.toString().contains("SEGREDO_DO_JOGADOR"))
        assertFalse(projected.toString().contains("PREMIO_DESCONHECIDO"))
        assertNull(projected.humanPublic.knownDeckCount)
    }

    @Test fun `keeps only public board and own private hand`() {
        val human = PlayerBoard(active = PokemonInPlay("active", CardId("ABC", "097"), 1, damage = 20))
        val state = GameState("game", human, PlayerBoard(), emptyList(), TurnState())
        assertEquals(human, BotViewProjector.project(state).humanPublic)
        assertEquals(emptyList<CardId>(), BotViewProjector.project(state).botPrivateHand)
    }
}
