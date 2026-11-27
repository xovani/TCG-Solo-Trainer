package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class UserDeckEffectsTest {
    private var serial = 0
    private val engine = SelectedRulesEngine({ 1L }, { "id-${serial++}" })
    private val effects = DeckEffects(engine) { "extra-${serial++}" }
    private fun id(set: String, number: String) = CardId(set, number)
    private val f = id("SVE", "6"); private val r = id("SVE", "2"); private val p = id("SVE", "5")
    private val riolu = id("MEG", "76"); private val lucario = id("MEG", "77")
    private val makuhita = id("MEG", "72"); private val hariyama = id("MEG", "73")
    private val solrock = id("MEG", "75"); private val lunatone = id("MEG", "74")
    private val dragapult = id("TWM", "130"); private val drakloak = id("TWM", "129"); private val dreepy = id("TWM", "128")
    private val natu = id("PAR", "71"); private val xatu = id("PAR", "72")
    private fun pokemon(card: CardId, instance: String = "bot", damage: Int = 0, energy: List<CardId> = emptyList(), stack: List<CardId> = emptyList(), entered: Int = 0, tool: CardId? = null) =
        PokemonInPlay(instance, card, entered, damage, energy.map { AttachedEnergy("energy-${serial++}", it) }, evolutionStack = stack, tool = tool)
    private fun deck(file: String): Deck = Deck(file, file, DeckImporter.parse(javaClass.getResourceAsStream("/decks/$file")!!.bufferedReader().use { it.readText() }).entries)
    private fun state(drag: Boolean = false): GameState = GameState("fixture", PlayerBoard(pokemon(lucario, "human"), bench = listOf(pokemon(riolu, "h-bench")), knownDeckCount = 44),
        PlayerBoard(pokemon(if (drag) natu else riolu), bench = listOf(pokemon(if (drag) dreepy else makuhita, "bench")), knownDeckCount = 44),
        listOf(if (drag) p else f), TurnState(3, PlayerId.BOT, PlayerId.BOT, drawPending = false),
        botDeckEntries = deck(if (drag) "dragapult-usuario.txt" else "mega-lucario-usuario.txt").entries,
        humanDeckEntries = deck("mega-lucario-usuario.txt").entries, ruleset = CardCatalog.REAL_RULESET, humanHandCountKnown = true)
    private fun apply(s: GameState, action: GameAction): GameState {
        val result = engine.apply(s, action)
        assertTrue("$action -> $result", result is ApplyResult.Applied)
        return (result as ApplyResult.Applied).state
    }
    private fun play(s: GameState, card: CardId, target: String? = null): GameState {
        val action = engine.legalActions(s, s.actingPlayer).map { it.action }.filterIsInstance<GameAction.PlayTrainer>().firstOrNull { catalogKey(it.cardId) == catalogKey(card) && (target == null || it.targetId == target) }
        assertNotNull("Trainer $card not legal", action)
        return apply(s, action!!)
    }
    private fun choose(initial: GameState, card: CardId? = null, target: String? = null, option: String = "pick"): GameState {
        var s = initial
        if (s.effects.firstOrNull()?.let { it.player == PlayerId.BOT && it.kind in setOf("search", "evolve-deck") && !it.candidatesReady } == true) {
            // Explicit hypothetical physical search result for these controlled rule fixtures.
            val options = engine.searchCandidates(s)
            options.forEach { candidate -> repeat(minOf(2, RulesSupport.remaining(s, PlayerId.BOT, candidate))) { s = apply(s, GameAction.ReportSearch(candidate)) } }
            s = apply(s, GameAction.ReportSearch(complete = true))
        }
        return apply(s, GameAction.ResolveEffect(card, target, option))
    }
    private fun draws(initial: GameState): GameState {
        var s = initial
        var count = 0
        while (s.effects.firstOrNull()?.kind == "draw" || s.pendingEffectDraws > 0) {
            require(count++ < 30)
            val actual = if (s.actingPlayer == PlayerId.HUMAN) null else CardCatalog.cardsFor(s, PlayerId.BOT).first { RulesSupport.remaining(s, PlayerId.BOT, it.id) > 0 }.id
            s = apply(s, GameAction.RecordDraw(actual))
        }
        return s
    }
    private fun offered(s: GameState, card: CardId) = engine.legalActions(s, s.actingPlayer).any { (it.action as? GameAction.PlayTrainer)?.cardId?.let { c -> catalogKey(c) == catalogKey(card) } == true }

    @Test fun `both sixty card lists are fully supported and can actually start a session`() {
        val mega = deck("mega-lucario-usuario.txt"); val drag = deck("dragapult-usuario.txt")
        listOf(mega, drag).forEach { assertEquals(60, it.total); assertTrue(DeckValidator.validate(it).toString(), CardCatalog.supports(it)) }
        val session = SessionSetup.create("new", drag, mega, Difficulty.COMPETITIVE, PlayerId.BOT, natu, riolu,
            listOf(riolu, riolu, makuhita, f, f, f), SessionSetup.checklist.indices.toSet(), 1)
        assertEquals(6, session.state.human.handCount)
        assertTrue(session.state.realRules)
    }
    @Test fun `ACE SPEC limit applies across different card names`() {
        val mega = deck("mega-lucario-usuario.txt")
        val altered = mega.copy(entries = mega.entries.map { if (it.card.energyType != null) it.copy(quantity = it.quantity - 1) else it } + DeckEntry(CardCatalog.find(id("TWM", "165"))!!, 1))
        assertTrue(DeckValidator.validate(altered).errors.any { it.contains("ACE SPEC") })
    }
    @Test fun `Ultra Ball pays both costs before a constrained hidden search and blocks normal actions`() {
        val ultra = id("MEG", "131")
        var s = play(state().copy(botPrivateHand = listOf(ultra, f, f)), ultra)
        assertEquals("discard", s.effects.first().kind)
        assertTrue(engine.apply(s, GameAction.EndTurn) is ApplyResult.Rejected)
        s = choose(s, f); s = choose(s, f)
        assertEquals("search", s.effects.first().kind)
        assertTrue(engine.apply(s, GameAction.ResolveEffect(f)) is ApplyResult.Rejected)
        s = choose(s, lucario)
        assertEquals(listOf(lucario), s.botPrivateHand)
        assertEquals(43, s.bot.knownDeckCount)
        assertEquals(3, s.bot.discard.size)
        assertTrue(s.effects.isEmpty())
    }
    @Test fun `Secret Box pays three then searches four distinct trainer categories`() {
        val box = id("TWM", "163")
        var s = play(state().copy(botPrivateHand = listOf(box, f, f, f)), box)
        repeat(3) { s = choose(s, f) }
        assertEquals(listOf("Item", "Tool", "Supporter", "Stadium"), s.effects.map { it.filter })
        listOf(id("MEG", "131"), id("BLK", "79"), id("MEG", "119"), id("SSP", "177")).forEach { s = choose(s, it) }
        assertEquals(4, s.botPrivateHand.size); assertEquals(40, s.bot.knownDeckCount)
    }
    @Test fun `Fighting Gong excludes evolution Pokemon and searches without assuming a hidden hit`() {
        val gong = id("MEG", "116")
        var s = play(state().copy(botPrivateHand = listOf(gong)), gong)
        assertTrue(engine.apply(s, GameAction.ResolveEffect(lucario)) is ApplyResult.Rejected)
        s = choose(s, option = "finish")
        assertTrue(s.botPrivateHand.isEmpty()); assertEquals(44, s.bot.knownDeckCount)
    }
    @Test fun `Poffin restricts to low HP basics and bench capacity`() {
        val poffin = id("TEF", "144")
        var s = play(state(true).copy(botPrivateHand = listOf(poffin)), poffin)
        assertTrue(engine.apply(s, GameAction.ResolveEffect(drakloak)) is ApplyResult.Rejected)
        s = choose(s, natu); s = choose(s, dreepy)
        assertEquals(3, s.bot.bench.size); assertEquals(42, s.bot.knownDeckCount)
        assertEquals(3, s.bot.bench.last().enteredOnTurn)
    }
    @Test fun `Earthen Vessel pays one discard and searches up to two basic energies`() {
        val vessel = id("PAR", "163")
        var s = play(state(true).copy(botPrivateHand = listOf(vessel, p)), vessel)
        s = choose(s, p); s = choose(s, r); s = choose(s, p)
        assertEquals(listOf(r, p), s.botPrivateHand); assertEquals(42, s.bot.knownDeckCount)
    }
    @Test fun `Arven searches item and tool and respects supporter restriction`() {
        val arven = id("SVI", "166")
        var s = play(state(true).copy(botPrivateHand = listOf(arven)), arven)
        assertTrue(s.turn.supporterPlayed)
        s = choose(s, id("SVI", "196")); s = choose(s, id("PAR", "178"))
        assertEquals(2, s.botPrivateHand.size)
        assertFalse(offered(s.copy(botPrivateHand = s.botPrivateHand + arven), arven))
        assertFalse(offered(state(true).copy(turn = TurnState(1, PlayerId.BOT, PlayerId.BOT, drawPending = false), botPrivateHand = listOf(arven)), arven))
    }
    @Test fun `Iris discards another card then draws until six`() {
        val iris = id("JTG", "149")
        var s = play(state().copy(botPrivateHand = listOf(iris, f, riolu)), iris)
        s = choose(s, f)
        assertEquals(5, s.effects.first().count)
        s = draws(s); assertEquals(6, s.botPrivateHand.size)
    }
    @Test fun `Lillie shuffles remaining hand and draws eight with six prizes`() {
        val lillie = id("MEG", "119")
        var s = play(state().copy(botPrivateHand = listOf(lillie, f, f)), lillie)
        assertTrue(s.botPrivateHand.isEmpty()); assertEquals(46, s.bot.knownDeckCount)
        assertEquals(8, s.effects.first().count)
        s = draws(s); assertEquals(8, s.botPrivateHand.size); assertEquals(38, s.bot.knownDeckCount)
    }
    @Test fun `Iono resets both hands and changes resolution actor without storing human identities`() {
        val iono = id("PAL", "185")
        var s = play(state(true).copy(botPrivateHand = listOf(iono, p, r)), iono)
        assertEquals(46, s.bot.knownDeckCount); assertEquals(50, s.human.knownDeckCount)
        assertEquals(0, s.human.handCount); assertEquals(2, s.effects.size)
        s = draws(s)
        assertEquals(6, s.botPrivateHand.size); assertEquals(6, s.human.handCount)
        assertEquals(40, s.bot.knownDeckCount); assertEquals(44, s.human.knownDeckCount)
        assertTrue(s.effects.isEmpty()); assertEquals(PlayerId.BOT, s.turn.actor)
    }
    @Test fun `Unfair Stamp is gated by knockout and draws five versus two`() {
        val stamp = id("TWM", "165")
        val base = state(true).copy(botPrivateHand = listOf(stamp))
        assertFalse(offered(base, stamp))
        val s = draws(play(base.copy(lastKnockoutTurn = mapOf(PlayerId.BOT to 2)), stamp))
        assertEquals(5, s.botPrivateHand.size); assertEquals(2, s.human.handCount)
    }
    @Test fun `Night Stretcher and Super Rod only recover eligible public discard cards`() {
        val stretcher = id("SFA", "61"); val rod = id("PAL", "188")
        var s = state().copy(botPrivateHand = listOf(stretcher), bot = state().bot.copy(discard = listOf(f, hariyama, id("MEG", "131"))))
        s = choose(play(s, stretcher), hariyama)
        assertEquals(listOf(hariyama), s.botPrivateHand)
        var d = state(true).copy(botPrivateHand = listOf(rod), bot = state(true).bot.copy(discard = listOf(p, r, drakloak)))
        d = play(d, rod); d = choose(d, p); d = choose(d, r); d = choose(d, drakloak)
        assertEquals(47, d.bot.knownDeckCount); assertEquals(listOf(rod), d.bot.discard)
    }
    @Test fun `Mela attaches fire from discard and then draws to six only after opponent knockout`() {
        val mela = id("PAR", "167")
        val base = state(true).copy(botPrivateHand = listOf(mela), bot = state(true).bot.copy(discard = listOf(r)))
        assertFalse(offered(base, mela))
        var s = play(base.copy(lastKnockoutTurn = mapOf(PlayerId.BOT to 2)), mela)
        s = choose(s, r, "bot"); s = draws(s)
        assertEquals(6, s.botPrivateHand.size); assertEquals(r, s.bot.active!!.energies.single().cardId)
        assertFalse(s.turn.energyAttached)
    }
    @Test fun `Surfer switches before drawing up to five`() {
        val surfer = id("SSP", "187")
        var s = play(state().copy(botPrivateHand = listOf(surfer, f)), surfer)
        s = choose(s, target = "bench"); assertEquals("bench", s.bot.active!!.instanceId)
        s = draws(s); assertEquals(5, s.botPrivateHand.size)
    }
    @Test fun `Boss Orders and Counter Catcher choose opposing bench with correct prize gate`() {
        val boss = id("PAL", "172"); val catcher = id("PAR", "160")
        val s = choose(play(state().copy(botPrivateHand = listOf(boss)), boss), target = "h-bench")
        assertEquals("h-bench", s.human.active!!.instanceId)
        val base = state(true).copy(botPrivateHand = listOf(catcher))
        assertFalse(offered(base, catcher))
        assertTrue(offered(base.copy(human = base.human.copy(prizesRemaining = 5)), catcher))
    }
    @Test fun `Rare Candy evolves eligible basic directly to stage two and preserves attached cards`() {
        val candy = id("SVI", "191")
        val base = state(true)
        var s = base.copy(botPrivateHand = listOf(candy, dragapult), bot = base.bot.copy(active = pokemon(dreepy, damage = 10, energy = listOf(p))))
        s = choose(play(s, candy), dragapult, "bot")
        assertEquals(dragapult, s.bot.active!!.cardId); assertEquals(listOf(dreepy), s.bot.active!!.evolutionStack)
        assertEquals(10, s.bot.active!!.damage); assertEquals(1, s.bot.active!!.energies.size)
        assertFalse(offered(base.copy(botPrivateHand = listOf(candy, dragapult), bot = base.bot.copy(active = pokemon(dreepy, entered = 3), bench = emptyList())), candy))
    }
    @Test fun `tools enforce one slot and change actual retreat payment`() {
        val balloon = id("BLK", "79")
        var s = play(state().copy(botPrivateHand = listOf(balloon, balloon)), balloon, "bot")
        assertEquals(0, effects.retreat(s, s.bot.active!!))
        assertFalse(engine.legalActions(s, PlayerId.BOT).any { (it.action as? GameAction.PlayTrainer)?.targetId == "bot" })
        val retreat = engine.legalActions(s, PlayerId.BOT).map { it.action }.filterIsInstance<GameAction.Retreat>().first()
        s = apply(s, retreat); assertTrue(s.turn.retreated); assertEquals(balloon, s.bot.bench.first().tool)
        val rescue = pokemon(natu, damage = 20, tool = id("TEF", "159"))
        assertEquals(0, effects.retreat(state(true), rescue))
    }
    @Test fun `Gravity Mountain changes stage two HP immediately and awards proper prizes`() {
        val gravity = id("SSP", "177")
        val base = state()
        val s = play(base.copy(botPrivateHand = listOf(gravity), human = base.human.copy(active = pokemon(dragapult, "human", damage = 300))), gravity)
        assertNull(s.human.active); assertEquals(2, s.pendingPrizeClaims[PlayerId.BOT]); assertEquals(gravity, s.stadium!!.cardId)
    }
    @Test fun `Premium Power Pro stacks before weakness and clears on next turn`() {
        val power = id("MEG", "124"); val base = state()
        var s = base.copy(botPrivateHand = listOf(power, power), bot = base.bot.copy(active = pokemon(riolu, energy = listOf(f))),
            human = base.human.copy(active = pokemon(id("SFA", "38"), "human")))
        s = play(play(s, power), power)
        s = apply(s, GameAction.Attack("bot", "accelerating-stab"))
        assertEquals(180, s.human.active!!.damage); assertEquals(0, s.powerBonus)
    }
    @Test fun `Cosmic Beam needs Lunatone on bench and ignores weakness and resistance`() {
        val base = state()
        val noMoon = base.copy(bot = base.bot.copy(active = pokemon(solrock, energy = listOf(f))), human = base.human.copy(active = pokemon(natu, "human")), powerBonus = 30)
        assertEquals(0, apply(noMoon, GameAction.Attack("bot", "cosmic-beam")).human.active!!.damage)
        val withMoon = noMoon.copy(bot = noMoon.bot.copy(bench = listOf(pokemon(lunatone, "moon"))))
        val attacked = apply(withMoon, GameAction.Attack("bot", "cosmic-beam"))
        assertEquals(1, attacked.pendingPrizeClaims[PlayerId.BOT]) // 100 unmodified exceeds Natu's 50 HP.
    }
    @Test fun `Mega Lucario attaches up to three discarded fighting energies only to bench`() {
        val base = state()
        var s = base.copy(bot = base.bot.copy(active = pokemon(lucario, energy = listOf(f)), discard = listOf(f, f, f)))
        s = apply(s, GameAction.Attack("bot", "aura-jab"))
        assertTrue(engine.apply(s, GameAction.ResolveEffect(f, "bot")) is ApplyResult.Rejected)
        repeat(3) { s = choose(s, f, "bench") }
        assertEquals(3, s.bot.bench.first().energies.size); assertEquals(PlayerId.HUMAN, s.turn.actor)
    }
    @Test fun `Mega Brave and Riolu cooldowns prohibit only the specified next attack and switch clears them`() {
        val base = state()
        val s = apply(base.copy(bot = base.bot.copy(active = pokemon(lucario, energy = listOf(f, f)))), GameAction.Attack("bot", "mega-brave"))
        val nextOwn = s.copy(turn = TurnState(5, PlayerId.BOT, PlayerId.BOT, drawPending = false))
        assertFalse(engine.legalActions(nextOwn, PlayerId.BOT).any { (it.action as? GameAction.Attack)?.attackId == "mega-brave" })
        assertTrue(engine.legalActions(nextOwn, PlayerId.BOT).any { (it.action as? GameAction.Attack)?.attackId == "aura-jab" })
        val swapped = effects.switch(nextOwn, PlayerId.BOT, "bench")
        assertNull(swapped.bot.bench.first().blockedAttack)
    }
    @Test fun `Bloodmoon Ursaluna attack cost reduces with opponent prizes and blocks all attacks next turn`() {
        val base = state()
        val s = base.copy(bot = base.bot.copy(active = pokemon(id("TWM", "141"), energy = listOf(f))), human = base.human.copy(prizesRemaining = 2))
        assertTrue(engine.legalActions(s, PlayerId.BOT).any { (it.action as? GameAction.Attack)?.attackId == "blood-moon" })
        val attacked = apply(s, GameAction.Attack("bot", "blood-moon"))
        val next = attacked.copy(turn = TurnState(5, PlayerId.BOT, PlayerId.BOT, drawPending = false))
        assertFalse(engine.legalActions(next, PlayerId.BOT).any { it.action is GameAction.Attack })
    }
    @Test fun `Phantom Dive requires all six bench counters before resolving knockouts or turn change`() {
        val base = state(true)
        var s = base.copy(bot = base.bot.copy(active = pokemon(dragapult, energy = listOf(r, p))), human = base.human.copy(bench = listOf(pokemon(riolu, "h-bench", damage = 50))))
        s = apply(s, GameAction.Attack("bot", "phantom-dive"))
        assertEquals(200, s.human.active!!.damage); assertEquals("counters", s.effects.first().kind)
        repeat(5) { s = choose(s, target = "h-bench"); assertTrue(s.pendingPrizeClaims.isEmpty()) }
        s = choose(s, target = "h-bench")
        assertTrue(s.human.bench.isEmpty()); assertEquals(1, s.pendingPrizeClaims[PlayerId.BOT])
    }
    @Test fun `Tera prevents bench attack damage while counters still affect it`() {
        val base = state(true)
        val s = base.copy(bot = base.bot.copy(active = pokemon(id("SFA", "38"), energy = listOf(p, p, r))), human = base.human.copy(bench = listOf(pokemon(dragapult, "h-bench"))))
        val attacked = apply(s, GameAction.Attack("bot", "cruel-arrow", targetId = "h-bench"))
        assertEquals(0, attacked.human.bench.first().damage)
        val counter = s.copy(effects = listOf(EffectStep("counters", PlayerId.BOT, 1)))
        assertEquals(10, choose(counter, target = "h-bench").human.bench.first().damage)
    }
    @Test fun `Natu coins are mandatory physical inputs and never offered to BOT policy`() {
        val base = state(true)
        var s = apply(base.copy(bot = base.bot.copy(active = pokemon(natu, energy = listOf(p)))), GameAction.Attack("bot", "triple-strike"))
        assertTrue(engine.legalActions(s, PlayerId.BOT).isEmpty())
        s = choose(s, option = "heads"); s = choose(s, option = "tails"); s = choose(s, option = "heads")
        assertEquals(40, s.human.active!!.damage) // Psychic weakness on Mega Lucario doubles 20.
        assertEquals(PlayerId.HUMAN, s.turn.actor)
    }
    @Test fun `Hariyama gust triggers only on evolution from hand and may be declined`() {
        val base = state()
        var s = base.copy(botPrivateHand = listOf(hariyama), bot = base.bot.copy(active = pokemon(makuhita)))
        val evolution = engine.legalActions(s, PlayerId.BOT).first { it.action is GameAction.Evolve }.action
        s = apply(s, evolution); assertEquals("gust", s.effects.first().kind)
        s = choose(s, target = "h-bench"); assertEquals("h-bench", s.human.active!!.instanceId)
        assertTrue(engine.legalActions(s, PlayerId.BOT).none { it.action is GameAction.UseAbility })
    }
    @Test fun `Lunar Cycle costs fighting energy and has a global once per turn limit`() {
        val base = state()
        var s = base.copy(botPrivateHand = listOf(f, f), bot = base.bot.copy(active = pokemon(lunatone), bench = listOf(pokemon(solrock, "sun"), pokemon(lunatone, "moon2"))))
        s = apply(s, GameAction.UseAbility("bot")); s = choose(s, f); s = draws(s)
        assertEquals(4, s.botPrivateHand.size)
        assertFalse(engine.legalActions(s, PlayerId.BOT).any { it.action is GameAction.UseAbility })
    }
    @Test fun `Fezandipiti needs opponent last turn knockout and is globally limited`() {
        val base = state()
        val s = base.copy(bot = base.bot.copy(active = pokemon(id("SFA", "38"))))
        assertFalse(engine.legalActions(s, PlayerId.BOT).any { it.action is GameAction.UseAbility })
        val used = draws(apply(s.copy(lastKnockoutTurn = mapOf(PlayerId.BOT to 2)), GameAction.UseAbility("bot")))
        assertTrue("fez" in used.usedAbilities)
    }
    @Test fun `Xatu attaches psychic from hand to bench and draws two without using manual attachment`() {
        val base = state(true)
        var s = base.copy(bot = base.bot.copy(active = pokemon(xatu)), botPrivateHand = listOf(p))
        s = apply(s, GameAction.UseAbility("bot"))
        assertTrue(engine.apply(s, GameAction.ResolveEffect(p, "bot")) is ApplyResult.Rejected)
        s = draws(choose(s, p, "bench"))
        assertEquals(1, s.bot.bench.first().energies.size); assertEquals(2, s.botPrivateHand.size); assertFalse(s.turn.energyAttached)
    }
    @Test fun `Recon looks at actual reported cards and selects one without inventing deck order`() {
        val base = state(true)
        var s = apply(base.copy(bot = base.bot.copy(active = pokemon(drakloak))), GameAction.UseAbility("bot"))
        assertTrue(engine.legalActions(s, PlayerId.BOT).isEmpty())
        s = apply(s, GameAction.RecordPeek(p)); s = apply(s, GameAction.RecordPeek(r))
        assertEquals("pick-top", s.effects.first().kind)
        assertTrue(engine.apply(s, GameAction.ResolveEffect(dragapult)) is ApplyResult.Rejected)
        s = choose(s, r)
        assertEquals(r, s.botPrivateHand.last()); assertEquals(43, s.bot.knownDeckCount)
        assertTrue(s.effects.isEmpty())
    }
    @Test fun `human Recon never asks for or records identities from private top cards`() {
        val base = state(true)
        val s = base.copy(turn = base.turn.copy(actor = PlayerId.HUMAN), human = base.human.copy(active = pokemon(drakloak, "human")))
        val used = apply(s, GameAction.UseAbility("human"))
        val choices = engine.legalActions(used, PlayerId.HUMAN)
        assertEquals(1, choices.size); assertNull((choices.single().action as GameAction.ResolveEffect).cardId)
        val done = apply(used, choices.single().action)
        assertEquals(7, done.human.handCount); assertEquals(43, done.human.knownDeckCount)
    }
    @Test fun `Tatsugiri selects only a revealed supporter from six actual top cards`() {
        val base = state(true)
        var s = apply(base.copy(botPrivateHand = emptyList(), bot = base.bot.copy(active = pokemon(id("TWM", "131")))), GameAction.UseAbility("bot"))
        listOf(p, p, r, r, id("SVI", "166"), dreepy).forEach { s = apply(s, GameAction.RecordPeek(it)) }
        assertTrue(engine.apply(s, GameAction.ResolveEffect(p)) is ApplyResult.Rejected)
        s = choose(s, id("SVI", "166")); assertEquals(listOf(id("SVI", "166")), s.botPrivateHand)
    }
    @Test fun `Turo returns Pokemon stack to hand and discards all attached cards`() {
        val turo = id("PAR", "171"); val base = state(true)
        var s = base.copy(botPrivateHand = listOf(turo), bot = base.bot.copy(active = pokemon(dragapult, energy = listOf(r, p), stack = listOf(dreepy, drakloak), tool = id("TEF", "159"))))
        s = choose(play(s, turo), target = "bot")
        assertNull(s.bot.active); assertTrue(s.botPrivateHand.containsAll(listOf(dreepy, drakloak, dragapult)))
        assertTrue(s.bot.discard.containsAll(listOf(turo, r, p, id("TEF", "159"))))
        assertEquals(PlayerId.BOT, s.actingPlayer)
    }
    @Test fun `TM Evolution evolves two newly played benched Pokemon on second player first turn`() {
        val base = state(true)
        var s = base.copy(turn = TurnState(2, PlayerId.BOT, PlayerId.HUMAN, drawPending = false), bot = base.bot.copy(
            active = pokemon(natu, energy = listOf(p), tool = id("PAR", "178")), bench = listOf(pokemon(dreepy, "d", entered = 2), pokemon(natu, "n", entered = 2))))
        s = apply(s, GameAction.Attack("bot", "evolution"))
        s = choose(s, drakloak, "d")
        assertTrue(engine.apply(s, GameAction.ResolveEffect(dragapult, "d")) is ApplyResult.Rejected)
        s = choose(s, xatu, "n")
        assertEquals(listOf(drakloak, xatu), s.bot.bench.map { it.cardId })
        assertNull(s.bot.active!!.tool); assertTrue(id("PAR", "178") in s.bot.discard)
    }
    @Test fun `TM Devolution returns only highest stage and checks lower HP for knockouts`() {
        val base = state(true)
        val s = base.copy(bot = base.bot.copy(active = pokemon(natu, energy = listOf(p), tool = id("PAR", "177"))),
            human = base.human.copy(active = pokemon(dragapult, "human", damage = 100, stack = listOf(dreepy, drakloak))))
        val next = apply(s, GameAction.Attack("bot", "devolution"))
        assertNull(next.human.active); assertEquals(7, next.human.handCount)
        assertTrue(next.human.discard.containsAll(listOf(dreepy, drakloak))); assertFalse(dragapult in next.human.discard)
        assertEquals(1, next.pendingPrizeClaims[PlayerId.BOT])
    }
    @Test fun `Mega knockout awards three prizes and Checkup knockout does not enable Fezandipiti`() {
        val base = state()
        val knocked = engine.knockouts(base.copy(bot = base.bot.copy(active = pokemon(lucario, damage = 340))))
        assertEquals(3, knocked.pendingPrizeClaims[PlayerId.HUMAN])
        val checkup = engine.knockouts(base.copy(bot = base.bot.copy(active = pokemon(riolu, damage = 80))), duringTurn = false)
        assertTrue(checkup.lastKnockoutTurn.isEmpty())
    }
    @Test fun `pending typed effects survive snapshots and bot view contains no hidden human cards`() {
        val ultra = id("MEG", "131")
        val state = play(state().copy(botPrivateHand = listOf(ultra, f, f)), ultra)
        assertEquals(state, Json.decodeFromString<GameState>(Json.encodeToString(state)))
        val view = BotViewProjector.project(state)
        assertEquals("discard", view.effectKind)
        assertFalse(Json.encodeToString(view).contains("humanPrivateHand"))
    }
    @Test fun `BOT searches cannot choose a theoretical card until physical candidates are reported`() {
        val gong = id("MEG", "116")
        var s = play(state().copy(botPrivateHand = listOf(gong)), gong)
        assertTrue(engine.legalActions(s, PlayerId.BOT).isEmpty())
        assertTrue(engine.apply(s, GameAction.ResolveEffect(riolu)) is ApplyResult.Rejected)
        s = apply(s, GameAction.ReportSearch(f))
        s = apply(s, GameAction.ReportSearch(complete = true))
        assertTrue(engine.apply(s, GameAction.ResolveEffect(riolu)) is ApplyResult.Rejected)
        s = apply(s, GameAction.ResolveEffect(f))
        assertEquals(listOf(f), s.botPrivateHand)
    }
    @Test fun `old snapshots require public hand count reconciliation rather than assuming hidden cards`() {
        var s = state().copy(humanHandCountKnown = false)
        assertTrue(engine.legalActions(s, PlayerId.BOT).isEmpty())
        assertTrue(engine.apply(s, GameAction.ReportHumanHandCount(61)) is ApplyResult.Rejected)
        s = apply(s, GameAction.ReportHumanHandCount(4))
        assertEquals(4, s.human.handCount); assertTrue(s.humanHandCountKnown)
        assertTrue(engine.legalActions(s, PlayerId.BOT).isNotEmpty())
    }
    @Test fun `devolution clears conditions and attack effects while retaining energy and tool`() {
        val base = state(true)
        val opponent = pokemon(dragapult, "human", energy = listOf(r), stack = listOf(dreepy, drakloak), tool = id("TEF", "159"))
            .copy(conditions = setOf(SpecialCondition.POISONED), blockedAttack = "*", blockedAttackTurn = 4)
        val s = apply(base.copy(bot = base.bot.copy(active = pokemon(natu, energy = listOf(p), tool = id("PAR", "177"))), human = base.human.copy(active = opponent)), GameAction.Attack("bot", "devolution"))
        assertEquals(drakloak, s.human.active!!.cardId); assertTrue(s.human.active!!.conditions.isEmpty())
        assertNull(s.human.active!!.blockedAttack); assertEquals(r, s.human.active!!.energies.single().cardId)
        assertEquals(id("TEF", "159"), s.human.active!!.tool)
    }
}
