package br.com.solotrainer.ui

import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Test

class ActionLabelsTest {
    @Test fun `energy choices name the pokemon and slot without player label or repeated names`() {
        val energy = CardId("MEE", "13")
        val dreepy = CardId("TWM", "128")
        val active = PokemonInPlay("active", dreepy, 0)
        val board = PlayerBoard(active, listOf(active.copy(instanceId = "one"), active.copy(instanceId = "two")))
        val state = GameState("targets", board, board.copy(active = active.copy(instanceId = "bot"), bench = emptyList()), listOf(energy), TurnState())
        val name: (CardId) -> String = { if (it == energy) "Energia Psíquica" else "Dreepy" }
        assertEquals("Ligar Energia Psíquica • Dreepy • Banco 1", actionChoiceLabel(state, GameAction.ReportEnergy("one", energy), name, { it }))
        assertEquals("Ligar Energia Psíquica • Dreepy • Banco 2", actionChoiceLabel(state, GameAction.ReportEnergy("two", energy), name, { it }))
        assertEquals("Ligar Energia Psíquica • Dreepy • Ativo", actionChoiceLabel(state, GameAction.AttachEnergy("0", "bot"), name, { it }))
        assertEquals("Ligar Energia • Dreepy • Ativo", actionChoiceLabel(state, GameAction.ReportAttachEnergy("active"), name, { it }))
        assertEquals("Recuar para Dreepy • Jogador • Banco 1", actionChoiceLabel(state, GameAction.Retreat("one"), name, { it }))
        assertEquals("Usar habilidade de Dreepy • Jogador • Ativo", actionChoiceLabel(state, GameAction.UseAbility("active"), name, { it }))
    }
    @Test fun `action choices start with verb and card without declaration prefix`() {
        val id = CardId("MEG", "76")
        val state = GameState("labels", PlayerBoard(), PlayerBoard(), listOf(id), TurnState())
        val examples = listOf(
            GameAction.ReportPlayBasic(id) to "Jogar Riolu no Banco",
            GameAction.PlayTrainer(id) to "Jogar Riolu",
            GameAction.Evolve("pokemon", id) to "Evoluir para Riolu",
            GameAction.ReportEnergy("pokemon", id) to "Ligar Riolu",
            GameAction.AttachEnergy("0", "pokemon") to "Ligar Riolu",
            GameAction.ReportAttachEnergy("pokemon") to "Ligar Energia")
        examples.forEach { (action, expected) ->
            assertEquals(expected, shortActionLabel(state, action, { "Riolu" }, { it }))
        }
    }
}
