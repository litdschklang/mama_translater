package com.example.mama_translater.feature.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.TranslationMode
import com.example.mama_translater.data.history.HistoryRepository
import com.example.mama_translater.data.settings.SettingsRepository
import com.example.mama_translater.domain.speech.ListenToSpeechUseCase
import com.example.mama_translater.domain.speech.SpeakTextUseCase
import com.example.mama_translater.domain.speech.SpeechRecognitionEvent
import com.example.mama_translater.domain.translation.TranslateTextUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ConversationViewModel(
    private val settingsRepository: SettingsRepository,
    private val historyRepository: HistoryRepository,
    private val listenToSpeechUseCase: ListenToSpeechUseCase,
    private val translateTextUseCase: TranslateTextUseCase,
    private val speakTextUseCase: SpeakTextUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationUiState())
    val uiState: StateFlow<ConversationUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var activeSessionId: String? = null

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
        if (currentState.state == ConversationState.LISTENING && currentState.listeningLanguage == language) {
            stopListeningGracefully()
        } else {
            val targetLang = if (language == Language.CHINESE) Language.GERMAN else Language.CHINESE
            startConversationFlow(language, targetLang)
        }
    }

    private fun stopListeningGracefully() {
        if (_uiState.value.state != ConversationState.LISTENING) return
        
        _uiState.update { it.copy(state = ConversationState.STOPPING) }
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
                        currentSourceLanguage = sourceLang,
                        currentRecognizedText = "",
                        errorMessage = null
                    )
                }

                listenToSpeechUseCase(sourceLang).collect { event ->
                    if (!currentCoroutineContext().isActive) return@collect

                    when (event) {
                        is SpeechRecognitionEvent.EndOfSpeech -> {
                            _uiState.update { 
                                it.copy(state = ConversationState.RECOGNIZING)
                            }
                        }
                        is SpeechRecognitionEvent.Success -> {
                            val recognizedText = event.result.recognizedText
                            _uiState.update { 
                                it.copy(
                                    state = ConversationState.TRANSLATING,
                                    currentRecognizedText = recognizedText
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

        if (!currentCoroutineContext().isActive || activeJob?.isActive != true) return

        when (translationResult) {
            is AppResult.Success -> {
                val translatedText = translationResult.data.translatedText
                
                // Persistence: Save turn and potentially update/create session
                val sessionId = historyRepository.saveTurn(
                    sessionId = activeSessionId,
                    sourceLang = sourceLang,
                    sourceText = text,
                    translatedText = translatedText
                )
                activeSessionId = sessionId

                val newTurn = ConversationTurn(
                    id = System.nanoTime().toString(),
                    sourceLanguage = sourceLang,
                    sourceText = text,
                    translatedText = translatedText
                )

                _uiState.update { 
                    it.copy(
                        state = ConversationState.SPEAKING,
                        history = it.history + newTurn,
                        currentRecognizedText = "",
                        currentSourceLanguage = null
                    )
                }

                val autoPlay = settingsRepository.autoPlay.first()
                if (autoPlay) {
                    try {
                        speakTextUseCase(translatedText, targetLanguage)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                    }
                }
                
                _uiState.update { 
                    it.copy(
                        state = ConversationState.IDLE,
                        listeningLanguage = null
                    )
                }
            }
            is AppResult.Error -> {
                handleError(translationResult.error.toUserMessage())
            }
        }
    }

    /**
     * Explicitly starts a new conversation session.
     */
    fun onNewConversationClick() {
        stopAllOperations()
        activeSessionId = null
        _uiState.update { 
            it.copy(
                state = ConversationState.IDLE,
                listeningLanguage = null,
                history = emptyList(),
                currentRecognizedText = "",
                currentSourceLanguage = null,
                errorMessage = null
            )
        }
    }

    fun onCancelClick() {
        stopAllOperations()
        _uiState.update { 
            it.copy(
                state = ConversationState.IDLE,
                listeningLanguage = null,
                errorMessage = null,
                currentRecognizedText = "",
                currentSourceLanguage = null
            )
        }
    }

    fun onReplayClick(text: String, language: Language) {
        if (text.isEmpty()) return
        
        stopAllOperations()
        activeJob = viewModelScope.launch {
            try {
                _uiState.update { it.copy(state = ConversationState.SPEAKING) }
                speakTextUseCase(text, language)
                _uiState.update { it.copy(state = ConversationState.IDLE) }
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
                errorMessage = message,
                listeningLanguage = null,
                currentRecognizedText = "",
                currentSourceLanguage = null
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
            historyRepository: HistoryRepository,
            listenToSpeechUseCase: ListenToSpeechUseCase,
            translateTextUseCase: TranslateTextUseCase,
            speakTextUseCase: SpeakTextUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ConversationViewModel::class.java)) {
                    return ConversationViewModel(
                        settingsRepository,
                        historyRepository,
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
