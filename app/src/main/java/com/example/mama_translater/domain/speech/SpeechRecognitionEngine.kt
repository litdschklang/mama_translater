package com.example.mama_translater.domain.speech

import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import kotlinx.coroutines.flow.Flow

interface SpeechRecognitionEngine {
    fun startListening(language: Language): Flow<AppResult<SpeechRecognitionResult>>
    fun stopListening()
}
