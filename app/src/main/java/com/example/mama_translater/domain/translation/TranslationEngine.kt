package com.example.mama_translater.domain.translation

import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.TranslationResult

interface TranslationEngine {
    suspend fun translate(
        text: String,
        sourceLanguage: Language,
        targetLanguage: Language
    ): AppResult<TranslationResult>
}
