package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import br.com.solotrainer.domain.effects.*
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import java.sql.DriverManager

class DesktopKnowledgeTest {
    private fun packet(version:Int=1):SoloKnowledgePackage {
        val identity=DesktopGameData.loadLibrary().references.single{catalogKey(it.id)=="POR:83"}
        val reference=CardEffectReferences.from(identity).single()
        val definition=ExternalEffectDefinition(reference,EffectPackageCodec.referenceDigest(reference),version,
            ExternalEffectProgram(1,"PLAY_TRAINER",listOf(ExternalEffectInstruction("HEAL",30))))
        val key=EffectIdentity.key(reference)
        return KnowledgePackageCodec.create(listOf(PortableEffect(definition,KnowledgePackageCodec.definitionDigest(definition),key,"$key:$version",EffectProvenance("MANUAL_REVIEW","2026-11-14T12:00:00Z"))),"2026-11-14T12:00:00Z")
    }
    @Test fun portableKnowledgePersistsExportsDeduplicatesDeactivatesAndReverts() {
        val path=Files.createTempDirectory("knowledge-").resolve("test.db")
        val refs=DesktopGameData.loadLibrary().references.associateBy{catalogKey(it.id)}
        lateinit var original:SoloKnowledgePackage
        DesktopStore(path).use{store->val service=DesktopKnowledge(store,refs);original=packet()
            val preview=service.preview(KnowledgePackageCodec.encode(original));assertTrue(preview.toString(),preview.canApprove)
            service.approve(preview);assertEquals(1,service.current().size)
            assertFalse(service.preview(KnowledgePackageCodec.encode(original)).canApprove)
            assertEquals(1,service.rows().size)
            assertEquals(original.definitions,KnowledgePackageCodec.decode(service.export()).definitions)
            assertFalse(service.preview(KnowledgePackageCodec.encode(packet(2))).canApprove)
            val key=original.definitions.single().effectKey;service.disable(key);assertTrue(service.current().isEmpty())
            assertTrue(service.preview(KnowledgePackageCodec.encode(original)).conflicts.isNotEmpty())
            service.revert(service.history().first());assertEquals(1,service.current().size)
            val deck=DesktopGameData.loadLibrary().decks.first();val frozen=DesktopMatch(store).opening(deck,52).knowledge!!
            service.disable(key);assertTrue(frozen.usable);assertEquals(frozen.digest,frozen.copy().digest)
        }
        DesktopStore(path).use{store->val service=DesktopKnowledge(store,refs);assertEquals(1,service.rows().size);assertTrue(service.current().isEmpty());assertTrue(service.history().size>=4)}
    }
    @Test fun packageWithoutIndependentReferencesCannotActivate() {
        DesktopStore(Files.createTempDirectory("unknown-evidence-").resolve("test.db")).use{store->val service=DesktopKnowledge(store,emptyMap());val review=service.preview(KnowledgePackageCodec.encode(packet()));assertFalse(review.canApprove);assertTrue(review.diagnostics.isNotEmpty());assertTrue(service.rows().isEmpty())}
    }
    @Test fun sqliteOneToTwoMigrationKeepsOldSessionAndPreferences() {
        val path=Files.createTempDirectory("migration-").resolve("test.db")
        DesktopStore(path).use{store->store.preference("retained","yes",true)}
        DriverManager.getConnection("jdbc:sqlite:$path").use{db->db.createStatement().use{st->st.execute("DROP TABLE knowledge_revisions");st.execute("DROP TABLE knowledge_heads");st.execute("DROP TABLE knowledge_history");st.execute("PRAGMA user_version=1")}}
        DesktopStore(path).use{store->assertEquals("yes",store.preference("retained","no"));assertTrue(DesktopKnowledge(store,emptyMap()).rows().isEmpty())}
    }
}
