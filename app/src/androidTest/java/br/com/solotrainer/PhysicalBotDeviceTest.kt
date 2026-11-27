package br.com.solotrainer

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PhysicalBotDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val testContext get() = InstrumentationRegistry.getInstrumentation().context
    private val database get() = TrainerDatabase.get(context)
    private val local get() = LocalTrainerRepository(database.dao())
    private val json = Json { ignoreUnknownKeys = true }
    private val deckIds = mutableListOf<String>()
    private val sessionIds = mutableListOf<String>()
    private fun text(path: String) = testContext.assets.open(path).bufferedReader().use { it.readText() }
    private fun identities() = json.decodeFromString<List<CardIdentity>>(text("physical-catalog.json")).associateBy { catalogKey(it.id) }
    private fun deck() = Deck("ui-m6-${UUID.randomUUID()}", "Teste físico ${UUID.randomUUID()}", DeckImporter.parse(text("decks/dialga-usuario.txt")).entries)
    @After fun clean() = runBlocking {
        deckIds.forEach { database.dao().deleteDeck(it) }
        sessionIds.forEach { database.dao().deleteSession(it) }
    }
    private fun tap(label: String) { ui.onNodeWithText(label).performScrollTo().performClick(); ui.waitForIdle() }
    private fun waitState(id: String, predicate: (GameState) -> Boolean) {
        ui.waitUntil(15_000) { runBlocking { local.find(id)?.state?.let(predicate) == true } }
        ui.waitForIdle()
    }
    private fun seed(): String = runBlocking {
        val deck = deck(); val id = "ui-m6-${UUID.randomUUID()}"; sessionIds += id
        val base = PhysicalTraining.create(id, deck, deck, identities(), Difficulty.APPRENTICE, PlayerId.BOT,
            CardId("MEG", "95"), CardId("MEG", "95"), List(6) { CardId("SVE", "8") }, SessionSetup.checklist.indices.toSet(), System.currentTimeMillis())
        // Public cache fixtures are additive only; never replace a user's cached row.
        identities().values.forEach { card ->
            val key = "card:${catalogKey(card.id)}"
            if (database.catalogDao().get(key) == null) database.catalogDao().put(CatalogCacheRecord(key, json.encodeToString(card), card.fetchedAt))
        }
        local.save(base.copy(state = PhysicalTraining.draw(base.state, CardId("SVE", "8")), updatedAt = Long.MAX_VALUE - 100))
        id
    }
    private fun open() {
        ui.waitUntil(15_000) { ui.onAllNodes(hasText("Continuar partida") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        tap("Continuar partida")
    }

    @Test fun identifiedDialgaDeckWithReviewedEffectsCanStartNewVirtualGameWithoutTableMode() = runBlocking {
        val deck = deck(); deckIds += deck.id
        json.decodeFromString<List<CardIdentity>>(text("rules/dialga-deck-references.json")).forEach { card ->
            val key = "card:${catalogKey(card.id)}"
            if (database.catalogDao().get(key) == null) database.catalogDao().put(CatalogCacheRecord(key, json.encodeToString(card), card.fetchedAt))
        }
        local.save(deck)
        ui.waitUntil(15_000) { CardCatalog.supports(deck) }
        tap("Nova partida")
        ui.onAllNodesWithText("${deck.name} (60/60)")[0].performScrollTo().assertIsEnabled()
        ui.onNodeWithText("Regras e dados • mesa física").assertDoesNotExist()
        ui.onNodeWithText("BOT com baralho virtual").performScrollTo().assertExists()
        Unit
    }
    @Test fun proposalConfirmationAndResolutionSurviveRecreationWithoutInventingEffects() {
        val id = seed(); open()
        tap("Solicitar decisão BOT • prioridades")
        waitState(id) { it.physicalBot?.proposal != null }
        val before = runBlocking { local.find(id)!!.state }
        ui.onNodeWithText("Confirmar movimento do BOT").performScrollTo().assertIsNotEnabled()
        tap("Conferi os requisitos e executei o movimento físico")
        tap("Confirmar movimento do BOT")
        waitState(id) { it.physicalBot?.pendingResolution != null }
        val after = runBlocking { local.find(id)!!.state }
        assertEquals(before.bot, after.bot)
        assertEquals(before.botPrivateHand, after.botPrivateHand)
        assertTrue(after.turn.energyAttached)
        ui.activityRule.scenario.recreate(); ui.waitForIdle()
        ui.onNodeWithText("Resolver movimento físico").performScrollTo().assertExists()
        ui.onNodeWithText("Solicitar decisão BOT • prioridades").assertDoesNotExist()
        ui.onNodeWithText("Movimento, resolução ou motivo").performScrollTo().performTextInput("Energia física ligada e mesa conferida no cenário de teste")
        ui.onNodeWithText("Movimento, resolução ou motivo").performImeAction(); ui.waitForIdle()
        tap("Conferi os painéis e a mão do BOT após o efeito")
        ui.onNodeWithText("Conferi os painéis e a mão do BOT após o efeito").assertIsOn()
        ui.onNodeWithText("Registrar resolução física").assertIsEnabled()
        tap("Registrar resolução física")
        waitState(id) { it.physicalBot?.pendingResolution == null }
        tap("Desfazer último registro • reverta as cartas físicas")
        waitState(id) { it.physicalBot?.pendingResolution != null }
    }
    @Test fun unavailableProposalCanBeExcludedWithoutChangingPhysicalCards() {
        val id = seed(); open()
        tap("Solicitar decisão BOT • prioridades")
        waitState(id) { it.physicalBot?.proposal != null }
        val before = runBlocking { local.find(id)!!.state }
        ui.onNodeWithText("Movimento, resolução ou motivo").performScrollTo().performTextInput("Requisito físico não atendido neste cenário")
        tap("Não é possível • descartar proposta")
        waitState(id) { it.physicalBot?.let { p -> p.proposal == null && p.excluded.isNotEmpty() } == true }
        val after = runBlocking { local.find(id)!!.state }
        assertEquals(before.botPrivateHand, after.botPrivateHand)
        assertFalse(after.turn.energyAttached)
    }
    @Test fun physicalBoardEditorSavesBotHandAndCountsWithoutExposingHumanHand() {
        val id = seed(); open()
        tap("Atualizar mesa • BOT")
        ui.onNodeWithText("Quantidade do deck (vazio = desconhecida)").performScrollTo().performTextReplacement("45")
        tap("Mão do BOT (7)")
        ui.onNode(hasText("Remover 1 • 7 ", substring = true)).performScrollTo().performClick()
        ui.onNode(hasText("Movimento, resolução ou motivo") and hasAnyAncestor(isDialog())).performScrollTo().performTextInput("Uma carta movida fisicamente e contagens conferidas")
        ui.onNode(hasText("Movimento, resolução ou motivo") and hasAnyAncestor(isDialog())).performImeAction(); ui.waitForIdle()
        ui.onNodeWithText("Salvar mesa física").assertIsEnabled().performClick(); ui.waitForIdle()
        waitState(id) { it.botPrivateHand.size == 6 && it.bot.knownDeckCount == 45 }
        assertEquals(6, runBlocking { local.find(id)!!.state.bot.handCount })
        tap("Atualizar mesa • Jogador")
        ui.onNodeWithText("Quantidade da mão • sem identidades").performScrollTo().assertExists()
        ui.onNodeWithText("Mão do jogador", substring = false).assertDoesNotExist()
        ui.onNodeWithText("Cancelar").performClick()
    }
    @Test fun stadiumEditorRecordsTheRealStadiumWithoutApplyingUnknownModifiers() {
        val id = seed(); open()
        tap("Atualizar Estádio físico")
        ui.onNodeWithText("Estádio em jogo: selecionar").performScrollTo().performClick()
        ui.onNode(hasText("TEF 148", substring = true)).performClick()
        ui.onNode(hasText("Movimento, resolução ou motivo") and hasAnyAncestor(isDialog())).performScrollTo().performTextInput("Estádio físico conferido no cenário de teste")
        ui.onNode(hasText("Movimento, resolução ou motivo") and hasAnyAncestor(isDialog())).performImeAction(); ui.waitForIdle()
        ui.onNodeWithText("Salvar Estádio físico").assertIsEnabled().performClick()
        waitState(id) { it.stadium?.cardId == CardId("TEF", "148") }
        assertEquals(0, runBlocking { local.find(id)!!.state.bot.active!!.damage })
    }
}
