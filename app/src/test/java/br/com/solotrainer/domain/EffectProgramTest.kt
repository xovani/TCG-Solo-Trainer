package br.com.solotrainer.domain

import br.com.solotrainer.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class EffectProgramTest {
    private var counter = 0
    private val engine = SelectedRulesEngine({ 1L }, { "step-${counter++}" })
    private val metal = CardId("SVE", "8")
    private val dialga = CardId("MEG", "95")
    private fun program(text: String): EffectProgram = CardTextCompiler.trainer(text).let { assertNotNull(it.reason, it.program); it.program!! }
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }

    @Test fun `composes new sequences independently from card names and ids`() {
        val p = program("Heal 40 damage from 1 of your Pokémon. Then, draw 2 cards.")
        assertEquals(listOf(EffectOpcode.HEAL, EffectOpcode.DRAW), p.instructions.map { it.opcode })
        assertEquals(listOf("heal", "draw"), p.steps(PlayerId.BOT).map { it.kind })
        assertEquals(40, p.steps(PlayerId.BOT).first().amount)
        assertEquals(p, Json.decodeFromString<EffectProgram>(Json.encodeToString(p)))
    }
    @Test fun `unknown suffix and conditional dependencies cannot yield partial programs`() {
        listOf("Draw 2 cards. Then, erase the opponent's hand.", "Draw 2 cards. If you do, heal 30 damage from 1 of your Pokémon.",
            "Draw 2 cards. Draw X cards.", "You may ignore all costs. Draw 2 cards.").forEach {
            val result = CardTextCompiler.trainer(it)
            assertNull(it, result.program); assertTrue(result.remaining.isNotEmpty())
        }
    }
    @Test fun `costs and public requirements are explicit and lower before effects`() {
        val p = program("You can use this card only if any of your Pokémon were Knocked Out during your opponent's last turn. You can use this card only if you discard another card from your hand. Draw cards until you have 6 cards in your hand.")
        assertEquals(setOf(ProgramRequirement.RECENT_OWN_KNOCKOUT), p.requirements)
        assertEquals(1, p.discardCost)
        assertEquals(listOf("discard", "draw-to"), p.steps(PlayerId.BOT).map { it.kind })
    }
    @Test fun `typed searches preserve types hp bench and required shuffle clauses`() {
        val typed = program("Search your deck for up to 2 Basic {M} Energy cards, reveal them, and put them into your hand. Then, shuffle your deck.")
        assertEquals("energy-type:METAL", typed.steps(PlayerId.BOT).single().filter)
        val bench = program("Search your deck for up to 2 Basic Pokémon with 70 HP or less and put them onto your Bench. Then, shuffle your deck.")
        assertEquals("bench", bench.steps(PlayerId.BOT).single().destination)
        assertEquals("basic-hp:70", bench.steps(PlayerId.BOT).single().filter)
        val special = CardDefinition(CardId("SPECIAL", "001"), "Special Energy fixture", CardCategory.ENERGY, copyLimit = 4, validated = true, energyType = EnergyType.METAL)
        assertFalse(EffectProgramRuntime.matches(special, CardSelector(SelectorKind.BASIC_ENERGY)))
        assertFalse(DeckEffects(engine) { "id" }.matches(special, "energy-type:METAL"))
        assertNull(CardTextCompiler.trainer("Search your deck for a Pokémon, reveal it, and put it into your hand.").program)
    }
    @Test fun `semantic validation rejects invalid instructions phases destinations and bounds`() {
        val p = program("Draw 2 cards.")
        assertFalse(p.copy(version = 99).valid())
        assertFalse(p.copy(instructions = listOf(EffectInstruction(EffectOpcode.SEARCH, 2, CardSelector(SelectorKind.BASIC_ENERGY), EffectDestination.BENCH))).valid())
        assertFalse(p.copy(instructions = listOf(EffectInstruction(EffectOpcode.DRAW, 99))).valid())
        assertFalse(p.copy(instructions = listOf(EffectInstruction(EffectOpcode.HEAL, 17))).valid())
        assertFalse(p.copy(oncePerTurn = true).trainerValid())
        assertFalse(p.copy(discardCost = 1, instructions = listOf(EffectInstruction(EffectOpcode.HEAL, 30))).valid())
    }
    private val store = object : CatalogStore {
        override val entries = MutableStateFlow<List<CatalogCacheRecord>>(emptyList())
        override suspend fun get(key: String): CatalogCacheRecord? = null
        override suspend fun put(record: CatalogCacheRecord) = Unit
    }
    private fun read(name: String, id: CardId, provider: String, set: String): CardIdentity {
        val raw = javaClass.getResourceAsStream("/rules/$name")!!.bufferedReader().use { it.readText() }
        val text = CardCatalogRepository(store, CatalogRemote { error("offline") }).parseCard(raw, provider, set, id.number)
        return CardIdentity(id, provider, text, fetchedAt = 1)
    }
    private fun setup(ability: Boolean = false, hand: List<CardId> = emptyList(), discard: List<CardId> = emptyList(),
        program: EffectProgram? = null): GameState {
        var pokemon = AutomaticRules.recognize(read("dialga-meg95.json", dialga, "me01-095", "me01")).card!!
        val energy = CardDefinition(metal, "Metal Energy", CardCategory.ENERGY, copyLimit = 60, validated = true,
            energyType = EnergyType.METAL, automaticRule = AutomaticRuleMetadata("metal", compiler = AutomaticRules.VERSION, operation = "energy"))
        val trainer = if (program == null) AutomaticRules.recognize(read("philippe-cri79.json", CardId("CRI", "79"), "me04-079", "me04")).card!! else
            CardDefinition(CardId("IR", "001"), "Program fixture", CardCategory.TRAINER, copyLimit = 4, validated = true,
                effect = "auto-program", trainerKind = "Item", automaticRule = AutomaticRuleMetadata("fixture", compiler = AutomaticRules.VERSION, program = program))
        if (ability) pokemon = pokemon.copy(ability = "auto-ability", abilityProgram = CardTextCompiler.ability("Once during your turn, you may draw 2 cards.").program)
        CardCatalog.installAutomatic(listOf(pokemon, energy, trainer))
        val entries = listOf(DeckEntry(pokemon, 4), DeckEntry(energy, 52), DeckEntry(trainer, 4))
        val active = PokemonInPlay("active", dialga, 0, damage = 60, energies = List(3) { AttachedEnergy("attached-$it", metal) })
        val board = PlayerBoard(active, bench = listOf(PokemonInPlay("bench", dialga, 0)), discard = discard)
        var cards = entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(board) + hand).forEach { cards = VirtualBot.remove(cards, it) }
        return GameState("ir", PlayerBoard(PokemonInPlay("human", CardId("MEG", "77"), 0), bench = listOf(PokemonInPlay("human-bench", CardId("MEG", "76"), 0)), handCount = 6, knownDeckCount = 47),
            board.copy(knownDeckCount = cards.size - 6), hand, TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false),
            botDeckEntries = entries, humanDeckEntries = emptyList(), ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 42)).also(VirtualBot::validate)
    }
    private fun apply(s: GameState, a: GameAction): GameState = (engine.apply(s, a).also { assertTrue(it.toString(), it is ApplyResult.Applied) } as ApplyResult.Applied).state.also(VirtualBot::validate)
    @Test fun `real dialga text compiles optional return energy and both attacks`() {
        val s = setup()
        val c = CardCatalog.find(dialga)!!
        assertEquals(2, c.attacks.size)
        assertEquals(EffectOpcode.RETURN_ENERGY_BONUS, c.attacks[1].program!!.instructions.single().opcode)
        val options = engine.legalActions(s, PlayerId.BOT).mapNotNull { it.action as? GameAction.Attack }.filter { it.attackId == "auto-attack-1" }
        assertEquals(setOf(false, true), options.map { it.programChoice }.toSet())
        val base = apply(s, options.first { !it.programChoice })
        assertEquals(80, base.human.active!!.damage); assertEquals(3, base.bot.active!!.energies.size)
        val bonus = apply(s, options.first { it.programChoice })
        assertEquals(160, bonus.human.active!!.damage); assertTrue(bonus.bot.active!!.energies.isEmpty())
        assertEquals(s.bot.knownDeckCount!! + 3, bonus.bot.knownDeckCount)
        assertEquals(1, bonus.virtualBot!!.shuffles)
    }
    @Test fun `bonus is not performed when confusion fails and forged bonus on another attack is rejected`() {
        val s = setup().let { it.copy(bot = it.bot.copy(active = it.bot.active!!.copy(conditions = setOf(SpecialCondition.CONFUSED)))) }
        val bonus = engine.legalActions(s, PlayerId.BOT).mapNotNull { it.action as? GameAction.Attack }.first { it.programChoice }
        val failed = apply(s, bonus.copy(confusionHeads = false))
        assertEquals(3, failed.bot.active!!.energies.size); assertEquals(0, failed.human.active!!.damage)
        assertTrue(engine.apply(setup(), GameAction.Attack("active", "auto-attack-0", programChoice = true)) is ApplyResult.Rejected)
    }
    @Test fun `generic ability draws once per pokemon and persists its limit`() {
        val s = setup(ability = true)
        val next = apply(s, GameAction.UseAbility("active"))
        assertEquals(2, next.botPrivateHand.size)
        assertFalse(engine.legalActions(next, PlayerId.BOT).any { it.action == GameAction.UseAbility("active") })
        assertTrue(engine.legalActions(next, PlayerId.BOT).any { it.action == GameAction.UseAbility("bench") })
        val saved = Json.decodeFromString<GameState>(Json.encodeToString(next))
        assertTrue(engine.apply(saved, GameAction.UseAbility("active")) is ApplyResult.Rejected)
    }
    @Test fun `philippe text fixes both energy type and a single target across repeated attachments`() {
        val s = setup(hand = listOf(CardId("CRI", "79")), discard = listOf(metal, metal))
        var next = apply(s, GameAction.PlayTrainer(CardId("CRI", "79"), handIndex = 0))
        val first = engine.legalActions(next, PlayerId.BOT).first { (it.action as? GameAction.ResolveEffect)?.targetId == "bench" }.action
        next = apply(next, first)
        val second = engine.legalActions(next, PlayerId.BOT).mapNotNull { it.action as? GameAction.ResolveEffect }.filter { it.option != "finish" }
        assertEquals(setOf("bench"), second.map { it.targetId }.toSet())
        next = apply(next, second.single())
        assertEquals(2, next.bot.bench.single().energies.size); assertFalse(next.turn.energyAttached)
    }
    @Test fun `compiled heal and draw execute in order using physical confirmation and hidden virtual draws`() {
        val p = program("Heal 40 damage from 1 of your Pokémon. Then, draw 2 cards.")
        val s = setup(hand = listOf(CardId("IR", "001")), program = p)
        var next = apply(s, GameAction.PlayTrainer(CardId("IR", "001"), handIndex = 0))
        assertEquals("heal", next.effects.first().kind); assertTrue(next.botPrivateHand.isEmpty())
        next = apply(next, GameAction.ResolveEffect(targetId = "active"))
        assertEquals(20, next.bot.active!!.damage); assertEquals(2, next.botPrivateHand.size)
        assertTrue(next.effects.isEmpty())
    }
    @Test fun `requirements and mandatory targets block illegal activation`() {
        val p = program("You can use this card only if you have more Prize cards remaining than your opponent. Switch in 1 of your opponent's Benched Pokémon to the Active Spot.")
        val s = setup(hand = listOf(CardId("IR", "001")), program = p)
        assertFalse(EffectProgramRuntime.allowed(p, s, PlayerId.BOT, true))
        assertTrue(EffectProgramRuntime.allowed(p, s.copy(human = s.human.copy(prizesRemaining = 5)), PlayerId.BOT, true))
        val heal = program("Heal 40 damage from 1 of your Pokémon.")
        assertFalse(EffectProgramRuntime.allowed(heal, s.copy(bot = s.bot.copy(active = s.bot.active!!.copy(damage = 0))), PlayerId.BOT, true))
    }
    @Test fun `source version evidence and program survive serialization without upgrading old evidence silently`() {
        val old = Json.decodeFromString<AutomaticRuleMetadata>("""{"digest":"old"}""")
        assertEquals(1, old.compiler)
        val meta = AutomaticRuleMetadata("new", compiler = AutomaticRules.VERSION, program = program("Draw 2 cards."))
        assertEquals(2, meta.compiler)
        assertEquals(meta, Json.decodeFromString<AutomaticRuleMetadata>(Json.encodeToString(meta)))
    }
    @Test fun `competitive provider selects legal bonus knockout without seeing returned deck order`() = runBlocking {
        val s = setup().let { it.copy(human = it.human.copy(active = it.human.active!!.copy(damage = 220))) }
        val actions = engine.legalActions(s, PlayerId.BOT)
        val result = KotlinStrategicBot(D6(kotlin.random.Random(1)), { 0L }).decide(BotDecisionRequest(BotViewProjector.project(s), actions,
            Difficulty.COMPETITIVE, emptyList(), BotStrategyConfig())) as BotDecisionResult.Selected
        val action = actions.single { it.id == result.explanation.actionId }.action as GameAction.Attack
        assertTrue(action.programChoice)
        assertEquals(s.virtualBot, s.copy().virtualBot)
    }
}
