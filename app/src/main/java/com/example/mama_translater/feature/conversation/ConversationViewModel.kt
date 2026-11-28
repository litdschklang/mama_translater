package com.example.mama_translater.feature.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.mama_translater.core.model.TranslationDirection
import com.example.mama_translater.domain.conversation.ConversationUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ConversationViewModel(
    private val direction: TranslationDirection,
    private val conversationUseCase: ConversationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationUiState(direction = direction))
    val uiState: StateFlow<ConversationUiState> = _uiState.asStateFlow()

    fun onMicrophoneClick() {
        _uiState.update { it.copy(status = "功能开发中，暂不可用") }
    }

    fun onReplayClick() {
        // No-op for now
    }

    companion object {
        fun provideFactory(
            direction: TranslationDirection,
            conversationUseCase: ConversationUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ConversationViewModel::class.java)) {
                    return ConversationViewModel(direction, conversationUseCase) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
