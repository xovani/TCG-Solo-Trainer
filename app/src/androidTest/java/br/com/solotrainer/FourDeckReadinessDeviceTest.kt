package br.com.solotrainer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Pure offline device regression; does not open/modify user sessions or preferences. */
@RunWith(AndroidJUnit4::class)
class FourDeckReadinessDeviceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun allFourDecksAreNativePlayableWithBotActionsAndPortugueseReferences() {
        val library=DeckLibrary.load { path -> context.assets.open(path).bufferedReader().use { it.readText() } }
        val required=setOf("preset-basic-box-v1","preset-mega-rayquaza-v1","preset-dhelmise-v1","preset-slowking-v1")
        val chosen=library.decks.filter { it.id in required }
        assertEquals(4,chosen.size)
        assertEquals(17,library.decks.size)
        assertEquals(230,library.references.size)
        assertTrue(library.manifest.decks.filter { it.id in required }.all { !it.pendingEffects })
        val refs=library.references.associateBy { catalogKey(it.id) }
        var counter=0
        val engine=SelectedRulesEngine({1L},{"device-four-"+(++counter)})
        chosen.forEach { deck ->
            assertEquals(deck.name,60,deck.total)
            val report=RulesCoverage.forDeck(deck)
            assertEquals(deck.name+" incomplete: "+report.pending,60,report.implemented)
            assertTrue(deck.name,report.pending.isEmpty() && report.ready)
            assertTrue(deck.name,CardCatalog.supports(deck))
            assertTrue(deck.name,deck.entries.all { refs[catalogKey(it.card.id)]?.portuguese != null })
            repeat(4) { seed ->
                val opening=VirtualSessionSetup.opening(deck,seed.toLong()+100)
                val session=VirtualSessionSetup.create("device-four-$seed",deck,deck,Difficulty.INTERMEDIATE,
                    PlayerId.BOT,deck.entries.first { it.card.basic }.card.id,emptyList(),opening,
                    VirtualSessionSetup.checklist.indices.toSet(),1)
                val state=engine.advanceVirtual(session.state)
                VirtualBot.validate(state)
                assertTrue(deck.name+" seed "+seed,engine.legalActions(state,PlayerId.BOT).isNotEmpty())
            }
        }
    }
}
