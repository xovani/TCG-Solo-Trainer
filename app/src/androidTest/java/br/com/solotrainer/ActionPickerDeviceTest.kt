package br.com.solotrainer

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import br.com.solotrainer.domain.*
import br.com.solotrainer.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Component tests do not touch the user's database or start speech recording. */
@RunWith(AndroidJUnit4::class)
class ActionPickerDeviceTest {
    @get:Rule val ui = createComposeRule()
    private fun state() = GameState("picker", PlayerBoard(), PlayerBoard(), emptyList(),
        TurnState(3, PlayerId.HUMAN, drawPending = false))
    private val actions = listOf(LegalAction("poffin", GameAction.EndTurn, "Use Poffin de Colega"),
        LegalAction("ball", GameAction.EndTurn, "Use Ultra Bola"))
    @Test fun energyChoicesShowPokemonNameAndDistinctSlotsWithoutPlayerWord() {
        val energy = CardId("MEE", "13")
        val dreepy = CardId("TWM", "128")
        val current = state().copy(human = PlayerBoard(bench = listOf(PokemonInPlay("one", dreepy, 0), PokemonInPlay("two", dreepy, 0))))
        val choices = listOf("one", "two").map { LegalAction(it, GameAction.ReportEnergy(it, energy), "Ligar Energia") }
        var confirmed: String? = null
        ui.setContent { TrainerTheme { CompositionLocalProvider(LocalCardNames provides { if (it == energy) "Energia Psíquica" else "Dreepy" }) {
            Column { MatchActionPicker(current, choices, false) { confirmed = it.id } }
        } } }
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithText("Ligar Energia Psíquica • Dreepy • Banco 1").assertExists()
        ui.onNodeWithText("Ligar Energia Psíquica • Dreepy • Banco 2").assertExists()
        ui.onNodeWithTag("choice-option:two").performClick()
        ui.runOnIdle { assertNull(confirmed) }
        ui.onNodeWithTag("action-confirm").performClick()
        ui.runOnIdle { assertEquals("two", confirmed) }
    }
    @Test fun confirmationIsAboveLongCardDetailsAndReconHasNoRepeatedOutsideParagraph() {
        val card = CardId("TWM", "129")
        val current = state().copy(human = PlayerBoard(active = PokemonInPlay("drakloak", card, 0)))
        val choice = LegalAction("recon", GameAction.UseAbility("drakloak"), "Use Ordem de Reconhecimento de Drakloak.")
        val details = "Habilidade: Ordem de Reconhecimento. Olhe duas cartas do topo, coloque uma na mão e a outra no fundo.\n".repeat(20)
        var confirmations = 0
        ui.setContent { TrainerTheme { CompositionLocalProvider(LocalCardDetails provides { listOf(details) }) {
            Column(Modifier.verticalScroll(rememberScrollState())) { MatchActionPicker(current, listOf(choice), false) { confirmations++ } }
        } } }
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithTag("choice-option:recon").performClick()
        ui.onNodeWithTag("action-confirm").assertIsDisplayed()
        ui.onNodeWithTag("action-cancel").assertIsDisplayed()
        val selection = ui.onNodeWithTag("choice-open").fetchSemanticsNode().boundsInRoot
        val confirm = ui.onNodeWithTag("action-confirm").fetchSemanticsNode().boundsInRoot
        val effect = ui.onNodeWithText("Efeito e detalhes da seleção").fetchSemanticsNode().boundsInRoot
        assertTrue(confirm.top >= selection.bottom)
        assertTrue(confirm.bottom <= effect.top)
        ui.onNodeWithText("Olhe até 2 cartas do topo, coloque uma na mão e a outra no fundo. Execute o movimento físico e confirme uma vez; não informe as identidades privadas.").assertDoesNotExist()
        ui.runOnIdle { assertEquals(0, confirmations) }
        ui.onNodeWithTag("action-confirm").performClick()
        ui.runOnIdle { assertEquals(1, confirmations) }
    }
    @Test fun choosingFromSearchRequiresDirectConfirmationAndCancellationDoesNotExecute() {
        var reviewed: String? = null
        ui.setContent { MaterialTheme { Column { MatchActionPicker(state(), actions, false) { reviewed = it.id } } } }
        ui.onNodeWithTag("choice-query").performTextInput("usei poffin de colega")
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithTag("choice-option:ball").assertDoesNotExist()
        ui.onNodeWithTag("choice-option:poffin").performClick()
        ui.runOnIdle { assertNull(reviewed) }
        ui.onNodeWithTag("action-cancel").performClick()
        ui.runOnIdle { assertNull(reviewed) }
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithTag("choice-option:poffin").performClick()
        ui.onNodeWithTag("action-confirm").performClick()
        ui.runOnIdle { assertEquals("poffin", reviewed) }
    }
    @Test fun changingQueryClearsPreviousSelectionAndRequiresAnotherChoice() {
        ui.setContent { MaterialTheme { Column { MatchActionPicker(state(), actions, false) {} } } }
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithTag("choice-option:poffin").performClick()
        ui.onNodeWithTag("action-confirm").assertIsEnabled()
        ui.onNodeWithTag("choice-query").performTextInput("ultra bola")
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
    }
    @Test fun stateChangeInvalidatesSelection() {
        val current = mutableStateOf(state())
        ui.setContent { MaterialTheme { Column { MatchActionPicker(current.value, actions, false) {} } } }
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithTag("choice-option:poffin").performClick()
        ui.runOnIdle { current.value = current.value.copy(turn = current.value.turn.copy(number = 4)) }
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
    }
    @Test fun voiceOptionsExplainLocalAndSystemServiceWithoutStartingMicrophone() {
        ui.setContent { MaterialTheme { Column { MatchActionPicker(state(), actions, false) {} } } }
        ui.onNodeWithText("Opções de voz").performClick()
        ui.onNodeWithText("O serviço do sistema pode usar internet", substring = true).assertExists()
        ui.onNodeWithText("Cancelar").performClick()
        ui.onNodeWithTag("choice-query").assertIsEnabled()
    }
    @Test fun emptyChoicesAndBusyStateCannotBeConfirmed() {
        ui.setContent { MaterialTheme { Column { MatchActionPicker(state(), emptyList(), true) {} } } }
        ui.onNodeWithTag("choice-open").assertIsNotEnabled()
        ui.onNodeWithTag("action-confirm").assertDoesNotExist()
    }
    @Test fun confusedAttackRequiresCoinInTheSamePanelAndPassesResultToEngine() {
        val current = state().copy(human = PlayerBoard(PokemonInPlay("active", CardId("MEG", "76"), 0,
            conditions = setOf(SpecialCondition.CONFUSED))))
        val attack = LegalAction("attack", GameAction.Attack("active", "test"), "Ataque físico")
        var confirmed: LegalAction? = null
        ui.setContent { MaterialTheme { Column { MatchActionPicker(current, listOf(attack), false) { confirmed = it } } } }
        ui.onNodeWithTag("choice-open").performClick()
        ui.onNodeWithTag("choice-option:attack").performClick()
        ui.onNodeWithTag("action-confirm").assertIsNotEnabled()
        ui.onNodeWithText("Cara").performClick()
        ui.onNodeWithTag("action-confirm").performClick()
        ui.runOnIdle { assertEquals(true, (confirmed?.action as? GameAction.Attack)?.confusionHeads) }
    }
}
