package com.example.mama_translater.domain.speech

import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import kotlinx.coroutines.flow.Flow

class ListenToSpeechUseCase(private val engine: SpeechRecognitionEngine) {
    operator fun invoke(language: Language): Flow<AppResult<SpeechRecognitionResult>> {
        return engine.startListening(language)
    }

    fun stop() = engine.stopListening()
}

class SpeakTextUseCase(private val engine: SpeechSynthesisEngine) {
    operator fun invoke(text: String, language: Language) {
        engine.speak(text, language)
    }

    fun stop() = engine.stop()
}
