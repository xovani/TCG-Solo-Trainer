package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class DeckImporterTest {
    @Test fun `accepts names with spaces and preserves printed numbers`() {
        val result = DeckImporter.parse("4 Dreepy TWM 128\n2 Nome com espaços ABC 002\n1 Outra carta ABC 097")
        assertTrue(result.issues.isEmpty())
        assertEquals(7, result.total)
        assertEquals(listOf("128", "002", "097"), result.entries.map { it.card.id.number })
        assertEquals("Nome com espaços", result.entries[1].card.originalName)
        assertEquals(CardCategory.POKEMON, result.entries.first().card.category)
        assertTrue(result.entries.drop(1).all { it.card.category == CardCategory.UNKNOWN && !it.card.validated })
    }

    @Test fun `accepts Live headings and merges repeated printings`() {
        val result = DeckImporter.parse("""
            Pokémon: 6
            2 Dreepy TWM 128
            4 Dreepy twm 128
            Trainer: 0
            Energy: 0
            Total Cards: 6
        """.trimIndent())
        assertTrue(result.issues.isEmpty())
        assertEquals(1, result.entries.size)
        assertEquals(6, result.entries.single().quantity)
    }

    @Test fun `does not silently discard invalid lines or conflicting identities`() {
        val result = DeckImporter.parse("0 Dreepy TWM 128\ntexto inválido\n4 Carta ABC 002\n1 Outro nome ABC 002")
        assertEquals(listOf(1, 2, 4), result.issues.map { it.line })
        assertEquals(4, result.total)
    }

    @Test fun `reports overflow and accepts alphanumeric printed numbers`() {
        val result = DeckImporter.parse("99999999999999999999 Carta ABC 001\n4 Carta ABC TG01")
        assertEquals(1, result.issues.size)
        assertEquals("TG01", result.entries.single().card.id.number)
    }

    @Test fun `sixty cards without validated identities are not declared legal`() {
        val entries = DeckImporter.parse("60 Energia sem identidade ABC 002").entries
        val report = DeckValidator.validate(Deck("one", "Teste", entries))
        assertTrue(report.errors.isEmpty())
        assertFalse(report.readyForValidatedGame)
        assertTrue(report.pending.isNotEmpty())
    }

    @Test fun `copy limits combine names across sets and allow explicit exceptions`() {
        val normal = CardDefinition(CardId("ABC", "002"), "Carta", copyLimit = 4, validated = true)
        val alternate = normal.copy(id = CardId("DEF", "097"))
        val energy = CardDefinition(CardId("ABC", "003"), "Energia", CardCategory.ENERGY, 60, validated = true)
        val report = DeckValidator.validate(Deck("one", "Teste", listOf(
            DeckEntry(normal, 3), DeckEntry(alternate, 2), DeckEntry(energy, 55),
        )))
        assertEquals(1, report.errors.size)
        assertTrue(report.errors.single().contains("Carta"))
    }

    @Test fun `rejects wrong deck size`() {
        val entries = DeckImporter.parse("4 Dreepy TWM 128").entries
        assertTrue(DeckValidator.validate(Deck("one", "Teste", entries)).errors.any { it.contains("60") })
    }
}
