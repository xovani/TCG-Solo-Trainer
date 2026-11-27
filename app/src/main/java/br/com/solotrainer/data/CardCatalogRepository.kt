package br.com.solotrainer.data

import br.com.solotrainer.domain.*
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*

interface CatalogStore {
    val entries: Flow<List<CatalogCacheRecord>>
    suspend fun get(key: String): CatalogCacheRecord?
    suspend fun put(record: CatalogCacheRecord)
}

/** Null means HTTP 404; service/network failures must throw, never masquerade as missing cards. */
fun interface CatalogRemote { suspend fun get(path: String): String? }

@Serializable
data class CatalogSet(val id: String, val code: String, val cards: Map<String, String>)
data class CatalogSyncResult(val available: Int, val requested: Int, val messages: List<String>)

class CardCatalogRepository(
    private val store: CatalogStore, private val remote: CatalogRemote,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val json = Json { ignoreUnknownKeys = true }
    val identities: Flow<Map<String, CardIdentity>> = store.entries.map { records -> records
        .filter { it.key.startsWith("card:") }.associate { record ->
            val card = json.decodeFromString<CardIdentity>(record.payload)
            catalogKey(card.id) to card
        } }

    suspend fun sync(ids: List<CardId>, refresh: Boolean = false, progress: (Int, Int) -> Unit = { _, _ -> }): CatalogSyncResult {
        val unique = ids.filterNot { it.setCode.equals("DEMO", true) }.distinctBy(::catalogKey)
        require(unique.size <= 600) { "Atualize até 600 identidades por vez." }
        val messages = mutableListOf<String>()
        val sets = mutableMapOf<String, CatalogSet?>()
        var available = 0
        for ((index, imported) in unique.withIndex()) {
            progress(index, unique.size)
            val key = "card:${catalogKey(imported)}"
            val cached = store.get(key)?.let { json.decodeFromString<CardIdentity>(it.payload) }
            if (!refresh && cached != null && cached.translationCheckedAt != null && cached.english.rulesJson != null) { available++; continue }
            try {
                val code = imported.setCode.uppercase(Locale.ROOT)
                val set = if (sets.containsKey(code)) sets[code] else resolveSet(code, refresh).also { sets[code] = it }
                val providerId = set?.cards?.get(catalogNumber(imported.number))
                if (providerId == null) {
                    messages += "${imported.setCode} ${imported.number}: coleção/número não encontrado no TCGdex."
                    if (cached != null) available++
                    continue
                }
                var identity = if (!refresh && cached != null && cached.english.rulesJson != null) cached else {
                    val body = remote.get("en/cards/$providerId")
                    if (body == null) {
                        messages += "${imported.setCode} ${imported.number}: carta indisponível na fonte."
                        if (cached != null) available++
                        continue
                    }
                    CardIdentity(imported, providerId, parseCard(body, providerId, set.id, imported.number), fetchedAt = clock(), portuguese = cached?.portuguese)
                }
                // Commit the English reference before a translation request can fail.
                store.put(CatalogCacheRecord(key, json.encodeToString(identity), clock()))
                available++
                try {
                    val translated = remote.get("pt/cards/$providerId")
                    val portuguese = translated?.let { parseCard(it, providerId, set.id, imported.number) }
                    identity = identity.copy(portuguese = portuguese ?: identity.portuguese, translationCheckedAt = clock())
                    store.put(CatalogCacheRecord(key, json.encodeToString(identity), clock()))
                    if (portuguese == null) messages += "${imported.setCode} ${imported.number}: português indisponível; inglês mantido offline."
                } catch (error: IOException) {
                    messages += "Tradução temporariamente indisponível; inglês e traduções anteriores preservados. Tente atualizar depois."
                    break
                }
            } catch (error: CancellationException) { throw error
            } catch (error: IOException) {
                if (cached != null) available++
                messages += "Consulta interrompida: ${error.message ?: "falha de conexão"}. Dados já baixados foram preservados."
                break
            } catch (error: IllegalArgumentException) {
                if (cached != null) available++
                messages += "${imported.setCode} ${imported.number}: resposta incompatível; cache anterior preservado."
            }
        }
        progress(unique.size, unique.size)
        // Include previously cached identities even when the network failed partway through.
        available = unique.count { store.get("card:${catalogKey(it)}") != null }
        return CatalogSyncResult(available, unique.size, messages.distinct())
    }

    private suspend fun resolveSet(code: String, refresh: Boolean): CatalogSet? {
        val key = "set:$code"
        if (!refresh) store.get(key)?.let { return json.decodeFromString<CatalogSet>(it.payload) }
        require(Regex("[A-Z0-9-]{1,20}").matches(code))
        val results = remote.get("en/sets?abbreviation.official=eq:$code") ?: return null
        val matches = json.parseToJsonElement(results).jsonArray
        if (matches.size != 1) return null // Never guess among ambiguous printings/sets.
        val id = matches.single().jsonObject.required("id")
        require(Regex("[A-Za-z0-9.-]{1,40}").matches(id))
        val body = remote.get("en/sets/$id") ?: return null
        val root = json.parseToJsonElement(body).jsonObject
        require(root.required("id") == id && root["abbreviation"]?.jsonObject?.get("official")?.jsonPrimitive?.content == code)
        val cards = root.getValue("cards").jsonArray.map { element ->
            val card = element.jsonObject
            catalogNumber(card.required("localId")) to card.required("id").also {
                require(it.startsWith("$id-") && Regex("[A-Za-z0-9.-]{1,80}").matches(it))
            }
        }
        require(cards.map { it.first }.distinct().size == cards.size)
        return CatalogSet(id, code, cards.toMap()).also { store.put(CatalogCacheRecord(key, json.encodeToString(it), clock())) }
    }

    internal fun parseCard(body: String, providerId: String, setId: String, number: String): CardText {
        val root = json.parseToJsonElement(body).jsonObject
        require(root.required("id") == providerId && root["set"]?.jsonObject?.get("id")?.jsonPrimitive?.content == setId &&
            catalogNumber(root.required("localId")) == catalogNumber(number))
        val category = when (root.required("category")) {
            "Pokemon", "Pokémon" -> CardCategory.POKEMON
            "Trainer", "Treinador" -> CardCategory.TRAINER
            "Energy", "Energia" -> CardCategory.ENERGY
            else -> CardCategory.UNKNOWN
        }
        require(category != CardCategory.UNKNOWN)
        val lines = buildList {
            mapOf("stage" to "Estágio", "trainerType" to "Treinador", "energyType" to "Energia", "evolveFrom" to "Evolui de", "suffix" to "Regra", "regulationMark" to "Marca de regulamentação", "effect" to "Efeito", "description" to "Descrição").forEach { (field, label) ->
                (root[field] as? JsonPrimitive)?.contentOrNull?.let { add("$label: $it") }
            }
            listOf("abilities", "attacks", "weaknesses", "resistances").forEach { field ->
                (root[field] as? JsonArray)?.forEach { item ->
                    val obj = item.jsonObject
                    val label = when (field) { "abilities" -> "Habilidade"; "attacks" -> "Ataque"; "weaknesses" -> "Fraqueza"; else -> "Resistência" }
                    val values = listOf("name", "type", "cost", "damage", "value", "effect").mapNotNull { key ->
                        when (val value = obj[key]) {
                            is JsonArray -> "Custo: ${value.joinToString { it.jsonPrimitive.content }}"
                            is JsonPrimitive -> value.contentOrNull?.let { text -> when (key) { "damage" -> "Dano: $text"; else -> text } }
                            else -> null
                        }
                    }
                    add("$label: ${values.joinToString(" · ")}")
                }
            }
            (root["retreat"] as? JsonPrimitive)?.contentOrNull?.let { add("Recuo: $it") }
        }
        // Preserve mechanical fields and unknown fields; discard only known cosmetic/provider metadata.
        // The compiler rejects unknown mechanical fields instead of silently ignoring them.
        val cosmetics = setOf("image", "illustrator", "variants", "variants_detailed", "boosters", "pricing", "updated", "legal", "dexId")
        val mechanics = JsonObject(root.filterKeys { it !in cosmetics }.toMutableMap().also { fields ->
            fields["set"] = JsonObject(mapOf("id" to root.getValue("set").jsonObject.getValue("id")))
        })
        return CardText(root.required("name"), category, root["stage"]?.jsonPrimitive?.contentOrNull, root["hp"]?.jsonPrimitive?.intOrNull, lines,
            rulesJson = mechanics.toString())
    }
    private fun JsonObject.required(key: String): String = getValue(key).jsonPrimitive.content.also { require(it.isNotBlank()) }
}
