package com.example.mama_translater.data.speech

import com.example.mama_translater.core.model.Language
import com.example.mama_translater.domain.speech.SpeechSynthesisEngine

/**
 * A no-op implementation of [SpeechSynthesisEngine] for use in tests or as a default.
 */
class PlaceholderSpeechSynthesisEngine : SpeechSynthesisEngine {
    override suspend fun speak(text: String, language: Language) {
        // No-op placeholder
    }

    override fun stop() {
        // No-op
    }
}
