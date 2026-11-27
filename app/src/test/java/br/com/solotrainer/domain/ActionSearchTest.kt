package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class ActionSearchTest {
    private val options = listOf(
        ActionSearchOption("poffin", "Use Poffin de Colega", listOf("Play Buddy-Buddy Poffin")),
        ActionSearchOption("ball", "Use Ultra Bola", listOf("Play Ultra Ball")),
        ActionSearchOption("end", "Encerrar turno"))
    @Test fun `spoken phrase and typo match only supplied card`() {
        assertEquals("poffin", ActionSearch.uniqueSuggestion(ActionSearch.rank("eu usei o Poffin de Colega", options)))
        assertEquals("poffin", ActionSearch.uniqueSuggestion(ActionSearch.rank("usei pofin de colega", options)))
        assertEquals("poffin", ActionSearch.uniqueSuggestion(ActionSearch.rank("Buddy Buddy Poffin", options)))
    }
    @Test fun `accents case punctuation and conjugated verbs normalize`() {
        val attack = listOf(ActionSearchOption("a", "Ataque Psíquico"))
        assertEquals("a", ActionSearch.uniqueSuggestion(ActionSearch.rank("ATAQUEI psíquico!", attack)))
        assertEquals("evolucao", ActionSearch.normalized("EVOLUÇÃO"))
    }
    @Test fun `ambiguous targets require manual selection`() {
        val targets = listOf(ActionSearchOption("b", "Ligue Energia em Riolu Banco 2"), ActionSearchOption("a", "Ligue Energia em Riolu Banco 1"))
        val result = ActionSearch.rank("energia riolu", targets)
        assertEquals(listOf("a", "b"), result.map { it.id })
        assertNull(ActionSearch.uniqueSuggestion(result))
    }
    @Test fun `empty filler negation and unknown commands never fabricate actions`() {
        for (query in listOf("", "eu usei", "não usei Poffin", "cancele", "abcdefxyz")) assertTrue(query, ActionSearch.rank(query, options).isEmpty())
        assertTrue(ActionSearch.rank("poffin", emptyList()).isEmpty())
        assertNull(ActionSearch.uniqueSuggestion(emptyList()))
    }
    @Test fun `duplicate identifiers are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { ActionSearch.rank("poffin", listOf(options.first(), options.first())) }
    }
    @Test fun `many legal choices stay deterministic and bounded`() {
        val many = List(1500) { ActionSearchOption("id-$it", "Use Poffin de Colega Banco $it") }
        val start = System.nanoTime()
        val first = ActionSearch.rank("usei poffin de colega", many)
        assertEquals(many.size, first.size)
        assertEquals(first, ActionSearch.rank("usei poffin de colega", many))
        assertTrue(first.all { match -> many.any { it.id == match.id } })
        assertTrue("Search exceeded five seconds", (System.nanoTime() - start) / 1_000_000 < 5000)
    }
}
