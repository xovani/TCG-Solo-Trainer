package br.com.solotrainer.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],qualifiers="w800dp-h360dp-land")
class MatchWorkspaceLayoutTest {
    @get:Rule val ui=createComposeRule()
    private var actions=0
    private var ends=0
    private fun show(font:Float=1f,canFinish:Boolean=true) {
        ui.setContent {
            val density=LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density,font)) {
                TrainerTheme {
                    MatchWorkspaceFrame(
                        header={short->MatchWorkspaceHeader(short,"Turno 2 · Sua vez · Competitivo",{})},
                        table={Box(Modifier.fillMaxSize().testTag("test-board")){Text("Mesa e cartas")}},
                        controls={short->MatchTurnControls(short,false,true,canFinish,{actions++},{},{},{ends++})})
                }
            }
        }
    }
    private fun checkBounds() {
        val table=ui.onNodeWithTag("match-table-viewport").fetchSemanticsNode().boundsInRoot
        val bar=ui.onNodeWithTag("match-fixed-controls").fetchSemanticsNode().boundsInRoot
        val root=ui.onNodeWithTag("match-workspace").fetchSemanticsNode().boundsInRoot
        assertTrue("Table must end above controls: $table / $bar",table.bottom<=bar.top+1)
        assertTrue("Table must keep most of screen: $table / $root",table.height>root.height*.5f)
        ui.onNodeWithTag("pinned-actions").assertIsDisplayed()
        ui.onNodeWithTag("pinned-end-turn").assertIsDisplayed()
    }
    @Test fun shortLandscapeKeepsTableAboveOneRowAndButtonsWork() {
        show();checkBounds()
        ui.onNodeWithTag("compact-match-controls").assertExists()
        ui.onNodeWithTag("pinned-actions").performClick()
        ui.onNodeWithTag("pinned-end-turn").performClick()
        ui.runOnIdle{assertEquals(1,actions);assertEquals(1,ends)}
    }
    @Test fun largerFontsKeepTableSpaceAndDisabledEndTurnCannotFire() {
        show(1.6f,false);checkBounds()
        ui.onNodeWithTag("pinned-end-turn").assertIsNotEnabled().performClick()
        ui.runOnIdle{assertEquals(0,ends)}
        ui.onNodeWithText("Mais").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Mesa",substring=false).performScrollTo().assertIsDisplayed()
    }
    @Test @Config(qualifiers="w360dp-h740dp-port") fun phonePortraitKeepsOneRowControlsWithoutCoveringTable() {
        show();checkBounds()
        ui.onNodeWithTag("compact-match-controls").assertExists()
        ui.onNodeWithText("Mais").performScrollTo().assertIsDisplayed()
    }
    @Test @Config(qualifiers="sw800dp-w1280dp-h800dp-land") fun tabletKeepsItsExistingTwoRowControls() {
        show(); checkBounds()
        ui.onNodeWithTag("compact-match-controls").assertDoesNotExist()
        ui.onNodeWithText("Mais").assertIsDisplayed()
    }
}
