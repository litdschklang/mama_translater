package com.example.mama_translater.core.model

data class SpeechRecognitionResult(
    val recognizedText: String,
    val language: Language,
    val confidence: Float? = null
)
