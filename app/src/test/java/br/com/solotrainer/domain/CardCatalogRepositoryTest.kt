package br.com.solotrainer.domain

import br.com.solotrainer.data.*
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CardCatalogRepositoryTest {
    private class MemoryStore : CatalogStore {
        private val rows = linkedMapOf<String, CatalogCacheRecord>()
        override val entries = MutableStateFlow<List<CatalogCacheRecord>>(emptyList())
        override suspend fun get(key: String) = rows[key]
        override suspend fun put(record: CatalogCacheRecord) { rows[record.key] = record; entries.value = rows.values.toList() }
    }
    private val id = CardId("TWM", "0130")
    private val english = """{"id":"sv06-130","localId":"130","set":{"id":"sv06"},"name":"Dragapult ex","category":"Pokemon","stage":"Stage2","hp":320,"attacks":[{"name":"Phantom Dive","cost":["Fire","Psychic"],"damage":200,"effect":"Put 6 damage counters on the Bench."}],"abilities":null}"""
    private val portuguese = english.replace("Pokemon", "Pokémon").replace("Phantom Dive", "Mergulho Fantasma")
    private fun remote(pt: String? = portuguese, en: String = english, calls: MutableList<String> = mutableListOf()) = CatalogRemote { path ->
        calls += path
        when (path) {
            "en/sets?abbreviation.official=eq:TWM" -> """[{"id":"sv06"}]"""
            "en/sets/sv06" -> """{"id":"sv06","abbreviation":{"official":"TWM"},"cards":[{"id":"sv06-130","localId":"130"}]}"""
            "en/cards/sv06-130" -> en
            "pt/cards/sv06-130" -> pt
            else -> null
        }
    }
    @Test fun `both exact user lists parse as sixty and keep energy notation and printed strings`() {
        listOf("mega-lucario-usuario.txt", "dragapult-usuario.txt").forEach { file ->
            val text = javaClass.getResourceAsStream("/decks/$file")!!.bufferedReader().use { it.readText() }
            val parsed = DeckImporter.parse(text)
            assertEquals(emptyList<ImportIssue>(), parsed.issues)
            assertEquals(60, parsed.total)
            assertTrue(parsed.entries.any { it.card.originalName.startsWith("Basic {") })
        }
    }
    @Test fun `bilingual identity survives repository recreation without a single offline request`() = runBlocking {
        val store = MemoryStore()
        val repo = CardCatalogRepository(store, remote(), { 1234L })
        val result = repo.sync(listOf(id, CardId("twm", "130")))
        assertEquals(1, result.requested); assertEquals(1, result.available)
        val identity = repo.identities.first().getValue("TWM:130")
        assertEquals("0130", identity.id.number)
        assertTrue(identity.text(CardLanguage.PORTUGUESE).lines.any { it.contains("Mergulho Fantasma") })
        val offline = CardCatalogRepository(store, CatalogRemote { fail("No network request should be made"); null })
        assertEquals(1, offline.sync(listOf(id)).available)
        assertEquals(identity, offline.identities.first().getValue("TWM:130"))
    }
    @Test fun `unavailable Portuguese is explicitly absent and English remains reusable offline`() = runBlocking {
        val store = MemoryStore()
        val repo = CardCatalogRepository(store, remote(pt = null), { 1234L })
        val result = repo.sync(listOf(id))
        val identity = repo.identities.first().values.single()
        assertNull(identity.portuguese)
        assertEquals(identity.english, identity.text(CardLanguage.PORTUGUESE))
        assertTrue(result.messages.any { it.contains("português indisponível") })
        assertNotNull(identity.translationCheckedAt)
    }
    @Test fun `failed refresh never replaces cached identity or Portuguese with emptiness`() = runBlocking {
        val store = MemoryStore()
        val repo = CardCatalogRepository(store, remote())
        repo.sync(listOf(id))
        val before = repo.identities.first()
        val failing = CardCatalogRepository(store, CatalogRemote { throw IOException("sem conexão") })
        val result = failing.sync(listOf(id), refresh = true)
        assertEquals(1, result.available)
        assertTrue(result.messages.any { it.contains("preservados") })
        assertEquals(before, failing.identities.first())
    }
    @Test fun `Portuguese timeout still commits English before stopping the batch`() = runBlocking {
        val store = MemoryStore()
        val source = remote()
        val repo = CardCatalogRepository(store, CatalogRemote { path -> if (path.startsWith("pt/")) throw IOException("timeout") else source.get(path) })
        val result = repo.sync(listOf(id))
        assertEquals(1, result.available)
        assertNotNull(repo.identities.first().values.single().english)
        assertNull(repo.identities.first().values.single().translationCheckedAt)
    }
    @Test fun `provider returning another printing is rejected before cache write`() = runBlocking {
        val store = MemoryStore()
        val repo = CardCatalogRepository(store, remote(en = english.replace("sv06-130", "sv06-131")))
        assertEquals(0, repo.sync(listOf(id)).available)
        assertTrue(repo.identities.first().isEmpty())
    }
    @Test fun `cached reference cannot enable automated effects or silently accept conflicting imported name`() = runBlocking {
        val store = MemoryStore()
        val repo = CardCatalogRepository(store, remote())
        repo.sync(listOf(id))
        val unknown = CardId("OUTSIDE", "001")
        val identities = mapOf(catalogKey(unknown) to repo.identities.first().values.single().copy(id = unknown))
        val imported = CardDefinition(unknown, "Dragapult ex")
        assertTrue(imported.identityResolved(identities))
        assertFalse(imported.validated)
        assertFalse(CardCatalog.supports(Deck("test", "Test", listOf(DeckEntry(imported, 60)))))
        assertFalse(imported.copy(originalName = "Mega Lucario ex").identityResolved(identities))
        assertEquals(CardCategory.POKEMON, imported.referenceCategory(identities))
        assertEquals("Dragapult ex", imported.referenceName(identities, CardLanguage.ENGLISH))
    }
    @Test fun `Live basic Energy notation resolves without translating arbitrary names`() {
        val card = CardIdentity(CardId("SVE", "006"), "sve-006", CardText("Fighting Energy", CardCategory.ENERGY), fetchedAt = 1)
        assertTrue(card.accepts("Basic {F} Energy"))
        assertTrue(card.accepts("Basic Fighting Energy"))
        assertFalse(card.accepts("Basic {P} Energy"))
        assertEquals("ABC:TG01", catalogKey(CardId("abc", "tg01")))
        assertEquals("SVE:6", catalogKey(CardId("SVE", "0006")))
    }
    @Test fun `smart apostrophes accepted while names of different cards are not`() {
        val card = CardIdentity(CardId("PAL", "172"), "sv02-172", CardText("Boss’s Orders", CardCategory.TRAINER), CardText("Ordens da Chefia", CardCategory.TRAINER), 1)
        assertTrue(card.accepts("Boss's Orders")); assertTrue(card.accepts("Ordens da Chefia"))
        assertFalse(card.accepts("Iono"))
    }
}
