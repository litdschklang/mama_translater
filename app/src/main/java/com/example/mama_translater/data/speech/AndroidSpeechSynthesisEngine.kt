package com.example.mama_translater.data.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.domain.speech.SpeechSynthesisEngine
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

class AndroidSpeechSynthesisEngine(private val context: Context) : SpeechSynthesisEngine {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var initError: Boolean = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
            } else {
                initError = true
            }
        }
    }

    override suspend fun speak(text: String, language: Language) {
        if (initError) return
        
        // Wait for initialization if needed
        while (!isInitialized && !initError) {
            kotlinx.coroutines.delay(100)
        }
        
        if (initError) return

        return suspendCancellableCoroutine { continuation ->
            val locale = if (language == Language.CHINESE) Locale.SIMPLIFIED_CHINESE else Locale.GERMANY
            tts?.language = locale

            val utteranceId = System.currentTimeMillis().toString()
            
            val listener = object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                
                override fun onDone(id: String?) {
                    if (id == utteranceId && continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId && continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId && continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }
            }

            tts?.setOnUtteranceProgressListener(listener)
            
            continuation.invokeOnCancellation {
                tts?.stop()
            }

            val result = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            if (result == TextToSpeech.ERROR && continuation.isActive) {
                continuation.resume(Unit)
            }
        }
    }

    override fun stop() {
        tts?.stop()
    }
}
