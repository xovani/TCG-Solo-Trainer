package br.com.solotrainer.domain.effects

import br.com.solotrainer.data.KnowledgeRepository
import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class AssistedKnowledgeContractTest {
    private val date = "2026-10-17T20:00:00Z"
    private fun report() = DeckEffectAnalyzer().analyze(KnowledgeFixtures.rawDeck(), KnowledgeFixtures.references())
    private fun generator() = EffectPromptGenerator({ "fixed-request" }, { date })
    private fun portable(pkg: SoloEffectPackage = KnowledgeFixtures.pkg()): SoloKnowledgePackage {
        val d = pkg.definitions.single(); val key = EffectIdentity.key(d.reference)
        return KnowledgePackageCodec.create(listOf(PortableEffect(d, KnowledgePackageCodec.definitionDigest(d), key, "$key:${d.definitionVersion}", pkg.provenance)), date)
    }
    private inline fun rejects(block: () -> Unit) { try { block(); fail("Deveria rejeitar") } catch (_: IllegalArgumentException) { } }
    @Test fun `prompt includes only pending public evidence exact contract real capabilities and identifiers`() {
        val r = report(); val batch = generator().generate(r).single(); val item = batch.components.single()
        assertEquals(r.pendingComponents.single().reference, item.reference)
        assertEquals("fixed-request", batch.requestId); assertEquals("lote-0001", batch.batchId)
        assertTrue(batch.prompt.contains(EffectPackageCodec.schema().toString()))
        assertTrue(batch.prompt.contains(EffectCapabilities.catalog().toString()))
        assertTrue(batch.prompt.contains(item.reference.text)); assertTrue(batch.prompt.contains(item.referenceDigest))
        assertFalse(batch.prompt.contains("Basic fixture")); assertFalse(batch.prompt.contains("botPrivateHand")); assertFalse(batch.prompt.contains("virtualBot"))
        assertEquals(batch, generator().generate(r).single())
    }
    @Test fun `no missing incompatible native or locally recognized components produce prompts`() {
        val lib = DeckLibrary.load { javaClass.getResourceAsStream("/$it")!!.bufferedReader().use { it.readText() } }
        lib.decks.forEach { assertTrue(generator().generate(DeckEffectAnalyzer().analyze(it, lib.references.associateBy { r -> catalogKey(r.id) })).isEmpty()) }
        assertTrue(generator().generate(DeckEffectAnalyzer().analyze(KnowledgeFixtures.rawDeck(), emptyMap())).isEmpty())
    }
    @Test fun `batching honors both character and component limits without changing evidence`() {
        val identities = listOf("001", "003", "004").map { KnowledgeFixtures.trainer(id = CardId("NEW", it)) }
        val d = Deck("many", "many", identities.map { DeckEntry(CardDefinition(it.id, it.english.name), 20) })
        val r = DeckEffectAnalyzer().analyze(d, identities.associateBy { catalogKey(it.id) })
        val batches = generator().generate(r, 60_000, 1)
        assertEquals(3, batches.size); assertEquals(3, batches.map { it.batchId }.toSet().size)
        assertTrue(batches.all { it.prompt.length <= 60_000 && it.components.size == 1 })
        assertEquals(r.pendingComponents.map { it.reference }.toSet(), batches.flatMap { it.components }.map { it.reference }.toSet())
        val limited = generator().generate(r, 12_000)
        assertTrue(limited.size > 1); assertTrue(limited.all { it.prompt.length <= 12_000 })
        val original = KnowledgeFixtures.trainer()
        val mechanics = Json.parseToJsonElement(original.english.rulesJson!!).jsonObject
        val large = original.copy(english = original.english.copy(rulesJson = JsonObject(mechanics + ("effect" to JsonPrimitive("x".repeat(5000)))).toString()))
        val longReport = DeckEffectAnalyzer().analyze(Deck("large", "large", listOf(DeckEntry(CardDefinition(large.id, large.english.name), 60))), mapOf(catalogKey(large.id) to large))
        rejects { generator().generate(longReport, 12_000) }
        rejects { generator().generate(r, 200_001) }
    }
    @Test fun `stale report and forged mechanical evidence are rejected rather than completed`() {
        val r = report(); rejects { generator().generate(r.copy(capabilityCatalogDigest = "old")) }
        rejects { generator().generate(r.copy(pendingComponents = r.pendingComponents.map { it.copy(referenceDigest = "wrong") })) }
        val pending = r.pendingComponents.single()
        rejects { generator().generate(r.copy(pendingComponents = listOf(pending.copy(mechanics = JsonObject(pending.mechanics - "effect"))))) }
    }
    @Test fun `next revision is explicit and shares exact stable repository identity`() {
        val ref = report().pendingComponents.single().reference
        assertEquals(KnowledgeRepository.effectKey(ref), EffectIdentity.key(ref))
        assertEquals(4, generator().generate(report(), nextVersions = mapOf(EffectIdentity.key(ref) to 4)).single().components.single().definitionVersion)
    }
    @Test fun `only a complete outer markdown fence is removed`() {
        val raw = EffectPackageCodec.encode(KnowledgeFixtures.pkg())
        listOf(raw, " \n```json\n$raw\n``` \n", "```\r\n$raw\r\n```").forEach {
            assertEquals(raw, EffectResponseText.normalize(it).toString(Charsets.UTF_8))
        }
        listOf("```json\n$raw", "```javascript\n$raw\n```", "```json\n$raw\n```extra").forEach { rejects { EffectResponseText.normalize(it) } }
        assertTrue(EffectResponseText.normalize("preface $raw").toString(Charsets.UTF_8).startsWith("preface"))
    }
    @Test fun `portable roundtrip retains definitions revisions and source provenance`() {
        val p = portable(); assertEquals(p, KnowledgePackageCodec.decode(KnowledgePackageCodec.encode(p)))
        assertEquals(KnowledgeFixtures.pkg().definitions.single(), p.definitions.single().definition)
        assertEquals(KnowledgeFixtures.pkg().provenance, p.definitions.single().provenance)
        assertTrue(p.contentDigest.startsWith("sha256-json-v1:"))
    }
    @Test fun `portable input rejects duplicate fields unknown fields truncation future versions and type coercion`() {
        val raw = KnowledgePackageCodec.encode(portable()).toString(Charsets.UTF_8)
        listOf(raw.dropLast(5), raw.replaceFirst("{", "{\"knowledgeFormatVersion\":1,"),
            raw.replace("\"knowledgeFormatVersion\":1", "\"knowledgeFormatVersion\":2"),
            raw.replace("\"knowledgeFormatVersion\":1", "\"knowledgeFormatVersion\":\"1\""),
            raw.replaceFirst("{", "{\"script\":\"run()\","), "[".repeat(18) + "0" + "]".repeat(18)).forEach {
            rejects { KnowledgePackageCodec.decode(it.toByteArray()) }
        }
    }
    @Test fun `portable digest edits unknown operations and unhandled clauses never decode as executable`() {
        val p = portable(); val def = p.definitions.single().definition
        rejects { KnowledgePackageCodec.decode(KnowledgePackageCodec.encode(p.copy(contentDigest = "sha256-json-v1:" + "0".repeat(64)))) }
        rejects { KnowledgePackageCodec.decode(KnowledgePackageCodec.encode(p.copy(definitions = p.definitions.map { it.copy(definitionDigest = "wrong") }))) }
        rejects { portable(KnowledgeFixtures.pkg().copy(definitions = listOf(def.copy(program = def.program!!.copy(instructions = listOf(ExternalEffectInstruction("EXECUTE_SCRIPT"))))))) }
        rejects { portable(KnowledgeFixtures.pkg().copy(definitions = listOf(def.copy(diagnostics = listOf(UnresolvedEffectClause("COST", "Unknown cost")))))) }
    }
    @Test fun `portable limits and ambiguity cannot silently truncate the library`() {
        val p = portable(); val row = p.definitions.single()
        rejects { KnowledgePackageCodec.create(List(201) { row }, date) }
        rejects { KnowledgePackageCodec.create(listOf(row, row), date) }
        rejects { KnowledgePackageCodec.decode(ByteArray(EffectPackageLimits.MAX_BYTES + 1)) }
        rejects { KnowledgePackageCodec.create(emptyList(), date) }
    }
    @Test fun `portable content contains no decks requests approvals game history or private fields`() {
        val raw = KnowledgePackageCodec.encode(portable()).toString(Charsets.UTF_8)
        listOf("requestId", "batchId", "reviewNote", "deckName", "botPrivateHand", "sessions", "preferences", "actionId", "snapshot").forEach { assertFalse(it, raw.contains(it)) }
    }
    @Test fun `documented artifacts are emitted from the actual generator and codec`() {
        val folder = File("build/reports/effects-stage45").also { it.mkdirs() }
        val batch = generator().generate(report()).single()
        File(folder, "prompt-example.txt").writeText(batch.prompt, Charsets.UTF_8)
        val response = KnowledgeFixtures.pkg(request = batch.requestId).copy(batchId = batch.batchId, provenance = EffectProvenance("CHATGPT_MANUAL", batch.createdAt))
        assertTrue(EffectPackageValidator.validate(EffectPackageCodec.encode(response).toByteArray(),
            EffectValidationEvidence(batch.components.map { it.reference }, batch.requestId, batch.batchId)).technicallyCompatible)
        File(folder, "response-synthetic.json").writeText(EffectPackageCodec.encode(response), Charsets.UTF_8)
        File(folder, "response-invalid-batch.json").writeText(EffectPackageCodec.encode(response.copy(batchId = "wrong-batch")), Charsets.UTF_8)
        File(folder, "valid-synthetic.stknowledge").writeBytes(KnowledgePackageCodec.encode(portable()))
        File(folder, "invalid-integrity.stknowledge").writeBytes(KnowledgePackageCodec.encode(portable().copy(contentDigest = "sha256-json-v1:" + "0".repeat(64))))
    }
}
