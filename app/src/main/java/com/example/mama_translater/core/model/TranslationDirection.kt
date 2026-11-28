package com.example.mama_translater.core.model

enum class TranslationDirection(
    val sourceLanguage: Language,
    val targetLanguage: Language
) {
    CHINESE_TO_GERMAN(Language.CHINESE, Language.GERMAN),
    GERMAN_TO_CHINESE(Language.GERMAN, Language.CHINESE);

    fun reverse(): TranslationDirection = when (this) {
        CHINESE_TO_GERMAN -> GERMAN_TO_CHINESE
        GERMAN_TO_CHINESE -> CHINESE_TO_GERMAN
    }
}
