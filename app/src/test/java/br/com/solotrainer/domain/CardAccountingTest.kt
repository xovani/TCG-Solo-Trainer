package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class CardAccountingTest {
    private val natu = CardId("PAR", "71")
    private val dreepy = CardId("TWM", "128")
    private val stadium = CardId("MEG", "95")
    private fun photo(): GameState {
        val human = PlayerBoard(PokemonInPlay("natu", natu, 0, energies = listOf(AttachedEnergy("p", CardId("SVE", "5")))) ,
            bench = listOf(PokemonInPlay("drakloak", CardId("TWM", "129"), 0, evolutionStack = listOf(dreepy))) +
                List(4) { PokemonInPlay("bench-$it", natu, 0) }, prizesRemaining = 6, knownDeckCount = 41,
            handCount = 3, discard = listOf(CardId("TEF", "144"), CardId("SVI", "196")))
        return GameState("accounting", human, PlayerBoard(PokemonInPlay("bot", natu, 0), knownDeckCount = 47),
            List(6) { dreepy }, TurnState(4, PlayerId.HUMAN, drawPending = false), humanHandCountKnown = true)
    }
    @Test fun `tablet photo is sixty because dreepy underneath drakloak is a card`() {
        val c = CardAccounting.count(photo(), PlayerId.HUMAN)
        assertEquals(6, c.pokemon); assertEquals(1, c.evolutions); assertEquals(1, c.energies)
        assertEquals(8, c.field); assertEquals(16, c.table); assertEquals(60, c.total)
    }
    @Test fun `all evolution layers tools stadium and lost zone count as physical cards`() {
        val s = photo().let { it.copy(stadium = StadiumCard(stadium, PlayerId.HUMAN), human = it.human.copy(
            lostZone = listOf(dreepy), active = it.human.active!!.copy(evolutionStack = listOf(dreepy, natu), tool = CardId("BLK", "79")), knownDeckCount = 36)) }
        val c = CardAccounting.count(s, PlayerId.HUMAN)
        assertEquals(3, c.evolutions); assertEquals(1, c.tools); assertEquals(1, c.stadium); assertEquals(1, c.lost)
        assertEquals(60, c.total); assertEquals(0, CardAccounting.count(s, PlayerId.BOT).stadium)
    }
    @Test fun `unknown hand or deck never claims a verified total`() {
        assertNull(CardAccounting.count(photo().copy(humanHandCountKnown = false), PlayerId.HUMAN).total)
        assertNull(CardAccounting.count(photo().let { it.copy(human = it.human.copy(knownDeckCount = null)) }, PlayerId.HUMAN).total)
    }
    @Test fun `manual correction rejects lost or duplicated cards and accepts balanced transfer`() {
        val s = photo()
        for (count in listOf(40, 42)) assertThrows(IllegalArgumentException::class.java) {
            CardAccounting.correctedBoard(s, PlayerId.HUMAN, s.human.copy(knownDeckCount = count))
        }
        val next = CardAccounting.correctedBoard(s, PlayerId.HUMAN, s.human.copy(knownDeckCount = 40, handCount = 4))
        assertEquals(60, CardAccounting.count(next, PlayerId.HUMAN).total)
        assertEquals(s.botPrivateHand, next.botPrivateHand)
    }
    @Test fun `changing pokemon count requires reconciling its destination`() {
        val s = photo(); val removed = s.human.bench.dropLast(1)
        assertThrows(IllegalArgumentException::class.java) { CardAccounting.correctedBoard(s, PlayerId.HUMAN, s.human.copy(bench = removed)) }
        val next = CardAccounting.correctedBoard(s, PlayerId.HUMAN, s.human.copy(bench = removed, handCount = 4))
        assertEquals(60, CardAccounting.count(next, PlayerId.HUMAN).total)
    }
    @Test fun `physical stadium transfer accounts for both owners and removal`() {
        val s = photo().copy(physicalBot = PhysicalBotState(), botPrivateHand = listOf(stadium) + List(5) { dreepy })
        val humanStadium = CardAccounting.correctedStadium(s, StadiumCard(stadium, PlayerId.HUMAN))
        assertEquals(2, humanStadium.human.handCount)
        val botStadium = CardAccounting.correctedStadium(humanStadium, StadiumCard(stadium, PlayerId.BOT))
        assertEquals(5, botStadium.botPrivateHand.size); assertEquals(s.human.discard + stadium, botStadium.human.discard)
        val removed = CardAccounting.correctedStadium(botStadium, null)
        assertEquals(listOf(stadium), removed.bot.discard)
        PlayerId.entries.forEach { assertEquals(60, CardAccounting.count(removed, it).total) }
        assertEquals(removed, CardAccounting.correctedStadium(removed, null))
    }
    @Test fun `bot hand uses known private count instead of stale board field`() {
        val s = photo().let { it.copy(bot = it.bot.copy(handCount = 60)) }
        assertEquals(60, CardAccounting.count(s, PlayerId.BOT).total)
    }
    @Test fun `special energy supplying two still counts as one card`() {
        val s = photo().let { it.copy(human = it.human.copy(active = it.human.active!!.copy(energies = listOf(AttachedEnergy("rocket", CardId("DRI", "182")))))) }
        assertEquals(1, CardAccounting.count(s, PlayerId.HUMAN).energies)
        assertEquals(60, CardAccounting.count(s, PlayerId.HUMAN).total)
    }
}
