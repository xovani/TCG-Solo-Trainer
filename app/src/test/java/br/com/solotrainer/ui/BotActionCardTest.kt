package br.com.solotrainer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BotActionCardTest {
    @get:Rule val ui = createComposeRule()

    @Test fun instructionStaysVisibleAndStrategyIsOptional() {
        val effect = "Descarte duas cartas da mão; procure um Pokémon, coloque na mão e embaralhe."
        val reason = "Intermediário: preparar um atacante reserva."
        ui.setContent { MaterialTheme { BotActionCard("Jogue Ultra Bola. $effect", reason) } }
        ui.onNodeWithText("Jogue Ultra Bola.").assertIsDisplayed()
        ui.onNodeWithText(effect).assertIsDisplayed()
        ui.onNodeWithText(reason).assertDoesNotExist()
        ui.onNodeWithText("Por que esta jogada?").performClick()
        ui.onNodeWithText(reason).assertIsDisplayed()
        ui.onNodeWithText("Ocultar justificativa").performClick()
        ui.onNodeWithText(reason).assertDoesNotExist()
    }

    @Test fun savedAcknowledgementKeepsResultsAndOnlyHidesStrategy() {
        val (movement, reason) = botActionPresentation("Jogue Ultra Bola. Procure um Pokémon.\nIntermediário: preparar reserva.\nBusca concluída.")
        assertEquals("Jogue Ultra Bola. Procure um Pokémon.\nBusca concluída.", movement)
        assertEquals("Intermediário: preparar reserva.", reason)
        assertEquals("Compre uma carta." to null, botActionPresentation("Compre uma carta."))
    }
}
