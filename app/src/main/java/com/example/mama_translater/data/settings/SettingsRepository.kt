package com.example.mama_translater.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.mama_translater.core.model.TranslationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val TRANSLATION_MODE = stringPreferencesKey("translation_mode")
        val AUTO_PLAY = booleanPreferencesKey("auto_play")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
    }

    val translationMode: Flow<TranslationMode> = context.dataStore.data.map { preferences ->
        val modeName = preferences[Keys.TRANSLATION_MODE] ?: TranslationMode.ONLINE.name
        TranslationMode.valueOf(modeName)
    }

    val autoPlay: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[Keys.AUTO_PLAY] ?: true
    }

    val speechSpeed: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[Keys.SPEECH_SPEED] ?: 1.0f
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
        context.dataStore.edit { preferences ->
            preferences[Keys.SPEECH_SPEED] = speed
        }
    }
}
