package br.com.solotrainer.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PhysicalBotTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val identities = json.decodeFromString<List<CardIdentity>>(javaClass.getResourceAsStream("/physical-catalog.json")!!.bufferedReader().use { it.readText() }).associateBy { catalogKey(it.id) }
    private val deck = Deck("physical-test", "Dialga", DeckImporter.parse(javaClass.getResourceAsStream("/decks/dialga-usuario.txt")!!.bufferedReader().use { it.readText() }).entries)
    private val dialga = CardId("MEG", "95")
    private val energy = CardId("SVE", "8")
    private fun session(first: PlayerId = PlayerId.BOT) = PhysicalTraining.create("physical", deck, deck, identities,
        Difficulty.COMPETITIVE, first, dialga, dialga, List(6) { energy }, SessionSetup.checklist.indices.toSet(), 1)
    private fun ready(): GameState = PhysicalTraining.draw(session().state, energy)
    private fun view(state: GameState) = PhysicalBotView.project(state, identities)
    private fun afterTurnOne(state: GameState) = state.copy(turn = state.turn.copy(number = 3))

    @Test fun `unimplemented Dialga deck starts with cache without falsely validating its effects`() {
        assertEquals(60, deck.total)
        assertFalse(CardCatalog.supports(deck))
        assertTrue(PhysicalTraining.ready(deck, identities))
        val s = session()
        assertEquals(PhysicalTraining.RULESET, s.state.ruleset)
        assertEquals(34, identities.size)
        assertEquals(0, s.state.humanDeckEntries.count { it.card.id == dialga && it.card.validated })
        assertNull(PhysicalBotPolicy().choose(view(s.state), Difficulty.APPRENTICE))
    }
    @Test fun `missing identity mismatched name wrong total and absent basic do not bypass preparation`() {
        assertFalse(PhysicalTraining.ready(deck, emptyMap()))
        assertFalse(PhysicalTraining.ready(deck.copy(entries = deck.entries.drop(1)), identities))
        val wrong = deck.copy(entries = deck.entries.map { if (it.card.id == dialga) it.copy(card = it.card.copy(originalName = "Wrong")) else it })
        assertFalse(PhysicalTraining.ready(wrong, identities))
        val energyOnly = Deck("e", "e", listOf(DeckEntry(CardCatalog.resolve(CardDefinition(energy, "Basic {M} Energy")), 60)))
        assertFalse(PhysicalTraining.ready(energyOnly, identities))
    }
    @Test fun `initial hand copy counts and starter basic are checked`() {
        assertThrows(IllegalArgumentException::class.java) {
            PhysicalTraining.create("bad", deck, deck, identities, Difficulty.APPRENTICE, PlayerId.BOT,
                dialga, dialga, List(6) { dialga }, SessionSetup.checklist.indices.toSet(), 1)
        }
    }
    @Test fun `reference facts work with the existing bilingual cache without a new download`() {
        val card = PhysicalCard.from(deck.entries.first { it.card.id == dialga }.card, identities)
        assertTrue(card.basic); assertEquals(140, card.hp)
        assertEquals("Beam", card.attacks[0].name); assertEquals(30, card.attacks[0].damage)
        assertNull(card.attacks[1].damage) // 80+ never silently treated as fixed damage.
        assertNull(card.knownPrizeValue) // Never infer prize rules from an unimplemented card's name.
        assertEquals(3, card.attacks[1].cost)
        val supporter = deck.entries.first { it.card.originalName == "Waitress" }.card
        assertEquals("Supporter", PhysicalCard.from(supporter, identities).trainerKind)
    }
    @Test fun `every difficulty selects only a generated candidate with deterministic D6`() {
        val s = afterTurnOne(ready()).copy(bot = ready().bot.copy(bench = listOf(PokemonInPlay("bench", CardId("PFL", "74"), 0))))
        Difficulty.entries.forEach { level ->
            val a = PhysicalBotPolicy(D6(Random(88)))
            val b = PhysicalBotPolicy(D6(Random(88)))
            val choice = a.choose(view(s), level)!!
            assertTrue(a.candidates(view(s), level).any { it.id == choice.id })
            assertEquals(choice, b.choose(view(s), level))
        }
    }
    @Test fun `no attack supporter or evolution on starting turn and no excess manual limits`() {
        val base = ready()
        val supporter = deck.entries.first { it.card.originalName == "Waitress" }.card.id
        val s = base.copy(botPrivateHand = base.botPrivateHand + supporter)
        val p = PhysicalBotPolicy()
        assertTrue(p.candidates(view(s), Difficulty.COMPETITIVE).none { it.move == PhysicalMove.ATTACK || it.move == PhysicalMove.TRAINER && it.cardId == supporter })
        val spent = afterTurnOne(s).copy(turn = TurnState(3, PlayerId.BOT, energyAttached = true, supporterPlayed = true, stadiumPlayed = true, retreated = true, drawPending = false))
        assertTrue(p.candidates(view(spent), Difficulty.COMPETITIVE).none { it.move == PhysicalMove.ENERGY || it.move == PhysicalMove.RETREAT || it.cardId == supporter })
    }
    @Test fun `choice stays pending until physical confirmation then resolution blocks another choice`() {
        val p = PhysicalBotPolicy(D6(Random(1)))
        val proposed = PhysicalTraining.propose(ready(), identities, Difficulty.APPRENTICE, p)
        assertNotNull(proposed.physicalBot!!.proposal)
        assertFalse(proposed.turn.energyAttached)
        val moved = PhysicalTraining.confirm(proposed, identities, Difficulty.APPRENTICE)
        assertTrue(moved.turn.energyAttached)
        assertNotNull(moved.physicalBot!!.pendingResolution)
        assertNull(p.choose(view(moved), Difficulty.APPRENTICE))
        val resolved = PhysicalTraining.acknowledge(moved, "Energia anexada fisicamente e painéis atualizados")
        assertNull(resolved.physicalBot!!.pendingResolution)
        assertTrue(p.candidates(view(resolved), Difficulty.APPRENTICE).none { it.move == PhysicalMove.ENERGY })
    }
    @Test fun `rejecting physical proposal excludes that option without moving any cards`() {
        val proposed = PhysicalTraining.propose(ready(), identities, Difficulty.APPRENTICE, PhysicalBotPolicy())
        val excluded = proposed.physicalBot!!.proposal!!.id
        val skipped = PhysicalTraining.skip(proposed)
        assertEquals(proposed.botPrivateHand, skipped.botPrivateHand)
        assertEquals(proposed.bot, skipped.bot)
        assertTrue(PhysicalBotPolicy().candidates(view(skipped), Difficulty.APPRENTICE).none { it.id == excluded })
    }
    @Test fun `human draw preserves privacy and bot draw is constrained to physical copies`() {
        val human = PhysicalTraining.draw(session(PlayerId.HUMAN).state, null)
        assertEquals(7, human.human.handCount); assertEquals(46, human.human.knownDeckCount)
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.draw(session(PlayerId.HUMAN).state, energy) }
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.draw(session().state, dialga) }
    }
    @Test fun `empty deck at mandatory draw is a physical loss without invented cards`() {
        val s = session().state.copy(bot = session().state.bot.copy(knownDeckCount = 0))
        val failed = PhysicalTraining.draw(s, null)
        assertEquals(PlayerId.HUMAN, failed.result!!.winner)
        assertEquals(s.botPrivateHand, failed.botPrivateHand)
    }
    @Test fun `projection cannot send human list audit or hidden identities to policy`() {
        val s = ready().copy(events = listOf(GameEvent("secret", 1, 1, InformationOrigin.USER_REPORTED, "PRIVATE_SENTINEL")),
            humanDeckEntries = deck.entries + DeckEntry(CardDefinition(CardId("PRIVATE", "1"), "PRIVATE_SENTINEL"), 1))
        val projected = view(s)
        assertFalse(projected.facts.values.any { it.name == "PRIVATE_SENTINEL" })
        assertFalse(projected.toString().contains("PRIVATE_SENTINEL"))
        assertEquals(ready().botPrivateHand, projected.hand)
    }
    @Test fun `human panel update cannot persist identities of human hand and stale proposal is cancelled`() {
        val s = PhysicalTraining.propose(ready(), identities, Difficulty.COMPETITIVE, PhysicalBotPolicy())
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.updateBoard(s, PlayerId.HUMAN, s.human, listOf(energy)) }
        val changed = PhysicalTraining.updateBoard(s, PlayerId.HUMAN, s.human.copy(handCount = 3), null)
        assertNull(changed.physicalBot!!.proposal)
        assertEquals(3, changed.human.handCount)
    }
    @Test fun `checkup turn reset persists and undo restores the entire physical workflow`() {
        val original = session(PlayerId.HUMAN)
        val play = PhysicalTraining.draw(original.state, null)
        val checkup = PhysicalTraining.endHuman(play)
        val next = PhysicalTraining.nextTurn(checkup)
        assertEquals(PlayerId.BOT, next.turn.actor)
        assertEquals(PhysicalPhase.DRAW, next.physicalBot!!.phase)
        val committed = SessionSetup.commit(original, next, 3)
        val restored = SessionSetup.undo(committed, 4)
        assertEquals(original.state.physicalBot, restored.state.physicalBot)
        val roundTrip = json.decodeFromString<TrainingSession>(json.encodeToString(committed))
        assertEquals(committed, roundTrip)
    }
    @Test fun `old snapshots keep their ruleset and do not enter physical mode`() {
        val old = GameState("old", PlayerBoard(), PlayerBoard(), emptyList(), TurnState())
        val payload = json.encodeToString(old)
        assertNull(json.decodeFromString<GameState>(payload).physicalBot)
    }
    @Test fun `all excluded options have no fabricated fallback`() {
        val s = afterTurnOne(ready()); val p = PhysicalBotPolicy()
        val excluded = p.candidates(view(s), Difficulty.APPRENTICE).map { it.id }.toSet()
        assertNull(p.choose(view(s.copy(physicalBot = s.physicalBot!!.copy(excluded = excluded))), Difficulty.APPRENTICE))
    }
    @Test fun `actual tied reserve choices record reproducible dice`() {
        val s = afterTurnOne(ready()).let { base -> base.copy(botPrivateHand = listOf(energy), bot = base.bot.copy(
            active = base.bot.active!!.copy(energies = List(4) { AttachedEnergy("attached-$it", energy) }),
            bench = listOf(PokemonInPlay("reserve-a", CardId("PFL", "74"), 0), PokemonInPlay("reserve-b", CardId("PRE", "69"), 0)))) }
        val a = PhysicalBotPolicy(D6(Random(15))).choose(view(s), Difficulty.INTERMEDIATE)!!
        val b = PhysicalBotPolicy(D6(Random(15))).choose(view(s), Difficulty.INTERMEDIATE)!!
        assertTrue(a.rolls.isNotEmpty()); assertEquals(a, b)
        assertTrue(a.targetId in setOf("reserve-a", "reserve-b"))
    }
    @Test fun `progress uses five most recent finished physical sessions at the current level`() {
        val base = session()
        fun finished(i: Int, won: Boolean) = base.copy(updatedAt = i.toLong(), state = base.state.copy(result = GameResult(if (won) PlayerId.HUMAN else PlayerId.BOT, "physical")))
        val wins = (1..5).map { finished(it, it <= 3) }
        val progress = PhysicalProgress.summarize(wins, Difficulty.COMPETITIVE)
        assertEquals(3, progress.wins); assertEquals(2, progress.losses)
        val intermediate = wins.map { it.copy(difficulty = Difficulty.INTERMEDIATE) }
        assertTrue(PhysicalProgress.summarize(intermediate, Difficulty.INTERMEDIATE).advice.contains("próximo nível"))
        val losses = (6..10).map { finished(it, false).copy(difficulty = Difficulty.INTERMEDIATE) }
        assertTrue(PhysicalProgress.summarize(intermediate + losses, Difficulty.INTERMEDIATE).advice.contains("voltar"))
        assertEquals(0, PhysicalProgress.summarize(intermediate, Difficulty.APPRENTICE).completed)
    }
    @Test fun `invalid panel counts and cards outside the match are rejected`() {
        val s = ready()
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.updateBoard(s, PlayerId.HUMAN, s.human.copy(prizesRemaining = 7), null) }
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.updateBoard(s, PlayerId.BOT, s.bot.copy(handCount = 1), emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.updateBoard(s, PlayerId.HUMAN, s.human.copy(discard = listOf(CardId("UNKNOWN", "1"))), null) }
    }
    @Test fun `physical stadium is recorded without inventing its continuous effects and cancels stale proposal`() {
        val s = PhysicalTraining.propose(ready(), identities, Difficulty.APPRENTICE, PhysicalBotPolicy())
        val changed = PhysicalTraining.updateStadium(s, CardId("TEF", "148"), PlayerId.BOT, identities)
        assertEquals(CardId("TEF", "148"), changed.stadium!!.cardId)
        assertNull(changed.physicalBot!!.proposal)
        assertEquals(s.bot, changed.bot); assertEquals(s.botPrivateHand, changed.botPrivateHand)
        assertNull(PhysicalTraining.updateStadium(changed, null, PlayerId.BOT, identities).stadium)
        assertThrows(IllegalArgumentException::class.java) { PhysicalTraining.updateStadium(s, energy, PlayerId.BOT, identities) }
    }
}
