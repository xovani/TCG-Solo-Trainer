package br.com.solotrainer.ui

import org.junit.Assert.*
import org.junit.Test

class AndroidPhoneAndSpeechTest {
    @Test fun phoneDoesNotBecomeTabletWhenRotated() {
        assertTrue(MatchDisplayProfile.forWindow(384, 384, 823).compactControls)
        assertFalse(MatchDisplayProfile.forWindow(384, 384, 823).sideBySideBoards)
        assertTrue(MatchDisplayProfile.forWindow(384, 823, 384).sideBySideBoards)
    }
    @Test fun tabletLayoutIsPreservedInBothOrientations() {
        for ((w, h) in listOf(1280 to 800, 800 to 1280)) {
            val profile = MatchDisplayProfile.forWindow(800, w, h)
            assertFalse(profile.phone); assertFalse(profile.compactControls); assertFalse(profile.sideBySideBoards)
        }
    }
    @Test fun narrowSplitWindowUsesPhonePresentation() {
        assertTrue(MatchDisplayProfile.forWindow(800, 420, 800).phone)
    }
    @Test fun longSingleLinesAreNotLostAndStayWithinEngineLimit() {
        val text = "á".repeat(9001)
        val chunks = speechChunks(text)
        assertEquals(text, chunks.joinToString(""))
        assertTrue(chunks.all { it.length <= 2000 })
    }
    @Test fun chunksPreserveWordsAndUnicodePairs() {
        val text = List(500) { "Pokémon 🪙 recebeu dano." }.joinToString(" ")
        val chunks = speechChunks(text, 100)
        assertEquals(text, chunks.joinToString(" "))
        assertTrue(chunks.all { it.length <= 100 && !it.last().isHighSurrogate() && !it.first().isLowSurrogate() })
        assertEquals("x".repeat(1999) + "🪙", speechChunks("x".repeat(1999) + "🪙").joinToString(""))
    }
    @Test fun blankSummaryNeverQueuesAnUtterance() { assertTrue(speechChunks(" \n ").isEmpty()) }
}
