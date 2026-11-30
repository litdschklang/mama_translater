package com.example.mama_translater.data.speech

import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.domain.speech.SpeechRecognitionEngine
import com.example.mama_translater.domain.speech.SpeechRecognitionEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * A no-op implementation of [SpeechRecognitionEngine].
 */
class PlaceholderSpeechRecognitionEngine : SpeechRecognitionEngine {
    override fun startListening(language: Language): Flow<SpeechRecognitionEvent> {
        return flowOf(SpeechRecognitionEvent.Error(AppResult.Error(AppError.SpeechRecognitionUnavailable)))
    }

    override fun stopListening() {
        // No-op
    }

    override fun cancelListening() {
        // No-op
    }
}
