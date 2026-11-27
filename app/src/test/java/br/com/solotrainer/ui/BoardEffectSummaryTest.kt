package br.com.solotrainer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class BoardEffectSummaryTest {
    @Test fun `stadium description prefers local card text and has honest offline fallback`() {
        val empty = GameState("stadium", PlayerBoard(), PlayerBoard(), emptyList(), TurnState())
        assertNull(stadiumEffectDescription(empty, emptyList()))
        val factory = empty.copy(stadium = StadiumCard(CardId("DRI", "173"), PlayerId.BOT))
        assertTrue(stadiumEffectDescription(factory, emptyList())!!.contains("Apoiador da Equipe Rocket"))
        val reference = "Efeito: Texto de referência local do Estádio."
        assertEquals(reference, stadiumEffectDescription(factory, listOf("Treinador: Estádio", reference)))
        val unknown = factory.copy(stadium = StadiumCard(CardId("UNKNOWN", "999"), PlayerId.HUMAN))
        assertTrue(stadiumEffectDescription(unknown, emptyList())!!.contains("indisponível"))
        assertEquals(factory, factory.copy())
    }
    @get:Rule val ui = createComposeRule()
    private val articuno = PokemonInPlay("articuno", CardId("DRI","51"), 0)
    private val mewtwo = PokemonInPlay("mewtwo", CardId("DRI","81"), 0)
    private fun state(board: PlayerBoard) = GameState("effects", PlayerBoard(), board, emptyList(), TurnState(3), ruleset = CardCatalog.REAL_RULESET)
    @Test fun `protection appears in annexes even with no attachments or special conditions`() {
        val state = state(PlayerBoard(active = articuno, bench = listOf(mewtwo)))
        ui.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { PhysicalTablePanel(PlayerId.BOT, state) } } }
        ui.onNodeWithText("Anexos e condições • BOT").performScrollTo().performClick()
        ui.onNodeWithText("Efeitos em vigor").performScrollTo().assertExists()
        ui.onNodeWithText("Não impede o dano dos ataques.", substring = true).assertExists()
        assertTrue(boardEffectSummary(state, PlayerId.BOT, CardCatalog::label).single().contains("Team Rocket's Mewtwo ex"))
    }
    @Test fun `protection follows Articuno presence and position without claiming damage immunity`() {
        val withBench = state(PlayerBoard(active = mewtwo, bench = listOf(articuno)))
        assertTrue(boardEffectSummary(withBench, PlayerId.BOT, CardCatalog::label).any { it.contains("Banco 1") && it.contains("protege") })
        val without = state(PlayerBoard(active = mewtwo))
        assertTrue(boardEffectSummary(without, PlayerId.BOT, CardCatalog::label).none { it.contains("protege") })
    }
    @Test fun `Genesect needs tool and abilities suppressed by Watchtower are not announced active`() {
        val genesect = PokemonInPlay("genesect", CardId("SFA","40"), 0)
        val before = state(PlayerBoard(active = mewtwo)).copy(human = PlayerBoard(active = genesect))
        assertTrue(boardEffectSummary(before, PlayerId.BOT, CardCatalog::label).none { it.contains("ACE SPEC") })
        val attached = before.copy(human = PlayerBoard(active = genesect.copy(tool = CardId("ASC","181"))))
        assertTrue(boardEffectSummary(attached, PlayerId.BOT, CardCatalog::label).any { it.contains("ACE SPEC") })
        val urs = PokemonInPlay("urs", CardId("TWM","141"),0)
        val blocked = state(PlayerBoard(active = urs)).copy(stadium = StadiumCard(CardId("DRI","180"), PlayerId.BOT))
        assertTrue(boardEffectSummary(blocked, PlayerId.BOT, CardCatalog::label).any { it.contains("desativadas") })
        assertTrue(boardEffectSummary(blocked, PlayerId.BOT, CardCatalog::label).none { it.contains("Lua Sangrenta") })
    }
}
