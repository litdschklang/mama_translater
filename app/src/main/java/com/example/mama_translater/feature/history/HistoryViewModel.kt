package com.example.mama_translater.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.data.history.HistoryRepository
import com.example.mama_translater.domain.speech.SpeakTextUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = repository.allSessions
        .map { HistoryUiState(sessions = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HistoryUiState(isLoading = true)
        )

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }

    companion object {
        fun provideFactory(repository: HistoryRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HistoryViewModel(repository) as T
            }
        }
    }
}

class HistoryDetailViewModel(
    private val repository: HistoryRepository,
    private val speakTextUseCase: SpeakTextUseCase,
    private val sessionId: String
) : ViewModel() {

    val uiState: StateFlow<HistoryDetailUiState> = repository.getTurnsForSession(sessionId)
        .map { HistoryDetailUiState(turns = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HistoryDetailUiState(isLoading = true)
        )

    fun onReplayClick(text: String, language: Language) {
        viewModelScope.launch {
            try {
                speakTextUseCase(text, language)
            } catch (e: Exception) {
                // Ignore TTS errors in history detail
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: HistoryRepository, 
            speakTextUseCase: SpeakTextUseCase,
            sessionId: String
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HistoryDetailViewModel(repository, speakTextUseCase, sessionId) as T
            }
        }
    }
}
