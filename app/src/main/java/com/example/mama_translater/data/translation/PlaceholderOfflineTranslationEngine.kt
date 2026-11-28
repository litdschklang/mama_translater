package com.example.mama_translater.data.translation

import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.TranslationResult
import com.example.mama_translater.domain.translation.TranslationEngine

class PlaceholderOfflineTranslationEngine : TranslationEngine {
    override suspend fun translate(
        text: String,
        sourceLanguage: Language,
        targetLanguage: Language
    ): AppResult<TranslationResult> {
        return AppResult.Error(AppError.OfflineModelUnavailable)
    }
}
