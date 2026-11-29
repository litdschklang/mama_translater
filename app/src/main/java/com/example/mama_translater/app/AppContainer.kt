package com.example.mama_translater.app

import android.content.Context
import com.example.mama_translater.data.settings.SettingsRepository
import com.example.mama_translater.data.speech.AndroidSpeechRecognitionEngine
import com.example.mama_translater.data.speech.AndroidSpeechSynthesisEngine
import com.example.mama_translater.data.translation.OnlineTranslationEngine
import com.example.mama_translater.data.translation.PlaceholderOfflineTranslationEngine
import com.example.mama_translater.domain.conversation.ConversationUseCase
import com.example.mama_translater.domain.speech.ListenToSpeechUseCase
import com.example.mama_translater.domain.speech.SpeakTextUseCase
import com.example.mama_translater.domain.translation.TranslateTextUseCase

/**
 * Manual Dependency Injection container.
 */
class AppContainer(private val context: Context) {

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(context)
    }

    private val onlineTranslationEngine = OnlineTranslationEngine()
    private val offlineTranslationEngine = PlaceholderOfflineTranslationEngine()

    val translateTextUseCase = TranslateTextUseCase(
        onlineEngine = onlineTranslationEngine,
        offlineEngine = offlineTranslationEngine
    )

    private val speechRecognitionEngine = AndroidSpeechRecognitionEngine(context)
    private val speechSynthesisEngine = AndroidSpeechSynthesisEngine(context)

    val listenToSpeechUseCase = ListenToSpeechUseCase(speechRecognitionEngine)
    val speakTextUseCase = SpeakTextUseCase(speechSynthesisEngine)

    val conversationUseCase = ConversationUseCase(
        listenToSpeechUseCase = listenToSpeechUseCase,
        translateTextUseCase = translateTextUseCase,
        speakTextUseCase = speakTextUseCase
    )
}
