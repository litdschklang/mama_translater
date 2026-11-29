package com.example.mama_translater.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.mama_translater.core.model.TranslationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val TRANSLATION_MODE = stringPreferencesKey("translation_mode")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
    }

    companion object {
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2.0f
        const val DEFAULT_SPEED = 1.0f
        val DEFAULT_MODE = TranslationMode.ONLINE
    }

    val translationMode: Flow<TranslationMode> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val modeName = preferences[Keys.TRANSLATION_MODE]
            if (modeName == null) {
                DEFAULT_MODE
            } else {
                try {
                    TranslationMode.valueOf(modeName)
                } catch (e: IllegalArgumentException) {
                    DEFAULT_MODE
                }
            }
        }

    val autoPlay: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[Keys.AUTO_PLAY] ?: true
        }

    val speechSpeed: Flow<Float> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val speed = preferences[Keys.SPEECH_SPEED] ?: DEFAULT_SPEED
            if (speed < MIN_SPEED) MIN_SPEED else if (speed > MAX_SPEED) MAX_SPEED else speed
        }

    suspend fun setTranslationMode(mode: TranslationMode) {
        context.dataStore.edit { preferences ->
            preferences[Keys.TRANSLATION_MODE] = mode.name
        }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[Keys.AUTO_PLAY] = enabled
        }
    }

    suspend fun setSpeechSpeed(speed: Float) {
        val validatedSpeed = if (speed < MIN_SPEED) MIN_SPEED else if (speed > MAX_SPEED) MAX_SPEED else speed
        context.dataStore.edit { preferences ->
            preferences[Keys.SPEECH_SPEED] = validatedSpeed
        }
    }
}
