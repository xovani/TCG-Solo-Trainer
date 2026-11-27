package br.com.solotrainer.domain

import br.com.solotrainer.data.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class CardTextLocalizerTest {
    private fun ref(number: String, en: String, pt: String?, attack: String = "Erasure Ball", translated: String = "Bola de Supressão") =
        CardIdentity(CardId("TEST", number), number,
            CardText(en, CardCategory.POKEMON, rulesJson = """{"attacks":[{"name":"$attack"}],"abilities":[{"name":"Power Saver"}]}"""),
            pt?.let { CardText(it, CardCategory.POKEMON, rulesJson = """{"attacks":[{"name":"$translated"}],"abilities":[{"name":"Economizador de Energia"}]}""") }, 1)
    private fun localizer(vararg refs: CardIdentity, language: CardLanguage = CardLanguage.PORTUGUESE) =
        CardTextLocalizer(refs.associateBy { catalogKey(it.id) }, language)

    @Test fun `instructions and explanations translate card attack and ability names`() {
        val names = localizer(ref("1", "Team Rocket's Mewtwo ex", "Mewtwo ex da Equipe Rocket"))
        assertEquals("Use Bola de Supressão de Mewtwo ex da Equipe Rocket: 160 de dano. Economizador de Energia exige quatro Pokémon.",
            names.text("Use Erasure Ball de Team Rocket's Mewtwo ex: 160 de dano. Power Saver exige quatro Pokémon."))
    }
    @Test fun `longest complete name wins without replacing substrings inside words`() {
        val names = localizer(ref("1", "Switch", "Substituição"), ref("2", "Scramble Switch", "Substituição Embaralhada"))
        assertEquals("Jogue Substituição Embaralhada ou Substituição. Switching permanece.", names.text("Jogue Scramble Switch ou Switch. Switching permanece."))
    }
    @Test fun `replacement is single pass with no cascading translation`() {
        val names = localizer(ref("1", "Alpha", "Beta"), ref("2", "Beta", "Gamma"))
        assertEquals("Beta e Gamma", names.text("Alpha e Beta"))
    }
    @Test fun `apostrophe variants are recognized and accents preserved`() {
        val names = localizer(ref("1", "Team Rocket's Mewtwo ex", "Mewtwo ex da Equipe Rocket"))
        assertEquals("Mewtwo ex da Equipe Rocket", names.text("Team Rocket’s Mewtwo ex"))
    }
    @Test fun `missing translation or malformed mechanics preserves available source names`() {
        val missing = ref("1", "Team Rocket's Mewtwo ex", null)
        assertEquals("Erasure Ball / Team Rocket's Mewtwo ex", localizer(missing).text("Erasure Ball / Team Rocket's Mewtwo ex"))
        val broken = ref("2", "Card", "Carta").let { it.copy(portuguese = it.portuguese!!.copy(rulesJson = "broken")) }
        assertEquals("Carta: Erasure Ball", localizer(broken).text("Card: Erasure Ball"))
    }
    @Test fun `different attack counts and conflicting translations are never guessed`() {
        val mismatch = ref("1", "Card", "Carta").let { it.copy(portuguese = it.portuguese!!.copy(rulesJson = """{"attacks":[]}""")) }
        assertEquals("Carta: Erasure Ball", localizer(mismatch).text("Card: Erasure Ball"))
        val names = localizer(ref("2", "A", "Um", translated = "Primeiro"), ref("3", "B", "Dois", translated = "Segundo"))
        assertEquals("Use Erasure Ball.", names.text("Use Erasure Ball."))
    }
    @Test fun `english selection restores english reference names including pending text`() {
        val names = localizer(ref("1", "Team Rocket's Mewtwo ex", "Mewtwo ex da Equipe Rocket"), language = CardLanguage.ENGLISH)
        assertEquals("Use Erasure Ball de Team Rocket's Mewtwo ex.", names.text("Use Bola de Supressão de Mewtwo ex da Equipe Rocket."))
    }
    @Test fun `regex punctuation and literal dollar signs cannot change replacement semantics`() {
        val names = localizer(ref("1", "Attack+ (x)", "Nome $ literal"))
        assertEquals("Use Nome $ literal.", names.text("Use Attack+ (x)."))
    }
    @Test fun `empty cache leaves original message and numeric values intact`() {
        val text = "Use Erasure Ball: 160+60; turno 3, alvo instance-42."
        assertEquals(text, CardTextLocalizer(emptyMap(), CardLanguage.PORTUGUESE).text(text))
    }
    @Test fun `older offline references without structured rules translate attacks and abilities from saved lines`() {
        val old = CardIdentity(CardId("TEST", "legacy"), "legacy",
            CardText("Card", CardCategory.POKEMON, lines = listOf("Ataque: Mega Brave · Custo: Fighting · Dano: 270", "Habilidade: Power Saver · Ability · Description")),
            CardText("Carta", CardCategory.POKEMON, lines = listOf("Ataque: Megacorajoso · Custo: Lutador · Dano: 270", "Habilidade: Economizador de Energia · Habilidade · Descrição")), 1)
        assertEquals("Carta usa Megacorajoso. Economizador de Energia.", localizer(old).text("Card usa Mega Brave. Power Saver."))
    }
    @Test fun `real bundled rocket card attack and ability names translate offline`() {
        val store = object : CatalogStore {
            override val entries = flowOf(emptyList<CatalogCacheRecord>())
            override suspend fun get(key: String): CatalogCacheRecord? = null
            override suspend fun put(record: CatalogCacheRecord) = Unit
        }
        val parser = CardCatalogRepository(store, CatalogRemote { error("No network") })
        val refs = Json.parseToJsonElement(javaClass.getResourceAsStream("/presets/rocket-references.json")!!.bufferedReader().use { it.readText() }).jsonArray.map { element ->
            val obj = element.jsonObject; val id = Json.decodeFromJsonElement<CardId>(obj.getValue("id"))
            val provider = obj.getValue("providerId").jsonPrimitive.content
            val set = obj.getValue("english").jsonObject.getValue("set").jsonObject.getValue("id").jsonPrimitive.content
            CardIdentity(id, provider, parser.parseCard(obj.getValue("english").toString(), provider, set, id.number),
                parser.parseCard(obj.getValue("portuguese").toString(), provider, set, id.number), 1)
        }
        val pt = CardTextLocalizer(refs.associateBy { catalogKey(it.id) }, CardLanguage.PORTUGUESE)
        assertEquals("Use Bola de Supressão de Mewtwo ex da Equipe Rocket. Economizador de Energia.", pt.text("Use Erasure Ball de Team Rocket's Mewtwo ex. Power Saver."))
        refs.forEach { identity ->
            assertEquals(identity.portuguese!!.name, pt.text(identity.english.name))
        }
    }
}
