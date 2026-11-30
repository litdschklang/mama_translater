package com.example.mama_translater.feature.conversation

import com.example.mama_translater.core.model.Language

enum class ConversationState {
    IDLE,
    LISTENING,
    STOPPING,     // Graceful stop, waiting for results
    RECOGNIZING,  // Engine is processing speech
    TRANSLATING,  // Text is being translated
    SPEAKING,     // Translation is being spoken
    ERROR
}

data class ConversationUiState(
    val state: ConversationState = ConversationState.IDLE,
    val listeningLanguage: Language? = null,
    val status: String = "点击话筒开始说话",
    // German text to display in the German pane (original or translation)
    val germanText: String = "",
    // Chinese text to display in the Chinese pane (original or translation)
    val chineseText: String = "",
    // Last successfully translated text and its language for replay
    val lastTranslation: String = "",
    val lastTargetLanguage: Language? = null,
    val errorMessage: String? = null
)
