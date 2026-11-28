package com.example.mama_translater.data.speech

import com.example.mama_translater.core.model.Language
import com.example.mama_translater.domain.speech.SpeechSynthesisEngine

class PlaceholderSpeechSynthesisEngine : SpeechSynthesisEngine {
    override fun speak(text: String, language: Language) {
        // No-op
    }

    override fun stop() {
        // No-op
    }
}
