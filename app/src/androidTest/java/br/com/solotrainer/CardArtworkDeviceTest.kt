package br.com.solotrainer

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.CardArtworkRepository
import br.com.solotrainer.domain.*
import br.com.solotrainer.ui.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Apenas assets públicos e mesa sintética; não lê nem modifica partidas, banco ou preferências. */
@RunWith(AndroidJUnit4::class)
class CardArtworkDeviceTest {
    @get:Rule val ui=createComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun everyBundledPrintingDecodesOfflineInNativeAndroid()=runBlocking {
        val library=DeckLibrary.load{context.assets.open(it).bufferedReader().use{it.readText()}}
        val repo=CardArtworkRepository.get(context)
        assertEquals(230,library.references.size)
        for(ref in library.references) {
            val bitmap=repo.load(ref.id,null,140)
            assertNotNull(catalogKey(ref.id),bitmap)
            assertTrue(catalogKey(ref.id),bitmap!!.height>bitmap.width)
        }
    }
    @Test fun activeAndBenchImagesOpenZoomAndReturnToTable() {
        val active=CardId("TWM","130");val bench=CardId("TWM","128")
        val state=GameState("isolated-artwork",PlayerBoard(PokemonInPlay("a",active,0),listOf(PokemonInPlay("b",bench,0)),knownDeckCount=52,handCount=0),
            PlayerBoard(PokemonInPlay("c",CardId("MEG","77"),0),knownDeckCount=53,handCount=0),emptyList(),TurnState(3,PlayerId.HUMAN),ruleset=CardCatalog.REAL_RULESET,humanHandCountKnown=true)
        ui.setContent { TrainerTheme { CompositionLocalProvider(LocalCardNames provides {if(it==active)"Dragapult ex" else "Dreepy"}) {
            Column(Modifier.verticalScroll(rememberScrollState())) {PhysicalTablePanel(PlayerId.HUMAN,state)}
        } } }
        val description="Imagem de Dragapult ex. Toque para ampliar."
        ui.waitUntil(20_000){ui.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithContentDescription(description).assertExists()
        ui.onNodeWithContentDescription("Imagem de Dreepy. Toque para ampliar.").assertExists()
        File(context.cacheDir,"0203-images-table.png").outputStream().use{ui.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG,100,it)}
        ui.onNodeWithContentDescription(description).performClick()
        ui.onNodeWithContentDescription("Carta Dragapult ex em português").assertExists()
        ui.onNodeWithText("Fechar").performClick()
        ui.onNodeWithContentDescription(description).assertExists()
    }
}
