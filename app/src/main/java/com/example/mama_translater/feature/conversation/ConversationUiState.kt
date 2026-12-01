package com.example.mama_translater.feature.conversation

import com.example.mama_translater.core.model.Language
import com.example.mama_translater.data.settings.SettingsRepository

enum class ConversationState {
    IDLE,
    LISTENING,
    STOPPING,     // Graceful stop triggered, waiting for final recognition
    RECOGNIZING,  // Engine is processing speech data
    TRANSLATING,  // Fetching translation
    SPEAKING,     // Playing TTS
    ERROR
}

data class ConversationTurn(
    val id: String,
    val sourceLanguage: Language,
    val sourceText: String,
    val translatedText: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ConversationUiState(
    val state: ConversationState = ConversationState.IDLE,
    val listeningLanguage: Language? = null,
    val history: List<ConversationTurn> = emptyList(),
    // Intermediate recognized text for the current active turn
    val currentRecognizedText: String = "",
    val currentSourceLanguage: Language? = null,

    val textSize: Int = SettingsRepository.DEFAULT_TEXT_SIZE,
    val errorMessage: String? = null
)
