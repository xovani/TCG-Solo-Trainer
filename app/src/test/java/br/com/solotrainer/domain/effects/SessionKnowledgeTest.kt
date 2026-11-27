package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import br.com.solotrainer.data.KnowledgeRepository
import kotlinx.coroutines.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SessionKnowledgeTest {
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }
    private fun approved(pkg: SoloEffectPackage): List<ApprovedEffectRevision> {
        val result = EffectPackageValidator.validate(EffectPackageCodec.encode(pkg).toByteArray(),
            EffectValidationEvidence(pkg.definitions.map { it.reference }, pkg.requestId, pkg.batchId))
        assertTrue(result.diagnostics.toString(), result.technicallyCompatible)
        return result.candidates.map { ApprovedEffectRevision(it.definition, it.program,
            EffectRevisionPin(KnowledgeRepository.effectKey(it.definition.reference), KnowledgeRepository.revisionId(it.definition), KnowledgeRepository.definitionDigest(it.definition))) }
    }
    private fun load() = DeckLibrary.load { javaClass.getResourceAsStream("/$it")!!.bufferedReader().use { it.readText() } }.also { contents ->
        CardCatalog.installAutomatic(contents.references.mapNotNull { AutomaticRules.recognize(it).card },
            contents.references.associate { catalogKey(it.id) to setOf(it.english.name, it.portuguese!!.name) })
    }
    @Test fun `all four native decks keep legal actions BOT scores and seeded choices with a frozen lookup`() = runBlocking {
        val contents = load()
        contents.decks.filter { CardCatalog.supports(it) }.forEach { deck ->
            val refs = contents.references.associateBy { catalogKey(it.id) }
            val snapshot = SessionEffectKnowledge.capture(listOf(deck), refs)
            val opening = VirtualSessionSetup.opening(deck, 19)
            val legacy = VirtualSessionSetup.create("equivalent", deck, deck, Difficulty.COMPETITIVE, PlayerId.BOT,
                deck.entries.first { it.card.basic }.card.id, emptyList(), opening, VirtualSessionSetup.checklist.indices.toSet(), 1)
            val oldState = SelectedRulesEngine({ 1 }, { "draw" }).advanceVirtual(legacy.state)
            val fixed = oldState.copy(effectKnowledge = snapshot)
            val engine = SelectedRulesEngine({ 1 }, { "draw" })
            val actions = engine.legalActions(oldState, PlayerId.BOT)
            assertEquals(actions, engine.legalActions(fixed, PlayerId.BOT))
            Difficulty.entries.forEach { difficulty ->
                suspend fun choose(state: GameState) = KotlinStrategicBot(D6(Random(31)), { 0L }).decide(BotDecisionRequest(
                    BotViewProjector.project(state), actions, difficulty, strategy = BotStrategyConfig.forDeck(deck)))
                assertEquals("${deck.name} $difficulty", choose(oldState), choose(fixed))
            }
            VirtualBot.validate(fixed)
        }
    }
    @Test fun `entire card remains blocked when another ability or a special rule is unrepresented`() {
        val identity = KnowledgeFixtures.pokemon("Take two cards from the top of your deck and add them to your hand.")
        val r = Json.parseToJsonElement(identity.english.rulesJson!!).jsonObject
        val withUnknown = JsonObject(r + ("abilities" to buildJsonArray { add(buildJsonObject {
            put("name", "Unknown passive"); put("type", "Ability"); put("effect", "Prevent all damage to this Pokémon.")
        }) }))
        val partial = identity.copy(english = identity.english.copy(rulesJson = withUnknown.toString()))
        val defs = approved(KnowledgeFixtures.pkg(identity = partial))
        val deck = Deck("partial", "partial", listOf(DeckEntry(CardDefinition(partial.id, partial.english.name), 60)))
        assertFalse(KnowledgeCardResolver.resolve(deck, mapOf(catalogKey(partial.id) to partial), defs).entries.single().card.validated)
        val special = identity.copy(english = identity.english.copy(rulesJson = JsonObject(r + ("suffix" to JsonPrimitive("ex"))).toString()))
        assertFalse(KnowledgeCardResolver.resolve(deck, mapOf(catalogKey(special.id) to special), approved(KnowledgeFixtures.pkg(identity = special))).entries.single().card.validated)
    }
    @Test fun `changed mechanics text variant or effect slot cannot inherit approved behavior`() {
        val defs = approved(KnowledgeFixtures.pkg())
        assertTrue(KnowledgeFixtures.resolved(defs).entries.all { it.card.validated })
        assertFalse(KnowledgeFixtures.resolved(defs, 3).entries.all { it.card.validated })
        val original = KnowledgeFixtures.pkg()
        listOf(original.definitions.single().reference.let { it.copy(card = it.card.copy(variant = "ambiguous-variant")) },
            original.definitions.single().reference.let { it.copy(effect = it.effect.copy(key = "not-the-real-slot")) }).forEach { ref ->
            val altered = original.copy(definitions = original.definitions.map { it.copy(reference = ref, referenceDigest = EffectPackageCodec.referenceDigest(ref)) })
            assertFalse(KnowledgeFixtures.resolved(approved(altered)).entries.all { it.card.validated })
        }
    }
    @Test fun `native definitions have priority even when an additional candidate exists`() {
        val def = CardCatalog.realCards.first { it.category == CardCategory.TRAINER }
        val raw = Deck("native", "native", listOf(DeckEntry(def.copy(validated = false), 60)))
        val result = KnowledgeCardResolver.resolve(raw, emptyMap(), approved(KnowledgeFixtures.pkg()))
        assertEquals(def, result.entries.single().card)
    }
    @Test fun `snapshot persists executes without global cache and blocks a corrupted or future snapshot`() {
        val initial = KnowledgeFixtures.session(KnowledgeFixtures.resolved(approved(KnowledgeFixtures.pkg())), "no-global")
        val restored = Json.decodeFromString<TrainingSession>(Json.encodeToString(initial))
        CardCatalog.installAutomatic(emptyList())
        val next = KnowledgeFixtures.play(restored)
        assertEquals(restored.state.botPrivateHand.size + 1, next.state.botPrivateHand.size)
        val knowledge = restored.state.effectKnowledge!!
        val engine = SelectedRulesEngine({ 1 }, { "id" })
        listOf(knowledge.copy(digest = "corrupted"), knowledge.copy(payload = knowledge.payload.copy(version = 99))).forEach { bad ->
            val state = restored.state.copy(effectKnowledge = bad)
            assertTrue(engine.legalActions(state, PlayerId.BOT).isEmpty())
            assertFalse(engine.apply(state, GameAction.EndTurn) is ApplyResult.Applied)
        }
    }
    @Test fun `two concurrent sessions never replace the global catalog`() = runBlocking {
        val one = KnowledgeFixtures.session(KnowledgeFixtures.resolved(approved(KnowledgeFixtures.pkg())), "one")
        val two = KnowledgeFixtures.session(KnowledgeFixtures.resolved(approved(KnowledgeFixtures.pkg(3, 2)), 3), "two")
        val global = CardCatalog.all
        coroutineScope {
            (0..15).map { n -> async(Dispatchers.Default) {
                val s = if (n % 2 == 0) one else two
                val expected = if (n % 2 == 0) 1 else 2
                assertEquals(s.state.botPrivateHand.size + expected, KnowledgeFixtures.play(s).state.botPrivateHand.size)
            } }.awaitAll()
        }
        assertEquals(global, CardCatalog.all)
        assertNull(CardCatalog.find(KnowledgeFixtures.trainerId))
    }
    @Test fun `BOT receives only known public facts no human deck composition or virtual hidden order`() = runBlocking {
        val deck = KnowledgeFixtures.resolved(approved(KnowledgeFixtures.pkg()))
        val initial = KnowledgeFixtures.session(deck, "private")
        val secretIdentity = KnowledgeFixtures.trainer(id = CardId("NEW", "099"))
        val secret = AutomaticRules.recognize(secretIdentity.copy(english = secretIdentity.english.copy(
            rulesJson = secretIdentity.english.rulesJson!!.replace("Take two cards from the top of your deck and add them to your hand.", "Draw 2 cards.")))).card!!
        val human = deck.copy(entries = deck.entries.map { if (it.card.id == KnowledgeFixtures.trainerId) it.copy(card = secret) else it })
        val snapshot = SessionEffectKnowledge.capture(listOf(deck, human))
        val state = initial.state.copy(humanDeckEntries = human.entries, effectKnowledge = snapshot)
        assertNotNull(snapshot.lookup.find(secret.id))
        val view = BotViewProjector.project(state)
        assertNull(view.effectKnowledge!!.lookup.find(secret.id))
        assertFalse(view.effectKnowledge!!.payload.aliases.containsKey(catalogKey(secret.id)))
        val known = (RulesSupport.knownCards(state.human) + RulesSupport.knownCards(state.bot) + state.botPrivateHand).map(::catalogKey).toSet()
        assertTrue(view.effectKnowledge!!.payload.cards.all { catalogKey(it.id) in known })
        val changed = state.copy(virtualBot = state.virtualBot!!.copy(deck = state.virtualBot!!.deck.reversed(), prizes = state.virtualBot!!.prizes.reversed()))
        assertEquals(view, BotViewProjector.project(changed))
        val engine = SelectedRulesEngine({ 1 }, { "id" })
        val actions = engine.legalActions(state, PlayerId.BOT)
        suspend fun decision(s: GameState) = KotlinStrategicBot(D6(Random(7)), { 0L }).decide(BotDecisionRequest(BotViewProjector.project(s), actions, Difficulty.COMPETITIVE))
        assertEquals(decision(state), decision(changed))
    }
    @Test fun `legacy sessions keep their nullable snapshot and existing mismatch policy`() {
        val contents = load(); val deck = contents.decks.first()
        val opening = VirtualSessionSetup.opening(deck, 1)
        val old = VirtualSessionSetup.create("legacy", deck, deck, Difficulty.APPRENTICE, PlayerId.BOT,
            deck.entries.first { it.card.basic }.card.id, emptyList(), opening, VirtualSessionSetup.checklist.indices.toSet(), 1)
        assertNull(old.state.effectKnowledge)
        val payload = Json.encodeToString(old)
        assertFalse(payload.contains("effectKnowledge"))
        assertEquals(old, Json.decodeFromString<TrainingSession>(payload))
        assertFalse(AutomaticRules.mismatch(old.state))
    }
    @Test fun `snapshot cannot bless a mismatched name or override native facts from a saved deck`() {
        val native = CardCatalog.realCards.first { it.basic }
        val wrong = Deck("wrong", "wrong", listOf(DeckEntry(native.copy(originalName = "Invented unrelated name"), 60)))
        try { SessionEffectKnowledge.capture(listOf(wrong)); fail() } catch (_: IllegalArgumentException) { }
        val changed = Deck("changed", "changed", listOf(DeckEntry(native.copy(hp = 999), 60)))
        val knowledge = SessionEffectKnowledge.capture(listOf(changed))
        assertEquals(native.hp, knowledge.lookup.find(native.id)!!.hp)
    }
}
