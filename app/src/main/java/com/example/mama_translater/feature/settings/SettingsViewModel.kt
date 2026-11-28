package com.example.mama_translater.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mama_translater.core.model.TranslationMode
import com.example.mama_translater.data.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.translationMode,
        settingsRepository.autoPlay,
        settingsRepository.speechSpeed
    ) { mode, autoPlay, speed ->
        SettingsUiState(
            translationMode = mode,
            autoPlay = autoPlay,
            speechSpeed = speed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setTranslationMode(mode: TranslationMode) {
        viewModelScope.launch {
            settingsRepository.setTranslationMode(mode)
        }
    }

    fun setAutoPlay(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoPlay(enabled)
        }
    }

    fun setSpeechSpeed(speed: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechSpeed(speed)
        }
    }

    companion object {
        fun provideFactory(settingsRepository: SettingsRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                        return SettingsViewModel(settingsRepository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}
