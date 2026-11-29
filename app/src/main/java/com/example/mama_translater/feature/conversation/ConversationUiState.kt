package com.example.mama_translater.feature.conversation

import com.example.mama_translater.core.model.Language

enum class ConversationState {
    IDLE,
    LISTENING,
    RECOGNIZING,
    TRANSLATING,
    SPEAKING,
    ERROR
}

data class ConversationUiState(
    val state: ConversationState = ConversationState.IDLE,
    val listeningLanguage: Language? = null,
    val status: String = "点击话筒开始说话",
    val sourceText: String = "",
    val translatedText: String = "",
    val sourceLanguage: Language? = null,
    val targetLanguage: Language? = null,
    val errorMessage: String? = null
)
