package br.com.solotrainer.data

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class AssistedKnowledgeFlowTest {
    private val context get() = RuntimeEnvironment.getApplication() as Context
    private val opened = mutableListOf<TrainerDatabase>()
    private fun memory() = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).allowMainThreadQueries().build().also { opened += it }
    private val diskContext by lazy {
        val root = generateSequence(File(System.getProperty("user.dir")!!)) { it.parentFile }.first { File(it, "settings.gradle.kts").exists() }
        val folder = File(root, "app/build/isolated-room/${UUID.randomUUID()}").also { it.mkdirs() }
        object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getDatabasePath(name: String) = File(folder, name)
            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?) = SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?, errorHandler: DatabaseErrorHandler?) =
                SQLiteDatabase.openDatabase(getDatabasePath(name).path, factory, SQLiteDatabase.CREATE_IF_NECESSARY, errorHandler)
        }
    }
    private fun disk() = Room.databaseBuilder(diskContext, TrainerDatabase::class.java, "flow.db").allowMainThreadQueries().build().also { opened += it }
    @After fun close() { opened.forEach { it.close() }; CardCatalog.installAutomatic(emptyList()) }
    private data class Env(val db: TrainerDatabase, val knowledge: KnowledgeRepository, val catalog: CardCatalogRepository,
        val local: LocalTrainerRepository, val analysis: DeckEffectAnalysisService, val assistance: EffectAssistanceStore,
        val responses: EffectResponseImporter, val transfer: KnowledgeTransferService)
    private suspend fun env(db: TrainerDatabase = memory(), cache: Boolean = true, saveDeck: Boolean = true): Env {
        val store = RoomCatalogStore(db.catalogDao())
        if (cache) KnowledgeFixtures.references().forEach { (key, identity) -> store.put(CatalogCacheRecord("card:$key", Json.encodeToString(identity), 1)) }
        val knowledge = KnowledgeRepository(db); val local = LocalTrainerRepository(db.dao())
        if (saveDeck) local.save(KnowledgeFixtures.rawDeck())
        val catalog = CardCatalogRepository(store, CatalogRemote { error("Rede não autorizada neste teste offline: $it") })
        return Env(db, knowledge, catalog, local, DeckEffectAnalysisService(local, catalog, knowledge), EffectAssistanceStore(knowledge),
            EffectResponseImporter(knowledge, catalog), KnowledgeTransferService(knowledge, catalog, { "2026-10-17T20:00:00Z" }))
    }
    private suspend fun batch(e: Env) = e.assistance.generate(e.analysis.analyze(KnowledgeFixtures.rawDeck()), generator =
        EffectPromptGenerator({ "flow-${UUID.randomUUID()}" }, { "2026-10-17T20:00:00Z" })).single()
    private fun response(batch: EffectPromptBatch): SoloEffectPackage = SoloEffectPackage(1, 1, EffectCapabilities.knownCapabilities.sorted(),
        batch.components.map { ExternalEffectDefinition(it.reference, it.referenceDigest, it.definitionVersion,
            ExternalEffectProgram(1, "PLAY_TRAINER", listOf(ExternalEffectInstruction("DRAW", 2)))) },
        EffectProvenance("CHATGPT_MANUAL", batch.createdAt), batch.requestId, batch.batchId)
    private suspend fun install(e: Env): KnowledgeImportResult {
        val b = batch(e); val review = e.responses.preview(EffectPackageCodec.encode(response(b)), b.requestKey)
        assertEquals(EffectReviewStatus.REQUIRES_REVIEW, review.status)
        return e.responses.approve(review, KnowledgeSemanticApproval(review.packageId!!, review.definitionDigests, "Revisão isolada de compra de duas cartas"))
    }
    private suspend fun import(e: Env, bytes: ByteArray): KnowledgeImportResult {
        val r = e.transfer.preview(bytes); assertEquals(r.diagnostics.toString(), EffectReviewStatus.REQUIRES_REVIEW, r.status)
        return e.transfer.approve(r, KnowledgeTransferApproval(r.contentDigest, r.definitionDigests, "Revisão no dispositivo B isolado"))
    }
    private suspend inline fun rejects(crossinline block: suspend () -> Unit) {
        try { block(); fail("Operação deveria ser rejeitada") } catch (_: IllegalArgumentException) { }
    }
    @Test fun `complete deck prompt response review activation export import and reuse cycle works offline between independent Room databases`() = runBlocking {
        val a = env(); val b = env()
        assertEquals(1, a.analysis.analyze(KnowledgeFixtures.rawDeck()).counts[DeckReferenceStatus.PENDING])
        install(a)
        assertTrue(a.analysis.analyze(KnowledgeFixtures.rawDeck()).coverageComplete)
        val bytes = a.transfer.export(); import(b, bytes)
        assertTrue(b.analysis.analyze(KnowledgeFixtures.rawDeck()).coverageComplete)
        val other = KnowledgeFixtures.rawDeck().copy(id = "another", name = "Another compatible deck")
        assertTrue(b.analysis.analyze(other).coverageComplete)
        assertEquals(a.knowledge.current().map { it.definition }, b.knowledge.current().map { it.definition })
        val resolved = KnowledgeCardResolver.resolve(other, KnowledgeFixtures.references(), b.knowledge.current())
        val session = KnowledgeFixtures.session(resolved, "portable-execution")
        val after = KnowledgeFixtures.play(session)
        assertEquals(2, after.state.botPrivateHand.size - session.state.botPrivateHand.size + 1)
        PlayerId.entries.forEach { CardAccounting.requireComplete(after.state, it) }
    }
    @Test fun `prompt lots and imported knowledge survive close reopen and request resumption`() = runBlocking {
        val firstDb = disk(); val a = env(firstDb); val generated = batch(a)
        firstDb.close()
        val secondDb = disk(); val resumed = env(secondDb, cache = false, saveDeck = false)
        assertEquals(generated, resumed.assistance.batch(generated.requestKey))
        assertEquals(generated, resumed.assistance.batches().single())
        val review = resumed.responses.preview(EffectPackageCodec.encode(response(generated)), generated.requestKey)
        resumed.responses.approve(review, KnowledgeSemanticApproval(review.packageId!!, review.definitionDigests, "Revisado após retomada"))
        secondDb.close()
        val reopened = env(disk(), cache = false, saveDeck = false)
        assertTrue(reopened.analysis.analyze(KnowledgeFixtures.rawDeck()).coverageComplete)
        assertTrue(generated.requestKey in reopened.assistance.resolvedBatchKeys())
        assertEquals(1, reopened.knowledge.current().size)
    }
    @Test fun `invalid responses wrong batch digest unknown opcode and unresolved clauses cannot activate`() = runBlocking {
        val e = env(); val b = batch(e); val good = response(b); val def = good.definitions.single()
        val inputs = listOf("bad json", EffectPackageCodec.encode(good).dropLast(4),
            EffectPackageCodec.encode(good.copy(batchId = "another-batch")),
            EffectPackageCodec.encode(good.copy(definitions = listOf(def.copy(referenceDigest = "wrong")))) ,
            EffectPackageCodec.encode(good.copy(definitions = listOf(def.copy(program = def.program!!.copy(instructions = listOf(ExternalEffectInstruction("RUN_SCRIPT"))))))),
            EffectPackageCodec.encode(good.copy(definitions = listOf(def.copy(program = null, diagnostics = listOf(UnresolvedEffectClause("COST", "Unknown cost")))))))
        inputs.forEach { text ->
            val r = e.responses.preview(text, b.requestKey)
            assertNotEquals(EffectReviewStatus.REQUIRES_REVIEW, r.status)
        }
        assertTrue(e.knowledge.current().isEmpty()); assertTrue(e.db.knowledgeDao().imports().isEmpty())
    }
    @Test fun `outer Markdown can be pasted and approval must match package and exact definitions`() = runBlocking {
        val e = env(); val b = batch(e)
        val r = e.responses.preview("```json\n${EffectPackageCodec.encode(response(b))}\n```", b.requestKey)
        assertEquals(EffectReviewStatus.REQUIRES_REVIEW, r.status)
        rejects { e.responses.approve(r, KnowledgeSemanticApproval("wrong", r.definitionDigests, "Revisão explícita")) }
        rejects { e.responses.approve(r, KnowledgeSemanticApproval(r.packageId!!, setOf("wrong"), "Revisão explícita")) }
        assertTrue(e.knowledge.current().isEmpty())
        e.responses.approve(r, KnowledgeSemanticApproval(r.packageId!!, r.definitionDigests, "Revisão explícita"))
        assertEquals(EffectReviewStatus.DUPLICATE, e.responses.preview(EffectPackageCodec.encode(response(b)), b.requestKey).status)
    }
    @Test fun `changed independent evidence blocks response and transfer approval after preview`() = runBlocking {
        val a = env(); val b = batch(a)
        val review = a.responses.preview(EffectPackageCodec.encode(response(b)), b.requestKey)
        val changed = KnowledgeFixtures.trainer(3)
        a.db.catalogDao().put(CatalogCacheRecord("card:NEW:1", Json.encodeToString(changed), 2))
        rejects { a.responses.approve(review, KnowledgeSemanticApproval(review.packageId!!, review.definitionDigests, "Revisão anterior")) }
        assertTrue(a.knowledge.current().isEmpty())
        val source = env(); install(source); val bytes = source.transfer.export(); val dest = env()
        val transfer = dest.transfer.preview(bytes)
        dest.db.catalogDao().put(CatalogCacheRecord("card:NEW:1", Json.encodeToString(changed), 2))
        rejects { dest.transfer.approve(transfer, KnowledgeTransferApproval(transfer.contentDigest, transfer.definitionDigests, "Revisão anterior")) }
        assertTrue(dest.knowledge.current().isEmpty())
    }
    @Test fun `transfer without independent metadata is rejected despite valid self consistent integrity`() = runBlocking {
        val a = env(); install(a); val bytes = a.transfer.export(); val b = env(cache = false)
        val review = b.transfer.preview(bytes)
        assertEquals(EffectReviewStatus.INCOMPATIBLE, review.status)
        assertTrue(review.diagnostics.any { it.contains("Referência independente") })
        assertTrue(b.knowledge.current().isEmpty()); assertTrue(b.db.knowledgeDao().imports().isEmpty())
    }
    @Test fun `repeated portable import is idempotent and does not reactivate a local deactivation`() = runBlocking {
        val a = env(); install(a); val bytes = a.transfer.export(); val b = env(); import(b, bytes)
        val before = b.db.knowledgeDao().imports().size
        assertEquals(EffectReviewStatus.DUPLICATE, b.transfer.preview(bytes).status)
        val head = b.db.knowledgeDao().heads().single(); b.knowledge.deactivate(head.effectKey, head.generation, "Decisão local explícita")
        assertEquals(EffectReviewStatus.DUPLICATE, b.transfer.preview(bytes).status)
        assertTrue(b.knowledge.current().isEmpty()); assertEquals(before, b.db.knowledgeDao().imports().size)
        assertEquals(1, b.db.knowledgeDao().revisions().size)
    }
    @Test fun `same revision different contents and unknown older revision produce explicit conflicts`() = runBlocking {
        val a = env(); install(a); val bytes = a.transfer.export(); val original = KnowledgePackageCodec.decode(bytes)
        val b = env(); import(b, bytes)
        val row = original.definitions.single()
        val modified = row.definition.copy(program = row.definition.program!!.copy(instructions = listOf(ExternalEffectInstruction("DRAW", 3))))
        val conflict = KnowledgePackageCodec.create(listOf(row.copy(definition = modified, definitionDigest = KnowledgePackageCodec.definitionDigest(modified))), original.manifest.createdAt)
        assertEquals(EffectReviewStatus.CONFLICT, b.transfer.preview(KnowledgePackageCodec.encode(conflict)).status)
        val newer = env(); KnowledgeFixtures.install(newer.knowledge, KnowledgeFixtures.pkg(version = 2))
        val old = newer.transfer.preview(bytes)
        assertEquals(EffectReviewStatus.CONFLICT, old.status); assertTrue(old.conflicts.any { it.code == "OLDER_VERSION" })
        assertEquals(2, newer.knowledge.current().single().definition.definitionVersion)
    }
    @Test fun `a different incoming revision cannot override a later local deactivation`() = runBlocking {
        val a = env(); install(a); val bytes = a.transfer.export(); val b = env(); import(b, bytes)
        val head = b.db.knowledgeDao().heads().single(); b.knowledge.deactivate(head.effectKey, head.generation, "Decisão local posterior")
        val original = KnowledgePackageCodec.decode(bytes); val row = original.definitions.single()
        val updated = row.definition.copy(definitionVersion = 2)
        val newer = KnowledgePackageCodec.create(listOf(row.copy(definition = updated, definitionDigest = KnowledgePackageCodec.definitionDigest(updated), revisionId = "${row.effectKey}:2")), original.manifest.createdAt)
        val review = b.transfer.preview(KnowledgePackageCodec.encode(newer))
        assertEquals(EffectReviewStatus.CONFLICT, review.status); assertTrue(review.conflicts.any { it.code == "LOCAL_DEACTIVATION" })
        assertTrue(b.knowledge.current().isEmpty())
    }
    @Test fun `reexport preserves original provenance but not human notes or request names`() = runBlocking {
        val a = env(); install(a); val bytes = a.transfer.export(); val b = env(); import(b, bytes)
        val again = KnowledgePackageCodec.decode(b.transfer.export()); val original = KnowledgePackageCodec.decode(bytes)
        assertEquals(original.definitions, again.definitions)
        val raw = b.transfer.export().toString(Charsets.UTF_8)
        assertFalse(raw.contains("Revisão no dispositivo")); assertFalse(raw.contains("Isolated knowledge deck")); assertFalse(raw.contains("requestId"))
    }
    @Test fun `portable merge retains unrelated local definitions and supports safe package reversal`() = runBlocking {
        val a = env(); install(a); val bytes = a.transfer.export(); val b = env()
        val otherIdentity = KnowledgeFixtures.trainer(id = CardId("NEW", "003"))
        KnowledgeFixtures.install(b.knowledge, KnowledgeFixtures.pkg(identity = otherIdentity, request = "unrelated"))
        val unrelated = b.knowledge.current().single().pin
        val imported = import(b, bytes)
        assertEquals(2, b.knowledge.current().size)
        b.knowledge.revertImport(imported.packageId, "Reversão isolada de transferência")
        assertEquals(listOf(unrelated), b.knowledge.current().map { it.pin })
        assertEquals(2, b.db.knowledgeDao().revisions().size)
    }
    @Test fun `transfer approval rejects stale library generations and mismatched hash`() = runBlocking {
        val a = env(); install(a); val b = env(); val review = b.transfer.preview(a.transfer.export())
        rejects { b.transfer.approve(review, KnowledgeTransferApproval("wrong", review.definitionDigests, "Aprovação inválida")) }
        KnowledgeFixtures.install(b.knowledge, KnowledgeFixtures.pkg(identity = KnowledgeFixtures.trainer(id = CardId("NEW", "003")), request = "concurrent"))
        rejects { b.transfer.approve(review, KnowledgeTransferApproval(review.contentDigest, review.definitionDigests, "Aprovação obsoleta")) }
        assertEquals(1, b.knowledge.current().size)
    }
    @Test fun `multi definition response transaction rolls back all inserts and preserves saved data on SQL failure`() = runBlocking {
        val e = env()
        val identities = listOf(KnowledgeFixtures.trainer(), KnowledgeFixtures.trainer(id = CardId("NEW", "003")))
        identities.forEach { e.db.catalogDao().put(CatalogCacheRecord("card:${catalogKey(it.id)}", Json.encodeToString(it), 1)) }
        val d = Deck("two", "two", identities.map { DeckEntry(CardDefinition(it.id, it.english.name), 30) }); e.local.save(d)
        val before = e.local.decks.first()
        val b = e.assistance.generate(e.analysis.analyze(d)).single()
        val r = e.responses.preview(EffectPackageCodec.encode(response(b)), b.requestKey)
        assertEquals(EffectReviewStatus.REQUIRES_REVIEW, r.status)
        e.db.openHelper.writableDatabase.execSQL("CREATE TRIGGER force_failure BEFORE INSERT ON effect_revisions WHEN NEW.cardKey = 'NEW:3' BEGIN SELECT RAISE(ABORT, 'isolated test'); END")
        try { e.responses.approve(r, KnowledgeSemanticApproval(r.packageId!!, r.definitionDigests, "Aprovação isolada")); fail("SQL deveria abortar") } catch (_: android.database.sqlite.SQLiteException) { }
        assertTrue(e.db.knowledgeDao().imports().isEmpty()); assertTrue(e.db.knowledgeDao().revisions().isEmpty()); assertTrue(e.db.knowledgeDao().heads().isEmpty())
        assertEquals(before, e.local.decks.first())
    }
    @Test fun `existing saved session and undo remain unchanged after portable import and library reversal`() = runBlocking {
        val a = env(); install(a)
        val session = KnowledgeFixtures.session(KnowledgeFixtures.resolved(a.knowledge.current()), "frozen-portable")
        a.local.save(session); val before = a.db.dao().session(session.state.id)!!.payload
        val b = env(); import(b, a.transfer.export())
        a.knowledge.revertImport(a.db.knowledgeDao().imports().single().id, "Reversão posterior")
        assertEquals(before, a.db.dao().session(session.state.id)!!.payload)
        val after = KnowledgeFixtures.play(a.local.find(session.state.id)!!)
        val undone = SessionSetup.undo(after, 4)
        assertEquals(session.state, undone.state.copy(events = session.state.events))
        assertEquals(session.state.effectKnowledge, undone.state.effectKnowledge)
    }
    @Test fun `request evidence and prompt metadata cannot be silently overwritten and empty export is clear`() = runBlocking {
        val e = env(); val r = e.analysis.analyze(KnowledgeFixtures.rawDeck())
        val generator = EffectPromptGenerator({ "immutable-request" }, { "2026-10-17T20:00:00Z" })
        val first = e.assistance.generate(r, generator = generator)
        assertEquals(first, e.assistance.generate(r, generator = generator))
        assertEquals(2, e.db.knowledgeDao().requests().size)
        rejects { e.assistance.generate(r.copy(deckName = "changed"), generator = generator) }
        assertEquals(first, e.assistance.batches())
        rejects { e.transfer.export() }
    }
}
