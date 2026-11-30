package com.example.mama_translater.domain.speech

import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import kotlinx.coroutines.flow.Flow

sealed class SpeechRecognitionEvent {
    /**
     * User has finished speaking and the engine is now processing.
     */
    data object EndOfSpeech : SpeechRecognitionEvent()
    
    /**
     * Final recognition result.
     */
    data class Success(val result: SpeechRecognitionResult) : SpeechRecognitionEvent()
    
    /**
     * An error occurred during recognition.
     */
    data class Error(val result: AppResult.Error) : SpeechRecognitionEvent()
}

interface SpeechRecognitionEngine {
    /**
     * Starts listening to speech in the specified language.
     * Emits events as they occur.
     */
    fun startListening(language: Language): Flow<SpeechRecognitionEvent>
    
    /**
     * Requests the speech recognizer to stop capturing audio and process what has been heard.
     */
    fun stopListening()

    /**
     * Aborts the current recognition session immediately.
     */
    fun cancelListening()
}
