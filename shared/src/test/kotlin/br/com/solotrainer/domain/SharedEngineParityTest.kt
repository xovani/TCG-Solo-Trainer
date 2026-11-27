package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

/** These JVM-only tests execute the exact motor shipped to Android and Desktop. */
class SharedEngineParityTest {
    private fun read(asset: String): String = requireNotNull(
        javaClass.classLoader.getResourceAsStream(asset)) { "Missing: " + asset }
        .bufferedReader(Charsets.UTF_8).use { it.readText() }
    private val library by lazy { DeckLibrary.load(::read) }

    @Test fun allExistingDecksPassJVMRulesAndCardIdentityChecks() {
        assertTrue(library.decks.size >= 16)
        assertTrue(library.references.size >= 230)
        val refs = library.references.associateBy { catalogKey(it.id) }
        library.decks.forEach { deck ->
            assertEquals(deck.name, 60, deck.total)
            val validation = DeckValidator.validate(deck, refs)
            assertTrue(deck.name + " : " + validation, validation.errors.isEmpty())
            assertEquals(deck.name, deck.total, RulesCoverage.forDeck(deck).total)
        }
    }

    @Test fun virtualOpeningIsDeterministicAndConservesRealCopies() {
        library.decks.filter { CardCatalog.supports(it) }.forEachIndexed { index, deck ->
            val a = VirtualSessionSetup.opening(deck, index.toLong() + 900)
            val b = VirtualSessionSetup.opening(deck, index.toLong() + 900)
            assertEquals(deck.name, a, b)
            val session = VirtualSessionSetup.create("shared-parity", deck, deck,
                Difficulty.INTERMEDIATE, PlayerId.BOT, a.active, emptyList(), a,
                VirtualSessionSetup.checklist.indices.toSet(), 1L)
            VirtualBot.validate(session.state)
            val engine = SelectedRulesEngine({ 1L }, { "shared-seed" })
            assertTrue(deck.name, engine.legalActions(session.state, PlayerId.BOT).isNotEmpty() ||
                session.state.turn.drawPending)
        }
    }
}
