package br.com.solotrainer.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import kotlin.random.Random

class DialgaDeckEffectsTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val engine = SelectedRulesEngine({ 1 }, { "effect-${sequence++}" })
    private var sequence = 0
    private val metal = CardId("SVE", "8")
    private lateinit var deck: Deck
    private fun id(set: String, n: Int) = CardId(set, n.toString())
    private fun pokemon(set: String, n: Int, ref: String = "active", energies: Int = 0, damage: Int = 0) =
        PokemonInPlay(ref, id(set, n), 0, damage = damage, energies = List(energies) { AttachedEnergy("$ref-energy-$it", metal) })
    @Before fun load() {
        val refs = json.decodeFromString<List<CardIdentity>>(javaClass.getResourceAsStream("/rules/dialga-deck-references.json")!!.bufferedReader().use { it.readText() })
        CardCatalog.installAutomatic(refs.mapNotNull { AutomaticRules.recognize(it).card }, refs.associate { catalogKey(it.id) to setOf(it.english.name, it.portuguese!!.name) })
        deck = CardCatalog.resolve(Deck("dialga-test", "Dialga do usuário", DeckImporter.parse(
            javaClass.getResourceAsStream("/decks/dialga-usuario.txt")!!.bufferedReader().use { it.readText() }).entries))
    }
    @After fun clear() { CardCatalog.installAutomatic(emptyList()) }
    private fun state(active: PokemonInPlay = pokemon("MEG", 95), hand: List<CardId> = emptyList(),
        bench: List<PokemonInPlay> = emptyList(), top: List<CardId> = emptyList(), discard: List<CardId> = emptyList()): GameState {
        val b = PlayerBoard(active, bench, discard = discard)
        var cards = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(b) + hand + top).forEach { cards = VirtualBot.remove(cards, it) }
        cards = top + cards
        val human = PlayerBoard(pokemon("MEG", 77, "human"), listOf(pokemon("MEG", 76, "human-bench")), knownDeckCount = 47, handCount = 6)
        return GameState("dialga", human, b.copy(knownDeckCount = cards.size - 6), hand,
            TurnState(3, PlayerId.BOT, drawPending = false), botDeckEntries = deck.entries,
            humanDeckEntries = listOf(DeckEntry(CardCatalog.find(id("MEG", 77))!!, 4), DeckEntry(CardCatalog.find(id("MEG", 76))!!, 4), DeckEntry(CardCatalog.find(metal)!!, 52)),
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 51)).also(VirtualBot::validate)
    }
    private fun apply(s: GameState, a: GameAction): GameState {
        val r = engine.apply(s, a)
        assertTrue("$a => $r", r is ApplyResult.Applied)
        return (r as ApplyResult.Applied).state.also(VirtualBot::validate)
    }
    private fun play(s: GameState, card: CardId) = apply(s, engine.legalActions(s, PlayerId.BOT).first {
        (it.action as? GameAction.PlayTrainer)?.cardId == card }.action)
    private fun choose(s: GameState, filter: (GameAction.ResolveEffect) -> Boolean) = apply(s,
        engine.legalActions(s, s.actingPlayer).map { it.action }.filterIsInstance<GameAction.ResolveEffect>().first(filter))
    private fun attack(s: GameState, index: Int = 0, target: String? = null) = apply(s,
        engine.legalActions(s, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.Attack>().first {
            it.attackId == CardCatalog.find(s.bot.active!!.cardId)!!.attacks[index].id && it.targetId == target })

    @Test fun `entire saved deck is supported with original printings and unknown effects remain blocked`() {
        val report = RulesCoverage.forDeck(deck)
        assertEquals(emptyList<CardId>(), report.pending)
        assertEquals(60, report.implemented); assertTrue(DeckValidator.validate(deck).errors.toString(), report.ready)
        assertEquals(34, deck.entries.size)
        assertFalse(RulesCoverage.implemented(CardDefinition(id("UNKNOWN", 1), "Unknown", validated = true, ability = "invented")))
        assertTrue(CardCatalog.find(id("WHT", 69))!!.weakness == EnergyType.FIRE)
        assertTrue(CardCatalog.find(id("BLK", 64))!!.resistance == EnergyType.GRASS)
    }
    @Test fun `metal bridge removes cost but corner prevents retreat and switch removes lock`() {
        var s = state(pokemon("MEG", 95, energies = 1), bench = listOf(pokemon("PRE", 70, "bridge")))
        assertEquals(0, RulesSupport.retreatCost(s, s.bot.active!!))
        assertTrue(engine.legalActions(s, PlayerId.BOT).any { it.action is GameAction.Retreat })
        s = s.copy(bot = s.bot.copy(active = s.bot.active!!.copy(retreatBlockedTurn = 3)))
        assertTrue(engine.legalActions(s, PlayerId.BOT).none { it.action is GameAction.Retreat })
        val evolved = DeckEffects(engine) { "e" }.evolve(s, PlayerId.BOT, "active", id("PRE", 70))
        assertNull(evolved.bot.active!!.retreatBlockedTurn)
    }
    @Test fun `defenses stack after weakness resistance on active and bench and expire`() {
        var s = state(pokemon("MEG", 95), bench = listOf(pokemon("PRE", 67, "bell")))
        s = s.copy(turn = s.turn.copy(actor = PlayerId.HUMAN, number = 4),
            human = s.human.copy(active = PokemonInPlay("human", id("OBF", 26), 0)),
            stadium = StadiumCard(id("TEF", 148), PlayerId.BOT), ironDefense = mapOf(PlayerId.BOT to listOf(4, 4)))
        val hit = AttackDefinition("test", "test", emptyList(), 100)
        assertEquals(100, RulesSupport.attackDamage(s, PlayerId.HUMAN, hit, s.bot.active!!)) // 200 - 10 - 30 - 60
        assertEquals(0, RulesSupport.attackDamage(s, PlayerId.HUMAN, hit, s.bot.bench.single(), 80))
        assertEquals(160, RulesSupport.attackDamage(s.copy(turn = s.turn.copy(number = 6)), PlayerId.HUMAN, hit, s.bot.active!!))
    }
    @Test fun `iron defender applies to newly played metal pokemon and persists in public bot view`() {
        val iron = id("MEG", 118)
        val s = play(state(hand = listOf(iron)), iron)
        assertEquals(listOf(4), s.ironDefense[PlayerId.BOT])
        assertEquals(s.ironDefense, BotViewProjector.project(s).ironDefense)
        assertEquals(s, json.decodeFromString<GameState>(json.encodeToString(s)))
    }
    @Test fun `coated prevents only basic attack damage and no attack cooldown lasts one own turn`() {
        val after = attack(state(pokemon("PFL", 75, energies = 3)))
        assertEquals(4, after.bot.active!!.basicProtectionTurn)
        val hit = AttackDefinition("test", "test", emptyList(), 100)
        val basicAttacker = after.copy(human = after.human.copy(active = pokemon("MEG", 76, "human")))
        assertEquals(0, RulesSupport.attackDamage(basicAttacker, PlayerId.HUMAN, hit, after.bot.active!!))
        val evolvedAttacker = after.copy(human = after.human.copy(active = pokemon("MEG", 77, "human")))
        assertEquals(100, RulesSupport.attackDamage(evolvedAttacker, PlayerId.HUMAN, hit, after.bot.active!!))
        val blocked = attack(state(pokemon("PRE", 70, energies = 3)))
        val ownNext = blocked.copy(turn = TurnState(5, PlayerId.BOT, drawPending = false))
        assertTrue(engine.legalActions(ownNext, PlayerId.BOT).none { it.action is GameAction.Attack })
        assertTrue(engine.legalActions(ownNext.copy(turn = ownNext.turn.copy(number = 7)), PlayerId.BOT).any { it.action is GameAction.Attack })
    }
    @Test fun `variable attacks use energy counters tools prizes and recoil`() {
        val snipe = state(pokemon("WHT", 69, energies = 3))
        assertEquals(60, attack(snipe, target = "human-bench").human.bench.single().damage)
        val hammer = attack(state(pokemon("PRE", 69, energies = 3, damage = 40)), 1)
        assertEquals(120, hammer.human.active!!.damage)
        val king = state(pokemon("ASC", 148, energies = 2)).let { it.copy(human = it.human.copy(prizesRemaining = 4)) }
        val result = attack(king)
        assertEquals(240, result.human.active!!.damage); assertEquals(50, result.bot.active!!.damage)
        val tools = state(pokemon("PFL", 72, energies = 3)).let { it.copy(human = it.human.copy(active = it.human.active!!.copy(tool = id("BLK", 79)))) }
        assertEquals(40, attack(tools, 1).human.active!!.damage)
        assertEquals(70, attack(state(pokemon("CRI", 63, energies = 2))).human.active!!.damage)
    }
    @Test fun `steel cutter pays zero one or two actual hand energies before damage and rejects other cards`() {
        val initial = state(pokemon("PBL", 60, energies = 1), hand = listOf(metal, metal, id("POR", 83)))
        val started = attack(initial)
        assertEquals(0, choose(started) { it.option == "finish" }.human.active!!.damage)
        assertTrue(engine.apply(started, GameAction.ResolveEffect(id("POR", 83))) is ApplyResult.Rejected)
        val one = choose(started) { it.cardId == metal }
        assertEquals(40, choose(one) { it.option == "finish" }.human.active!!.damage)
        val two = choose(one) { it.cardId == metal }
        assertEquals(80, two.human.active!!.damage)
        assertEquals(2, two.bot.discard.count { it == metal })
    }
    @Test fun `memory lock blocks only selected attack and hyper beam discards selected energy`() {
        val start = attack(state(pokemon("POR", 59, energies = 1)))
        val selected = choose(start) { it.targetId == "aura-jab" }
        assertEquals("aura-jab", selected.human.active!!.blockedAttack)
        assertEquals(4, selected.human.active!!.blockedAttackTurn)
        val h = state(pokemon("PFL", 74, energies = 3)).let { it.copy(human = it.human.copy(active = it.human.active!!.copy(energies = listOf(AttachedEnergy("enemy-energy", metal)))))}
        val pending = attack(h)
        assertTrue(engine.apply(pending, GameAction.ResolveEffect(targetId = "fake")) is ApplyResult.Rejected)
        val done = choose(pending) { it.targetId == "enemy-energy" }
        assertTrue(done.human.active!!.energies.isEmpty()); assertEquals(metal, done.human.discard.last())
    }
    @Test fun `waitress attaches only actual top energy without spending manual attachment`() {
        val waitress = id("ASC", 215)
        val initial = state(hand = listOf(waitress), top = listOf(metal, id("CRI", 62), metal, metal, metal, metal))
        val pending = play(initial, waitress)
        assertTrue(engine.apply(pending, GameAction.ResolveEffect(id("POR", 72), "active")) is ApplyResult.Rejected)
        val done = choose(pending) { it.cardId == metal && it.targetId == "active" }
        assertEquals(1, done.bot.active!!.energies.size); assertFalse(done.turn.energyAttached)
        assertEquals(initial.bot.knownDeckCount!! - 1, done.bot.knownDeckCount)
        assertEquals(1, done.virtualBot!!.shuffles)
    }
    @Test fun `drayton chooses at most one pokemon and one trainer from its fixed window`() {
        val drayton = id("SSP", 174)
        val pending = play(state(hand = listOf(drayton), top = listOf(id("CRI", 62), id("PRE", 69), id("POR", 83), metal, metal, metal, metal)), drayton)
        val one = choose(pending) { it.cardId == id("CRI", 62) }
        assertTrue(engine.apply(one, GameAction.ResolveEffect(id("PRE", 69))) is ApplyResult.Rejected)
        val done = choose(one) { it.cardId == id("POR", 83) }
        assertTrue(done.effects.isEmpty()); assertEquals(setOf(id("CRI", 62), id("POR", 83)), done.botPrivateHand.toSet())
    }
    @Test fun `deduction reorders duplicates or randomizes only looked cards at bottom`() {
        val kit = id("SSP", 171)
        val initial = state(hand = listOf(kit), top = listOf(metal, id("CRI", 62), metal))
        val pending = play(initial, kit)
        var top = choose(pending) { it.option == "top" }
        top = choose(top) { it.option == "1" }; top = choose(top) { it.option == "0" }; top = choose(top) { it.option == "0" }
        assertEquals(listOf(id("CRI", 62), metal, metal), top.virtualBot!!.deck.take(3))
        assertEquals(initial.virtualBot!!.deck.drop(3), top.virtualBot!!.deck.drop(3))
        val bottom = choose(pending) { it.option == "bottom" }
        assertEquals(initial.virtualBot!!.deck.drop(3), bottom.virtualBot!!.deck.dropLast(3))
        assertEquals(initial.virtualBot!!.deck.take(3).groupingBy(::catalogKey).eachCount(), bottom.virtualBot!!.deck.takeLast(3).groupingBy(::catalogKey).eachCount())
    }
    @Test fun `judge resets both hands to four and gwynn draws three per eligible discard`() {
        val judge = id("POR", 76)
        var reset = play(state(hand = listOf(judge, metal)), judge)
        while (reset.effects.isNotEmpty()) reset = apply(reset, GameAction.RecordDraw(null))
        assertEquals(4, reset.botPrivateHand.size); assertEquals(4, reset.human.handCount)
        val gwynn = id("PBL", 78)
        val pending = play(state(hand = listOf(gwynn, id("CRI", 62))), gwynn)
        val discarded = choose(pending) { it.cardId == id("CRI", 62) }
        val drawn = discarded // No further eligible discard: finish and draws resolve mechanically.
        assertEquals(3, drawn.botPrivateHand.size)
        assertTrue(drawn.bot.discard.contains(id("CRI", 62)))
    }
    @Test fun `brock branches do not mix basic and evolution and az heals only ex returned to bench`() {
        val brock = id("JTG", 146)
        val pending = play(state(hand = listOf(brock)), brock)
        val basic = choose(pending) { it.option == "basic" }
        assertTrue(engine.legalActions(basic, PlayerId.BOT).mapNotNull { (it.action as? GameAction.ResolveEffect)?.cardId }.all { CardCatalog.find(it)!!.basic })
        val evolution = choose(pending) { it.option == "evolution" }
        assertEquals(1, evolution.effects.first().count)
        assertTrue(engine.legalActions(evolution, PlayerId.BOT).mapNotNull { (it.action as? GameAction.ResolveEffect)?.cardId }.all { !CardCatalog.find(it)!!.basic })
        val az = id("CRI", 76)
        val normal = choose(play(state(pokemon("MEG", 95, damage = 90), listOf(az), listOf(pokemon("CRI", 62, "reserve"))), az)) { it.targetId == "reserve" }
        assertEquals(90, normal.bot.bench.single().damage)
        val human = state().copy(turn = TurnState(4, PlayerId.HUMAN, drawPending = false)).let {
            it.copy(human = it.human.copy(active = it.human.active!!.copy(damage = 100)), effects = listOf(EffectStep("dialga-az", PlayerId.HUMAN, sourceId = "human"))) }
        assertEquals(20, choose(human) { it.targetId == "human-bench" }.human.bench.single().damage)
    }
    @Test fun `startling drop triggers from opposing deck discard not own costs or own turn`() {
        val initial = state(top = listOf(id("CRI", 63))).copy(turn = TurnState(4, PlayerId.HUMAN, drawPending = false),
            effects = listOf(EffectStep("dialga-mill", PlayerId.BOT, sourceId = "attack")))
        val triggered = apply(initial, GameAction.ResolveEffect(id("CRI", 63)))
        assertEquals("dialga-mill", triggered.effects.first().kind); assertEquals(PlayerId.HUMAN, triggered.effects.first().player)
        assertEquals(8, triggered.effects.first().count)
        val own = initial.copy(turn = initial.turn.copy(actor = PlayerId.BOT))
        assertTrue(apply(own, GameAction.ResolveEffect(id("CRI", 63))).effects.isEmpty())
        val cost = initial.copy(effects = listOf(initial.effects.first().copy(sourceId = "cost")))
        assertTrue(apply(cost, GameAction.ResolveEffect(id("CRI", 63))).effects.isEmpty())
    }
    @Test fun `human top choices reveal only selected cards and never store unrevealed top or hand`() {
        val s = state().copy(turn = TurnState(4, PlayerId.HUMAN, drawPending = false), effects = listOf(EffectStep("dialga-top", PlayerId.HUMAN, 7, sourceId = "drayton")))
        val normalized = DeckEffects(engine) { "new" }.normalize(s)
        assertTrue(normalized.effects.first().chosen.isEmpty())
        val next = choose(normalized) { it.cardId == id("MEG", 76) }
        assertEquals(7, next.human.handCount)
        assertTrue(next.effects.all { it.chosen.isEmpty() })
        assertTrue(BotViewProjector.project(next).botPrivateHand.isEmpty())
    }
    @Test fun `all levels select legal reproducible actions with dialga mechanics`() = runBlocking {
        val s = state(pokemon("PBL", 60, energies = 1), hand = listOf(metal, metal, id("MEG", 118)))
        val legal = engine.legalActions(s, PlayerId.BOT)
        Difficulty.entries.forEach { level ->
            val request = BotDecisionRequest(BotViewProjector.project(s), legal, level, budget = BotSearchBudget(maxMillis = 500))
            val a = KotlinStrategicBot(D6(Random(99)), nanoTime = { 0 }).decide(request) as BotDecisionResult.Selected
            val b = KotlinStrategicBot(D6(Random(99)), nanoTime = { 0 }).decide(request) as BotDecisionResult.Selected
            assertEquals(a, b); assertTrue(legal.any { it.id == a.explanation.actionId })
        }
    }
}
