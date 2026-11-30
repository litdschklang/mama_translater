package com.example.mama_translater.domain.speech

import com.example.mama_translater.core.model.Language
import kotlinx.coroutines.flow.Flow

class ListenToSpeechUseCase(private val engine: SpeechRecognitionEngine) {
    operator fun invoke(language: Language): Flow<SpeechRecognitionEvent> {
        return engine.startListening(language)
    }

    /**
     * Gracefully stops listening and requests final results for speech captured so far.
     */
    fun stop() = engine.stopListening()

    /**
     * Aborts the current listening session immediately.
     */
    fun cancel() = engine.cancelListening()
}

class SpeakTextUseCase(private val engine: SpeechSynthesisEngine) {
    suspend operator fun invoke(text: String, language: Language) {
        engine.speak(text, language)
    }

    fun stop() = engine.stop()
}
