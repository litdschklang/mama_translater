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
import kotlin.math.roundToInt

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * Robust repository for managing app settings using DataStore.
 * Ensures data consistency and provides safe defaults.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val TRANSLATION_MODE = stringPreferencesKey("translation_mode")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val CONVERSATION_TEXT_SIZE = intPreferencesKey("conversation_text_size")
    }

    companion object {
        const val MIN_SPEED = 0.5f
        const val MAX_SPEED = 2.0f
        const val DEFAULT_SPEED = 1.0f
        val DEFAULT_MODE = TranslationMode.ONLINE

        const val MIN_TEXT_SIZE = 20
        const val MAX_TEXT_SIZE = 48
        const val DEFAULT_TEXT_SIZE = 28
        const val TEXT_SIZE_STEP = 2

        /**
         * Normalizes a text size to the nearest valid step of [TEXT_SIZE_STEP].
         * Enforces bounds and strictly follows quantized steps (e.g., 20, 22, 24...).
         */
        fun normalizeTextSize(size: Float): Int {
            // Quantize to steps of 2 starting from the minimum size
            val steps = ((size - MIN_TEXT_SIZE) / TEXT_SIZE_STEP).roundToInt()
            val stepped = MIN_TEXT_SIZE + (steps * TEXT_SIZE_STEP)
            // Clamp to specified bounds
            return stepped.coerceIn(MIN_TEXT_SIZE, MAX_TEXT_SIZE)
        }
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

    val conversationTextSize: Flow<Int> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            val size = preferences[Keys.CONVERSATION_TEXT_SIZE] ?: DEFAULT_TEXT_SIZE
            normalizeTextSize(size.toFloat())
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

    suspend fun setConversationTextSize(size: Int) {
        val validatedSize = normalizeTextSize(size.toFloat())
        context.dataStore.edit { preferences ->
            preferences[Keys.CONVERSATION_TEXT_SIZE] = validatedSize
        }
    }
}
