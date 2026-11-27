package br.com.solotrainer.data

import android.content.Context
import androidx.room.withTransaction
import br.com.solotrainer.domain.*
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Additive first installation, preserving exact existing lists, user edits, deletions and sessions. */
object DeckLibraryInstaller {
    private val json = Json { ignoreUnknownKeys = true }
    /** A newly added manifest entry automatically reaches upgrades, without resetting old markers. */
    fun markerFor(manifest: String): String = "bundle:standard-decks:" + MessageDigest.getInstance("SHA-256")
        .digest(manifest.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    suspend fun install(context: Context, db: TrainerDatabase) = withContext(Dispatchers.IO) {
        val manifest = context.assets.open(DeckLibrary.MANIFEST).bufferedReader().use { it.readText() }
        val marker = markerFor(manifest)
        if (db.catalogDao().get(marker) != null) return@withContext
        val contents = DeckLibrary.load { path -> context.assets.open(path).bufferedReader().use { it.readText() } }
        val now = System.currentTimeMillis()
        db.withTransaction {
            if (db.catalogDao().get(marker) == null) {
                contents.references.forEach { ref ->
                    val key = "card:${catalogKey(ref.id)}"
                    if (db.catalogDao().get(key) == null) db.catalogDao().put(CatalogCacheRecord(key, json.encodeToString(ref), now))
                }
                val existing = LocalTrainerRepository(db.dao()).decks.first().toMutableList()
                contents.manifest.decks.zip(contents.decks).forEach { (preset, deck) ->
                    // Rocket's existing marker also preserves deletions from versions 0.15.0/0.15.1.
                    if (db.catalogDao().get(preset.marker) == null) {
                        if (existing.none { it.id == deck.id || DeckLibrary.fingerprint(it) == DeckLibrary.fingerprint(deck) }) {
                            db.dao().putDeck(DeckRecord(deck.id, json.encodeToString(deck)))
                            existing += deck
                        }
                        db.catalogDao().put(CatalogCacheRecord(preset.marker, "installed", now))
                    }
                }
                db.catalogDao().put(CatalogCacheRecord(marker, "installed", now))
            }
        }
    }
}
