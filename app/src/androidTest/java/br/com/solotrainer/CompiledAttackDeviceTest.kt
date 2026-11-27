package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** A synthetic printing with the real reviewed Chrono Burst text; never replaces a user's cache row. */
@RunWith(AndroidJUnit4::class)
class CompiledAttackDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val cacheKeys = mutableListOf<String>()
    private var sessionId: String? = null
    @After fun clean() = runBlocking {
        sessionId?.let { database.dao().deleteSession(it) }
        cacheKeys.forEach { database.catalogDao().delete(it) }
    }
    private fun tap(text: String) { ui.onNodeWithText(text).performScrollTo().performClick(); ui.waitForIdle() }
    @Test fun compiledOptionalAttackWaitsForConfirmationThenPersistsEnergyReturnAndPrizes() = runBlocking {
        val token = UUID.randomUUID().toString()
        val monId = CardId("TST", "M10-$token"); val energyId = CardId("TST", "M10E-$token")
        val raw = InstrumentationRegistry.getInstrumentation().context.assets.open("rules/dialga-meg95.json").bufferedReader().use { it.readText() }
        val pokemonRoot = JsonObject(Json.parseToJsonElement(raw).jsonObject + mapOf(
            "id" to JsonPrimitive("fixture-${monId.number}"), "localId" to JsonPrimitive(monId.number), "name" to JsonPrimitive("Compiled fixture $token"),
            "set" to buildJsonObject { put("id", "fixture") }))
        val energyRoot = buildJsonObject {
            put("id", "fixture-${energyId.number}"); put("localId", energyId.number); put("set", buildJsonObject { put("id", "fixture") })
            put("name", "Metal Energy"); put("category", "Energy"); put("energyType", "Normal"); put("rarity", "Common")
        }
        val parser = CardCatalogRepository(RoomCatalogStore(database.catalogDao()), CatalogRemote { error("No fixture network") })
        suspend fun put(id: CardId, root: JsonObject): CardDefinition {
            val ref = CardIdentity(id, "fixture-${id.number}", parser.parseCard(root.toString(), "fixture-${id.number}", "fixture", id.number), fetchedAt = 1)
            val key = "card:${catalogKey(id)}"; cacheKeys += key
            database.catalogDao().put(CatalogCacheRecord(key, Json.encodeToString(ref), 1))
            return AutomaticRules.recognize(ref).card!!
        }
        val mon = put(monId, pokemonRoot); val energy = put(energyId, energyRoot)
        ui.waitUntil(15_000) { CardCatalog.find(monId) != null && CardCatalog.find(energyId) != null }
        val deck = Deck("fixture-$token", "Cenário IR sintético", listOf(DeckEntry(mon, 4), DeckEntry(energy, 56)))
        val attached = List(3) { AttachedEnergy("metal-$it", energyId) }
        var remaining = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (listOf(monId) + attached.map { it.cardId }).forEach { remaining = VirtualBot.remove(remaining, it) }
        val id = "ui-m10-$token"; sessionId = id
        val state = GameState(id,
            PlayerBoard(PokemonInPlay("human", CardId("MEG", "77"), 0, damage = 220), bench = listOf(PokemonInPlay("human-bench", CardId("MEG", "76"), 0)), handCount = 6, knownDeckCount = 47),
            PlayerBoard(PokemonInPlay("bot", monId, 0, energies = attached), knownDeckCount = remaining.size - 6), emptyList(),
            TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false), botDeckEntries = deck.entries,
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(remaining.dropLast(6), remaining.takeLast(6), 42))
        VirtualBot.validate(state)
        local.save(TrainingSession(state, deck, deck, Difficulty.COMPETITIVE, 1, Long.MAX_VALUE - 70))
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida"); tap("Solicitar decisão BOT Offline")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.pendingBotChoice != null } }
        val proposed = local.find(id)!!
        assertTrue(proposed.pendingBotChoice!!.actionId.endsWith(":bonus"))
        assertEquals(state, proposed.state)
        tap("Executei fisicamente • confirmar ação")
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.bot?.prizesRemaining == 3 } }
        val saved = local.find(id)!!.state
        assertTrue(saved.bot.active!!.energies.isEmpty())
        assertEquals(state.bot.knownDeckCount!! + 3, saved.bot.knownDeckCount)
        assertNull(saved.human.active)
        VirtualBot.validate(saved)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        assertEquals(saved, local.find(id)!!.state)
        Unit
    }
}
