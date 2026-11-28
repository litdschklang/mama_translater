package com.example.mama_translater.feature.conversation

import com.example.mama_translater.core.model.TranslationDirection

data class ConversationUiState(
    val direction: TranslationDirection,
    val status: String = "点击话筒开始说话",
    val sourceText: String = "",
    val translatedText: String = "",
    val isRecording: Boolean = false,
    val isTranslating: Boolean = false,
    val errorMessage: String? = null
)
