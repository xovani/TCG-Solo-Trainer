package br.com.solotrainer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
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

/** Estados sintéticos imutáveis; não acessa banco ou preferências reais. */
@RunWith(AndroidJUnit4::class)
class TableTrainerCardsDeviceTest {
    @get:Rule val ui=createComposeRule()
    private val balloon=CardId("ASC","181")
    private val stadium=CardId("PFL","85")
    private val ultra=CardId("SVI","196")
    private fun fixture()=GameState("trainer-cards-ui",PlayerBoard(),PlayerBoard(
        PokemonInPlay("active",CardId("TWM","130"),0,tool=balloon),
        listOf(PokemonInPlay("bench",CardId("TWM","128"),0)),knownDeckCount=49,handCount=0,discard=listOf(ultra)),emptyList(),
        TurnState(4,PlayerId.BOT),stadium=StadiumCard(stadium,PlayerId.BOT),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true,
        botDecisionHistory=listOf(BotDecisionRecord(4,"trainer",ultra)))
    private fun name(id:CardId)=when(id){balloon->"Balão de Ar";stadium->"Jaula de Batalha";ultra->"Ultra Bola";CardId("TWM","130")->"Dragapult ex";else->"Dreepy"}
    private fun show(current:State<GameState>) {
        ui.setContent { TrainerTheme { CompositionLocalProvider(LocalCardNames provides ::name) {
            Column(Modifier.verticalScroll(rememberScrollState())){PhysicalTablePanel(PlayerId.BOT,current.value)}
        } } }
    }
    private fun tapImage(description: String) {
        ui.waitUntil(20_000){ui.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithContentDescription(description).performScrollTo().performClick()
    }
    @Test fun stadiumPersistsAcrossTurnsAndDisappearsOnlyWhenRemovedOrReplaced() {
        val s=mutableStateOf(fixture());show(s)
        ui.onNodeWithTag("table-stadium").assertExists()
        tapImage("Imagem de Jaula de Batalha. Toque para ampliar.")
        ui.onNodeWithContentDescription("Carta Jaula de Batalha em português").assertExists()
        ui.onNodeWithText("Fechar").performClick()
        ui.runOnIdle{s.value=s.value.copy(turn=TurnState(5,PlayerId.HUMAN))}
        ui.onNodeWithTag("table-stadium").assertExists()
        ui.runOnIdle{s.value=s.value.copy(stadium=StadiumCard(CardId("MEG","127"),PlayerId.BOT))}
        ui.onNodeWithText("Jaula de Batalha",useUnmergedTree=true).assertDoesNotExist()
        ui.runOnIdle{s.value=s.value.copy(stadium=null)}
        ui.onNodeWithTag("table-stadium").assertDoesNotExist()
    }
    @Test fun toolFollowsPokemonBetweenActiveAndBenchAndDisappearsWhenDetached() {
        val s=mutableStateOf(fixture());show(s)
        ui.onNodeWithTag("table-tool-active").assertExists()
        tapImage("Imagem de Balão de Ar. Toque para ampliar.")
        ui.onNodeWithContentDescription("Carta Balão de Ar em português").assertExists()
        ui.onNodeWithText("Fechar").performClick()
        ui.runOnIdle{s.value=s.value.copy(bot=s.value.bot.swapActiveWithBench("bench"))}
        ui.onNodeWithTag("table-tool-active").assertExists()
        ui.onNodeWithTag("table-tool-active").assertContentDescriptionEquals("Ferramenta de Dragapult ex (Banco 1): Balão de Ar")
        ui.runOnIdle{s.value=s.value.copy(bot=s.value.bot.copy(bench=s.value.bot.bench.map{it.copy(tool=null)}))}
        ui.onNodeWithTag("table-tool-active").assertDoesNotExist()
    }
    @Test fun botItemsStayVisibleWhileResolvingAndClearAtNextTurn() {
        val s=mutableStateOf(fixture().copy(effects=listOf(EffectStep("discard",PlayerId.BOT,2))));show(s)
        ui.onNodeWithTag("table-item-BOT-SVI:196").assertExists()
        tapImage("Imagem de Ultra Bola. Toque para ampliar.")
        ui.onNodeWithContentDescription("Carta Ultra Bola em português").assertExists()
        ui.onNodeWithText("Fechar").performClick()
        ui.runOnIdle{s.value=s.value.copy(effects=emptyList())}
        ui.onNodeWithTag("table-item-BOT-SVI:196").assertExists()
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        File(context.cacheDir,"0204-trainer-cards.png").outputStream().use{ui.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)}
        ui.runOnIdle{s.value=s.value.copy(turn=TurnState(5,PlayerId.HUMAN))}
        ui.onNodeWithTag("table-item-BOT-SVI:196").assertDoesNotExist()
        ui.onNodeWithTag("table-stadium").assertExists()
    }
}
