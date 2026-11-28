package com.example.mama_translater.data.speech

import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import com.example.mama_translater.domain.speech.SpeechRecognitionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class PlaceholderSpeechRecognitionEngine : SpeechRecognitionEngine {
    override fun startListening(language: Language): Flow<AppResult<SpeechRecognitionResult>> {
        return flowOf(AppResult.Error(AppError.SpeechRecognitionUnavailable))
    }

    override fun stopListening() {
        // No-op
    }
}
