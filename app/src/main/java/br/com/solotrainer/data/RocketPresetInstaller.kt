package br.com.solotrainer.data

import android.content.Context
import androidx.room.withTransaction
import br.com.solotrainer.domain.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*

/** One-time transaction: existing decks/cache survive; deleting/editing this preset is respected. */
object RocketPresetInstaller {
    const val MARKER = "preset:rocket-mewtwo-v1"
    suspend fun install(context: Context, db: TrainerDatabase) = withContext(Dispatchers.IO) {
        val store = RoomCatalogStore(db.catalogDao())
        if (store.get(MARKER) != null) return@withContext
        val references = context.assets.open("presets/rocket-references.json").bufferedReader().use { it.readText() }
        val json = Json { ignoreUnknownKeys = true }
        val parser = CardCatalogRepository(store, CatalogRemote { error("Preset installation never uses the network.") })
        val now = System.currentTimeMillis()
        val identities = json.parseToJsonElement(references).jsonArray.map { element ->
            val obj = element.jsonObject
            val id = json.decodeFromJsonElement<CardId>(obj.getValue("id"))
            val provider = obj.getValue("providerId").jsonPrimitive.content
            val set = obj.getValue("english").jsonObject.getValue("set").jsonObject.getValue("id").jsonPrimitive.content
            CardIdentity(id, provider,
                parser.parseCard(obj.getValue("english").toString(), provider, set, id.number),
                portuguese = parser.parseCard(obj.getValue("portuguese").toString(), provider, set, id.number),
                fetchedAt = now, translationCheckedAt = now)
        }
        val deck = RocketPreset.deck()
        require(DeckValidator.validate(deck).readyForValidatedGame) { "Preset Rocket incompleto: não será instalado." }
        db.withTransaction {
            if (store.get(MARKER) == null) {
                identities.forEach { ref ->
                    val key = "card:${catalogKey(ref.id)}"
                    if (store.get(key) == null) store.put(CatalogCacheRecord(key, json.encodeToString(ref), now))
                }
                if (db.dao().decks().first().none { it.id == deck.id }) db.dao().putDeck(DeckRecord(deck.id, json.encodeToString(deck)))
                store.put(CatalogCacheRecord(MARKER, "installed", now))
            }
        }
    }
}
