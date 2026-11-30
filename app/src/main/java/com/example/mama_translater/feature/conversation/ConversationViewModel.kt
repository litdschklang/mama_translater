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
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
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

    init {
        // Collect text size setting and update UI state
        settingsRepository.conversationTextSize
            .onEach { size -> _uiState.update { it.copy(textSize = size) } }
            .launchIn(viewModelScope)
    }

    /**
     * Handles microphone button clicks. Starts listening or gracefully stops.
     */
    fun onMicButtonClick(language: Language) {
        val currentState = _uiState.value
        if (currentState.state == ConversationState.IDLE || currentState.state == ConversationState.ERROR) {
            val targetLang = if (language == Language.CHINESE) Language.GERMAN else Language.CHINESE
            startConversationFlow(language, targetLang)
        } else if (currentState.state == ConversationState.LISTENING && currentState.listeningLanguage == language) {
            stopListeningGracefully()
        }
    }

    private fun stopListeningGracefully() {
        if (_uiState.value.state != ConversationState.LISTENING) return
        
        _uiState.update { it.copy(state = ConversationState.STOPPING, status = "正在整理语音...") }
        listenToSpeechUseCase.stop()
    }

    private fun stopAllOperations() {
        activeJob?.cancel()
        activeJob = null
        listenToSpeechUseCase.cancel()
        speakTextUseCase.stop()
    }

    private fun startConversationFlow(sourceLang: Language, targetLanguage: Language) {
        stopAllOperations()
        activeJob = viewModelScope.launch {
            try {
                // 1. Listening
                _uiState.update { 
                    it.copy(
                        state = ConversationState.LISTENING,
                        listeningLanguage = sourceLang,
                        status = "正在听...",
                        errorMessage = null
                    )
                }

                listenToSpeechUseCase(sourceLang).collect { event ->
                    when (event) {
                        is SpeechRecognitionEvent.EndOfSpeech -> {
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
                                // Preserve other pane text, update own pane
                                if (sourceLang == Language.CHINESE) {
                                    it.copy(chineseText = recognizedText)
                                } else {
                                    it.copy(germanText = recognizedText)
                                }.copy(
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
                if (e is CancellationException) throw e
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
                    if (targetLanguage == Language.GERMAN) {
                        it.copy(germanText = translatedText)
                    } else {
                        it.copy(chineseText = translatedText)
                    }.copy(
                        state = ConversationState.SPEAKING,
                        status = "正在播放...",
                        lastTranslation = translatedText,
                        lastTargetLanguage = targetLanguage
                    )
                }

                val autoPlay = settingsRepository.autoPlay.first()
                if (autoPlay) {
                    try {
                        speakTextUseCase(translatedText, targetLanguage)
                    } catch (e: Exception) {
                        // Ignore TTS error
                    }
                }
                
                _uiState.update { 
                    it.copy(
                        state = ConversationState.IDLE,
                        status = "准备就绪",
                        listeningLanguage = null
                    )
                }
            }
            is AppResult.Error -> {
                handleError(translationResult.error.toUserMessage())
            }
        }
    }

    fun onCancelClick() {
        stopAllOperations()
        _uiState.update { 
            it.copy(
                state = ConversationState.IDLE,
                status = "准备就绪",
                listeningLanguage = null,
                errorMessage = null
            )
        }
    }

    fun onReplayClick(text: String, language: Language) {
        if (text.isEmpty()) return
        
        stopAllOperations()
        activeJob = viewModelScope.launch {
            try {
                val previousStatus = _uiState.value.status
                _uiState.update { it.copy(state = ConversationState.SPEAKING, status = "正在重播...") }
                speakTextUseCase(text, language)
                _uiState.update { it.copy(state = ConversationState.IDLE, status = previousStatus) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                handleError("重播失败")
            }
        }
    }

    fun updateTextSize(size: Int) {
        viewModelScope.launch {
            settingsRepository.setConversationTextSize(size)
        }
    }

    private fun handleError(message: String) {
        _uiState.update { 
            it.copy(
                state = ConversationState.ERROR,
                status = "发生错误",
                errorMessage = message,
                listeningLanguage = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopAllOperations()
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
