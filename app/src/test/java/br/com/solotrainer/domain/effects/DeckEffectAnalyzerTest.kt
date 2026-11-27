package br.com.solotrainer.domain.effects

import br.com.solotrainer.data.KnowledgeRepository
import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DeckEffectAnalyzerTest {
    private val analyzer = DeckEffectAnalyzer()
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }
    private fun deck(identity: CardIdentity, count: Int = 60) = Deck("analysis-fixture", "Public isolated fixture",
        listOf(DeckEntry(CardDefinition(identity.id, identity.english.name), count)))
    private fun analyze(identity: CardIdentity, active: List<ApprovedEffectRevision> = emptyList()) =
        analyzer.analyze(deck(identity), mapOf(catalogKey(identity.id) to identity), active)
    private fun change(identity: CardIdentity, edit: JsonObject.() -> JsonObject) = identity.copy(english = identity.english.copy(
        rulesJson = Json.parseToJsonElement(identity.english.rulesJson!!).jsonObject.edit().toString()))
    private fun approved(pkg: SoloEffectPackage): List<ApprovedEffectRevision> {
        val v = EffectPackageValidator.validate(EffectPackageCodec.encode(pkg).toByteArray(),
            EffectValidationEvidence(pkg.definitions.map { it.reference }, pkg.requestId, pkg.batchId))
        assertTrue(v.diagnostics.toString(), v.technicallyCompatible)
        return v.candidates.map { ApprovedEffectRevision(it.definition, it.program,
            EffectRevisionPin(KnowledgeRepository.effectKey(it.definition.reference), KnowledgeRepository.revisionId(it.definition), KnowledgeRepository.definitionDigest(it.definition))) }
    }
    @Test fun `copies padding and distinct counts are separate and exclusive`() {
        val ref = KnowledgeFixtures.trainer()
        val d = Deck("d", "counts", listOf(
            DeckEntry(CardDefinition(ref.id, ref.english.name), 2),
            DeckEntry(CardDefinition(CardId("new", "1"), ref.english.name), 2),
            DeckEntry(CardCatalog.find(KnowledgeFixtures.energyId)!!, 56)))
        val r = analyzer.analyze(d, mapOf(catalogKey(ref.id) to ref))
        assertEquals(60, r.totalCards); assertEquals(2, r.distinctReferences)
        assertEquals(2, r.counts.values.sum()); assertEquals(4, r.cards.first { it.identity.setCode == "NEW" }.copies)
        assertEquals(1, r.counts[DeckReferenceStatus.PENDING]); assertEquals(1, r.counts[DeckReferenceStatus.SUPPORTED_NATIVE])
    }
    @Test fun `native reviewed effects need no downloaded text and cannot be overridden`() {
        val c = CardCatalog.realCards.first { it.category == CardCategory.POKEMON }
        val d = Deck("native", "native", listOf(DeckEntry(c.copy(validated = false, hp = 999), 60)))
        val r = analyzer.analyze(d, emptyMap())
        assertEquals(DeckReferenceStatus.SUPPORTED_NATIVE, r.cards.single().status)
        assertEquals(60, r.cards.single().copies); assertTrue(r.pendingComponents.isEmpty())
    }
    @Test fun `whole locally compiled card is classified without consulting global cache`() {
        val r = analyze(KnowledgeFixtures.pokemon())
        assertEquals(DeckReferenceStatus.SUPPORTED_LOCAL, r.cards.single().status)
        assertTrue(r.coverageComplete); assertTrue(r.pendingComponents.isEmpty())
    }
    @Test fun `numeric provider damage uses the same semantics as the existing compiler`() {
        val ref = change(KnowledgeFixtures.pokemon()) { JsonObject(this + ("attacks" to buildJsonArray { add(buildJsonObject {
            put("name", "Tackle"); put("cost", buildJsonArray { add("Colorless") }); put("damage", 10)
        }) })) }
        assertNotNull(AutomaticRules.recognize(ref).card)
        assertEquals(DeckReferenceStatus.SUPPORTED_LOCAL, analyze(ref).cards.single().status)
    }
    @Test fun `approved imports cover only exact component and whole card`() {
        val ref = KnowledgeFixtures.trainer()
        val pending = analyze(ref); val full = analyze(ref, approved(KnowledgeFixtures.pkg()))
        assertEquals(DeckReferenceStatus.PENDING, pending.cards.single().status)
        assertEquals(DeckReferenceStatus.SUPPORTED_IMPORTED, full.cards.single().status)
        assertEquals(ComponentCoverage.IMPORTED, full.cards.single().components.single().status)
        assertTrue(full.coverageComplete); assertTrue(full.pendingComponents.isEmpty())
        assertNotEquals(pending.libraryDigest, full.libraryDigest)
    }
    @Test fun `known attack and unknown ability remain pending with only ability queued`() {
        val ref = change(KnowledgeFixtures.pokemon()) { JsonObject(this + ("abilities" to buildJsonArray { add(buildJsonObject {
            put("name", "Unknown clause"); put("type", "Ability"); put("effect", "Prevent all damage to this Pokémon.")
        }) })) }
        val r = analyze(ref)
        assertEquals(DeckReferenceStatus.PENDING, r.cards.single().status)
        assertFalse(r.coverageComplete); assertEquals("ability:0", r.pendingComponents.single().reference.effect.key)
        assertEquals(ComponentCoverage.LOCAL, r.cards.single().components.first().status)
    }
    @Test fun `names or stored validated flags cannot replace trustworthy rules`() {
        val ref = KnowledgeFixtures.trainer().let { it.copy(english = it.english.copy(rulesJson = null, lines = listOf("Draw 2 cards."))) }
        val d = deck(ref).copy(entries = listOf(DeckEntry(CardDefinition(ref.id, ref.english.name, validated = true, effect = "auto-program"), 60)))
        val r = analyzer.analyze(d, mapOf(catalogKey(ref.id) to ref))
        assertEquals(DeckReferenceStatus.MISSING_REFERENCE, r.cards.single().status)
        assertFalse(r.coverageComplete); assertTrue(r.pendingComponents.isEmpty())
    }
    @Test fun `unapproved materialized definition and global cache never enable unknown text`() {
        val ref = KnowledgeFixtures.trainer()
        val source = KnowledgeFixtures.resolved(approved(KnowledgeFixtures.pkg()))
        val materialized = source.entries.first { catalogKey(it.card.id) == catalogKey(ref.id) }.card
        CardCatalog.installAutomatic(listOf(materialized))
        val r = analyzer.analyze(Deck("unapproved", "unapproved", listOf(DeckEntry(materialized, 60))), mapOf(catalogKey(ref.id) to ref))
        assertEquals(DeckReferenceStatus.PENDING, r.cards.single().status)
        assertFalse(r.coverageComplete); assertEquals(1, r.pendingComponents.size)
    }
    @Test fun `divergent variant index and mechanical digest are diagnosed without inheriting support`() {
        val original = KnowledgeFixtures.pkg()
        listOf("IMPORTED_VARIANT_MISMATCH" to original.definitions.single().reference.let { it.copy(card = it.card.copy(variant = "reverse")) },
            "IMPORTED_COMPONENT_MISMATCH" to original.definitions.single().reference.let { it.copy(effect = it.effect.copy(key = "trainer:9")) }).forEach { (code, ref) ->
            val p = original.copy(definitions = original.definitions.map { it.copy(reference = ref, referenceDigest = EffectPackageCodec.referenceDigest(ref)) })
            val r = analyze(KnowledgeFixtures.trainer(), approved(p))
            assertEquals(DeckReferenceStatus.PENDING, r.cards.single().status)
            assertTrue(r.cards.single().components.single().diagnostics.any { it.code == code })
        }
        val r = analyze(KnowledgeFixtures.trainer(3), approved(original))
        assertEquals(DeckReferenceStatus.PENDING, r.cards.single().status)
        assertTrue(r.cards.single().components.single().diagnostics.any { it.code == "IMPORTED_MECHANICS_MISMATCH" })
    }
    @Test fun `missing identity and wrong map printing cannot be blessed by another card`() {
        val ref = KnowledgeFixtures.trainer()
        listOf(emptyMap(), mapOf(catalogKey(ref.id) to ref.copy(id = CardId("OTHER", "001"))),
            mapOf(catalogKey(ref.id) to ref.copy(providerId = "wrong-002"))).forEach { refs ->
            assertEquals(DeckReferenceStatus.MISSING_REFERENCE, analyzer.analyze(deck(ref), refs).cards.single().status)
        }
    }
    @Test fun `structural blockers are incompatible rather than pending text interpretations`() {
        val ref = KnowledgeFixtures.pokemon("Unfamiliar attack wording.")
        listOf(change(ref) { JsonObject(this + ("suffix" to JsonPrimitive("ex"))) },
            change(ref) { JsonObject(this + ("types" to buildJsonArray { add("Metal"); add("Fire") })) },
            change(ref) { JsonObject(this + ("newRule" to JsonPrimitive("unknown"))) }).forEach {
            val r = analyze(it)
            assertEquals(DeckReferenceStatus.INCOMPATIBLE, r.cards.single().status)
            assertTrue(r.pendingComponents.isEmpty()); assertFalse(r.coverageComplete)
            assertTrue(r.cards.single().diagnostics.any { d -> d.code == "EXECUTOR_METADATA_BLOCK" })
        }
    }
    @Test fun `partial missing text and mandatory fields are not inferred`() {
        val base = KnowledgeFixtures.pokemon()
        val blankAbility = change(base) { JsonObject(this + ("abilities" to buildJsonArray { add(buildJsonObject {
            put("name", "Unknown ability"); put("type", "Ability")
        }) })) }
        listOf(blankAbility, change(base) { JsonObject(this - "hp") },
            change(base) { JsonObject(this + ("attacks" to buildJsonArray { add("bad") })) }).forEach {
            assertEquals(DeckReferenceStatus.MISSING_REFERENCE, analyze(it).cards.single().status)
        }
    }
    @Test fun `malformed duplicate deep and excessive cached JSON are bounded missing references`() {
        val ref = KnowledgeFixtures.trainer()
        listOf("{", "{\"effect\":\"one\",\"effect\":\"two\"}", "[".repeat(40) + "0" + "]".repeat(40), " ".repeat(30_001)).forEach { raw ->
            assertEquals(DeckReferenceStatus.MISSING_REFERENCE, analyze(ref.copy(english = ref.english.copy(rulesJson = raw))).cards.single().status)
        }
    }
    @Test fun `same inputs produce deterministic reports independent of input ordering`() {
        val ref = KnowledgeFixtures.trainer()
        val d = KnowledgeFixtures.rawDeck()
        val refs = KnowledgeFixtures.references()
        assertEquals(Json.encodeToString(analyzer.analyze(d, refs)),
            Json.encodeToString(analyzer.analyze(d.copy(entries = d.entries.reversed()), refs.entries.reversed().associate { it.toPair() })))
        assertEquals(CardEffectReferences.from(ref).single().text, analyze(ref).pendingComponents.single().reference.text)
    }
    @Test fun `only pending public components and real capabilities are prepared for future requests`() {
        val ref = KnowledgeFixtures.trainer(); val r = analyze(ref); val p = r.pendingComponents.single()
        assertEquals(EffectCapabilities.knownCapabilities, p.availableCapabilities.toSet())
        assertEquals(CardEffectReferences.mechanicsDigest(ref), p.reference.mechanicsDigest)
        assertEquals(EffectPackageCodec.referenceDigest(p.reference), p.referenceDigest)
        assertEquals(Json.parseToJsonElement(ref.english.rulesJson!!), p.mechanics)
        val encoded = Json.encodeToString(r)
        listOf("botPrivateHand", "humanPrivateHand", "virtualBot", "prizeCards", "GameState", "actionId").forEach { assertFalse(encoded.contains(it)) }
        assertEquals(r, Json.decodeFromString<DeckEffectReport>(encoded))
    }
    @Test fun `bad deck sizes and demonstrations cannot claim complete autonomous coverage`() {
        val ref = KnowledgeFixtures.pokemon()
        assertFalse(analyzer.analyze(deck(ref, 59), mapOf(catalogKey(ref.id) to ref)).coverageComplete)
        assertFalse(analyzer.analyze(deck(ref).copy(demonstration = true), mapOf(catalogKey(ref.id) to ref)).coverageComplete)
        assertEquals(0, analyzer.analyze(Deck("empty", "empty", emptyList()), emptyMap()).distinctReferences)
    }
    @Test fun `all four bundled decks remain completely covered offline and real reports are recorded`() {
        val library = DeckLibrary.load { javaClass.getResourceAsStream("/$it")!!.bufferedReader().use { it.readText() } }
        val refs = library.references.associateBy { catalogKey(it.id) }
        val folder = File("build/reports/effects-stage3").also { it.mkdirs() }
        val json = Json { prettyPrint = true; encodeDefaults = true }
        library.decks.forEach { deck ->
            val r = analyzer.analyze(deck, refs)
            assertTrue("${deck.name}: ${r.cards.filterNot { it.status.supported }}", r.coverageComplete)
            assertEquals(60, r.totalCards); assertEquals(DeckLibrary.fingerprint(deck).size, r.distinctReferences)
            assertEquals(r.distinctReferences, r.counts.values.sum()); if (r.coverageComplete) assertTrue(r.pendingComponents.isEmpty())
            File(folder, "${deck.id}.json").writeText(json.encodeToString(r), Charsets.UTF_8)
        }
        File(folder, "pending-synthetic.json").writeText(json.encodeToString(analyze(KnowledgeFixtures.trainer())), Charsets.UTF_8)
    }
    @Test fun `analysis never mutates a running session or globally installed knowledge`() {
        val definitions = approved(KnowledgeFixtures.pkg())
        val session = KnowledgeFixtures.session(KnowledgeFixtures.resolved(definitions), "frozen-analysis")
        val before = Json.encodeToString(session); val catalog = CardCatalog.all
        val pending = analyzer.analyze(KnowledgeFixtures.rawDeck(), KnowledgeFixtures.references(), emptyList())
        assertEquals(DeckReferenceStatus.PENDING, pending.cards.first { it.identity.number == "1" }.status)
        assertEquals(before, Json.encodeToString(session)); assertEquals(catalog, CardCatalog.all)
        assertEquals(2, KnowledgeFixtures.play(session).state.botPrivateHand.size - session.state.botPrivateHand.size + 1)
    }
}
