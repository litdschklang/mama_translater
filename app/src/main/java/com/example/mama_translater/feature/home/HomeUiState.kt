package com.example.mama_translater.feature.home

import com.example.mama_translater.core.model.TranslationMode

data class HomeUiState(
    val translationMode: TranslationMode = TranslationMode.ONLINE,
    val isLoading: Boolean = false
)
