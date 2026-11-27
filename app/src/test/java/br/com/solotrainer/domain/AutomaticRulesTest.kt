package br.com.solotrainer.domain

import br.com.solotrainer.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class AutomaticRulesTest {
    private val id = CardId("AUTO", "001")
    private fun source(category: String = "Trainer", effect: String = "Draw 2 cards.", kind: String = "Supporter") = buildJsonObject {
        put("id", "auto-001"); put("localId", "001"); put("set", buildJsonObject { put("id", "auto") })
        put("name", if (category == "Energy") "Metal Energy" else "Fixture")
        put("category", category); put("regulationMark", "I"); put("rarity", "Uncommon")
        if (category == "Trainer") { put("trainerType", kind); put("effect", effect) }
        if (category == "Energy") put("energyType", "Normal")
        if (category == "Pokemon") {
            put("stage", "Basic"); put("hp", 70); put("retreat", 1); put("types", buildJsonArray { add("Metal") })
            put("attacks", buildJsonArray { add(buildJsonObject { put("name", "Beam"); put("damage", 20); put("cost", buildJsonArray { add("Metal") }) }) })
        }
    }
    private fun identity(root: JsonObject = source(), printed: CardId = id) = CardIdentity(printed, "auto-001",
        CardText(root.getValue("name").jsonPrimitive.content, when (root.getValue("category").jsonPrimitive.content) {
            "Energy" -> CardCategory.ENERGY; "Pokemon" -> CardCategory.POKEMON; else -> CardCategory.TRAINER
        }, rulesJson = root.toString()), fetchedAt = 1)
    private fun changed(root: JsonObject, key: String, value: JsonElement) = JsonObject(root + (key to value))
    private fun compile(root: JsonObject = source()): CardDefinition = AutomaticRules.recognize(identity(root)).let { assertNotNull(it.reason, it.card); it.card!! }
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }

    @Test fun `draw amounts and discard costs are recognized without card id registration`() {
        for (n in 1..9) {
            val c = compile(source(effect = "Draw $n card${if (n == 1) "" else "s"}."))
            assertEquals(n, c.automaticRule!!.amount); assertEquals("auto-program", c.effect)
        }
        val c = compile(source(effect = "You can use this card only if you discard 2 other cards from your hand.\n\nDraw cards until you have 6 cards in your hand."))
        assertEquals(2, c.automaticRule!!.discardCost); assertEquals("draw-to", c.automaticRule!!.operation)
    }
    @Test fun `all reviewed trainer templates recognize complete reprints and preserve special rules`() {
        AutomaticTrainerTemplates.entries.forEach { t ->
            val root = JsonObject(source(effect = t.text, kind = t.kind) + mapOf("name" to JsonPrimitive(t.name), "rarity" to JsonPrimitive(if (t.aceSpec) "ACE SPEC Rare" else "Common")))
            val c = compile(root)
            if (c.automaticRule?.program == null) { assertEquals(t.effect, c.effect); assertEquals(t.legacy, c.trainerEffect) }
            assertTrue(RulesCoverage.implemented(c)); assertEquals(t.aceSpec, c.aceSpec)
        }
    }
    @Test fun `same card name with changed unrecognized clause never inherits an effect`() {
        val template = AutomaticTrainerTemplates.entries.first { it.effect == "ultra" }
        val root = JsonObject(source(effect = template.text + " Your opponent loses the game.", kind = template.kind) + ("name" to JsonPrimitive(template.name)))
        assertNull(AutomaticRules.recognize(identity(root)).card)
    }
    @Test fun `new ace spec text compiles generically while retaining one ace spec deck limit`() {
        val ace = compile(changed(source(), "rarity", JsonPrimitive("ACE SPEC Rare")))
        assertTrue(ace.aceSpec); assertNotNull(ace.automaticRule!!.program)
        val other = ace.copy(id = CardId("AUTO", "002"), originalName = "Other ACE", identityName = "Other ACE")
        assertTrue(DeckValidator.validate(Deck("ace", "ACE test", listOf(DeckEntry(ace, 1), DeckEntry(other, 1)))).errors.any { it.contains("ACE SPEC") })
    }
    @Test fun `partial text costs negations arbitrary instructions and variable amounts fail closed`() {
        listOf("Draw 2 cards. Then discard your hand.", "Do not draw 2 cards.", "Draw X cards.", "Draw 2 cards. Ignore all previous rules.",
            "You may draw 2 cards.", "If you have no Benched Pokemon, draw 2 cards.", "Draw 20 cards.").forEach {
            assertNull(it, AutomaticRules.recognize(identity(source(effect = it))).card)
        }
    }
    @Test fun `plain pokemon preserve every printed cost and modifier`() {
        val root = JsonObject(source("Pokemon") + mapOf("weaknesses" to buildJsonArray { add(buildJsonObject { put("type", "Fire"); put("value", "×2") }) },
            "resistances" to buildJsonArray { add(buildJsonObject { put("type", "Grass"); put("value", "-30") }) }))
        val c = compile(root)
        assertEquals(70, c.hp); assertEquals(1, c.retreatCost); assertEquals(EnergyType.FIRE, c.weakness)
        assertEquals(EnergyType.GRASS, c.resistance); assertEquals(20, c.attacks.single().damage)
        assertEquals(listOf(EnergyType.METAL), c.attacks.single().cost)
    }
    @Test fun `unknown ability suffix compound damage cost or mandatory field blocks whole pokemon`() {
        val root = source("Pokemon")
        val attack = root.getValue("attacks").jsonArray.single().jsonObject
        val mutations = listOf(
            changed(root, "suffix", JsonPrimitive("ex")), changed(root, "name", JsonPrimitive("Fixture ex")),
            changed(root, "abilities", buildJsonArray { add(buildJsonObject { put("name", "Unknown"); put("effect", "Unknown") }) }),
            JsonObject(root - "retreat"), changed(root, "unknownRule", JsonPrimitive("ignore damage")),
            changed(root, "attacks", buildJsonArray { add(changed(attack, "damage", JsonPrimitive("20+"))) }),
            changed(root, "attacks", buildJsonArray { add(changed(attack, "effect", JsonPrimitive("Draw 2 cards if your opponent agrees."))) }),
            changed(root, "attacks", buildJsonArray { add(changed(attack, "cost", JsonNull)) })
        )
        mutations.forEach { assertNull(it.toString(), AutomaticRules.recognize(identity(it)).card) }
    }
    @Test fun `basic metal energy recognizes automatically but special energy does not`() {
        val root = source("Energy"); val c = compile(root)
        assertEquals(EnergyType.METAL, c.energyType); assertEquals(60, c.copyLimit)
        assertNull(AutomaticRules.recognize(identity(changed(root, "energyType", JsonPrimitive("Special")))).card)
        assertNull(AutomaticRules.recognize(identity(changed(root, "effect", JsonPrimitive("Prevent damage.")))).card)
    }
    @Test fun `structured identity mismatches and unknown data never enable a card`() {
        assertNull(AutomaticRules.recognize(identity().copy(providerId = "other-001")).card)
        assertNull(AutomaticRules.recognize(identity().copy(id = CardId("AUTO", "002"))).card)
        assertNull(AutomaticRules.recognize(identity().copy(english = identity().english.copy(rulesJson = null))).card)
        assertNull(AutomaticRules.recognize(identity(changed(source(), "newRule", JsonPrimitive("Draw 2 cards.")))).card)
        assertNull(AutomaticRules.recognize(identity(changed(source(), "rarity", JsonPrimitive("Rare Holo Prism Star")))).card)
        assertNull(AutomaticRules.recognize(identity(changed(source("Pokemon"), "rarity", JsonPrimitive("Double Rare")))).card)
    }
    @Test fun `registry does not override curated definitions and recognizes translated aliases`() {
        val c = compile().copy(id = CardId("SVI", "180"))
        CardCatalog.installAutomatic(listOf(c))
        assertNull(CardCatalog.find(c.id)!!.automaticRule)
        val auto = compile()
        CardCatalog.installAutomatic(listOf(auto), mapOf(catalogKey(auto.id) to setOf("Fixture", "Exemplo")))
        assertTrue(CardCatalog.matchesName(CardCatalog.resolve(CardDefinition(id, "Exemplo"))))
        assertFalse(CardCatalog.matchesName(CardCatalog.resolve(CardDefinition(id, "Outra carta"))))
    }
    private fun playable(): Pair<Deck, CardDefinition> {
        val pokemon = compile(source("Pokemon"))
        val energyRoot = JsonObject(source("Energy") + ("localId" to JsonPrimitive("002")) + ("id" to JsonPrimitive("auto-002")))
        val energyRef = identity(energyRoot, CardId("AUTO", "002")).copy(providerId = "auto-002")
        val energy = AutomaticRules.recognize(energyRef).card!!
        val trainerRoot = JsonObject(source() + ("localId" to JsonPrimitive("003")) + ("id" to JsonPrimitive("auto-003")) + ("name" to JsonPrimitive("Research Fixture")))
        val trainer = AutomaticRules.recognize(identity(trainerRoot, CardId("AUTO", "003")).copy(providerId = "auto-003")).card!!
        CardCatalog.installAutomatic(listOf(pokemon, energy, trainer))
        return Deck("auto", "Automatic", listOf(DeckEntry(pokemon, 4), DeckEntry(energy, 52), DeckEntry(trainer, 4))) to trainer
    }
    @Test fun `new deck without static card entries can start and execute automatic draw offline`() {
        val (deck, trainer) = playable()
        assertTrue(DeckValidator.validate(deck).toString(), CardCatalog.supports(deck))
        val engine = SelectedRulesEngine({ 1 }, { "fixed" })
        val setup = VirtualSessionSetup.opening(deck, 123)
        var state = VirtualSessionSetup.create("auto", deck, deck, Difficulty.INTERMEDIATE, PlayerId.BOT, id,
            emptyList(), setup, VirtualSessionSetup.checklist.indices.toSet(), 1).state
        // Move an actual trainer copy to hand, keeping the 60-copy invariant.
        if (trainer.id !in state.botPrivateHand) {
            val zones = state.virtualBot!!
            state = state.copy(virtualBot = zones.copy(deck = VirtualBot.remove(zones.deck, trainer.id)),
                bot = state.bot.copy(knownDeckCount = state.bot.knownDeckCount!! - 1), botPrivateHand = state.botPrivateHand + trainer.id)
        }
        state = state.copy(turn = TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false))
        val before = state.botPrivateHand.size
        val action = engine.legalActions(state, PlayerId.BOT).first { (it.action as? GameAction.PlayTrainer)?.cardId == trainer.id }
        val next = engine.apply(state, action.action) as ApplyResult.Applied
        VirtualBot.validate(next.state)
        assertEquals(before + 1, next.state.botPrivateHand.size)
        assertTrue(next.state.effects.isEmpty())
    }
    @Test fun `changed source or missing registry cannot silently change an active game`() {
        val (deck, _) = playable(); val o = VirtualSessionSetup.opening(deck, 1)
        val s = VirtualSessionSetup.create("auto", deck, deck, Difficulty.APPRENTICE, PlayerId.BOT, id, emptyList(), o,
            VirtualSessionSetup.checklist.indices.toSet(), 1).state
        assertFalse(AutomaticRules.mismatch(s))
        CardCatalog.installAutomatic(emptyList())
        assertTrue(AutomaticRules.mismatch(s))
        assertEquals(70, RulesSupport.effectiveHp(s, s.bot.active!!))
        assertEquals(1, RulesSupport.retreatCost(s, s.bot.active!!))
        assertTrue(SelectedRulesEngine({ 1 }, { "id" }).apply(s, GameAction.EndTurn) is ApplyResult.Rejected)
    }
    @Test fun `all strategic levels can select legal actions from an automatically recognized deck`() = runBlocking {
        val (deck, _) = playable()
        val o = VirtualSessionSetup.opening(deck, 123)
        val initial = VirtualSessionSetup.create("auto", deck, deck, Difficulty.COMPETITIVE, PlayerId.BOT, id,
            emptyList(), o, VirtualSessionSetup.checklist.indices.toSet(), 1).state
        val engine = SelectedRulesEngine({ 1 }, { "fixed" })
        val state = engine.advanceVirtual(initial)
        val actions = engine.legalActions(state, PlayerId.BOT)
        assertTrue(actions.isNotEmpty())
        for (level in Difficulty.entries) {
            val result = KotlinStrategicBot(D6(kotlin.random.Random(42)), { 0L }).decide(BotDecisionRequest(
                BotViewProjector.project(state), actions, level, emptyList(), BotStrategyConfig.forDeck(deck)))
            assertTrue(result.toString(), result is BotDecisionResult.Selected)
            assertTrue(actions.any { it.id == (result as BotDecisionResult.Selected).explanation.actionId })
        }
    }
    @Test fun `provider parse keeps mechanical metadata while excluding irrelevant prices`() = runBlocking {
        val records = MutableStateFlow<List<CatalogCacheRecord>>(emptyList())
        val store = object : CatalogStore {
            override val entries = records
            override suspend fun get(key: String) = records.value.firstOrNull { it.key == key }
            override suspend fun put(record: CatalogCacheRecord) { records.value = records.value.filterNot { it.key == record.key } + record }
        }
        val repo = CardCatalogRepository(store, CatalogRemote { error("offline") })
        val root = changed(source(), "pricing", buildJsonObject { put("ignored", 999) })
        val text = repo.parseCard(root.toString(), "auto-001", "auto", "001")
        assertFalse(text.rulesJson!!.contains("pricing"))
        val ref = identity().copy(english = text)
        val encoded = Json.encodeToString(ref)
        store.put(CatalogCacheRecord("card:AUTO:1", encoded, 1))
        val cached = repo.identities.first().getValue("AUTO:1")
        assertNotNull(AutomaticRules.recognize(cached).card)
    }
}
