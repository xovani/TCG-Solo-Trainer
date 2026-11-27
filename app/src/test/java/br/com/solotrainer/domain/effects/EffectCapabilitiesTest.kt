package br.com.solotrainer.domain.effects

import br.com.solotrainer.domain.*
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class EffectCapabilitiesTest {
    private fun nativeValid(p: EffectProgram, context: EffectContext) = when (context) {
        EffectContext.TRAINER -> p.trainerValid()
        EffectContext.ABILITY -> p.abilityValid()
        EffectContext.ATTACK -> p.attackValid()
    }
    @Test fun `registry is exhaustive and every advertised context has an admitted native program`() {
        assertEquals(EffectOpcode.entries.toSet(), EffectCapabilities.operations.map { it.opcode }.toSet())
        EffectCapabilities.operations.forEach { row -> row.contexts.forEach { context ->
            val instruction = ExternalEffectInstruction(row.opcode.name, row.amounts.first,
                ExternalCardSelector(row.selectors.first().name), row.destinations.first().name,
                row.optional.first(), if (row.typedTargetRequired) "METAL" else null, row.typedTargetRequired)
            val (p, issues) = EffectCapabilities.compile(ExternalEffectProgram(1, context.trigger, listOf(instruction), oncePerTurn = context == EffectContext.ABILITY), context, "fixture", "$")
            assertTrue("$row $issues", issues.isEmpty()); assertTrue(nativeValid(p!!, context))
        } }
        val catalog = EffectCapabilities.catalog()
        assertEquals(EffectCapabilities.knownCapabilities, catalog.getValue("knownCapabilities").jsonArray.map { it.jsonPrimitive.content }.toSet())
        assertEquals(10, catalog.getValue("operations").jsonArray.size)
        assertFalse(catalog.toString().contains("rocket-erasure"))
    }
    @Test fun `cross product of amounts contexts selectors destinations and optionality cannot bypass native validators`() {
        var admitted = 0
        EffectCapabilities.operations.forEach { row -> EffectContext.entries.forEach { context ->
            listOf(0, row.amounts.first, row.amounts.last, row.amounts.last + 1).distinct().forEach { amount ->
                SelectorKind.entries.forEach { selector -> EffectDestination.entries.forEach { destination -> listOf(false, true).forEach { optional ->
                    val i = ExternalEffectInstruction(row.opcode.name, amount, ExternalCardSelector(selector.name), destination.name, optional,
                        if (row.typedTargetRequired) "METAL" else null, row.typedTargetRequired)
                    val (p, _) = EffectCapabilities.compile(ExternalEffectProgram(1, context.trigger, listOf(i), oncePerTurn = context == EffectContext.ABILITY), context, "fixture", "$")
                    if (p != null) { admitted++; assertTrue(nativeValid(p, context)); assertTrue(context in row.contexts) }
                } } }
            }
        } }
        assertTrue(admitted > 50)
    }
    @Test fun `costs requirements and per pokemon limits retain contextual native restrictions`() {
        for (cost in -1..4) for (context in EffectContext.entries) {
            val external = ExternalEffectProgram(1, context.trigger, listOf(ExternalEffectInstruction("DRAW", 2)),
                ExternalEffectCost(amount = cost), listOf("BEHIND_IN_PRIZES"), context == EffectContext.ABILITY)
            val (p, _) = EffectCapabilities.compile(external, context, "fixture", "$")
            assertEquals(context == EffectContext.TRAINER && cost in 0..3, p != null)
            if (p != null) assertTrue(nativeValid(p, context))
        }
    }
}
