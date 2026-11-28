package com.example.mama_translater.domain.translation

import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.TranslationResult

class TranslateTextUseCase(
    private val onlineEngine: TranslationEngine,
    private val offlineEngine: TranslationEngine
) {
    suspend operator fun invoke(
        text: String,
        sourceLanguage: Language,
        targetLanguage: Language,
        isOffline: Boolean
    ): AppResult<TranslationResult> {
        val engine = if (isOffline) offlineEngine else onlineEngine
        return engine.translate(text, sourceLanguage, targetLanguage)
    }
}
