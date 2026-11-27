package br.com.solotrainer.ui

import android.content.Context
import android.app.Activity
import android.content.Intent
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.room.Room
import br.com.solotrainer.data.*
import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.*
import org.junit.Assert.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import org.junit.runner.RunWith
import java.io.File

/** On-device Central tests: ComponentActivity, isolated in-memory Room, no user decks or preferences. */
@RunWith(AndroidJUnit4::class)
class EffectCenterDeviceTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var db: TrainerDatabase
    private lateinit var controller: EffectCenterController
    private lateinit var knowledge: KnowledgeRepository
    private lateinit var local: LocalTrainerRepository
    private lateinit var catalog: CardCatalogRepository
    private lateinit var scope: CoroutineScope
    @Before fun setup() = runBlocking {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val context = InstrumentationRegistry.getInstrumentation().targetContext as Context
        db = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).allowMainThreadQueries().build()
        knowledge = KnowledgeRepository(db); local = LocalTrainerRepository(db.dao())
        val store = RoomCatalogStore(db.catalogDao())
        KnowledgeFixtures.references().forEach { (key, identity) -> store.put(CatalogCacheRecord("card:$key", Json.encodeToString(identity), 1)) }
        catalog = CardCatalogRepository(store, CatalogRemote { error("UI must remain offline") })
        local.save(KnowledgeFixtures.rawDeck())
        controller = EffectCenterController(local, catalog, knowledge, scope)
    }
    @After fun close() { scope.cancel(); db.close(); CardCatalog.installAutomatic(emptyList()) }
    private fun show(decks: List<Deck> = listOf(KnowledgeFixtures.rawDeck()), fontScale: Float = 1f,
        registry: ActivityResultRegistryOwner? = null) {
        ui.setContent { TrainerTheme {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale),
                LocalActivityResultRegistryOwner provides requireNotNull(registry ?: LocalActivityResultRegistryOwner.current)) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { EffectCenterPanel(controller, decks) }
            }
        } }
        idle()
    }
    private fun idle() {
        ui.waitForIdle()
        ui.waitUntil(20_000) { !controller.state.value.busy }
        ui.waitForIdle()
    }
    private fun area(name: EffectCenterArea) { ui.onNodeWithTag("effects-area-${name.name}").performScrollTo().performClick(); idle() }
    @Test fun codexInstructionIsOptionalCopyableAndDoesNotExposeChatGPT() {
        show()
        ui.runOnIdle { controller.analyze(KnowledgeFixtures.rawDeck().id) }; idle()
        text("Gerar instrução para Codex").performScrollTo().performClick(); idle()
        text("Instrução para Codex").assertExists()
        text("Copiar conteúdo").performClick(); idle()
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue(EffectAndroidFiles.clipboard(context).contains("# Implementação de efeitos"))
        text("Salvar .md").assertExists()
        text("Fechar").performClick(); idle()
        text("Abrir ChatGPT").assertDoesNotExist()
        ui.onNodeWithTag("effects-json").assertDoesNotExist()
        assertTrue(runBlocking { knowledge.current().isEmpty() })
        evidence("codex-instruction")
    }
    private fun text(value: String) = ui.onNodeWithText(value)
    private fun evidence(name: String) {
        val root = File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "stage67-device-evidence").also { it.mkdirs() }
        File(root, "ui-$name.txt").writeText(ui.onRoot().printToString())
        File(root, "ui-$name.png").outputStream().use { output -> ui.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, output) }
    }
    @Test fun fiveAreasNavigateWithEmptyStatesAndNoActivation() {
        show(emptyList())
        text("Nenhum deck salvo. Importe uma lista em Meus Decks.").assertExists()
        area(EffectCenterArea.OVERVIEW)
        text("Gerar prompt para ChatGPT").assertDoesNotExist()
        area(EffectCenterArea.REVIEW)
        ui.onNodeWithTag("effects-save-approved").assertDoesNotExist()
        area(EffectCenterArea.LIBRARY)
        text("Nenhuma definição adicional aprovada. Os efeitos nativos continuam disponíveis.").assertExists()
        area(EffectCenterArea.TRANSFER)
        text("Exportar conhecimento").assertIsNotEnabled()
        evidence("phone-empty")
    }
    @Test fun smallPhoneEnlargedFontsNavigationRemainsScrollable() {
        show(fontScale = 1.6f)
        EffectCenterArea.entries.forEach { area(it) }
        text("Importar conhecimento").performScrollTo().assertIsDisplayed()
        evidence("phone-font160")
    }
    @Test fun phoneReportsCoverageIndependentlyFromLegality() {
        show(); ui.runOnIdle { controller.analyze(KnowledgeFixtures.rawDeck().id) }; idle()
        ui.onNodeWithTag("effects-coverage").performScrollTo().assertIsDisplayed()
        text("Cobertura não é legalidade do deck. O formato competitivo não é verificado.").assertExists()
        assertFalse(controller.state.value.report!!.coverageComplete)
        evidence("phone-overview")
    }
    private fun generate(): EffectPromptBatch {
        ui.runOnIdle { controller.analyze(KnowledgeFixtures.rawDeck().id) }; idle()
        area(EffectCenterArea.OVERVIEW)
        ui.runOnIdle { controller.generate(60000, 10) }; idle()
        return controller.state.value.batches.single()
    }
    private fun portableFixture(): ByteArray = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TrainerDatabase::class.java).allowMainThreadQueries().build()
        try {
            val sourceKnowledge = KnowledgeRepository(source)
            val store = RoomCatalogStore(source.catalogDao())
            KnowledgeFixtures.references().forEach { (key, identity) -> store.put(CatalogCacheRecord("card:$key", Json.encodeToString(identity), 1)) }
            val sourceCatalog = CardCatalogRepository(store, CatalogRemote { error("Offline fixture") })
            val report = controller.state.value.report!!
            val batch = EffectAssistanceStore(sourceKnowledge).generate(report).single()
            val importer = EffectResponseImporter(sourceKnowledge, sourceCatalog)
            val preview = importer.preview(response(batch), batch.requestKey)
            importer.approve(preview, KnowledgeSemanticApproval(preview.packageId!!, preview.definitionDigests, "Isolated portable fixture"))
            KnowledgeTransferService(sourceKnowledge, sourceCatalog).export()
        } finally { source.close() }
    }
    private fun response(batch: EffectPromptBatch): String = EffectPackageCodec.encode(SoloEffectPackage(1, 1,
        EffectCapabilities.knownCapabilities.sorted(), batch.components.map { ExternalEffectDefinition(it.reference, it.referenceDigest,
            it.definitionVersion, ExternalEffectProgram(1, "PLAY_TRAINER", listOf(ExternalEffectInstruction("DRAW", 2)))) },
        EffectProvenance("UI_ISOLATED", batch.createdAt), batch.requestId, batch.batchId))
    @Test fun wizardValidatesInvalidJSONWithoutExposingApprovalAndSupportsCancellation() {
        show(); generate()
        val batch = controller.state.value.batches.single()
        ui.runOnIdle { controller.response("{invalid}", batch.requestKey) }; idle()
        ui.onNodeWithTag("effects-json").assertDoesNotExist()
        text("Gerar prompt para ChatGPT").assertDoesNotExist()
        assertEquals(EffectReviewStatus.INVALID, controller.state.value.response?.status)
        ui.onNodeWithTag("effects-save-approved").assertDoesNotExist()
        // Invalid reviews can be abandoned by switching back; no persistence was changed.
        area(EffectCenterArea.OVERVIEW)
        assertTrue(runBlocking { knowledge.current().isEmpty() })
        evidence("invalid-json")
    }
    @Test fun reviewRequiresExplicitApprovalShowsIndependentEvidencePersistsAndAllowsSafeDeactivation() {
        show(); generate()
        val bytes = portableFixture()
        ui.runOnIdle { controller.importKnowledge(bytes) }; idle()
        text("Texto, identidade e digest correspondem ao catálogo local independente.").assertExists()
        ui.onNodeWithTag("effects-save-approved").performScrollTo().assertIsNotEnabled()
        ui.onNodeWithText("Registro da revisão (3–500 caracteres)").performScrollTo().performTextInput("Conferido no teste isolado")
        ui.onNode(isToggleable()).performScrollTo().performClick()
        ui.onNodeWithTag("effects-save-approved").performScrollTo().performClick(); idle()
        assertEquals(1, runBlocking { knowledge.current().size })
        area(EffectCenterArea.LIBRARY)
        text("Desativar revisão 1").performScrollTo().performClick()
        text("Cancelar").performClick(); idle()
        assertEquals(1, runBlocking { knowledge.current().size })
        text("Desativar revisão 1").performScrollTo().performClick()
        text("Confirmar").performClick(); idle()
        assertTrue(runBlocking { knowledge.current().isEmpty() })
        assertEquals(1, controller.state.value.library.size)
        evidence("library-deactivated")
    }

    @Test fun portableKnowledgePersistsAcrossReopenAndHandlesDuplicatesAndReversal() = runBlocking {
        val report = DeckEffectAnalysisService(local, catalog, knowledge).analyze(KnowledgeFixtures.rawDeck())
        val batch = EffectAssistanceStore(knowledge).generate(report).single()
        val importer = EffectResponseImporter(knowledge, catalog)
        val review = importer.preview(response(batch), batch.requestKey)
        assertEquals(EffectReviewStatus.REQUIRES_REVIEW, review.status)
        importer.approve(review, KnowledgeSemanticApproval(review.packageId!!, review.definitionDigests, "Isolated device semantic review"))
        val bytes = KnowledgeTransferService(knowledge, catalog).export()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "stage67-portable-${java.util.UUID.randomUUID()}.db")
        fun open() = Room.databaseBuilder(context, TrainerDatabase::class.java, file.absolutePath).build()
        var destination = open()
        try {
            val store = RoomCatalogStore(destination.catalogDao())
            KnowledgeFixtures.references().forEach { (key, identity) -> store.put(CatalogCacheRecord("card:$key", Json.encodeToString(identity), 1)) }
            val targetCatalog = CardCatalogRepository(store, CatalogRemote { error("Offline device transfer") })
            val targetKnowledge = KnowledgeRepository(destination)
            val transfer = KnowledgeTransferService(targetKnowledge, targetCatalog)
            val preview = transfer.preview(bytes)
            assertEquals(EffectReviewStatus.REQUIRES_REVIEW, preview.status)
            val imported = transfer.approve(preview, KnowledgeTransferApproval(preview.contentDigest, preview.definitionDigests, "Isolated device transfer approval"))
            assertEquals(EffectReviewStatus.DUPLICATE, transfer.preview(bytes).status)
            targetKnowledge.revertImport(imported.packageId, "Isolated safe reversal")
            assertTrue(targetKnowledge.current().isEmpty())
            val revision = targetKnowledge.libraryEntries().single()
            targetKnowledge.activate(revision.record.id, revision.generation, "Explicit isolated reactivation")
            destination.close(); destination = open()
            val reopened = KnowledgeRepository(destination)
            assertEquals(1, reopened.current().size)
            assertEquals(1, reopened.libraryEntries().size)
            assertTrue(DeckEffectAnalysisService(LocalTrainerRepository(destination.dao()),
                CardCatalogRepository(RoomCatalogStore(destination.catalogDao()), CatalogRemote { error("Offline") }), reopened)
                .analyze(KnowledgeFixtures.rawDeck()).coverageComplete)
            assertEquals(1, destination.knowledgeDao().imports().size)
        } finally { destination.close() }
    }
    @Test fun busyControlsRejectRepeatActionsAndRecoverableMessagesDoNotChangeLibrary() {
        show()
        ui.runOnIdle { controller.externalError("Seleção cancelada; biblioteca preservada.") }
        ui.onNodeWithTag("effects-message").assertTextEquals("Seleção cancelada; biblioteca preservada.")
        ui.runOnIdle { controller.initialize(); controller.initialize() }; idle()
        assertEquals(0, controller.state.value.activeDefinitions)
        area(EffectCenterArea.REVIEW)
        ui.onNodeWithTag("effects-save-approved").assertDoesNotExist()
    }
    @Test fun cancelNativeFileSelectionPreservesTheLibraryAndReturnsToTransfer() {
        var launches = 0
        val owner = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    launches++
                    dispatchResult(requestCode, Activity.RESULT_CANCELED, null as Intent?)
                }
            }
        }
        show(registry = owner); area(EffectCenterArea.TRANSFER)
        text("Importar conhecimento").performScrollTo().performClick(); idle()
        assertEquals(1, launches)
        ui.onNodeWithTag("effects-message").assertTextEquals("Importação cancelada; biblioteca preservada.")
        assertTrue(runBlocking { knowledge.current().isEmpty() })
        assertNull(controller.state.value.transfer)
        evidence("file-cancel")
    }
}
