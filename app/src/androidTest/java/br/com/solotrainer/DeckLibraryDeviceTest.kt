package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeckLibraryDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val json = Json { ignoreUnknownKeys = true }
    private fun contents() = DeckLibrary.load { path -> context.assets.open(path).bufferedReader().use { it.readText() } }

    @Test fun freshDatabaseReceivesAllFourDecksAndBothLanguagesWithoutNetwork() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).build()
        try {
            DeckLibraryInstaller.install(context, db)
            val decks = LocalTrainerRepository(db.dao()).decks.first()
            assertEquals(12, decks.size); assertEquals(720, decks.sumOf { it.total })
            val refs = db.catalogDao().records().first().filter { it.key.startsWith("card:") }.map { json.decodeFromString<CardIdentity>(it.payload) }
            assertEquals(192, refs.size); assertTrue(refs.all { it.portuguese != null })
            val names = refs.associateBy { catalogKey(it.id) }
            decks.forEach { assertTrue(it.name, DeckValidator.validate(it, names).readyForValidatedGame) }
            val first = db.dao().decks().first()
            DeckLibraryInstaller.install(context, db)
            assertEquals(first, db.dao().decks().first())
        } finally { db.close() }
        Unit
    }
    @Test fun updatePreservesExistingDecksSessionsCacheAndDoesNotDuplicateRenamedLists() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).build()
        try {
            val originalDecks = contents().decks.mapIndexed { i, d -> d.copy(id = "original-$i", name = "Nome personalizado $i") }
            originalDecks.forEach { LocalTrainerRepository(db.dao()).save(it) }
            val original = db.dao().decks().first()
            val session = SessionRecord("original-session", "unchanged original snapshot", 1)
            db.dao().putSession(session)
            val cached = CatalogCacheRecord("card:SVI:196", "existing reference", 1)
            db.catalogDao().put(cached)
            DeckLibraryInstaller.install(context, db)
            assertEquals(original, db.dao().decks().first())
            assertEquals(session, db.dao().session(session.id)); assertEquals(cached, db.catalogDao().get(cached.key))
        } finally { db.close() }
        Unit
    }
    @Test fun editsAndDeletionRemainRespectedIncludingRocketDeletionFromOlderRelease() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).build()
        try {
            // Earlier versions record this marker even when the user later deletes the Rocket deck.
            db.catalogDao().put(CatalogCacheRecord(RocketPresetInstaller.MARKER, "installed", 1))
            DeckLibraryInstaller.install(context, db)
            val local = LocalTrainerRepository(db.dao())
            val decks = local.decks.first()
            assertEquals(11, decks.size); assertFalse(decks.any { it.id == RocketPreset.ID })
            val edited = decks.first().copy(name = "Minha edição")
            local.save(edited); local.deleteDeck(decks.last().id)
            DeckLibraryInstaller.install(context, db)
            assertEquals(10, local.decks.first().size)
            assertEquals(edited, local.decks.first().first { it.id == edited.id })
        } finally { db.close() }
        Unit
    }
    @Test fun allFourListsAreSelectableOnActualInstallationAfterCatalogLoads() = runBlocking {
        val db = TrainerDatabase.get(context)
        DeckLibraryInstaller.install(context, db)
        val local = LocalTrainerRepository(db.dao())
        val expected = contents().decks
        ui.waitUntil(15_000) { runBlocking {
            val decks = local.decks.first().map(CardCatalog::resolve)
            expected.all { e -> decks.any { DeckLibrary.fingerprint(it) == DeckLibrary.fingerprint(e) && CardCatalog.supports(it) } }
        } }
        ui.onNodeWithText("Nova partida").performScrollTo().performClick()
        val decks = local.decks.first()
        for(tag in listOf("setup-deck-human","setup-deck-bot")) {
            ui.onNodeWithTag(tag).performScrollTo().performClick()
            expected.forEach { e ->
                val actual=decks.first{DeckLibrary.fingerprint(it)==DeckLibrary.fingerprint(e)}
                ui.onNodeWithTag("$tag-option:${actual.id}").assertIsEnabled()
            }
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK)
        }
        Unit
    }
}
