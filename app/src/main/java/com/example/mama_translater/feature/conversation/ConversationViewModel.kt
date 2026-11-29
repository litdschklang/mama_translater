package com.example.mama_translater.feature.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.TranslationMode
import com.example.mama_translater.data.settings.SettingsRepository
import com.example.mama_translater.domain.speech.ListenToSpeechUseCase
import com.example.mama_translater.domain.speech.SpeakTextUseCase
import com.example.mama_translater.domain.speech.SpeechRecognitionEvent
import com.example.mama_translater.domain.translation.TranslateTextUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ConversationViewModel(
    private val settingsRepository: SettingsRepository,
    private val listenToSpeechUseCase: ListenToSpeechUseCase,
    private val translateTextUseCase: TranslateTextUseCase,
    private val speakTextUseCase: SpeakTextUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationUiState())
    val uiState: StateFlow<ConversationUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun onChineseMicClick() {
        startConversationFlow(Language.CHINESE, Language.GERMAN)
    }

    fun onGermanMicClick() {
        startConversationFlow(Language.GERMAN, Language.CHINESE)
    }

    private fun startConversationFlow(sourceLang: Language, targetLanguage: Language) {
        // Prevent starting if already busy, but allow if in IDLE or ERROR state
        if (_uiState.value.state != ConversationState.IDLE && _uiState.value.state != ConversationState.ERROR) return

        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            try {
                // 1. Listening
                _uiState.update { 
                    it.copy(
                        state = ConversationState.LISTENING,
                        listeningLanguage = sourceLang,
                        status = "正在听 ${sourceLang.displayName}...",
                        sourceText = "",
                        translatedText = "",
                        sourceLanguage = sourceLang,
                        targetLanguage = targetLanguage,
                        errorMessage = null
                    )
                }

                listenToSpeechUseCase(sourceLang).collect { event ->
                    when (event) {
                        is SpeechRecognitionEvent.EndOfSpeech -> {
                            // 2. Recognizing (Processing speech)
                            _uiState.update { 
                                it.copy(
                                    state = ConversationState.RECOGNIZING,
                                    status = "正在识别..."
                                )
                            }
                        }
                        is SpeechRecognitionEvent.Success -> {
                            val recognizedText = event.result.recognizedText
                            _uiState.update { 
                                it.copy(
                                    sourceText = recognizedText,
                                    status = "正在翻译...",
                                    state = ConversationState.TRANSLATING
                                )
                            }
                            
                            performTranslation(recognizedText, sourceLang, targetLanguage)
                        }
                        is SpeechRecognitionEvent.Error -> {
                            handleError(event.result.error.toUserMessage())
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) {
                    // Normal cancellation, do not handle as error
                    throw e
                }
                handleError("发生意外错误: ${e.localizedMessage ?: "未知错误"}")
            }
        }
    }

    private suspend fun performTranslation(text: String, sourceLang: Language, targetLanguage: Language) {
        val mode = settingsRepository.translationMode.first()
        val isOffline = mode == TranslationMode.OFFLINE
        
        val translationResult = translateTextUseCase(
            text = text,
            sourceLanguage = sourceLang,
            targetLanguage = targetLanguage,
            isOffline = isOffline
        )

        when (translationResult) {
            is AppResult.Success -> {
                val translatedText = translationResult.data.translatedText
                _uiState.update { 
                    it.copy(
                        state = ConversationState.SPEAKING,
                        status = "正在播放...",
                        translatedText = translatedText
                    )
                }

                // 4. Speaking
                val autoPlay = settingsRepository.autoPlay.first()
                if (autoPlay) {
                    speakTextUseCase(translatedText, targetLanguage)
                }
                
                // 5. Back to Idle
                _uiState.update { 
                    it.copy(
                        state = ConversationState.IDLE,
                        status = "点击话筒开始说话",
                        listeningLanguage = null
                    )
                }
            }
            is AppResult.Error -> {
                handleError(translationResult.error.toUserMessage())
            }
        }
    }

    fun onStopClick() {
        activeJob?.cancel()
        activeJob = null
        listenToSpeechUseCase.stop()
        speakTextUseCase.stop()
        _uiState.update { 
            it.copy(
                state = ConversationState.IDLE,
                status = "已停止",
                listeningLanguage = null
            )
        }
    }

    fun onReplayClick() {
        val state = _uiState.value
        if (state.translatedText.isNotEmpty() && state.targetLanguage != null) {
            activeJob?.cancel()
            activeJob = viewModelScope.launch {
                try {
                    _uiState.update { it.copy(state = ConversationState.SPEAKING, status = "正在重播...") }
                    speakTextUseCase(state.translatedText, state.targetLanguage)
                    _uiState.update { it.copy(state = ConversationState.IDLE, status = "点击话筒开始说话") }
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    handleError("重播失败")
                }
            }
        }
    }

    private fun handleError(message: String) {
        _uiState.update { 
            it.copy(
                state = ConversationState.ERROR,
                status = "错误",
                errorMessage = message,
                listeningLanguage = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        // No need to cancel activeJob here as viewModelScope will handle child jobs,
        // but we should still stop engines.
        listenToSpeechUseCase.stop()
        speakTextUseCase.stop()
    }

    companion object {
        fun provideFactory(
            settingsRepository: SettingsRepository,
            listenToSpeechUseCase: ListenToSpeechUseCase,
            translateTextUseCase: TranslateTextUseCase,
            speakTextUseCase: SpeakTextUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ConversationViewModel::class.java)) {
                    return ConversationViewModel(
                        settingsRepository,
                        listenToSpeechUseCase,
                        translateTextUseCase,
                        speakTextUseCase
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
