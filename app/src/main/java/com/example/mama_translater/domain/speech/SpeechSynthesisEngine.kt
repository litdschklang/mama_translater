package com.example.mama_translater.domain.speech

import com.example.mama_translater.core.model.Language

interface SpeechSynthesisEngine {
    fun speak(text: String, language: Language)
    fun stop()
}
