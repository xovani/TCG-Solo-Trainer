package br.com.solotrainer.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import br.com.solotrainer.domain.BotMode
import br.com.solotrainer.domain.Difficulty
import br.com.solotrainer.domain.CardLanguage
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.trainerPreferences by preferencesDataStore(name = "trainer_preferences")

data class TrainerPreferences(
    val difficulty: Difficulty = Difficulty.APPRENTICE,
    val mode: BotMode = BotMode.OFFLINE,
    val guidance: Boolean = true,
    val cardLanguage: CardLanguage = CardLanguage.PORTUGUESE,
    val musicEnabled: Boolean = false,
    val musicVolume: Int = 40,
)

class PreferencesRepository(context: Context) {
    private val store = context.applicationContext.trainerPreferences
    private val difficultyKey = stringPreferencesKey("difficulty")
    private val modeKey = stringPreferencesKey("mode")
    private val guidanceKey = booleanPreferencesKey("guidance")
    private val languageKey = stringPreferencesKey("card_language")
    private val musicEnabledKey = booleanPreferencesKey("music_enabled")
    private val musicVolumeKey = intPreferencesKey("music_volume_percent")
    val preferences = store.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { values ->
        TrainerPreferences(
            difficulty = Difficulty.entries.firstOrNull { it.name == values[difficultyKey] } ?: Difficulty.APPRENTICE,
            mode = BotMode.entries.firstOrNull { it.name == values[modeKey] } ?: BotMode.OFFLINE,
            guidance = values[guidanceKey] ?: true,
            cardLanguage = CardLanguage.entries.firstOrNull { it.name == values[languageKey] } ?: CardLanguage.PORTUGUESE,
            musicEnabled = values[musicEnabledKey] ?: false,
            musicVolume = (values[musicVolumeKey] ?: 40).coerceIn(0, 100),
        )
    }

    suspend fun setDifficulty(value: Difficulty) { store.edit { it[difficultyKey] = value.name } }
    suspend fun setMode(value: BotMode) { store.edit { it[modeKey] = value.name } }
    suspend fun setGuidance(value: Boolean) { store.edit { it[guidanceKey] = value } }
    suspend fun setCardLanguage(value: CardLanguage) { store.edit { it[languageKey] = value.name } }
    suspend fun setMusicEnabled(value: Boolean) { store.edit { it[musicEnabledKey] = value } }
    suspend fun setMusicVolume(value: Int) { store.edit { it[musicVolumeKey] = value.coerceIn(0, 100) } }
}
