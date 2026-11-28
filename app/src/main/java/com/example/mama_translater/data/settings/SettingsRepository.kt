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

/**
 * Robust repository for managing app settings using DataStore Preferences.
 * Ensures that invalid stored values or errors result in safe defaults.
 */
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

    /**
     * Safely reads the translation mode. Invalid or unknown values fall back to [DEFAULT_MODE].
     */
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

    /**
     * Reads auto-play setting, defaults to true.
     */
    val autoPlay: Flow<Boolean> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            preferences[Keys.AUTO_PLAY] ?: true
        }

    /**
     * Reads speech speed and ensures it stays within [MIN_SPEED, MAX_SPEED].
     */
    val speechSpeed: Flow<Float> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val speed = preferences[Keys.SPEECH_SPEED] ?: DEFAULT_SPEED
            clamp(speed)
        }

    suspend fun setTranslationMode(mode: TranslationMode) {
        context.dataStore.edit { settings ->
            settings[Keys.TRANSLATION_MODE] = mode.name
        }
    }

    suspend fun setAutoPlay(enabled: Boolean) {
        context.dataStore.edit { settings ->
            settings[Keys.AUTO_PLAY] = enabled
        }
    }

    suspend fun setSpeechSpeed(speed: Float) {
        val validatedSpeed = clamp(speed)
        context.dataStore.edit { settings ->
            settings[Keys.SPEECH_SPEED] = validatedSpeed
        }
    }

    private fun clamp(value: Float): Float {
        return if (value < MIN_SPEED) MIN_SPEED 
        else if (value > MAX_SPEED) MAX_SPEED 
        else value
    }
}
