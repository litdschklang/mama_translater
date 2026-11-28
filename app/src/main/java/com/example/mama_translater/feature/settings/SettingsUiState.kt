package com.example.mama_translater.feature.settings

import com.example.mama_translater.core.model.TranslationMode

data class SettingsUiState(
    val translationMode: TranslationMode = TranslationMode.ONLINE,
    val autoPlay: Boolean = true,
    val speechSpeed: Float = 1.0f
)
