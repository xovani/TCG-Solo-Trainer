package br.com.solotrainer

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class CatalogDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun tap(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }

    @Test fun versionOneMigrationPreservesExistingDeckAndSession() = runBlocking {
        val name = "migration-check-${UUID.randomUUID()}.db"
        try {
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
                old.execSQL("CREATE TABLE decks (id TEXT NOT NULL PRIMARY KEY, payload TEXT NOT NULL)")
                old.execSQL("CREATE TABLE sessions (id TEXT NOT NULL PRIMARY KEY, payload TEXT NOT NULL, updatedAt INTEGER NOT NULL)")
                old.execSQL("INSERT INTO decks VALUES ('preserve-deck', 'original-deck')")
                old.execSQL("INSERT INTO sessions VALUES ('preserve-session', 'original-session', 123)")
                old.version = 1
            }
            val migrated = Room.databaseBuilder(context, TrainerDatabase::class.java, name).addMigrations(TrainerDatabase.MIGRATION_1_2).build()
            try {
                assertEquals("original-deck", migrated.dao().decks().first().single().payload)
                assertEquals("original-session", migrated.dao().session("preserve-session")!!.payload)
                assertEquals(123L, migrated.dao().session("preserve-session")!!.updatedAt)
                assertTrue(migrated.catalogDao().records().first().isEmpty())
            } finally { migrated.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun cardLanguagePersistsAcrossActivityRecreation() = runBlocking {
        val preferences = PreferencesRepository(context)
        val previous = preferences.preferences.first().cardLanguage
        try {
            tap("Configurações")
            tap("English")
            ui.waitUntil(10_000) { runBlocking { preferences.preferences.first().cardLanguage == CardLanguage.ENGLISH } }
            ui.activityRule.scenario.recreate()
            tap("Configurações")
            ui.onNodeWithText("English").assertIsSelected()
            tap("Português")
            ui.waitUntil(10_000) { runBlocking { preferences.preferences.first().cardLanguage == CardLanguage.PORTUGUESE } }
            ui.onNodeWithText("Português").assertIsSelected()
            Unit
        } finally { preferences.setCardLanguage(previous) }
    }

    /** Live provider smoke test: retains useful public cache, removes only its own temporary deck. */
    @Test fun userListsResolveOnlineThenImportAndReadOfflineWithImplementedEffects() = runBlocking {
        val db = TrainerDatabase.get(context)
        val catalog = CardCatalogRepository(RoomCatalogStore(db.catalogDao()), TcgdexRemote())
        val texts = listOf("mega-lucario-usuario.txt", "dragapult-usuario.txt").map { file ->
            InstrumentationRegistry.getInstrumentation().context.assets.open("decks/$file").bufferedReader().use { it.readText() }
        }
        val lists = texts.map(DeckImporter::parse)
        lists.forEach { assertEquals(60, it.total); assertTrue(it.issues.isEmpty()) }
        val ids = lists.flatMap { it.entries }.map { it.card.id }.distinctBy(::catalogKey)
        val result = catalog.sync(ids)
        assertEquals("${result.messages}", ids.size, result.available)
        val saved = catalog.identities.first()
        val conflicts = lists.flatMap { it.entries }.filterNot { it.card.identityResolved(saved) }
        assertTrue("Names/IDs: ${conflicts.map { it.card.originalName to it.card.id }}", conflicts.isEmpty())
        assertTrue(saved.getValue("TWM:130").portuguese?.lines?.any { it.contains("Mergulho Fantasma") } == true)
        val offline = CardCatalogRepository(RoomCatalogStore(db.catalogDao()), CatalogRemote { error("Unexpected offline request: $it") })
        assertEquals(ids.size, offline.sync(ids).available)
        lists.forEachIndexed { index, list ->
            assertTrue(CardCatalog.supports(Deck("fixture-$index", "Implemented", list.entries)))
            assertTrue(DeckValidator.validate(Deck("fixture-$index", "Implemented", list.entries), saved).readyForValidatedGame)
        }
        val name = "Teste catálogo ${UUID.randomUUID()}"
        try {
            tap("Meus decks")
            ui.onNodeWithText("Nome do deck").performScrollTo().performTextReplacement(name)
            ui.onNodeWithText("Quantidade nome coleção número").performScrollTo().performTextReplacement(texts.first())
            tap("Conferir importação")
            ui.onNodeWithText("60 / 60 cartas; 0 não resolvidas.").assertExists()
            tap("Salvar deck local")
            ui.waitUntil(10_000) { runBlocking { LocalTrainerRepository(db.dao()).decks.first().any { it.name == name } } }
            ui.activityRule.scenario.recreate()
            tap("Meus decks")
            ui.onNodeWithText(name).performScrollTo().assertIsDisplayed()
            assertEquals(saved, offline.identities.first())
        } finally {
            LocalTrainerRepository(db.dao()).decks.first().filter { it.name == name }.forEach { db.dao().deleteDeck(it.id) }
        }
    }
}
