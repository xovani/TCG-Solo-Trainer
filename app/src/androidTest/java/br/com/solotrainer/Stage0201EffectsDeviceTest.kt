package br.com.solotrainer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.domain.*
import br.com.solotrainer.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Immutable synthetic field only. No database, preferences or real match access. */
@RunWith(AndroidJUnit4::class)
class Stage0201EffectsDeviceTest {
    @get:Rule val ui = createComposeRule()
    private fun board() = GameState("device-effects-isolated", PlayerBoard(), PlayerBoard(
        active = PokemonInPlay("articuno", CardId("DRI","51"), 0),
        bench = listOf(PokemonInPlay("mewtwo", CardId("DRI","81"), 0))),
        emptyList(), TurnState(3), ruleset = CardCatalog.REAL_RULESET)

    @Test fun stadiumDescriptionAppearsEvenWithoutPokemonAttachmentsOrContinuousTargets() {
        val current = board().copy(bot = PlayerBoard(), stadium = StadiumCard(CardId("DRI", "173"), PlayerId.HUMAN))
        ui.setContent { TrainerTheme { Column(Modifier.verticalScroll(rememberScrollState())) { PhysicalTablePanel(PlayerId.BOT, current) } } }
        ui.onNodeWithText("Anexos e condições • BOT").performScrollTo().performClick()
        ui.onNodeWithText("Estádio em jogo: Team Rocket's Factory").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Após jogar um Apoiador da Equipe Rocket", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun protectionPanelOpensWithoutAttachmentsAndStatesDamageIsNotPrevented() {
        ui.setContent { TrainerTheme { Column(Modifier.verticalScroll(rememberScrollState())) { PhysicalTablePanel(PlayerId.BOT, board()) } } }
        ui.onNodeWithText("Anexos e condições • BOT").performScrollTo().performClick()
        ui.onNodeWithText("Efeitos em vigor").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Não impede o dano dos ataques.", substring = true).performScrollTo().assertIsDisplayed()
        val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "stage0201-evidence").also { it.mkdirs() }
        File(folder, "articuno-protection.png").outputStream().use { ui.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun strategicExplanationStartsCollapsedAndEffectStaysVisible() {
        ui.setContent { TrainerTheme { BotActionCard("Jogue Ultra Bola. Descarte duas cartas e procure um Pokémon.", "Intermediário: preparar reserva.") } }
        ui.onNodeWithText("Jogue Ultra Bola.").assertIsDisplayed()
        ui.onNodeWithText("Descarte duas cartas e procure um Pokémon.").assertIsDisplayed()
        ui.onNodeWithText("Intermediário: preparar reserva.").assertDoesNotExist()
        ui.onNodeWithText("Por que esta jogada?").performClick()
        ui.onNodeWithText("Intermediário: preparar reserva.").assertIsDisplayed()
    }

    @Test fun selectedBenchSlotAndShortActionLabelArePreserved() {
        val initial = board().bot
        val next = initial.swapActiveWithBench("mewtwo")
        assertEquals("mewtwo", next.active!!.instanceId)
        assertEquals("articuno", next.bench.single().instanceId)
        assertEquals("Jogar Ultra Bola", shortActionLabel(board(), GameAction.PlayTrainer(CardId("SVI","196")), { "Ultra Bola" }, { it }))
    }
}
