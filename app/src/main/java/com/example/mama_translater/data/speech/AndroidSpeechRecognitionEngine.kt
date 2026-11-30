package com.example.mama_translater.data.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import com.example.mama_translater.domain.speech.SpeechRecognitionEngine
import com.example.mama_translater.domain.speech.SpeechRecognitionEvent
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidSpeechRecognitionEngine(private val context: Context) : SpeechRecognitionEngine {

    private var speechRecognizer: SpeechRecognizer? = null

    override fun startListening(language: Language): Flow<SpeechRecognitionEvent> = callbackFlow {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            trySend(SpeechRecognitionEvent.Error(AppResult.Error(AppError.SpeechRecognitionUnavailable)))
            close()
            return@callbackFlow
        }

        // Initialize recognizer
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                trySend(SpeechRecognitionEvent.EndOfSpeech)
            }

            override fun onError(error: Int) {
                val appError = when (error) {
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> AppError.NetworkUnavailable
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> AppError.PermissionDenied
                    SpeechRecognizer.ERROR_NO_MATCH -> AppError.Unknown("未识别到语音")
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> AppError.Unknown("未听到声音")
                    else -> AppError.Unknown("识别错误: $error")
                }
                trySend(SpeechRecognitionEvent.Error(AppResult.Error(appError)))
                close()
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotEmpty()) {
                    trySend(SpeechRecognitionEvent.Success(SpeechRecognitionResult(text, language)))
                } else {
                    trySend(SpeechRecognitionEvent.Error(AppResult.Error(AppError.Unknown("未识别到内容"))))
                }
                close()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }

        recognizer.setRecognitionListener(listener)
        recognizer.startListening(intent)

        awaitClose {
            recognizer.cancel()
            recognizer.destroy()
            if (speechRecognizer == recognizer) {
                speechRecognizer = null
            }
        }
    }

    override fun stopListening() {
        speechRecognizer?.stopListening()
    }

    override fun cancelListening() {
        speechRecognizer?.cancel()
    }
}
