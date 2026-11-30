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

data class ConversationUiState(
    val state: ConversationState = ConversationState.IDLE,
    val listeningLanguage: Language? = null,
    val status: String = "点击话筒开始说话",
    // Text to display in the German (Top) pane
    val germanText: String = "",
    // Text to display in the Chinese (Bottom) pane
    val chineseText: String = "",
    // Current turn info
    val lastTranslation: String = "",
    val lastTargetLanguage: Language? = null,
    val textSize: Int = SettingsRepository.DEFAULT_TEXT_SIZE,
    val errorMessage: String? = null
)
