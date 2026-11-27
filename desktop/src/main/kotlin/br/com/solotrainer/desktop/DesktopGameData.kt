package br.com.solotrainer.desktop

import br.com.solotrainer.domain.*
import kotlinx.serialization.json.*
import java.io.InputStream

/** The canonical PT-BR collection is bundled via the :game-data resource JAR. */
object DesktopGameData {
    fun stream(asset: String): InputStream {
        require(!asset.contains("..") && !asset.startsWith("/"))
        return requireNotNull(javaClass.classLoader.getResourceAsStream(asset)) {
            "Recurso offline ausente: " + asset
        }
    }
    fun read(asset: String): String = stream(asset).bufferedReader(Charsets.UTF_8).use { it.readText() }
    fun loadLibrary(): DeckLibraryContents = DeckLibrary.load(::read)
    private val images: JsonObject by lazy {
        Json.parseToJsonElement(read("card-images/index.json")).jsonObject
    }
    fun artworkPath(id: CardId): String? =
        images[catalogKey(id)]?.jsonObject?.get("asset")?.jsonPrimitive?.content
    private val references by lazy { loadLibrary().references.associateBy { catalogKey(it.id) } }
    fun resolve(deck: Deck): Deck = br.com.solotrainer.domain.effects.KnowledgeCardResolver.resolve(deck,references,emptyList())
    fun knowledge(decks: List<Deck>, previous: SessionEffectKnowledge? = null) =
        SessionEffectKnowledge.capture(decks.map(::resolve),references,previous)
    fun ready(deck: Deck): Boolean = runCatching { val resolved=resolve(deck);knowledge(listOf(resolved)).lookup.supports(resolved) }.getOrDefault(false)
    fun verify(): String {
        val library = loadLibrary()
        require(library.decks.size >= 17 && library.references.size == images.size && images.size >= 230)
        require(library.decks.all { it.total == 60 }) { "Há deck com quantidade diferente de 60 cartas." }
        val incomplete = library.decks.filterNot { ready(it) }
        val ids = library.references.map { catalogKey(it.id) }.toSet()
        require(ids == images.keys) { "Referências e índices de imagens diferentes." }
        images.forEach { (id, value) ->
            val image = value.jsonObject
            require(image["language"]?.jsonPrimitive?.content == "pt") { "Imagem não PT: " + id }
            val path = requireNotNull(image["asset"]?.jsonPrimitive?.content)
            val size = requireNotNull(image["bytes"]?.jsonPrimitive?.int)
            require(stream(path).use { it.readBytes().size } == size) { "Imagem corrompida: " + id }
        }
        val engine = SelectedRulesEngine({ 123456L }, { "desktop-check" })
        require(engine.javaClass.name == "br.com.solotrainer.domain.SelectedRulesEngine")
        return "OK: " + library.decks.size + " decks, " + library.references.size +
            " referências e " + images.size + " artes PT-BR; motor Kotlin compartilhado carregado; " +
            incomplete.size + " decks com pendências de validação: " +
            incomplete.joinToString { it.name + ": " + DeckValidator.validate(CardCatalog.resolve(it)) }
    }
}
