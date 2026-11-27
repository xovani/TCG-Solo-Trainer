package br.com.solotrainer.ui

import android.content.Context
import android.os.Looper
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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File

/** ComponentActivity from ui-test-manifest, isolated in-memory Room, no MainActivity or real user files. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h740dp")
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class EffectCenterUiTest {
    @get:Rule val ui = createComposeRule()
    private lateinit var db: TrainerDatabase
    private lateinit var controller: EffectCenterController
    private lateinit var knowledge: KnowledgeRepository
    private lateinit var local: LocalTrainerRepository
    private lateinit var catalog: CardCatalogRepository
    private lateinit var scope: CoroutineScope
    @Before fun setup() = runBlocking {
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val context = RuntimeEnvironment.getApplication() as Context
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
        ui.waitUntil(20_000) { shadowOf(Looper.getMainLooper()).idle(); !controller.state.value.busy }
        ui.waitForIdle()
    }
    private fun area(name: EffectCenterArea) { ui.onNodeWithTag("effects-area-${name.name}").performScrollTo().performClick(); idle() }
    @Test fun `Codex instruction is optional copyable and has no ChatGPT UI`() {
        show()
        ui.runOnIdle { controller.analyze(KnowledgeFixtures.rawDeck().id) }; idle()
        text("Gerar instrução para Codex").performScrollTo().performClick(); idle()
        text("Instrução para Codex").assertExists()
        text("Copiar conteúdo").performClick(); idle()
        val context = RuntimeEnvironment.getApplication() as Context
        assertTrue(EffectAndroidFiles.clipboard(context).contains("# Implementação de efeitos"))
        text("Salvar .md").assertExists()
        text("Fechar").performClick(); idle()
        text("Abrir ChatGPT").assertDoesNotExist()
        ui.onNodeWithTag("effects-json").assertDoesNotExist()
        assertTrue(runBlocking { knowledge.current().isEmpty() })
    }
    private fun text(value: String) = ui.onNodeWithText(value)
    private fun evidence(name: String) {
        val root = generateSequence(File(System.getProperty("user.dir")!!)) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
        File(root, "app/build/reports/effects-stage67/ui-$name.txt").also { it.parentFile?.mkdirs() }.writeText(ui.onRoot().printToString())
    }
    @Test fun `five areas navigate with empty states and no activation`() {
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
    @Test @Config(qualifiers = "w320dp-h640dp") fun `small phone enlarged fonts navigation remains scrollable`() {
        show(fontScale = 1.6f)
        EffectCenterArea.entries.forEach { area(it) }
        text("Importar conhecimento").performScrollTo().assertIsDisplayed()
        evidence("phone-font160")
    }
    @Test @Config(qualifiers = "w1000dp-h600dp-land") fun `tablet landscape reports coverage independently from legality`() {
        show(); ui.runOnIdle { controller.analyze(KnowledgeFixtures.rawDeck().id) }; idle()
        ui.onNodeWithTag("effects-coverage").performScrollTo().assertIsDisplayed()
        text("Cobertura não é legalidade do deck. O formato competitivo não é verificado.").assertExists()
        assertFalse(controller.state.value.report!!.coverageComplete)
        evidence("tablet-overview")
    }
    private fun generate(): EffectPromptBatch {
        ui.runOnIdle { controller.analyze(KnowledgeFixtures.rawDeck().id) }; idle()
        area(EffectCenterArea.OVERVIEW)
        ui.runOnIdle { controller.generate(60000, 10) }; idle()
        return controller.state.value.batches.single()
    }
    private fun portableFixture(): ByteArray = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication() as Context, TrainerDatabase::class.java).allowMainThreadQueries().build()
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
    @Test fun `wizard validates invalid JSON without exposing approval and supports cancellation`() {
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
    @Test fun `review requires explicit approval shows independent evidence persists and allows safe deactivation`() {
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
    @Test fun `busy controls reject repeat actions and recoverable messages do not change library`() {
        show()
        ui.runOnIdle { controller.externalError("Seleção cancelada; biblioteca preservada.") }
        ui.onNodeWithTag("effects-message").assertTextEquals("Seleção cancelada; biblioteca preservada.")
        ui.runOnIdle { controller.initialize(); controller.initialize() }; idle()
        assertEquals(0, controller.state.value.activeDefinitions)
        area(EffectCenterArea.REVIEW)
        ui.onNodeWithTag("effects-save-approved").assertDoesNotExist()
    }
    @Test fun `cancel native file selection preserves the library and returns to transfer`() {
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
