package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class PhysicalTurnChangesTest {
    private val riolu = CardId("MEG", "76")
    @Test fun damageAndStatusesArePublicReminders() {
        val original = PokemonInPlay("human-a", riolu, 1, damage = 0)
        val before = PlayerBoard(active = original)
        val after = before.copy(active = original.copy(damage = 60, conditions = setOf(SpecialCondition.POISONED)))
        val lines = PhysicalTurnChanges.summarize(before, after) { "Riolu" }
        assertTrue(lines.any { "60 de dano" in it && "Riolu" in it })
        assertTrue(lines.any { "Envenenado" in it || "envenenado" in it })
        assertFalse(lines.any { "mão" in it })
    }
    @Test fun unchangedBoardDoesNotInventActions() {
        val board = PlayerBoard(active = PokemonInPlay("a", riolu, 1))
        assertTrue(PhysicalTurnChanges.summarize(board, board) { "Riolu" }.isEmpty())
    }
    @Test fun promotionAndPrizeChangesAreNotSilentlyIgnored() {
        val active = PokemonInPlay("a", riolu, 1)
        val other = PokemonInPlay("b", riolu, 1)
        val before = PlayerBoard(active = active, bench = listOf(other))
        val after = before.copy(active = other, bench = listOf(active), prizesRemaining = 5)
        val lines = PhysicalTurnChanges.summarize(before, after) { "Riolu" }
        assertTrue(lines.any { "Ativo" in it })
        assertTrue(lines.any { "Prêmios" in it })
    }
}
