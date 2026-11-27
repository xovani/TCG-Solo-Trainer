package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AutomaticRulesDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val deckIds = mutableListOf<String>()
    private val cacheKeys = mutableListOf<String>()
    @After fun clean() = runBlocking {
        deckIds.forEach { database.dao().deleteDeck(it) }
        cacheKeys.forEach { database.catalogDao().delete(it) }
    }
    private suspend fun seed(effect: String): Pair<Deck, CardIdentity> {
        val uuid = UUID.randomUUID().toString()
        val number = "M9-$uuid"; val printed = CardId("TST", number)
        val root = buildJsonObject {
            put("id", "fixture-$number"); put("localId", number); put("set", buildJsonObject { put("id", "fixture") })
            put("name", "Synthetic Test $uuid"); put("category", "Trainer"); put("trainerType", "Supporter")
            put("effect", effect); put("regulationMark", "I"); put("rarity", "Uncommon")
        }
        val parser = CardCatalogRepository(RoomCatalogStore(database.catalogDao()), CatalogRemote { error("No fixture network") })
        val ref = CardIdentity(printed, "fixture-$number", parser.parseCard(root.toString(), "fixture-$number", "fixture", number), fetchedAt = 1)
        val key = "card:${catalogKey(printed)}"; cacheKeys += key
        database.catalogDao().put(CatalogCacheRecord(key, Json.encodeToString(ref), 1))
        val deckId = "ui-m9-$uuid"; deckIds += deckId
        val deck = Deck(deckId, "Teste automático $uuid", DeckImporter.parse(
            "4 Riolu MEG 76\n4 Synthetic Test $uuid TST $number\n52 Basic {F} Energy SVE 6").entries)
        local.save(deck)
        return deck to ref
    }
    private fun open(deck: Deck) {
        ui.onNodeWithText("Nova partida").performScrollTo().performClick()
        ui.waitUntil(15_000) { ui.onAllNodesWithText("${deck.name} (60/60)").fetchSemanticsNodes().size == 2 }
    }
    @Test fun completeKnownEffectEnablesNewDeckAndCanBeRecompiledOfflineFromRoom() = runBlocking {
        val (deck, ref) = seed("Heal 40 damage from 1 of your Pokémon. Then, draw 2 cards.")
        open(deck)
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("${deck.name} (60/60)") and isEnabled()).fetchSemanticsNodes().size == 2 }
        ui.onAllNodesWithText("${deck.name} (60/60)")[1].performScrollTo().assertIsEnabled().performClick()
        val offline = CardCatalogRepository(RoomCatalogStore(database.catalogDao()), CatalogRemote { error("Offline reconstruction used network") })
        val cached = offline.identities.first().getValue(catalogKey(ref.id))
        assertEquals(AutomaticRules.recognize(ref), AutomaticRules.recognize(cached))
        assertEquals(2, AutomaticRules.recognize(cached).card!!.automaticRule!!.program!!.instructions.size)
        assertNotNull(CardCatalog.find(ref.id)?.automaticRule)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        ui.onAllNodesWithText("${deck.name} (60/60)")[1].performScrollTo().assertIsEnabled().assertIsSelected()
        Unit
    }
    @Test fun extraUnknownClauseKeepsTheEntireCardAndDeckBlocked() = runBlocking {
        val (deck, ref) = seed("Draw 2 cards. Then apply an unknown effect.")
        open(deck)
        ui.onAllNodesWithText("${deck.name} (60/60)")[0].performScrollTo().assertIsNotEnabled()
        assertNull(AutomaticRules.recognize(ref).card)
        assertNull(CardCatalog.find(ref.id))
        Unit
    }
}
