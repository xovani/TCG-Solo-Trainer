package br.com.solotrainer.data

import android.content.Context
import androidx.room.Room
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class EffectCenterLibraryTest {
    private val db by lazy { Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication() as Context,
        TrainerDatabase::class.java).allowMainThreadQueries().build() }
    private val repo by lazy { KnowledgeRepository(db) }
    @After fun close() { db.close() }
    @Test fun `library preserves immutable versions origin and activation generation`() = runBlocking {
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val first = repo.libraryEntries().single()
        assertTrue(first.active); assertEquals(1, first.record.version)
        repo.deactivate(first.record.effectKey, first.generation, "Desativação isolada")
        val inactive = repo.libraryEntries().single()
        assertFalse(inactive.active); assertEquals(first.record, inactive.record)
        assertEquals(first.origin, inactive.origin); assertEquals(first.generation + 1, inactive.generation)
        repo.activate(inactive.record.id, inactive.generation, "Reativação isolada")
        val restored = repo.libraryEntries().single()
        assertTrue(restored.active); assertEquals(3, restored.changes.size)
        assertEquals(first.definition, restored.definition)
    }
    @Test fun `request progress separates partial request from atomic batch completion`() {
        val base = EffectPromptBatch("request", "lote-0001", "Deck", "2026-10-17T20:00:00Z", emptyList(), "fixture")
        val second = base.copy(batchId = "lote-0002")
        assertEquals("Pendente", requestProgress(listOf(base, second), emptySet()).single().label)
        val partial = requestProgress(listOf(base, second), setOf(base.requestKey)).single()
        assertEquals("Parcialmente resolvida", partial.label); assertEquals(1, partial.completed)
        assertEquals("Concluída", requestProgress(listOf(base, second), setOf(base.requestKey, second.requestKey)).single().label)
        assertTrue(requestProgress(emptyList(), emptySet()).isEmpty())
    }
    @Test fun `stale displayed generation cannot activate or deactivate library`() = runBlocking {
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val old = repo.libraryEntries().single()
        repo.deactivate(old.record.effectKey, old.generation, "Desativação isolada")
        try { repo.activate(old.record.id, old.generation, "Prévia obsoleta"); fail("Stale generation must be rejected") }
        catch (_: IllegalArgumentException) { }
        assertFalse(repo.libraryEntries().single().active)
        assertEquals(2, repo.libraryEntries().single().changes.size)
    }
}
