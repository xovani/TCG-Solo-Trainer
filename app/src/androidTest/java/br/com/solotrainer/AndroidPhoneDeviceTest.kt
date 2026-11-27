package br.com.solotrainer

import android.content.res.Configuration
import android.graphics.Bitmap
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.domain.*
import br.com.solotrainer.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Direct, synthetic board composition: never opens or changes the user's Room/preferences. */
@RunWith(AndroidJUnit4::class)
class AndroidPhoneDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun state(): GameState {
        val card = CardId("TWM", "128")
        fun board(prefix: String) = PlayerBoard(PokemonInPlay(prefix, CardId("TWM", "130"), 0),
            List(5) { PokemonInPlay("$prefix-$it", card, 0) }, handCount = 6, knownDeckCount = 42)
        return GameState("isolated-phone-layout", board("human"), board("bot"), emptyList(),
            TurnState(3, PlayerId.HUMAN, drawPending = false), ruleset = CardCatalog.REAL_RULESET)
    }
    private fun show(font: Float = 1f, tablet: Boolean = false) {
        ui.setContent {
            val config = Configuration(LocalConfiguration.current).apply { if (tablet) { smallestScreenWidthDp = 800; screenWidthDp = 1280; screenHeightDp = 800 } }
            val density = LocalDensity.current
            CompositionLocalProvider(LocalConfiguration provides config, LocalDensity provides Density(density.density, font)) {
                TrainerTheme {
                    MatchWorkspaceFrame(header = { MatchWorkspaceHeader(it, "Turno 3 · Sua vez · Intermediário", {}) },
                        table = { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { CompactBattleTable(state()) {} } },
                        controls = { MatchTurnControls(it, false, true, true, {}, {}, {}, {}) })
                }
            }
        }
        ui.waitForIdle()
    }
    private fun bounds() {
        val table = ui.onNodeWithTag("match-table-viewport").fetchSemanticsNode().boundsInRoot
        val controls = ui.onNodeWithTag("match-fixed-controls").fetchSemanticsNode().boundsInRoot
        val root = ui.onNodeWithTag("match-workspace").fetchSemanticsNode().boundsInRoot
        assertTrue("Footer overlaps table", table.bottom <= controls.top + 1)
        assertTrue("Table lost most of its viewport", table.height > root.height * .5f)
        ui.onNodeWithTag("pinned-actions").assertIsDisplayed()
        ui.onNodeWithTag("pinned-end-turn").assertIsDisplayed()
    }
    @Test fun phoneBoardAndControlsNeverOverlap() {
        show(); bounds()
        ui.onNodeWithTag("phone-battle-table").assertExists()
        ui.onNodeWithTag("tablet-trainer-rail").assertDoesNotExist()
        val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        if (landscape) {
            ui.onNodeWithTag("phone-boards-landscape").assertIsDisplayed()
            val bot = ui.onNodeWithTag("phone-board-BOT").fetchSemanticsNode().boundsInRoot
            val human = ui.onNodeWithTag("phone-board-HUMAN").fetchSemanticsNode().boundsInRoot
            val viewport = ui.onNodeWithTag("match-table-viewport").fetchSemanticsNode().boundsInRoot
            assertTrue("Boards must be side by side", bot.right <= human.left + 1)
            val humanNode = ui.onNodeWithTag("phone-board-HUMAN").fetchSemanticsNode()
            assertTrue("Both boards must fit above controls", humanNode.positionInRoot.y + humanNode.size.height <= viewport.bottom + 1)
        }
        val path = File(context.cacheDir, "phone-layout-${if (landscape) "landscape" else "portrait"}.png")
        path.outputStream().use { ui.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
    @Test fun largerFontsKeepControlsReachable() { show(1.5f); bounds(); ui.onNodeWithText("Mais").performScrollTo().assertIsDisplayed() }
    @Test fun tabletKeepsExistingRightRail() {
        show(tablet = true)
        ui.onNodeWithTag("tablet-trainer-rail").assertExists()
        ui.onNodeWithTag("phone-battle-table").assertDoesNotExist()
    }
    @Test fun cienteStopsNarrationAndRestoresMusic() {
        ui.setContent {
            var visible by remember { mutableStateOf(true) }
            TrainerTheme {
                Column {
                    if (visible) BotTurnNarrator(List(30) { "O Pokémon está preparado para o próximo turno." }.joinToString(" "), true, {}, compact = true)
                    androidx.compose.material3.Button(onClick = { visible = false }) { androidx.compose.material3.Text("Ciente") }
                }
            }
        }
        ui.waitUntil(45_000) { MusicDucking.voiceIsSpeaking }
        ui.onNodeWithText("Ciente").performClick()
        ui.waitUntil(5_000) { !MusicDucking.voiceIsSpeaking }
        ui.onNodeWithText("Ouvir").assertDoesNotExist()
    }
    @Test fun configuredSystemVoiceSynthesizesPortuguese() {
        val initialized = CountDownLatch(1)
        val finished = CountDownLatch(1)
        var initResult = TextToSpeech.ERROR
        var result = "pending"
        lateinit var engine: TextToSpeech
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            engine = createSystemSpeech(context) { status -> initResult = status; initialized.countDown() }
        }
        val output = File(context.cacheDir, "system-voice-test.wav")
        try {
            assertTrue("System TTS initialization timed out", initialized.await(45, TimeUnit.SECONDS))
            assertEquals(TextToSpeech.SUCCESS, initResult)
            assertEquals(Settings.Secure.getString(context.contentResolver, "tts_default_synth"), engine.defaultEngine)
            assertTrue("Default engine not visible", engine.engines.any { it.name == engine.defaultEngine })
            assertTrue("Portuguese unavailable in default engine", prepareSystemSpeech(engine))
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) { result = "done"; finished.countDown() }
                @Deprecated("Android old callback") override fun onError(id: String?) { result = "error"; finished.countDown() }
            })
            assertEquals(TextToSpeech.SUCCESS, engine.synthesizeToFile("Sua vez. O Pokémon recebeu duzentos pontos de dano.", null, output, "isolated-system-test"))
            assertTrue("System TTS synthesis timed out", finished.await(60, TimeUnit.SECONDS))
            assertEquals("done", result)
            assertTrue("System voice produced no audio", output.length() > 44)
        } finally { engine.stop(); engine.shutdown() }
    }
}
