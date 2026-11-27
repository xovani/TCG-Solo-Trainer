package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class BenchPositionsTest {
    @Test fun `physical exchange preserves evolutions tools damage and attachments in every occupied slot`() {
        val outgoing = PokemonInPlay("active", CardId("MEG", "77"), 1, damage = 70,
            evolutionStack = listOf(CardId("MEG", "76")), tool = CardId("ASC", "181"),
            energies = listOf(AttachedEnergy("energy", CardId("MEE", "14"))))
        for (size in 1..5) for (slot in 0 until size) {
            val board = PlayerBoard(active = outgoing, bench = List(size) { PokemonInPlay("bench-$it", CardId("MEG", "75"), 2) })
            val next = board.swapActiveWithBench("bench-$slot")
            assertEquals(board.bench[slot], next.active)
            assertEquals(outgoing, next.bench[slot])
            assertEquals(board.bench.mapIndexed { i, p -> if (i == slot) outgoing else p }, next.bench)
            assertEquals(board, next.swapActiveWithBench(outgoing.instanceId))
        }
    }
    @Test fun `empty active promotion removes only selected slot and rejects unknown target`() {
        val board = PlayerBoard(bench = List(5) { PokemonInPlay("bench-$it", CardId("MEG", "75"), 2) })
        val next = board.swapActiveWithBench("bench-2")
        assertEquals(board.bench[2], next.active)
        assertEquals(listOf("bench-0", "bench-1", "bench-3", "bench-4"), next.bench.map { it.instanceId })
        assertThrows(IllegalArgumentException::class.java) { board.swapActiveWithBench("missing") }
    }
}
