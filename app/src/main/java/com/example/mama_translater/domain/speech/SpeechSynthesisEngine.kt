package com.example.mama_translater.domain.speech

import com.example.mama_translater.core.model.Language

interface SpeechSynthesisEngine {
    /**
     * Synthesizes text to speech. Suspends until speaking is finished.
     */
    suspend fun speak(text: String, language: Language)
    
    /**
     * Stops any current playback.
     */
    fun stop()
}
