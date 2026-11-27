package br.com.solotrainer.domain

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class RocketDeckEffectsTest {
    private var sequence = 0
    private val engine = SelectedRulesEngine({ 1L }, { "rocket-${sequence++}" })
    private val deck get() = RocketPreset.deck()
    private fun id(n: Int) = CardId("DRI", "$n")
    private val special = id(182)
    private val psychic = CardId("SVE", "13")
    private val grass = CardId("SVE", "9")
    private val dark = CardId("SVE", "15")
    private fun p(n: Int, ref: String = "active", energy: List<CardId> = emptyList(), damage: Int = 0): PokemonInPlay {
        val stack = when (n) { 20 -> listOf(id(19)); 121 -> listOf(id(120)); 122 -> listOf(id(120), id(121)); else -> emptyList() }
        return PokemonInPlay(ref, id(n), 0, damage, energy.mapIndexed { i, c -> AttachedEnergy("$ref-energy-$i", c) }, evolutionStack = stack)
    }
    private fun state(active: PokemonInPlay = p(81), bench: List<PokemonInPlay> = emptyList(), hand: List<CardId> = emptyList(),
        discard: List<CardId> = emptyList(), top: List<CardId> = emptyList(), stadium: CardId? = null,
        human: PlayerBoard = PlayerBoard(p(81, "human"), listOf(p(51, "human-bench")), knownDeckCount = 45, handCount = 6)): GameState {
        val board = PlayerBoard(active, bench, discard = discard)
        var cards = deck.entries.flatMap { e -> List(e.quantity) { e.card.id } }
        (RulesSupport.knownCards(board) + hand + top + listOfNotNull(stadium)).forEach { cards = VirtualBot.remove(cards, it) }
        cards = top + cards
        return GameState("rocket", human, board.copy(knownDeckCount = cards.size - 6), hand,
            TurnState(3, PlayerId.BOT, drawPending = false), botDeckEntries = deck.entries, humanDeckEntries = deck.entries,
            ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true,
            virtualBot = VirtualBotZones(cards.dropLast(6), cards.takeLast(6), 37), stadium = stadium?.let { StadiumCard(it, PlayerId.BOT) }).also(VirtualBot::validate)
    }
    private fun apply(s: GameState, a: GameAction): GameState {
        val r = engine.apply(s, a)
        assertTrue("$a => $r", r is ApplyResult.Applied)
        return (r as ApplyResult.Applied).state.also(VirtualBot::validate)
    }
    private fun play(s: GameState, c: CardId) = apply(s, engine.legalActions(s, PlayerId.BOT).first { (it.action as? GameAction.PlayTrainer)?.cardId == c }.action)
    private fun choose(s: GameState, option: String = "pick", target: String? = null, c: CardId? = null): GameState =
        apply(s, GameAction.ResolveEffect(c, target, option))
    private fun attacks(s: GameState) = engine.legalActions(s, s.actingPlayer).map { it.action }.filterIsInstance<GameAction.Attack>()
    private fun attack(s: GameState) = apply(s, attacks(s).first())
    private fun finish(s: GameState) = choose(s, "finish")

    @Test fun `all 60 exact printings and PT aliases are supported without runtime downloads`() {
        assertEquals(60, deck.total); assertEquals(24, deck.entries.size)
        assertTrue(DeckValidator.validate(deck).toString(), CardCatalog.supports(deck))
        assertEquals(60, RulesCoverage.forDeck(deck).implemented)
        assertTrue(CardCatalog.find(CardId("SSP", "186"))!!.aceSpec)
        assertFalse(RulesCoverage.implemented(CardDefinition(CardId("X", "1"), "Unknown", validated = true, effect = "invented")))
        RocketCatalog.cards.forEach { c -> RocketCatalog.aliases.getValue(catalogKey(c.id)).forEach { name ->
            assertTrue(name, CardCatalog.matchesName(c.copy(originalName = name)))
        } }
        val tooManyAces = deck.copy(entries = deck.entries + DeckEntry(CardCatalog.find(CardId("SSP", "186"))!!, 1))
        assertTrue(DeckValidator.validate(tooManyAces).errors.any { it.contains("ACE SPEC") })
    }
    @Test fun `special energy provides any psychic darkness combination but no water or grass`() {
        val energy = p(81, energy = listOf(special)).energies
        for (cost in listOf(listOf(EnergyType.PSYCHIC, EnergyType.DARKNESS), List(2) { EnergyType.PSYCHIC }, List(2) { EnergyType.DARKNESS }, List(2) { EnergyType.COLORLESS }))
            assertTrue("$cost", RulesSupport.pays(energy, cost))
        assertFalse(RulesSupport.pays(energy, listOf(EnergyType.WATER)))
        assertFalse(RulesSupport.pays(energy, listOf(EnergyType.GRASS)))
        assertFalse(RulesSupport.pays(energy, List(3) { EnergyType.COLORLESS }))
        assertTrue(RulesSupport.pays(energy + AttachedEnergy("basic", psychic), List(2) { EnergyType.PSYCHIC } + EnergyType.COLORLESS))
    }
    @Test fun `energy payment agrees with exhaustive assignments for small mixed costs`() {
        val options = listOf(psychic, dark, grass, special)
        val types = listOf(EnergyType.PSYCHIC, EnergyType.DARKNESS, EnergyType.GRASS, EnergyType.COLORLESS)
        fun brute(energy: List<AttachedEnergy>, cost: List<EnergyType>): Boolean {
            val slots = energy.flatMap { if (RulesSupport.rocketEnergy(it.cardId)) List(2) { setOf(EnergyType.PSYCHIC, EnergyType.DARKNESS) } else listOf(setOf(RulesSupport.energyType(it)!!)) }
            fun pay(left: List<Set<EnergyType>>, needs: List<EnergyType>): Boolean = needs.isEmpty() || left.indices.any { i ->
                (needs.first() == EnergyType.COLORLESS || needs.first() in left[i]) && pay(left.filterIndexed { j, _ -> j != i }, needs.drop(1))
            }
            return pay(slots, cost)
        }
        val rng = Random(25)
        repeat(800) {
            val energy = List(rng.nextInt(5)) { AttachedEnergy("$it", options.random(rng)) }
            val cost = List(rng.nextInt(6)) { types.random(rng) }
            assertEquals("$energy / $cost", brute(energy, cost), RulesSupport.pays(energy, cost))
        }
    }
    @Test fun `special attachments are restricted for either player`() {
        val foreign = PokemonInPlay("foreign", CardId("MEG", "76"), 0)
        val s = state(hand = listOf(special)).copy(virtualBot = null, bot = PlayerBoard(p(81), listOf(foreign), knownDeckCount = 40))
        val targets = engine.legalActions(s, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.AttachEnergy>().map { it.pokemonId }
        assertEquals(listOf("active"), targets)
        assertTrue(engine.apply(s, GameAction.AttachEnergy("0", "foreign")) is ApplyResult.Rejected)
        val human = s.copy(turn = s.turn.copy(actor = PlayerId.HUMAN), human = s.human.copy(active = foreign))
        assertTrue(engine.reportedHumanActions(human).none { (it.action as? GameAction.ReportEnergy)?.let { a -> a.cardId == special && a.pokemonId == "foreign" } == true })
    }
    @Test fun `retreat discards minimal physical cards while paying energy units`() {
        val s = state(p(81, energy = listOf(special, psychic, dark)), listOf(p(19, "reserve")))
        val options = engine.legalActions(s, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.Retreat>()
        assertEquals(2, options.size)
        assertTrue(options.all { it.energyIds.size == 2 && "active-energy-0" in it.energyIds })
        val next = apply(s, options.first())
        assertEquals(2, next.bot.discard.size); assertEquals(1, next.bot.bench.single().energies.size)
        val one = state(p(51, energy = listOf(special, psychic)), listOf(p(19, "reserve")))
        val payOne = engine.legalActions(one, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.Retreat>()
        assertEquals(2, payOne.size); assertTrue(payOne.all { it.energyIds.size == 1 })
    }
    @Test fun `mewtwo cannot attack with fewer than four rocket pokemon even with energies`() {
        val s = state(p(81, energy = listOf(special, psychic)), listOf(p(19, "one"), p(120, "two")))
        assertTrue(attacks(s).isEmpty())
        assertTrue(engine.apply(s, GameAction.Attack("active", "rocket-attack-0")) is ApplyResult.Rejected)
        val four = state(p(81, energy = listOf(special, psychic)), listOf(p(19, "one"), p(120, "two"), p(51, "three")))
        assertEquals(1, attacks(four).size)
    }
    private fun mewtwo(bonus: List<CardId> = listOf(special, grass)) = state(p(81, energy = listOf(special, psychic)),
        listOf(p(20, "spider", bonus), p(120, "bat"), p(51, "bird")))
    @Test fun `erasure zero one and two energy cards cause 160 220 280 before weakness`() {
        assertEquals(160, finish(attack(mewtwo())).human.active!!.damage)
        var one = attack(mewtwo())
        one = choose(one, target = "spider-energy-0")
        assertEquals(220, finish(one).human.active!!.damage)
        var two = attack(mewtwo())
        two = choose(two, target = "spider-energy-0")
        two = choose(two, target = "spider-energy-1")
        assertNull(two.human.active)
        assertEquals(4, two.bot.prizesRemaining)
        assertEquals(2, two.bot.discard.size)
        assertEquals(0, two.bot.bench.first { it.instanceId == "spider" }.energies.size)
    }
    @Test fun `erasure does not offer active energies and works when no bench energy exists`() {
        val s = attack(mewtwo(emptyList()))
        assertTrue(s.effects.isEmpty()); assertEquals(160, s.human.active!!.damage)
        val pending = attack(mewtwo())
        assertFalse(engine.legalActions(pending, PlayerId.BOT).any { (it.action as? GameAction.ResolveEffect)?.targetId?.startsWith("active-energy") == true })
    }
    @Test fun `spidops attaches only basic discard energy to itself once per individual per turn`() {
        val s = state(p(20), listOf(p(20, "other")), discard = listOf(grass, psychic, special))
        val pending = apply(s, GameAction.UseAbility("active"))
        val choices = engine.legalActions(pending, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>()
        assertEquals(setOf(grass, psychic), choices.mapNotNull { it.cardId }.toSet())
        assertTrue(choices.all { it.targetId == "active" })
        val done = choose(pending, target = "active", c = grass)
        assertFalse(done.turn.energyAttached)
        val abilities = engine.legalActions(done, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.UseAbility>()
        assertEquals(listOf(GameAction.UseAbility("other")), abilities)
    }
    @Test fun `rocket rush counts own rocket pokemon and tarountula applies recoil`() {
        val s = state(p(20, energy = listOf(grass, special)), listOf(p(19, "one"), p(120, "two")))
        assertEquals(90, attack(s).human.active!!.damage)
        val recoil = attack(state(p(19, energy = listOf(grass))))
        assertEquals(10, recoil.bot.active!!.damage); assertEquals(30, recoil.human.active!!.damage)
    }
    @Test fun `golbat hand evolution has optional counters on any opposing pokemon`() {
        val s = state(p(120), hand = listOf(id(121)))
        val evolved = apply(s, GameAction.Evolve("active", id(121), 0))
        assertEquals("rocket-bite", evolved.effects.first().kind)
        val hit = choose(evolved, target = "human-bench")
        assertEquals(20, hit.human.bench.single().damage)
        assertEquals(0, finish(evolved).human.bench.single().damage)
    }
    @Test fun `crobat must use distinct targets and only hand evolution triggers`() {
        val s = state(p(121), hand = listOf(id(122)))
        val pending = apply(s, GameAction.Evolve("active", id(122), 0))
        val first = choose(pending, target = "human")
        val options = engine.legalActions(first, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>()
        assertEquals(listOf(GameAction.ResolveEffect(targetId = "human-bench")), options)
        val done = choose(first, target = "human-bench")
        assertEquals(20, done.human.active!!.damage); assertEquals(20, done.human.bench.single().damage)
        assertTrue(DeckEffects(engine) { "e" }.evolve(s, PlayerId.BOT, "active", id(122)).effects.isEmpty())
        val only = s.copy(human = s.human.copy(bench = emptyList()))
        assertTrue(choose(apply(only, GameAction.Evolve("active", id(122), 0)), target = "human").effects.isEmpty())
    }
    @Test fun `crobat may return full evolution stack discarding attachments and prompting promotion`() {
        val s = state(p(122, energy = listOf(special)), listOf(p(19, "reserve")))
        val pending = attack(s)
        assertEquals(240, pending.human.active!!.damage)
        assertNotNull(finish(pending).bot.active)
        val done = choose(pending, target = "active")
        assertNull(done.bot.active)
        assertEquals(listOf(id(120), id(121), id(122)), done.botPrivateHand)
        assertEquals(listOf(special), done.bot.discard)
        assertTrue(engine.legalActions(done, PlayerId.BOT).any { it.action is GameAction.Promote })
    }
    @Test fun `confuse and poison respect articuno veil while damage and evolution abilities pass`() {
        val protected = PlayerBoard(p(81, "human"), listOf(p(51, "human-bench")), knownDeckCount = 45)
        val poison = attack(state(p(120, energy = listOf(special)), human = protected))
        assertTrue(poison.human.active!!.conditions.isEmpty()); assertEquals(0, poison.human.active!!.damage)
        val confused = attack(state(p(121, energy = listOf(special)), human = protected))
        assertTrue(confused.human.active!!.conditions.isEmpty()); assertEquals(60, confused.human.active!!.damage)
        val pending = apply(state(p(120), hand = listOf(id(121)), human = protected), GameAction.Evolve("active", id(121), 0))
        assertEquals(20, choose(pending, target = "human").human.active!!.damage)
        val unprotected = protected.copy(bench = emptyList())
        val hit = attack(state(p(121, energy = listOf(special)), human = unprotected))
        assertTrue(SpecialCondition.CONFUSED in hit.human.active!!.conditions)
        val poisoned = attack(state(p(120, energy = listOf(special)), human = unprotected))
        assertTrue(SpecialCondition.POISONED in poisoned.human.active!!.conditions)
        assertEquals(10, poisoned.human.active!!.damage)
    }
    @Test fun `mimikyu copies implemented tera attack at psychic colorless cost and distributes counters`() {
        val human = PlayerBoard(PokemonInPlay("human", CardId("TWM", "130"), 0), listOf(p(20, "human-bench")), knownDeckCount = 45)
        val s = state(p(87, energy = listOf(special)), human = human)
        val options = attacks(s)
        assertEquals(2, options.size)
        val hit = apply(s, options.first { it.attackId == "mimic:phantom-dive" })
        assertEquals(200, hit.human.active!!.damage)
        var next = hit
        repeat(6) { next = choose(next, target = "human-bench") }
        assertEquals(60, next.human.bench.single().damage)
        assertEquals(0, next.bot.active!!.damage)
        assertTrue(attacks(state(p(87, energy = listOf(special)))).isEmpty())
    }
    @Test fun `veil blocks phantom counters on basic rockets but not nonrocket or evolved targets`() {
        val human = PlayerBoard(PokemonInPlay("human", CardId("TWM", "130"), 0),
            listOf(p(51, "veil"), p(120, "basic"), p(20, "stage1")), knownDeckCount = 45)
        val s = state(p(87, energy = listOf(special)), human = human)
        var hit = apply(s, attacks(s).first { it.attackId == "mimic:phantom-dive" })
        repeat(6) {
            val options = engine.legalActions(hit, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>()
            assertEquals(setOf("veil", "basic", "stage1"), options.map { it.targetId }.toSet())
            hit = choose(hit, target = "stage1")
        }
        assertEquals(60, hit.human.bench.first { it.instanceId == "stage1" }.damage)
        val again = apply(s, attacks(s).first { it.attackId == "mimic:phantom-dive" })
        val ignored = choose(again, target = "basic")
        assertEquals(0, ignored.human.bench.first { it.instanceId == "basic" }.damage)
        assertEquals(5, ignored.effects.single().count)
    }
    @Test fun `articuno water cost remains required and rocket special only boosts damage`() {
        val s = state(p(51, energy = listOf(special, psychic)))
        assertTrue(attacks(s).isEmpty())
        val a = CardCatalog.find(id(51))!!.attacks.single()
        assertEquals(120, RulesSupport.attackDamage(s, PlayerId.BOT, a, s.human.active!!))
    }
    @Test fun `proton first-turn exception searches basics into hand then shuffles`() {
        val s = state(hand = listOf(id(177))).copy(turn = TurnState(1, PlayerId.BOT, startingPlayer = PlayerId.BOT, drawPending = false))
        var pending = play(s, id(177))
        assertTrue(engine.legalActions(pending, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>().filter { it.option != "finish" }.all { CardCatalog.find(it.cardId!!)!!.basic && RulesSupport.rocket(it.cardId!!) })
        pending = choose(pending, c = id(120)); pending = choose(pending, c = id(19)); pending = choose(pending, c = id(81))
        assertEquals(3, pending.botPrivateHand.size); assertEquals(1, pending.virtualBot!!.shuffles)
        assertTrue(pending.turn.supporterPlayed); assertTrue(pending.turn.rocketSupporterPlayed)
        assertTrue(attacks(pending).isEmpty())
        val ariana = state(hand = listOf(id(171))).copy(turn = s.turn)
        assertTrue(engine.legalActions(ariana, PlayerId.BOT).none { it.action is GameAction.PlayTrainer })
    }
    @Test fun `ariana draws to eight with pure rocket field or five with mixed field`() {
        val done = play(state(hand = listOf(id(171))), id(171))
        assertEquals(8, done.botPrivateHand.size)
        val mixed = state(hand = listOf(id(171))).copy(virtualBot = null,
            bot = PlayerBoard(p(81), listOf(PokemonInPlay("foreign", CardId("MEG", "76"), 0)), knownDeckCount = 40))
        assertEquals(5, play(mixed, id(171)).effects.first().count)
    }
    @Test fun `factory is optional shared once per turn and can enter after rocket supporter`() {
        var s = play(state(hand = listOf(id(176), id(173))), id(176))
        s = finish(s)
        s = play(s, id(173))
        assertTrue(engine.legalActions(s, PlayerId.BOT).any { it.action == GameAction.UseStadium })
        val before = s.botPrivateHand.size
        s = apply(s, GameAction.UseStadium)
        assertEquals(before + 2, s.botPrivateHand.size)
        assertFalse(engine.legalActions(s, PlayerId.BOT).any { it.action == GameAction.UseStadium })
        assertTrue(engine.apply(s, GameAction.UseStadium) is ApplyResult.Rejected)
        val human = s.copy(turn = TurnState(4, PlayerId.HUMAN, drawPending = false, rocketSupporterPlayed = true), usedAbilities = emptySet())
        val pending = apply(human, GameAction.UseStadium)
        assertEquals(2, pending.effects.first().count); assertEquals(PlayerId.HUMAN, pending.effects.first().player)
        assertEquals(s.botPrivateHand, pending.botPrivateHand)
        val noSupporter = state(stadium = id(173))
        assertFalse(engine.legalActions(noSupporter, PlayerId.BOT).any { it.action == GameAction.UseStadium })
    }
    @Test fun `archer requires specifically rocket knockout on preceding opponent turn`() {
        val s = state(hand = listOf(id(170)))
        fun offered(x: GameState) = engine.legalActions(x, PlayerId.BOT).any { (it.action as? GameAction.PlayTrainer)?.cardId == id(170) }
        assertFalse(offered(s.copy(lastKnockoutTurn = mapOf(PlayerId.BOT to 2))))
        assertFalse(offered(s.copy(lastRocketKnockoutTurn = mapOf(PlayerId.BOT to 1))))
        var next = play(s.copy(lastRocketKnockoutTurn = mapOf(PlayerId.BOT to 2)), id(170))
        assertEquals(5, next.botPrivateHand.size)
        assertEquals(3, next.effects.first().count)
        repeat(3) { next = apply(next, GameAction.RecordDraw(null)) }
        assertEquals(3, next.human.handCount)
        assertEquals(next.lastRocketKnockoutTurn, BotViewProjector.project(next).lastRocketKnockoutTurn)
    }
    @Test fun `knockout history records rocket identity and excludes checkup`() {
        val s = state(p(19, damage = 50), listOf(p(51, "reserve"))).copy(turn = TurnState(2, PlayerId.HUMAN, drawPending = false))
        val ko = engine.knockouts(s)
        assertEquals(2, ko.lastRocketKnockoutTurn[PlayerId.BOT])
        assertNull(engine.knockouts(s, duringTurn = false).lastRocketKnockoutTurn[PlayerId.BOT])
        val foreign = s.copy(bot = s.bot.copy(active = PokemonInPlay("other", CardId("MEG", "76"), 0, damage = 70)), virtualBot = null)
        assertNull(engine.knockouts(foreign).lastRocketKnockoutTurn[PlayerId.BOT])
    }
    @Test fun `giovanni switches own rockets first then opposing bench`() {
        val s = play(state(bench = listOf(p(19, "reserve")), hand = listOf(id(174))), id(174))
        val own = choose(s, target = "reserve")
        assertEquals("reserve", own.bot.active!!.instanceId); assertEquals("gust", own.effects.first().kind)
        val done = choose(own, target = "human-bench")
        assertEquals("human-bench", done.human.active!!.instanceId)
    }
    @Test fun `petrel searches any trainer and transceiver only rocket supporter`() {
        val petrel = play(state(hand = listOf(id(176))), id(176))
        val ids = engine.legalActions(petrel, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>().mapNotNull { it.cardId }
        assertTrue(CardId("SSP", "186") in ids); assertTrue(id(173) in ids)
        assertTrue(ids.all { CardCatalog.find(it)!!.category == CardCategory.TRAINER })
        val transceiver = play(state(hand = listOf(id(178))), id(178))
        val filtered = engine.legalActions(transceiver, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>().mapNotNull { it.cardId }
        assertEquals(setOf(id(170), id(171), id(174), id(176), id(177)), filtered.toSet())
    }
    @Test fun `energy switch moves exactly one basic energy between distinct pokemon`() {
        val item = CardId("SVI", "173")
        val s = play(state(p(81, energy = listOf(special, psychic)), listOf(p(19, "reserve")), hand = listOf(item)), item)
        val actions = engine.legalActions(s, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>()
        assertEquals(listOf(GameAction.ResolveEffect(targetId = "reserve", option = "active-energy-1")), actions)
        val next = apply(s, actions.single())
        assertEquals(listOf(special), next.bot.active!!.energies.map { it.cardId })
        assertEquals(listOf(psychic), next.bot.bench.single().energies.map { it.cardId })
        assertFalse(next.turn.energyAttached)
    }
    @Test fun `scramble moves special cards without duplicating them and cannot move bench energies elsewhere`() {
        val item = CardId("SSP", "186")
        val s = play(state(p(81, energy = listOf(special, psychic)), listOf(p(20, "reserve", listOf(grass))), hand = listOf(item)), item)
        var next = choose(s, target = "reserve")
        assertEquals("reserve", next.bot.active!!.instanceId)
        assertTrue(engine.legalActions(next, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>().all { it.option == "finish" || it.targetId!!.startsWith("active-energy-") })
        next = choose(next, target = "active-energy-0")
        assertEquals(2, next.bot.active!!.energies.size)
        assertTrue(engine.legalActions(next, PlayerId.BOT).none { (it.action as? GameAction.ResolveEffect)?.targetId == "active-energy-0" })
        next = finish(next)
        assertEquals(listOf(psychic), next.bot.bench.single().energies.map { it.cardId })
    }
    @Test fun `stretcher cannot recover rocket special energy`() {
        val item = CardId("SFA", "61")
        val s = play(state(hand = listOf(item), discard = listOf(special, psychic)), item)
        assertEquals(listOf(psychic), engine.legalActions(s, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.ResolveEffect>().mapNotNull { it.cardId })
        val onlySpecial = state(hand = listOf(item), discard = listOf(special))
        assertTrue(engine.legalActions(onlySpecial, PlayerId.BOT).none { (it.action as? GameAction.PlayTrainer)?.cardId == item })
    }
    @Test fun `all levels decide legal rocket continuations reproducibly without hidden deck order`() = runBlocking {
        val s = attack(mewtwo())
        for (level in Difficulty.entries) {
            val actions = engine.legalActions(s, PlayerId.BOT)
            val request = BotDecisionRequest(BotViewProjector.project(s), actions, level, budget = BotSearchBudget(maxNodes = 100, maxMillis = 500))
            val first = KotlinStrategicBot(D6(Random(42))) { 0L }.decide(request) as BotDecisionResult.Selected
            val again = KotlinStrategicBot(D6(Random(42))) { 0L }.decide(request) as BotDecisionResult.Selected
            assertEquals(first.explanation, again.explanation)
            assertTrue(actions.any { it.id == first.explanation.actionId })
            assertEquals(BotViewProjector.project(s), BotViewProjector.project(s.copy(virtualBot = s.virtualBot!!.copy(deck = s.virtualBot!!.deck.reversed(), seed = 999))))
        }
    }
    @Test fun `competitive bot preserves erasure resources after lethal and does not bounce last crobat`() = runBlocking {
        val s = attack(mewtwo()).let { it.copy(human = it.human.copy(active = it.human.active!!.copy(damage = 140))) }
        suspend fun chosen(x: GameState): GameAction {
            val actions = engine.legalActions(x, PlayerId.BOT)
            val decision = KotlinStrategicBot(D6(Random(7))) { 0L }.decide(BotDecisionRequest(BotViewProjector.project(x), actions, Difficulty.COMPETITIVE)) as BotDecisionResult.Selected
            return actions.first { it.id == decision.explanation.actionId }.action
        }
        assertEquals(GameAction.ResolveEffect(option = "finish"), chosen(s))
        val crobat = attack(state(p(122, energy = listOf(special))))
        assertEquals(GameAction.ResolveEffect(option = "finish"), chosen(crobat))
    }
    @Test fun `new state metadata survives serialization and old state defaults remain valid`() {
        val json = Json { ignoreUnknownKeys = true }
        val s = state().copy(lastRocketKnockoutTurn = mapOf(PlayerId.BOT to 2), turn = TurnState(3, PlayerId.BOT, rocketSupporterPlayed = true))
        assertEquals(s, json.decodeFromString<GameState>(json.encodeToString(s)))
        val old = json.encodeToString(state())
        assertFalse(old.contains("rocketSupporterPlayed")); assertFalse(old.contains("lastRocketKnockoutTurn"))
        assertEquals(state(), json.decodeFromString<GameState>(old))
    }
    @Test fun `confusion tails stops erasure without discarding bench energies`() {
        val original = mewtwo()
        val s = original.copy(bot = original.bot.copy(active = original.bot.active!!.copy(conditions = setOf(SpecialCondition.CONFUSED))))
        val next = apply(s, attacks(s).single().copy(confusionHeads = false))
        assertEquals(30, next.bot.active!!.damage); assertEquals(0, next.human.active!!.damage)
        assertEquals(original.bot.bench, next.bot.bench); assertTrue(next.bot.discard.isEmpty()); assertTrue(next.effects.isEmpty())
    }
    @Test fun `rare candy from hand triggers crobat ability whereas evolving from deck does not`() {
        val candy = CardId("SVI", "191")
        val s = state(p(120), hand = listOf(id(122))).copy(virtualBot = null, botPrivateHand = listOf(id(122), candy))
        val pending = play(s, candy)
        val evolved = choose(pending, target = "active", c = id(122))
        assertEquals(id(122), evolved.bot.active!!.cardId)
        assertEquals(listOf(id(120)), evolved.bot.active!!.evolutionStack)
        assertEquals("rocket-bite", evolved.effects.single().kind)
        val fromDeck = DeckEffects(engine) { "e" }.evolve(s, PlayerId.BOT, "active", id(121))
        assertTrue(fromDeck.effects.isEmpty())
    }
    @Test fun `scramble discards special energy when moved onto a nonrocket pokemon`() {
        val item = CardId("SSP", "186")
        val original = state(p(81, energy = listOf(special)), listOf(p(19, "reserve")), hand = listOf(item))
        val s = original.copy(virtualBot = null, bot = original.bot.copy(bench = listOf(PokemonInPlay("reserve", CardId("MEG", "76"), 0))))
        val pending = choose(play(s, item), target = "reserve")
        val next = choose(pending, target = "active-energy-0")
        assertTrue(next.bot.active!!.energies.isEmpty()); assertTrue(next.bot.bench.single().energies.isEmpty())
        assertTrue(special in next.bot.discard)
    }
    @Test fun `veil prevents corner energy removal and memory lock without removing existing locks`() {
        val refs = Json { ignoreUnknownKeys = true }.decodeFromString<List<CardIdentity>>(javaClass.getResourceAsStream("/rules/dialga-deck-references.json")!!.bufferedReader().use { it.readText() })
        CardCatalog.installAutomatic(refs.mapNotNull { AutomaticRules.recognize(it).card })
        try {
        val target = p(81, "human", energy = listOf(special)).copy(blockedAttack = "existing", blockedAttackTurn = 5)
        val human = PlayerBoard(target, listOf(p(51, "veil")), knownDeckCount = 40)
        fun foreign(set: String, n: Int, energy: List<CardId>): GameState = state(human = human).copy(virtualBot = null,
            bot = PlayerBoard(PokemonInPlay("active", CardId(set, "$n"), 0, energies = energy.mapIndexed { i, c -> AttachedEnergy("e$i", c) }), knownDeckCount = 40))
        val corner = attack(foreign("BLK", 64, listOf(CardId("SVE", "8"), CardId("SVE", "8"))))
        assertNull(corner.human.active!!.retreatBlockedTurn); assertEquals("existing", corner.human.active!!.blockedAttack)
        val lock = attack(foreign("POR", 59, listOf(CardId("SVE", "8"))))
        assertTrue(lock.effects.isEmpty()); assertEquals("existing", lock.human.active!!.blockedAttack)
        val removal = attack(foreign("PFL", 74, listOf(CardId("SVE", "8"), CardId("SVE", "8"), CardId("SVE", "8"))))
        assertEquals(listOf(special), removal.human.active!!.energies.map { it.cardId }); assertTrue(removal.effects.isEmpty())
        } finally { CardCatalog.installAutomatic(emptyList()) }
    }
    @Test fun `many seeded rocket openings and legal decisions preserve every card through turns`() = runBlocking {
        repeat(8) { seed ->
            val opening = VirtualSessionSetup.opening(deck, seed.toLong())
            var s = VirtualSessionSetup.create("run-$seed", deck, deck, Difficulty.INTERMEDIATE, PlayerId.BOT,
                id(81), listOf(id(51)), opening, VirtualSessionSetup.checklist.indices.toSet(), 1).state
            val bot = KotlinStrategicBot(D6(Random(seed))) { 0L }
            var stopped = false
            repeat(150) moves@{
                if (s.result != null) { stopped = true; return@moves }
                s = engine.advanceVirtual(s)
                if (s.result != null) { stopped = true; return@moves }
                val step = s.effects.firstOrNull()
                val action = when {
                    s.prizesDue > 0 -> GameAction.TakePrize(null) // BOT's prizes were advanced above.
                    step?.kind == "draw" && step.player == PlayerId.HUMAN -> GameAction.RecordDraw(null)
                    s.actingPlayer == PlayerId.HUMAN && s.turn.drawPending && !s.betweenTurns && step == null -> GameAction.RecordDraw(null)
                    s.actingPlayer == PlayerId.HUMAN -> engine.legalActions(s, PlayerId.HUMAN).firstOrNull { it.action is GameAction.EndTurn }?.action
                        ?: engine.legalActions(s, PlayerId.HUMAN).firstOrNull()?.action
                    else -> {
                        val actions = engine.legalActions(s, PlayerId.BOT)
                        assertTrue("seed=$seed turn=${s.turn} effects=${s.effects}", actions.isNotEmpty())
                        val decision = bot.decide(BotDecisionRequest(BotViewProjector.project(s), actions, Difficulty.INTERMEDIATE,
                            budget = BotSearchBudget(maxNodes = 50, maxMillis = 500, beamWidth = 2))) as BotDecisionResult.Selected
                        actions.first { it.id == decision.explanation.actionId }.action
                    }
                }
                assertNotNull("seed=$seed ${s.effects}", action)
                s = apply(s, action!!)
            }
            assertTrue(stopped || s.turn.number > 3)
        }
    }
}
