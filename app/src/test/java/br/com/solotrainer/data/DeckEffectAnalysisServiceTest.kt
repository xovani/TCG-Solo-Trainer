package br.com.solotrainer.data

import android.content.Context
import androidx.room.Room
import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class DeckEffectAnalysisServiceTest {
    private val db by lazy { Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication() as Context,
        TrainerDatabase::class.java).allowMainThreadQueries().build() }
    @After fun close() { db.close(); CardCatalog.installAutomatic(emptyList()) }
    private suspend fun setup(): Pair<DeckEffectAnalysisService, KnowledgeRepository> {
        val store = RoomCatalogStore(db.catalogDao())
        KnowledgeFixtures.references().forEach { (key, ref) -> store.put(CatalogCacheRecord("card:$key", Json.encodeToString(ref), 1)) }
        val repo = LocalTrainerRepository(db.dao())
        repo.save(KnowledgeFixtures.rawDeck())
        val knowledge = KnowledgeRepository(db, { 1 })
        val catalog = CardCatalogRepository(store, CatalogRemote { error("A análise offline não pode consultar a rede: $it") })
        return DeckEffectAnalysisService(repo, catalog, knowledge) to knowledge
    }
    @Test fun `saved and freshly imported decks analyze offline using real Room cache without modifying data`() = runBlocking {
        val (service, _) = setup()
        val beforeDecks = LocalTrainerRepository(db.dao()).decks.first()
        val beforeCache = db.catalogDao().get("card:NEW:1")
        val saved = service.analyze(KnowledgeFixtures.rawDeck().id)
        assertEquals(saved, service.analyze(KnowledgeFixtures.rawDeck()))
        assertEquals(1, saved.counts[DeckReferenceStatus.SUPPORTED_NATIVE])
        assertEquals(1, saved.counts[DeckReferenceStatus.SUPPORTED_LOCAL])
        assertEquals(1, saved.counts[DeckReferenceStatus.PENDING])
        assertEquals(beforeDecks, LocalTrainerRepository(db.dao()).decks.first())
        assertEquals(beforeCache, db.catalogDao().get("card:NEW:1"))
        assertTrue(db.knowledgeDao().imports().isEmpty())
    }
    @Test fun `new analyses follow activation and deactivation while saved sessions stay fixed`() = runBlocking {
        val (service, knowledge) = setup()
        val p = KnowledgeFixtures.pkg()
        KnowledgeFixtures.install(knowledge, p)
        assertTrue(service.analyze(KnowledgeFixtures.rawDeck().id).coverageComplete)
        val session = KnowledgeFixtures.session(KnowledgeFixtures.resolved(knowledge.current()), "unchanged-session")
        val repo = LocalTrainerRepository(db.dao()); repo.save(session)
        val bytes = db.dao().session(session.state.id)!!.payload
        val definition = p.definitions.single(); val key = KnowledgeRepository.effectKey(definition.reference)
        val head = db.knowledgeDao().head(key)!!
        knowledge.deactivate(key, head.generation, "Teste isolado de desativação")
        val pending = service.analyze(KnowledgeFixtures.rawDeck().id)
        assertEquals(1, pending.counts[DeckReferenceStatus.PENDING]); assertFalse(pending.coverageComplete)
        assertEquals(bytes, db.dao().session(session.state.id)!!.payload)
        assertEquals(session, repo.find(session.state.id))
        KnowledgeFixtures.play(session)
        knowledge.activate(head.revisionId!!, db.knowledgeDao().head(key)!!.generation, "Reativação isolada")
        assertTrue(service.analyze(KnowledgeFixtures.rawDeck().id).coverageComplete)
    }
}
