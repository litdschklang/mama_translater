package com.example.mama_translater.domain.conversation

import com.example.mama_translater.domain.speech.ListenToSpeechUseCase
import com.example.mama_translater.domain.speech.SpeakTextUseCase
import com.example.mama_translater.domain.translation.TranslateTextUseCase

/**
 * Lightweight orchestration layer for coordinating speech, translation, and synthesis.
 * Implementation will be added in a later phase.
 */
class ConversationUseCase(
    private val listenToSpeechUseCase: ListenToSpeechUseCase,
    private val translateTextUseCase: TranslateTextUseCase,
    private val speakTextUseCase: SpeakTextUseCase
) {
    // Placeholder for coordination logic
}
