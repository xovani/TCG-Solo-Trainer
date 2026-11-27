package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class SoloGuidedTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val identities = json.decodeFromString<List<CardIdentity>>(javaClass.getResourceAsStream("/physical-catalog.json")!!.bufferedReader().use { it.readText() }).associateBy { catalogKey(it.id) }
    private val deck = Deck("guided-deck", "Dialga físico", DeckImporter.parse(javaClass.getResourceAsStream("/decks/dialga-usuario.txt")!!.bufferedReader().use { it.readText() }).entries)
    private val dialga = CardId("MEG", "95")
    private val energy = CardId("SVE", "8")
    private val trainer = CardId("MEG", "131")
    private val tails = VirtualCoin(object : Random() { override fun nextBits(bitCount: Int) = 0 })
    private val heads = VirtualCoin(object : Random() { override fun nextBits(bitCount: Int) = -1 ushr (32 - bitCount) })
    private fun session(checked: Set<Int> = SoloGuidedTraining.checklist.indices.toSet(),
        humanExtra: Int = 0, botExtra: Int = 0, humanMulligans: Int = 0, botMulligans: Int = 0,
        hand: List<CardId> = List(6 + botExtra) { energy }) = SoloGuidedTraining.create("guided", deck, deck, identities,
        Difficulty.INTERMEDIATE, PlayerId.BOT, dialga, dialga, hand, checked, 1,
        humanMulligans, botMulligans, humanExtra, botExtra, emptyList(), emptyList())
    private fun actions() = PhysicalTraining.draw(session(hand = List(5) { energy } + trainer).state, energy)
    private fun proposal(id: String, move: PhysicalMove, target: String? = null, score: Int = 0, card: CardId? = null) =
        PhysicalProposal(id, move, "Execute $id fisicamente", cardId = card, targetId = target, score = score)
    private val end = proposal("end", PhysicalMove.END)

    @Test fun `new physical mode accepts identified cards without claiming effects implemented`() {
        assertTrue(SoloGuidedTraining.ready(deck, identities))
        assertFalse(CardCatalog.supports(deck))
        val s = session()
        assertEquals(SoloGuidedTraining.RULESET, s.state.ruleset)
        assertNull(s.state.virtualBot); assertNotNull(s.state.physicalBot!!.soloGuided)
        assertFalse(s.botAutopilot); assertEquals(BotConduction.Status.DISABLED, BotConduction.status(s))
        assertEquals(47, s.state.bot.knownDeckCount); assertEquals(6, s.state.botPrivateHand.size)
        assertTrue(s.state.events.single().description.contains("dois decks físicos"))
    }

    @Test fun `physical checklist is distinct and incomplete autonomous checks cannot start guided session`() {
        assertNotEquals(SoloGuidedTraining.checklist, VirtualSessionSetup.checklist)
        assertThrows(IllegalArgumentException::class.java) { session(checked = VirtualSessionSetup.checklist.indices.toSet()) }
        assertThrows(IllegalArgumentException::class.java) { session(checked = emptySet()) }
        assertFalse(SoloGuidedTraining.ready(deck, emptyMap()))
        assertFalse(SoloGuidedTraining.ready(deck.copy(entries = deck.entries.drop(1)), identities))
    }

    @Test fun `mulligans and remaining hand are validated physically without drawing virtual cards`() {
        val s = session(humanMulligans = 2, botExtra = 2)
        assertEquals(8, s.state.botPrivateHand.size); assertEquals(45, s.state.bot.knownDeckCount)
        assertThrows(IllegalArgumentException::class.java) { session(botExtra = 1) }
        assertThrows(IllegalArgumentException::class.java) { session(humanExtra = 1) }
        assertThrows(IllegalArgumentException::class.java) { session(hand = List(5) { energy }) }
        assertThrows(IllegalArgumentException::class.java) { session(hand = List(6) { dialga }) }
    }

    @Test fun `coin is reproducible unbiased and produces only heads or tails`() {
        val a = VirtualCoin(Random(123)); val b = VirtualCoin(Random(123))
        assertEquals(List(100) { a.flip() }, List(100) { b.flip() })
        val sample = VirtualCoin(Random(18))
        val headsCount = (1..20000).count { sample.flip() == CoinFace.HEADS }
        assertTrue(headsCount in 9000..11000)
    }

    @Test fun `clear advantage never depends on a coin and energy prioritizes active`() {
        val active = proposal("active", PhysicalMove.ENERGY, "active", card = energy)
        val bench = proposal("bench", PhysicalMove.ENERGY, "bench", score = 999, card = energy)
        Difficulty.entries.forEach { level ->
            val chosen = SoloGuidedPolicy(D6(Random(1)), tails).choose(listOf(active, bench, end), emptySet(), level, "active", emptySet())
            assertEquals(active.id, chosen.first.id); assertTrue(chosen.second.isEmpty())
            val attack = proposal("attack", PhysicalMove.ATTACK)
            assertEquals(attack.id, SoloGuidedPolicy(coin = tails).choose(listOf(attack, end), setOf(attack.id), level, "active", emptySet()).first.id)
        }
    }

    @Test fun `necessary bench energy is selected reproducibly among approved targets`() {
        val options = (1..19).map { proposal("bench-$it", PhysicalMove.ENERGY, "reserve-$it", card = energy) } + end
        fun choose() = SoloGuidedPolicy(D6(Random(11)), tails).choose(options, emptySet(), Difficulty.APPRENTICE, "active", emptySet())
        val a = choose(); assertEquals(a, choose())
        assertTrue(options.any { it.id == a.first.id }); assertNotEquals(end.id, a.first.id)
        assertTrue(a.first.reason.contains("D6:"))
    }

    @Test fun `heads authorizes optional card while tails excludes all its targets`() {
        val a = proposal("tool-a", PhysicalMove.TRAINER, "a", card = trainer)
        val b = a.copy(id = "tool-b", targetId = "b")
        val yes = SoloGuidedPolicy(coin = heads).choose(listOf(a, end), emptySet(), Difficulty.APPRENTICE, "active", emptySet())
        assertEquals(a.id, yes.first.id); assertTrue(yes.first.reason.contains("Cara"))
        val no = SoloGuidedPolicy(coin = tails).choose(listOf(a, b, end), emptySet(), Difficulty.APPRENTICE, "active", emptySet())
        assertEquals(end.id, no.first.id); assertTrue(no.first.reason.contains("Coroa"))
        assertEquals(setOf(SoloGuidedPolicy.key(a)), no.second)
        val again = SoloGuidedPolicy(coin = heads).choose(listOf(a, b, end), emptySet(), Difficulty.APPRENTICE, "active", no.second)
        assertEquals(end.id, again.first.id)
    }

    @Test fun `only current physically approved candidates can become a proposal`() {
        assertThrows(IllegalArgumentException::class.java) { SoloGuidedPolicy().choose(emptyList(), emptySet(), Difficulty.APPRENTICE, null, emptySet()) }
        assertThrows(IllegalStateException::class.java) { SoloGuidedPolicy(coin = tails).choose(listOf(proposal("optional", PhysicalMove.ATTACK)), emptySet(), Difficulty.APPRENTICE, null, emptySet()) }
        val s = actions()
        val candidates = SoloGuidedTraining.candidates(s, identities, Difficulty.APPRENTICE)
        val energyOption = candidates.first { it.move == PhysicalMove.ENERGY }
        val proposed = SoloGuidedTraining.propose(s, identities, Difficulty.APPRENTICE, setOf(energyOption.id), emptySet(), SoloGuidedPolicy())
        assertEquals(energyOption.id, proposed.physicalBot!!.proposal!!.id)
        assertEquals(s.botPrivateHand, proposed.botPrivateHand); assertEquals(s.bot, proposed.bot)
        assertThrows(IllegalArgumentException::class.java) { SoloGuidedTraining.propose(s, identities, Difficulty.APPRENTICE, setOf("invented"), emptySet(), SoloGuidedPolicy()) }
        assertThrows(IllegalArgumentException::class.java) { SoloGuidedTraining.propose(s, identities, Difficulty.APPRENTICE, emptySet(), setOf(energyOption.id), SoloGuidedPolicy()) }
        assertThrows(IllegalArgumentException::class.java) { SoloGuidedTraining.propose(session().state, identities, Difficulty.APPRENTICE, emptySet(), emptySet(), SoloGuidedPolicy()) }
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.propose(s, identities, Difficulty.APPRENTICE, PhysicalBotPolicy()) }
        val promote = s.copy(bot = s.bot.copy(active = null, bench = listOf(PokemonInPlay("reserve", dialga, 0))))
        assertThrows(IllegalArgumentException::class.java) { SoloGuidedTraining.propose(promote, identities, Difficulty.APPRENTICE, emptySet(), emptySet(), SoloGuidedPolicy()) }
    }

    @Test fun `tails survives panel updates persistence and reconsideration but resets next turn`() {
        val s = actions()
        val option = SoloGuidedTraining.candidates(s, identities, Difficulty.APPRENTICE).first { it.move == PhysicalMove.TRAINER }
        val proposed = SoloGuidedTraining.propose(s, identities, Difficulty.APPRENTICE, setOf(option.id), emptySet(), SoloGuidedPolicy(coin = tails))
        assertEquals("end", proposed.physicalBot!!.proposal!!.id)
        val updated = PhysicalTraining.updateBoard(proposed, PlayerId.BOT, proposed.bot, proposed.botPrivateHand)
        val restored = json.decodeFromString<GameState>(json.encodeToString(updated))
        assertTrue(SoloGuidedTraining.candidates(restored, identities, Difficulty.APPRENTICE).none { it.cardId == trainer })
        val checkup = restored.copy(physicalBot = restored.physicalBot!!.copy(phase = PhysicalPhase.CHECKUP))
        val next = PhysicalTraining.nextTurn(checkup)
        assertTrue(next.physicalBot!!.soloGuided!!.declined.isEmpty())
        assertNull(next.physicalBot!!.proposal)
    }

    @Test fun `confirmation blocks more energy and decisions until physical resolution`() {
        val s = actions()
        val option = SoloGuidedTraining.candidates(s, identities, Difficulty.APPRENTICE).first { it.move == PhysicalMove.ENERGY }
        val proposed = SoloGuidedTraining.propose(s, identities, Difficulty.APPRENTICE, setOf(option.id), emptySet(), SoloGuidedPolicy())
        val moved = PhysicalTraining.confirm(proposed, identities, Difficulty.APPRENTICE)
        assertTrue(moved.turn.energyAttached)
        assertTrue(SoloGuidedTraining.candidates(moved, identities, Difficulty.APPRENTICE).isEmpty())
        val resolved = PhysicalTraining.acknowledge(moved, "Conferido")
        assertTrue(SoloGuidedTraining.candidates(resolved, identities, Difficulty.APPRENTICE).none { it.move == PhysicalMove.ENERGY })
        val committed = SessionSetup.commit(session(), moved, 2)
        val restored = SessionSetup.undo(committed, 3).state
        assertEquals(session().state, restored.copy(events = session().state.events))
        assertTrue(restored.events.last().description.contains("desfeita"))
    }

    @Test fun `first turn and supporter limits cannot be approved around candidate restrictions`() {
        val s = actions().copy(botPrivateHand = listOf(CardId("ASC", "215")))
        val first = SoloGuidedTraining.candidates(s, identities, Difficulty.COMPETITIVE)
        assertTrue(first.none { it.move == PhysicalMove.ATTACK || it.move == PhysicalMove.TRAINER })
        val later = s.copy(turn = s.turn.copy(number = 3, supporterPlayed = true))
        assertTrue(SoloGuidedTraining.candidates(later, identities, Difficulty.COMPETITIVE).none { it.move == PhysicalMove.TRAINER })
    }

    @Test fun `projection excludes hidden human identities order prizes and free text`() {
        val s = actions().copy(humanDeckEntries = deck.entries + DeckEntry(CardDefinition(CardId("SECRET", "1"), "HIDDEN_SENTINEL"), 1),
            events = listOf(GameEvent("private", 1, 1, InformationOrigin.USER_REPORTED, "HIDDEN_SENTINEL")))
        val projected = PhysicalBotView.project(s, identities)
        assertFalse(projected.toString().contains("HIDDEN_SENTINEL"))
        assertEquals(s.botPrivateHand, projected.hand)
    }

    @Test fun `legacy physical and autonomous snapshots do not become guided`() {
        val old = session().state.copy(ruleset = PhysicalTraining.RULESET, physicalBot = PhysicalBotState())
        val restored = json.decodeFromString<GameState>(json.encodeToString(old))
        assertNull(restored.physicalBot!!.soloGuided)
        assertThrows(IllegalArgumentException::class.java) { SoloGuidedTraining.candidates(restored, identities, Difficulty.APPRENTICE) }
        val virtual = GameState("old", PlayerBoard(), PlayerBoard(), emptyList(), TurnState())
        assertNull(json.decodeFromString<GameState>(json.encodeToString(virtual)).physicalBot)
    }

    @Test(timeout = 2500) fun `many physical choices stay bounded and reproducible without arbitrary action`() {
        val options = (1..6000).map { proposal("option-$it", PhysicalMove.ATTACK, score = it % 4) } + end
        val policy = SoloGuidedPolicy(D6(Random(1)), heads)
        val result = policy.choose(options, emptySet(), Difficulty.COMPETITIVE, null, emptySet())
        assertTrue(options.any { it.id == result.first.id })
    }
}
