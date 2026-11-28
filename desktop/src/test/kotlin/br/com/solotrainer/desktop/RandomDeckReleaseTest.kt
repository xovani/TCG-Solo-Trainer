package br.com.solotrainer.desktop
import br.com.solotrainer.domain.*
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class RandomDeckReleaseTest {
    @Test fun fullLibraryRandomPreparationPersistenceUndoAndPrivateDeckName() {
        val path=Files.createTempDirectory("random-deck-release").resolve("isolated.db")
        lateinit var saved:TrainingSession
        DesktopStore(path).use{store->
            val m=DesktopMatch(store);val decks=m.library.decks
            assertEquals(19,decks.size);assertTrue(decks.all(m::ready))
            assertTrue(availableDecks(decks,emptyList()).none(DeckLibrary::isRetired))
            val retired=decks.first().copy(id="preset-lucario-hariyama-v1")
            val pool=decks+retired+decks.first().copy(id="duplicate")
            (1L..60L).forEach{seed->val chosen=RandomOpponent.choose(pool,seed,m::ready);assertEquals(chosen,RandomOpponent.choose(pool,seed,m::ready));assertFalse(DeckLibrary.isRetired(chosen));assertTrue(chosen in decks)}
            val bot=RandomOpponent.choose(decks,42,m::ready);val human=decks.first()
            val opening=m.opening(bot,42)
            saved=m.create(human,bot,Difficulty.INTERMEDIATE,PlayerId.HUMAN,human.entries.first{it.card.basic}.card.id,emptyList(),opening,TrainingMode.VIRTUAL,VirtualSessionSetup.checklist.indices.toSet(),hidden=true)
            assertEquals("Adversário surpresa",saved.botDeckDisplayName);assertTrue(saved.botVirtual);assertEquals(bot,saved.botDeck)
            VirtualBot.validate(saved.state);PlayerId.entries.forEach{assertEquals(60,CardAccounting.count(saved.state,it).total)}
            val before=saved
            val legal=(m.actions(saved)+m.humanReports(saved)).first{it.action is GameAction.RecordDraw}
            val next=m.executeHuman(saved,legal.id);val restored=m.undo(next)
            assertTrue(restored.botDeckHidden);assertEquals(before.state.virtualBot,restored.state.virtualBot);assertEquals(before.botDeck,restored.botDeck)
            saved=restored
        }
        DesktopStore(path).use{store->val reopened=DesktopMatch(store).reload(saved.state.id);assertEquals(saved,reopened);assertEquals("Adversário surpresa",reopened.botDeckDisplayName);VirtualBot.validate(reopened.state)}
    }
}
