package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

/** Installs synthetic rules only in test memory. No production installer/activation API is added. */
class EffectPackageExecutionTest {
    private val pokemonId = CardId("XFX", "1")
    private val trainerId = CardId("XFX", "2")
    private val energyId = CardId("XFX", "3")
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }
    private fun external(p: EffectProgram, context: EffectContext, text: String = p.source): ExecutableEffectCandidate {
        val number = if (context == EffectContext.TRAINER) "2" else "1"
        val ref = EffectPackageFixtures.reference(context, text).let { reference -> reference.copy(
            card = reference.card.copy(setCode = "XFX", number = number, providerId = "xfx-$number"),
            effect = reference.effect.copy(key = if (context == EffectContext.ATTACK) "fixture-attack" else "effect-0"),
            source = "https://example.test/cards/xfx-$number") }
        val dto = ExternalEffectProgram(1, context.trigger, p.instructions.map { i -> ExternalEffectInstruction(i.opcode.name, i.amount,
            ExternalCardSelector(i.selector.kind.name, i.selector.type?.name, i.selector.maxHp), i.destination.name, i.optional, i.targetType?.name, i.sameTarget) },
            ExternalEffectCost(amount = p.discardCost), p.requirements.map { it.name }, p.oncePerTurn)
        val pkg = EffectPackageFixtures.pkg(dto, ref)
        // Serialize -> untrusted bytes -> strict parser -> validator -> executable candidate.
        val result = EffectPackageFixtures.validate(pkg)
        assertTrue(result.diagnostics.toString(), result.technicallyCompatible)
        assertTrue(result.semanticReviewRequired)
        return result.candidates.single()
    }
    private fun setup(p: EffectProgram, context: EffectContext, nativeHandler: String? = null): GameState {
        fun meta(program: EffectProgram? = null) = AutomaticRuleMetadata("isolated", AutomaticRules.VERSION, program = program)
        val pokemon = CardDefinition(pokemonId, "Isolated Pokemon", CardCategory.POKEMON, 4, 1, true, true, 400,
            retreatCost = 1, type = EnergyType.METAL, stage = 0,
            attacks = listOf(AttackDefinition("fixture-attack", "Fixture attack", listOf(EnergyType.METAL), 20,
                program = p.takeIf { context == EffectContext.ATTACK })), automaticRule = meta(),
            ability = "auto-ability".takeIf { context == EffectContext.ABILITY }, abilityProgram = p.takeIf { context == EffectContext.ABILITY })
        val trainer = CardDefinition(trainerId, "Isolated Trainer", CardCategory.TRAINER, 4, validated = true,
            effect = nativeHandler ?: "auto-program", trainerKind = "Item", automaticRule = meta(
                p.takeIf { context == EffectContext.TRAINER } ?: EffectProgram(listOf(EffectInstruction(EffectOpcode.DRAW)), source = "Draw 1 card.")))
        val energy = CardDefinition(energyId, "Isolated Metal Energy", CardCategory.ENERGY, 60, validated = true,
            energyType = EnergyType.METAL, automaticRule = meta())
        CardCatalog.installAutomatic(listOf(pokemon, trainer, energy))
        val entries = listOf(DeckEntry(pokemon, 4), DeckEntry(trainer, 4), DeckEntry(energy, 52))
        val hand = listOf(trainerId, energyId, energyId, pokemonId)
        val board = PlayerBoard(PokemonInPlay("active", pokemonId, 0, damage = 60,
            energies = List(3) { AttachedEnergy("attached-$it", energyId) }),
            bench = listOf(PokemonInPlay("bench", pokemonId, 0, damage = 20)), discard = listOf(energyId, energyId))
        var cards = entries.flatMap { entry -> List(entry.quantity) { entry.card.id } }
        (RulesSupport.knownCards(board) + hand).forEach { cards = VirtualBot.remove(cards, it) }
        val human = PlayerBoard(PokemonInPlay("human", pokemonId, 0), listOf(PokemonInPlay("human-bench", pokemonId, 0)),
            prizesRemaining = 5, knownDeckCount = 47, handCount = 6)
        return GameState("effect-equivalence", human, board.copy(knownDeckCount = cards.size - 6), hand,
            TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false), botDeckEntries = entries, humanDeckEntries = entries,
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            lastKnockoutTurn = mapOf(PlayerId.BOT to 2), virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 42))
            .also { VirtualBot.validate(it); PlayerId.entries.forEach { player -> CardAccounting.requireComplete(it, player) } }
    }
    private data class Trace(val states: List<GameState>, val choices: List<List<Pair<String, GameAction>>>, val undo: List<GameState>)
    private fun trace(p: EffectProgram, context: EffectContext, nativeHandler: String? = null): Trace {
        var counter = 0
        val engine = SelectedRulesEngine({ 1L }, { "effect-${counter++}" })
        val initial = setup(p, context, nativeHandler)
        val deck = Deck("fixture", "fixture", initial.botDeckEntries)
        var session = TrainingSession(initial, deck, deck, Difficulty.INTERMEDIATE, 1, 1)
        val states = mutableListOf(initial)
        val choices = mutableListOf<List<Pair<String, GameAction>>>()
        fun legal() = engine.legalActions(session.state, session.state.actingPlayer)
        fun apply(action: GameAction) {
            val outcome = engine.apply(session.state, action)
            assertTrue(outcome.toString(), outcome is ApplyResult.Applied)
            val next = (outcome as ApplyResult.Applied).state
            VirtualBot.validate(next)
            PlayerId.entries.forEach { CardAccounting.requireComplete(next, it) }
            session = SessionSetup.commit(session, next, 1)
            // Persistence round trip is internal JSON only, never an external package shortcut.
            session = Json.decodeFromString<TrainingSession>(Json.encodeToString(session))
            states += session.state
        }
        choices += legal().map { it.id to it.action }
        val first = legal().first { when (val a = it.action) {
            is GameAction.PlayTrainer -> context == EffectContext.TRAINER && a.cardId == trainerId
            is GameAction.UseAbility -> context == EffectContext.ABILITY && a.pokemonId == "active"
            is GameAction.Attack -> context == EffectContext.ATTACK && (p.instructions.single().opcode != EffectOpcode.RETURN_ENERGY_BONUS || a.programChoice)
            else -> false
        } }
        apply(first.action)
        var guard = 0
        while (session.state.effects.isNotEmpty()) {
            assertTrue("bounded continuation", ++guard <= 20)
            val available = legal()
            choices += available.map { it.id to it.action }
            val action = available.firstOrNull { (it.action as? GameAction.ResolveEffect)?.option != "finish" }
                ?: available.first()
            apply(action.action)
        }
        if (context == EffectContext.ABILITY) {
            assertFalse(legal().any { it.action == GameAction.UseAbility("active") })
            assertTrue(legal().any { it.action == GameAction.UseAbility("bench") })
        }
        val undone = mutableListOf<GameState>()
        while (session.undo.isNotEmpty()) {
            session = SessionSetup.undo(session, 2)
            VirtualBot.validate(session.state)
            PlayerId.entries.forEach { CardAccounting.requireComplete(session.state, it) }
            undone += session.state
        }
        assertEquals(initial.copy(events = session.state.events), session.state)
        return Trace(states, choices, undone)
    }
    /** Definition provenance is not gameplay. Everything else, including pending state and events, is compared. */
    private fun gameplay(s: GameState) = s.copy(botDeckEntries = emptyList(), humanDeckEntries = emptyList())
    private fun equivalent(native: EffectProgram, context: EffectContext, handler: String? = null, text: String = native.source): Trace {
        val candidate = external(native, context, text)
        val baseline = native.copy(source = AutomaticRules.normalized(text))
        val expected = trace(baseline, context, handler)
        val actual = trace(candidate.program, context)
        assertEquals(expected.choices, actual.choices)
        assertEquals(expected.states.map(::gameplay), actual.states.map(::gameplay))
        assertEquals(expected.undo.map(::gameplay), actual.undo.map(::gameplay))
        return actual
    }
    @Test fun `costs precede benefits search choices and all hidden zones match compiled native execution`() {
        val p = CardTextCompiler.trainer("You can use this card only if you discard 2 other cards from your hand. Search your deck for a Pokémon, reveal it, and put it into your hand. Then, shuffle your deck.").program!!
        val t = equivalent(p, EffectContext.TRAINER)
        assertEquals(listOf("discard", "search"), t.states[1].effects.map { it.kind })
        assertEquals("discard", t.states[2].effects.first().kind)
        assertEquals("search", t.states[3].effects.first().kind)
        assertEquals(1, t.states.last().virtualBot!!.shuffles)
        assertEquals(3, t.states.last().bot.discard.count { it == trainerId || it == energyId } - 2)
    }
    @Test fun `heal then draw preserves intermediate choice and draws only after healing`() {
        val p = CardTextCompiler.trainer("Heal 40 damage from 1 of your Pokémon. Then, draw 2 cards.").program!!
        val t = equivalent(p, EffectContext.TRAINER)
        assertEquals("heal", t.states[1].effects.first().kind)
        assertEquals(3, t.states[1].botPrivateHand.size)
        assertEquals(20, t.states.last().bot.active!!.damage)
        assertEquals(5, t.states.last().botPrivateHand.size)
    }
    @Test fun `all eight trainer operations execute through existing continuations`() {
        listOf(
            "Draw 2 cards.", "Draw cards until you have 6 cards in your hand.",
            "Search your deck for up to 2 Basic Pokémon with 500 HP or less and put them onto your Bench. Then, shuffle your deck.",
            "Put a Basic Energy card from your discard pile into your hand.",
            "Switch your Active Pokémon with 1 of your Benched Pokémon.",
            "Switch in 1 of your opponent's Benched Pokémon to the Active Spot.",
            "Heal 40 damage from 1 of your Pokémon.",
            "Attach up to 2 Basic {M} Energy cards from your discard pile to 1 of your {M} Pokémon."
        ).forEach { text ->
            val p = CardTextCompiler.trainer(text).program
            assertNotNull(text, p); equivalent(p!!, EffectContext.TRAINER)
        }
    }
    @Test fun `once per pokemon ability and three single instruction attack operations are equivalent`() {
        equivalent(CardTextCompiler.ability("Once during your turn, you may draw 2 cards.").program!!, EffectContext.ABILITY)
        listOf("Draw 2 cards.", "This attack also does 30 damage to this Pokémon.",
            "You may shuffle all Energy attached to this Pokémon into your deck and have this attack do 80 more damage.").forEach { text ->
            equivalent(CardTextCompiler.attack(text).program!!, EffectContext.ATTACK)
        }
    }
    @Test fun `actual native switch ultra ball and stretcher handlers match external IR transitions`() {
        listOf(
            "switch" to "Switch your Active Pokémon with 1 of your Benched Pokémon.",
            "ultra" to "You can use this card only if you discard 2 other cards from your hand. Search your deck for a Pokémon, reveal it, and put it into your hand. Then, shuffle your deck.",
            "stretcher" to "Put a Pokémon or a Basic Energy card from your discard pile into your hand."
        ).forEach { (handler, text) -> equivalent(CardTextCompiler.trainer(text).program!!, EffectContext.TRAINER, handler) }
    }
    @Test fun `typed hand searches and recovery into deck preserve filters targets and shuffles`() {
        listOf(
            "Search your deck for up to 2 Basic {M} Energy cards, reveal them, and put them into your hand. Then, shuffle your deck.",
            "Shuffle up to 2 in any combination of Pokémon and Basic Energy cards from your discard pile into your deck."
        ).forEach { text ->
            val p = CardTextCompiler.trainer(text).program!!
            val t = equivalent(p, EffectContext.TRAINER)
            assertTrue(t.states.last().virtualBot!!.shuffles > 0)
        }
    }
    @Test fun `optional bonus still pays no return when confusion prevents the attack`() {
        val p = CardTextCompiler.attack("You may shuffle all Energy attached to this Pokémon into your deck and have this attack do 80 more damage.").program!!
        val candidate = external(p, EffectContext.ATTACK)
        val s = setup(candidate.program, EffectContext.ATTACK).let { it.copy(bot = it.bot.copy(active = it.bot.active!!.copy(conditions = setOf(SpecialCondition.CONFUSED)))) }
        val engine = SelectedRulesEngine({ 1 }, { "confused" })
        val action = engine.legalActions(s, PlayerId.BOT).mapNotNull { it.action as? GameAction.Attack }.first { it.programChoice }
        val next = (engine.apply(s, action.copy(confusionHeads = false)) as ApplyResult.Applied).state
        assertEquals(s.virtualBot, next.virtualBot)
        assertEquals(3, next.bot.active!!.energies.size)
        assertEquals(90, next.bot.active!!.damage)
        assertEquals(0, next.human.active!!.damage)
        VirtualBot.validate(next)
        PlayerId.entries.forEach { CardAccounting.requireComplete(next, it) }
    }
    @Test fun `unrecognized wording can produce a reviewed representable JSON program without a card handler`() {
        val text = "Take two cards from the top of your deck and add them to your hand."
        assertNull(CardTextCompiler.trainer(text).program)
        val native = CardTextCompiler.trainer("Draw 2 cards.").program!!
        val trace = equivalent(native, EffectContext.TRAINER, text = text)
        assertEquals(5, trace.states.last().botPrivateHand.size)
        assertTrue(trace.states.last().effects.isEmpty())
        assertEquals(trace.states.first().bot.knownDeckCount!! - 2, trace.states.last().bot.knownDeckCount)
    }
    @Test fun `public requirements remain state dependent and cannot bypass legal action enumeration`() {
        val p = CardTextCompiler.trainer("You can use this card only if you have more Prize cards remaining than your opponent. Draw 2 cards.").program!!
        equivalent(p, EffectContext.TRAINER)
        val candidate = external(p, EffectContext.TRAINER)
        val state = setup(candidate.program, EffectContext.TRAINER)
        val engine = SelectedRulesEngine({ 1 }, { "id" })
        val equalPrizes = state.copy(human = state.human.copy(prizesRemaining = 6, knownDeckCount = 46))
        assertFalse(engine.legalActions(equalPrizes, PlayerId.BOT).any { (it.action as? GameAction.PlayTrainer)?.cardId == trainerId })
        assertTrue(engine.apply(equalPrizes, GameAction.PlayTrainer(trainerId, handIndex = 0)) is ApplyResult.Rejected)
        val recent = CardTextCompiler.trainer("You can use this card only if any of your Pokémon were Knocked Out during your opponent's last turn. Draw 2 cards.").program!!
        equivalent(recent, EffectContext.TRAINER)
    }
}
