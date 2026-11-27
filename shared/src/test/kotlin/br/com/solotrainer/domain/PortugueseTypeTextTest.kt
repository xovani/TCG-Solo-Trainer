package br.com.solotrainer.domain

import org.junit.Assert.*
import org.junit.Test

class PortugueseTypeTextTest {
    private val pt=CardTextLocalizer(emptyMap(),CardLanguage.PORTUGUESE)
    @Test fun darknessAndAllPrintedTypesHavePortugueseNames(){
        assertEquals("Pokémon do tipo Escuridão",pt.text("Pokémon do tipo {D}"))
        assertEquals("Planta Fogo Água Elétrico Psíquico Lutador Escuridão Metal Fada Incolor Dragão",pt.text("{G} {R} {W} {L} {P} {F} {D} {M} {Y} {C} {N}"))
    }
    @Test fun adjacentEnergySymbolsRemainDistinct(){assertEquals("Custo: Escuridão, Incolor, Incolor",pt.text("Custo: {D}{C}{C}"))}
    @Test fun contextualEnglishTypesTranslateWithoutChangingCardNames(){
        assertEquals("Pokémon do tipo Escuridão; Darkness Abyss",pt.text("Pokémon do tipo Darkness; Darkness Abyss"))
    }
    @Test fun unsupportedSymbolsAndIdentifiersAreNotGuessed(){assertEquals("{Z} DRI 182 instance-D-42 200+60",pt.text("{Z} DRI 182 instance-D-42 200+60"))}
    @Test fun englishSelectionPreservesPrintedTypeSymbols(){val en=CardTextLocalizer(emptyMap(),CardLanguage.ENGLISH);assertEquals("Pokemon {D}{C}",en.text("Pokemon {D}{C}"))}
    @Test fun displayFormattingDoesNotMutateCanonicalReferencesOrPrograms(){
        val library=DeckLibrary.load {asset->javaClass.classLoader.getResourceAsStream(asset)!!.bufferedReader(Charsets.UTF_8).use{it.readText()}}
        val identity=library.references.single{catalogKey(it.id)=="PFL:92"}
        val before=identity.copy()
        val localized=CardTextLocalizer(mapOf(catalogKey(identity.id) to identity),CardLanguage.PORTUGUESE)
        val lines=identity.portuguese!!.lines.joinToString("\n")
        assertTrue(lines.contains("{D}"));assertTrue(localized.text(lines).contains("Escuridão"));assertFalse(localized.text(lines).contains("{D}"))
        assertEquals(before,identity)
        assertEquals(before.english.rulesJson,identity.english.rulesJson)
    }
}
