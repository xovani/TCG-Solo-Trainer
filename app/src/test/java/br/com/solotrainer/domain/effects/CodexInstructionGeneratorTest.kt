package br.com.solotrainer.domain.effects

import org.junit.Assert.*
import org.junit.Test

class CodexInstructionGeneratorTest {
    private fun report() = DeckEffectAnalyzer().analyze(KnowledgeFixtures.rawDeck(), KnowledgeFixtures.references())
    @Test fun `instruction contains only pending cards public references and required verification`() {
        val report = report()
        val markdown = CodexInstructionGenerator.generate(report)
        assertTrue(markdown.contains(report.deckName))
        report.cards.filterNot { it.status.supported }.forEach { card ->
            assertTrue(markdown.contains("${card.copies} ×"))
            assertTrue(markdown.contains("${card.identity.setCode} ${card.identity.number}"))
            card.components.mapNotNull { it.reference }.forEach { assertTrue(markdown.contains(it.text)) }
        }
        report.cards.filter { it.status.supported }.forEach { card -> card.names.forEach { assertFalse(markdown.contains("× $it")) } }
        assertTrue(markdown.contains("SelectedRulesEngine")); assertTrue(markdown.contains("60 cartas"))
        assertTrue(markdown.contains("persistência")); assertTrue(markdown.contains("APK"))
    }
    @Test fun `partial card lists only its unknown component`() {
        val r=report(); val c=r.cards.first { !it.status.supported }; val unknown=c.components.first()
        val known=unknown.copy(component=unknown.component.copy(name="KNOWN_COMPONENT_SENTINEL"),status=ComponentCoverage.LOCAL)
        val altered=r.copy(cards=listOf(c.copy(components=listOf(known,unknown))))
        val markdown=CodexInstructionGenerator.generate(altered)
        assertFalse(markdown.contains("KNOWN_COMPONENT_SENTINEL"))
        assertTrue(markdown.contains(unknown.component.name))
    }
    @Test fun `fully supported deck produces no invented work`() {
        val r=report().let { it.copy(cards=it.cards.filter { c -> c.status.supported }) }
        assertTrue(CodexInstructionGenerator.generate(r).contains("Nenhuma carta pendente"))
    }
    @Test fun `missing texts are explicit and oversized exports fail without truncation`() {
        val r=report(); val c=r.cards.first { !it.status.supported }
        val noText=c.copy(components=c.components.map{it.copy(reference=null)})
        assertTrue(CodexInstructionGenerator.generate(r.copy(cards=listOf(noText))).contains("Texto de referência indisponível"))
        assertThrows(IllegalArgumentException::class.java){CodexInstructionGenerator.generate(r.copy(deckName="x".repeat(EffectPackageLimits.MAX_BYTES+1)))}
    }
}
