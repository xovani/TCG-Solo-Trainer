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
import kotlinx.serialization.json.*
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
class KnowledgeRoomTest {
    private val context get() = RuntimeEnvironment.getApplication() as Context
    private val databaseContext by lazy {
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir")))) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }
        // sqlite4java on Windows has a shorter native path limit than Java/NIO. No user databases here.
        val folder = File(root, "app/build/isolated-room/${UUID.randomUUID()}").also { it.mkdirs() }
        object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getDatabasePath(name: String) = File(folder, name)
            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?): SQLiteDatabase =
                SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name), factory)
            override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?, errorHandler: DatabaseErrorHandler?): SQLiteDatabase =
                SQLiteDatabase.openDatabase(getDatabasePath(name).path, factory, SQLiteDatabase.CREATE_IF_NECESSARY, errorHandler)
        }
    }
    private val databases = mutableListOf<TrainerDatabase>()
    private fun memory() = Room.inMemoryDatabaseBuilder(context, TrainerDatabase::class.java).allowMainThreadQueries().build().also { databases += it }
    private fun disk(name: String) = Room.databaseBuilder(databaseContext, TrainerDatabase::class.java, name)
        .addMigrations(TrainerDatabase.MIGRATION_1_2, TrainerDatabase.MIGRATION_2_3).allowMainThreadQueries().build().also { databases += it }
    @After fun cleanup() { databases.filter { it.isOpen }.forEach { it.close() }; CardCatalog.installAutomatic(emptyList()) }

    @Test fun `migration from actual schema 2 preserves rows payloads and preference file`() = runBlocking {
        val name = "migration-${UUID.randomUUID()}.db"
        val root = generateSequence(File(requireNotNull(System.getProperty("user.dir")))) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }
        val schema = Json.parseToJsonElement(File(root, "app/schemas/br.com.solotrainer.data.TrainerDatabase/2.json").readText()).jsonObject.getValue("database").jsonObject
        val preferences = PreferencesRepository(context)
        preferences.setDifficulty(Difficulty.COMPETITIVE)
        assertEquals(Difficulty.COMPETITIVE, preferences.preferences.first().difficulty)
        val preferenceFile = File(context.filesDir, "datastore/trainer_preferences.preferences_pb")
        // preferencesDataStore is a process-wide delegate; other Robolectric tests may have
        // initialized it against another sandbox. Only assert byte preservation when this
        // sandbox actually owns its backing file; always verify the exposed preference value.
        val preferenceBytes = preferenceFile.takeIf { it.isFile }?.readBytes()
        val payload = "preserve exact user payload including unknown legacy fields"
        databaseContext.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { old ->
            schema.getValue("entities").jsonArray.forEach { entity ->
                val e = entity.jsonObject
                old.execSQL(e.getValue("createSql").jsonPrimitive.content.replace("\${TABLE_NAME}", e.getValue("tableName").jsonPrimitive.content))
            }
            schema.getValue("setupQueries").jsonArray.forEach { old.execSQL(it.jsonPrimitive.content) }
            old.execSQL("INSERT INTO decks(id,payload) VALUES(?,?)", arrayOf("kept-deck", payload))
            old.execSQL("INSERT INTO sessions(id,payload,updatedAt) VALUES(?,?,?)", arrayOf<Any>("kept-session", payload, 123))
            old.execSQL("INSERT INTO card_catalog(`key`,payload,updatedAt) VALUES(?,?,?)", arrayOf<Any>("kept-cache", payload, 456))
            old.version = 2
        }
        val db = disk(name)
        assertEquals(payload, db.dao().decks().first().single().payload)
        assertEquals(SessionRecord("kept-session", payload, 123), db.dao().session("kept-session"))
        assertEquals(payload, db.catalogDao().get("kept-cache")!!.payload)
        assertEquals(3, db.openHelper.readableDatabase.version)
        assertTrue(db.knowledgeDao().revisions().isEmpty())
        preferenceBytes?.let { assertArrayEquals(it, preferenceFile.readBytes()) }
        assertEquals(Difficulty.COMPETITIVE, preferences.preferences.first().difficulty)
        db.close()
        val reopened = disk(name)
        assertEquals(payload, reopened.dao().session("kept-session")!!.payload)
        assertEquals(payload, reopened.dao().decks().first().single().payload)
        preferenceBytes?.let { assertArrayEquals(it, preferenceFile.readBytes()) }
        assertEquals(Difficulty.COMPETITIVE, preferences.preferences.first().difficulty)
        Unit
    }
    @Test fun `approved effects and request evidence survive close and reopen`() = runBlocking {
        val name = "knowledge-${UUID.randomUUID()}.db"
        val first = disk(name); val repo = KnowledgeRepository(first)
        val imported = KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val active = repo.current(); assertEquals(1, active.size)
        first.close()
        val reopened = disk(name); val second = KnowledgeRepository(reopened)
        assertEquals(active, second.current())
        assertEquals(imported.packageId, reopened.knowledgeDao().imports().single().id)
        assertEquals(1, reopened.knowledgeDao().revisions().size)
        assertTrue(second.preview(EffectPackageCodec.encode(KnowledgeFixtures.pkg()).toByteArray(), "request-1|").validation.technicallyCompatible)
        Unit
    }
    @Test fun `repeat import is idempotent and does not reactivate a deliberately disabled revision`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db); val pkg = KnowledgeFixtures.pkg()
        val imported = KnowledgeFixtures.install(repo, pkg)
        val revision = db.knowledgeDao().revisions().single()
        repo.deactivate(revision.effectKey, 1, "Desativação explícita")
        assertTrue(repo.current().isEmpty())
        val again = KnowledgeFixtures.install(repo, pkg)
        assertTrue(again.duplicatePackage); assertEquals(imported.packageId, again.packageId)
        assertTrue(repo.current().isEmpty())
        assertEquals(1, db.knowledgeDao().revisions().size); assertEquals(1, db.knowledgeDao().imports().size)
        assertEquals(2, db.knowledgeDao().changes().size)
        Unit
    }
    @Test fun `revisions remain immutable and deactivation reversal uses generation protection`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val first = db.knowledgeDao().revisions().single()
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg(3, 2))
        val second = db.knowledgeDao().revisions().last()
        assertEquals(first, db.knowledgeDao().revision(first.id))
        assertEquals(3, repo.current().single().program.instructions.single().amount)
        repo.deactivate(first.effectKey, 2, "Pausar definição")
        val disabled = db.knowledgeDao().changes().single { it.kind == "DEACTIVATE" }
        assertTrue(repo.current().isEmpty())
        repo.revert(disabled.id, "Reverter desativação")
        assertEquals(second.id, repo.current().single().pin.revisionId)
        try { repo.revert(disabled.id, "Não deve repetir"); fail() } catch (_: IllegalArgumentException) { }
        try { repo.activate(first.id, 4, "Versão antiga sem autorização"); fail() } catch (_: IllegalArgumentException) { }
        repo.activate(first.id, 4, "Revisão anterior autorizada", allowOlderRevision = true)
        assertEquals(first.id, repo.current().single().pin.revisionId)
        assertEquals(2, db.knowledgeDao().revisions().size)
        Unit
    }
    @Test fun `same revision different content native override and stale preview are explicit conflicts`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val conflict = KnowledgeFixtures.preview(repo, KnowledgeFixtures.pkg(3, 1, request = "other-request"))
        assertTrue(conflict.conflicts.any { it.code == "REVISION_CONFLICT" })
        try { repo.commit(conflict, KnowledgeFixtures.approval(conflict)); fail() } catch (_: KnowledgeConflict) { }
        val pending = KnowledgeFixtures.preview(repo, KnowledgeFixtures.pkg(3, 2))
        val head = db.knowledgeDao().heads().single()
        repo.deactivate(head.effectKey, head.generation, "Biblioteca alterada após prévia")
        try { repo.commit(pending, KnowledgeFixtures.approval(pending)); fail() } catch (e: KnowledgeConflict) { assertEquals("STALE_PREVIEW", e.details.single().code) }
        val native = CardCatalog.realCards.first { it.category == CardCategory.TRAINER }
        val reference = KnowledgeFixtures.pkg().definitions.single().reference.let { it.copy(card = it.card.copy(setCode = native.id.setCode, number = native.id.number)) }
        val nativePkg = KnowledgeFixtures.pkg(request = "native").let { it.copy(definitions = it.definitions.map { d -> d.copy(reference = reference, referenceDigest = EffectPackageCodec.referenceDigest(reference)) }) }
        assertTrue(KnowledgeFixtures.preview(repo, nativePkg).conflicts.any { it.code == "NATIVE_PRIORITY" })
        assertEquals(1, db.knowledgeDao().revisions().size)
        Unit
    }
    @Test fun `SQL failure after inserting import revision and head rolls back the entire import`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        db.dao().putDeck(DeckRecord("sentinel-deck", "exact original deck"))
        db.dao().putSession(SessionRecord("sentinel-session", "exact original session", 7))
        db.catalogDao().put(CatalogCacheRecord("sentinel-cache", "exact original reference", 8))
        val plan = KnowledgeFixtures.preview(repo, KnowledgeFixtures.pkg())
        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_knowledge_history BEFORE INSERT ON effect_changes BEGIN SELECT RAISE(ABORT, 'isolated fault'); END")
        try { repo.commit(plan, KnowledgeFixtures.approval(plan)); fail() } catch (_: android.database.sqlite.SQLiteException) { }
        assertTrue(db.knowledgeDao().imports().isEmpty()); assertTrue(db.knowledgeDao().revisions().isEmpty())
        assertTrue(db.knowledgeDao().heads().isEmpty()); assertTrue(db.knowledgeDao().changes().isEmpty())
        assertNotNull(db.knowledgeDao().request(plan.requestKey))
        assertEquals("exact original deck", db.dao().decks().first().single().payload)
        assertEquals("exact original session", db.dao().session("sentinel-session")!!.payload)
        assertEquals("exact original reference", db.catalogDao().get("sentinel-cache")!!.payload)
        Unit
    }
    @Test fun `semantic approval must match the exact reviewed package and definitions`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        val plan = KnowledgeFixtures.preview(repo, KnowledgeFixtures.pkg())
        try { repo.commit(plan, KnowledgeSemanticApproval("wrong", plan.definitionDigests, "Review")); fail() } catch (_: IllegalArgumentException) { }
        try { repo.commit(plan, KnowledgeSemanticApproval(plan.packageId, emptySet(), "Review")); fail() } catch (_: IllegalArgumentException) { }
        assertTrue(db.knowledgeDao().imports().isEmpty()); assertTrue(db.knowledgeDao().revisions().isEmpty())
        Unit
    }
    @Test fun `two saved sessions execute their own revisions after library update reopen and undo`() = runBlocking {
        val name = "sessions-${UUID.randomUUID()}.db"
        val db = disk(name); val repo = KnowledgeRepository(db); val local = LocalTrainerRepository(db.dao())
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val first = KnowledgeFixtures.session(KnowledgeFixtures.resolved(repo.current()), "session-v1")
        local.save(first)
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg(3, 2))
        val second = KnowledgeFixtures.session(KnowledgeFixtures.resolved(repo.current(), 3), "session-v2")
        local.save(second)
        assertNotEquals(first.state.effectKnowledge!!.digest, second.state.effectKnowledge!!.digest)
        db.close()
        val reopened = disk(name); val saved = LocalTrainerRepository(reopened.dao())
        val old = saved.find("session-v1")!!; val newer = saved.find("session-v2")!!
        val oldPlayed = KnowledgeFixtures.play(old); val newPlayed = KnowledgeFixtures.play(newer)
        assertEquals(old.state.botPrivateHand.size + 1, oldPlayed.state.botPrivateHand.size) // consume one, draw two
        assertEquals(newer.state.botPrivateHand.size + 2, newPlayed.state.botPrivateHand.size)
        saved.save(oldPlayed)
        val undo = SessionSetup.undo(saved.find(old.state.id)!!, 3)
        assertEquals(old.state.effectKnowledge, undo.state.effectKnowledge)
        assertEquals(old.state.botPrivateHand, undo.state.botPrivateHand)
        assertEquals(oldPlayed.state.botPrivateHand, KnowledgeFixtures.play(undo).state.botPrivateHand)
        val heads = reopened.knowledgeDao().heads().single()
        KnowledgeRepository(reopened).deactivate(heads.effectKey, heads.generation, "Desativar sem mudar partidas")
        assertTrue(KnowledgeRepository(reopened).current().isEmpty())
        assertEquals(newPlayed.state.botPrivateHand, KnowledgeFixtures.play(newer).state.botPrivateHand)
        assertFalse(KnowledgeFixtures.resolved(emptyList()).entries.all { RulesCoverage.implemented(it.card) })
        Unit
    }
    @Test fun `revert import restores previous activation and retains every immutable version`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        val first = KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg())
        val old = repo.current().single()
        val second = KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg(3, 2))
        repo.revertImport(second.packageId, "Reverter pacote revisado")
        assertEquals(old, repo.current().single())
        assertEquals(2, db.knowledgeDao().revisions().size)
        try { repo.revertImport(first.packageId, "Não apagar atualização posterior"); fail() } catch (_: IllegalArgumentException) { }
        assertEquals(old, repo.current().single())
        Unit
    }
    @Test fun `inactive import can be activated explicitly and a stale request cannot be rewritten`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        val plan = KnowledgeFixtures.preview(repo, KnowledgeFixtures.pkg())
        repo.commit(plan, KnowledgeFixtures.approval(plan), activate = false)
        assertTrue(repo.current().isEmpty()); assertTrue(db.knowledgeDao().heads().isEmpty())
        val row = db.knowledgeDao().revisions().single()
        repo.activate(row.id, 0, "Ativação revisada")
        assertEquals(row.id, repo.current().single().pin.revisionId)
        val refs = KnowledgeFixtures.pkg(3).definitions.map { it.reference }
        try { repo.rememberRequest("request-1", null, refs); fail() } catch (_: IllegalArgumentException) { }
        assertEquals(row.id, repo.current().single().pin.revisionId)
        Unit
    }
    @Test fun `older incoming revisions and incompatible partial packages cannot overwrite active knowledge`() = runBlocking {
        val db = memory(); val repo = KnowledgeRepository(db)
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg(3, 2))
        val before = repo.current()
        val older = KnowledgeFixtures.preview(repo, KnowledgeFixtures.pkg())
        assertTrue(older.conflicts.any { it.code == "OLDER_VERSION" })
        try { repo.commit(older, KnowledgeFixtures.approval(older)); fail() } catch (_: KnowledgeConflict) { }
        val partial = KnowledgeFixtures.pkg(request = "partial").let { p -> p.copy(definitions = p.definitions.map {
            it.copy(diagnostics = listOf(UnresolvedEffectClause("CONDITION", "unresolved condition")))
        }) }
        val invalid = KnowledgeFixtures.preview(repo, partial)
        assertFalse(invalid.validation.technicallyCompatible)
        try { repo.commit(invalid, KnowledgeFixtures.approval(invalid)); fail() } catch (_: IllegalArgumentException) { }
        assertEquals(before, repo.current()); assertEquals(1, db.knowledgeDao().revisions().size)
        Unit
    }
    @Test fun `pending cost choices and undo resume under the original revision after updating the library`() = runBlocking {
        val name = "pending-${UUID.randomUUID()}.db"
        val db = disk(name); val repo = KnowledgeRepository(db)
        val original = KnowledgeFixtures.trainer().let { card -> card.copy(english = card.english.copy(rulesJson = card.english.rulesJson!!
            .replace("Take two cards", "Before taking two cards, discard another card, then take two cards"))) }
        val pkg = KnowledgeFixtures.pkg(identity = original).let { p -> p.copy(definitions = p.definitions.map { d ->
            d.copy(program = d.program!!.copy(cost = ExternalEffectCost(amount = 1)))
        }) }
        KnowledgeFixtures.install(repo, pkg)
        val refs = KnowledgeFixtures.references() + (catalogKey(original.id) to original)
        val deck = KnowledgeCardResolver.resolve(KnowledgeFixtures.rawDeck(), refs, repo.current())
        val initial = KnowledgeFixtures.session(deck, "pending")
        val pending = KnowledgeFixtures.play(initial)
        assertEquals(listOf("discard", "draw"), pending.state.effects.map { it.kind })
        LocalTrainerRepository(db.dao()).save(pending)
        KnowledgeFixtures.install(repo, KnowledgeFixtures.pkg(3, 2))
        db.close()
        val reopened = disk(name); val local = LocalTrainerRepository(reopened.dao())
        val restored = local.find("pending")!!
        assertEquals(pending, restored)
        val engine = SelectedRulesEngine({ 3 }, { "choice" })
        val choice = engine.legalActions(restored.state, PlayerId.BOT).first().action
        val finished = engine.apply(restored.state, choice) as ApplyResult.Applied
        assertTrue(finished.state.effects.isEmpty())
        assertEquals(restored.state.botPrivateHand.size + 1, finished.state.botPrivateHand.size) // discard 1, draw 2
        val committed = SessionSetup.commit(restored, finished.state, 3)
        local.save(committed)
        val undo = SessionSetup.undo(local.find("pending")!!, 4)
        assertEquals(restored.state.effects, undo.state.effects)
        assertEquals(restored.state.effectKnowledge, undo.state.effectKnowledge)
        assertTrue(undo.state.effectKnowledge!!.usable)
        VirtualBot.validate(undo.state)
        Unit
    }
    @Test fun `seven native decks and frozen sessions survive a schema 3 database reopen`() = runBlocking {
        val contents = DeckLibrary.load { javaClass.getResourceAsStream("/$it")!!.bufferedReader().use { it.readText() } }
        CardCatalog.installAutomatic(contents.references.mapNotNull { AutomaticRules.recognize(it).card })
        val name = "native-${UUID.randomUUID()}.db"
        val db = disk(name); val local = LocalTrainerRepository(db.dao())
        contents.decks.forEach { deck ->
            local.save(deck)
            if (!CardCatalog.supports(deck)) return@forEach
            val knowledge = SessionEffectKnowledge.capture(listOf(deck), contents.references.associateBy { catalogKey(it.id) })
            val opening = VirtualSessionSetup.opening(deck, 17, knowledge)
            val session = VirtualSessionSetup.create(deck.id, deck, deck, Difficulty.INTERMEDIATE, PlayerId.BOT,
                deck.entries.first { it.card.basic }.card.id, emptyList(), opening, VirtualSessionSetup.checklist.indices.toSet(), 1)
            local.save(session)
        }
        db.close(); CardCatalog.installAutomatic(emptyList())
        val reopened = disk(name); val saved = LocalTrainerRepository(reopened.dao())
        assertEquals(17, saved.decks.first().size)
        saved.sessions.first().forEach { session ->
            assertEquals(60, session.botDeck.total)
            assertTrue(session.state.effectKnowledge!!.usable)
            val engine = SelectedRulesEngine({ 1 }, { "native-draw" })
            val state = engine.advanceVirtual(session.state)
            assertTrue(engine.legalActions(state, PlayerId.BOT).isNotEmpty())
            VirtualBot.validate(state)
        }
        Unit
    }
    @Test fun `Gustavo preset upgrade preserves imported list edits deletions and saved session`() = runBlocking {
        val contents=DeckLibrary.load{javaClass.getResourceAsStream("/$it")!!.bufferedReader().use{it.readText()}}
        val preset=contents.decks.single{it.id=="preset-mewtwo-rocket-gustavo-v1"}
        val imported=preset.copy(id="user-gustavo",name="Gustavo personalizado",entries=preset.entries.map{it.copy(card=it.card.copy(validated=false))})
        val edited=contents.decks.first().copy(name="Nome editado pelo usuário")
        val db=memory();val local=LocalTrainerRepository(db.dao())
        local.save(imported);local.save(edited)
        val refs=contents.references.associateBy{catalogKey(it.id)}
        val knowledge=SessionEffectKnowledge.capture(listOf(edited),refs)
        val session=VirtualSessionSetup.create("before-gustavo",edited,edited,Difficulty.INTERMEDIATE,PlayerId.BOT,
            edited.entries.first{it.card.basic}.card.id,emptyList(),VirtualSessionSetup.opening(edited,17,knowledge),VirtualSessionSetup.checklist.indices.toSet(),1)
        local.save(session)
        DeckLibraryInstaller.install(context,db)
        val decks=local.decks.first()
        assertEquals(17,decks.size)
        assertEquals(imported,decks.single{DeckLibrary.fingerprint(it)==DeckLibrary.fingerprint(preset)})
        assertEquals(edited,decks.single{it.id==edited.id})
        assertTrue(DeckValidator.validate(KnowledgeCardResolver.resolve(imported,refs,emptyList())).readyForValidatedGame)
        for(id in listOf("PRE:102","PRE:117","MEG:173","MEE:1"))assertNotNull(db.catalogDao().get("card:$id"))
        assertEquals(listOf(session),local.sessions.first())
        local.deleteDeck(edited.id)
        DeckLibraryInstaller.install(context,db)
        assertEquals(16,local.decks.first().size)
        assertFalse(local.decks.first().any{it.id==edited.id})
        assertEquals(listOf(session),local.sessions.first())
        Unit
    }

}
