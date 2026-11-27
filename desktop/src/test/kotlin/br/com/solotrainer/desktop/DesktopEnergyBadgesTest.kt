package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import org.junit.Assert.*
import org.junit.Test

class DesktopEnergyBadgesTest {
    private fun state()=GameState("energy-badges",PlayerBoard(),PlayerBoard(),emptyList(),TurnState(3,PlayerId.HUMAN),ruleset=CardCatalog.REAL_RULESET)
    @Test fun countsEachAttachedCardAndKeepsDifferentTypesSeparate() {
        val state=state()
        val p=PokemonInPlay("p",CardId("TWM","130"),0,energies=listOf(
            AttachedEnergy("p1",CardId("SVE","5")),AttachedEnergy("p2",CardId("SVE","5")),AttachedEnergy("r",CardId("SVE","2"))))
        assertEquals(mapOf(EnergyType.FIRE to 1,EnergyType.PSYCHIC to 2),attachedEnergyCounts(state,p))
        assertEquals(3,attachedEnergyCounts(state,p).values.sum())
        assertEquals(3,p.energies.size)
    }
    @Test fun specialEnergyCountsOneCardAndUnknownTypeIsNeverInvented() {
        val state=state()
        val p=PokemonInPlay("p",CardId("DRI","81"),0,energies=listOf(AttachedEnergy("special",CardId("DRI","182")),AttachedEnergy("missing",CardId("UNKNOWN","999"))))
        val counts=attachedEnergyCounts(state,p)
        assertEquals(2,counts.values.sum())
        assertTrue(counts.containsKey(null))
        assertEquals("?",desktopEnergyBadge(null).first)
        assertTrue(RulesSupport.energyUnits(p.energies.take(1),state.cardLookup)>1)
    }
    @Test fun emptyPokemonHasNoFakeEnergyAndEveryTypeHasAnIdentifiableBadge() {
        assertTrue(attachedEnergyCounts(state(),PokemonInPlay("p",CardId("MEG","76"),0)).isEmpty())
        val badges=EnergyType.entries.map(::desktopEnergyBadge)
        assertEquals(EnergyType.entries.size,badges.map{it.first}.distinct().size)
        assertTrue(badges.all{it.third.isNotBlank()})
        assertEquals("Psíquica",desktopEnergyBadge(EnergyType.PSYCHIC).third)
    }
}
