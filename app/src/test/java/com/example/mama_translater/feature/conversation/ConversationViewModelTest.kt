package com.example.mama_translater.feature.conversation

import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import com.example.mama_translater.core.model.TranslationMode
import com.example.mama_translater.core.model.TranslationResult
import com.example.mama_translater.data.settings.SettingsRepository
import com.example.mama_translater.domain.speech.ListenToSpeechUseCase
import com.example.mama_translater.domain.speech.SpeechRecognitionEngine
import com.example.mama_translater.domain.speech.SpeechRecognitionEvent
import com.example.mama_translater.domain.speech.SpeechSynthesisEngine
import com.example.mama_translater.domain.speech.SpeakTextUseCase
import com.example.mama_translater.domain.translation.TranslateTextUseCase
import com.example.mama_translater.domain.translation.TranslationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.clearInvocations
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.atLeastOnce
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var viewModel: ConversationViewModel
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var speechRecognitionEngine: SpeechRecognitionEngine
    private lateinit var translationEngine: TranslationEngine
    private lateinit var speechSynthesisEngine: SpeechSynthesisEngine

    private lateinit var listenToSpeechUseCase: ListenToSpeechUseCase
    private lateinit var translateTextUseCase: TranslateTextUseCase
    private lateinit var speakTextUseCase: SpeakTextUseCase

    private val asrFlow = MutableSharedFlow<SpeechRecognitionEvent>()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)

        settingsRepository = mock()
        speechRecognitionEngine = mock()
        translationEngine = mock()
        speechSynthesisEngine = mock()

        listenToSpeechUseCase = ListenToSpeechUseCase(speechRecognitionEngine)
        translateTextUseCase = TranslateTextUseCase(translationEngine, translationEngine)
        speakTextUseCase = SpeakTextUseCase(speechSynthesisEngine)

        whenever(settingsRepository.translationMode).thenReturn(MutableStateFlow(TranslationMode.ONLINE))
        whenever(settingsRepository.autoPlay).thenReturn(MutableStateFlow(true))
        whenever(settingsRepository.conversationTextSize).thenReturn(MutableStateFlow(28))
        
        whenever(speechRecognitionEngine.startListening(any())).thenReturn(asrFlow)

        viewModel = ConversationViewModel(
            settingsRepository,
            listenToSpeechUseCase,
            translateTextUseCase,
            speakTextUseCase
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is IDLE with default text size`() {
        val state = viewModel.uiState.value
        assertEquals(ConversationState.IDLE, state.state)
        assertEquals(28, state.textSize)
        assertNull(state.listeningLanguage)
    }

    @Test
    fun `starting turn preserves previous turn during listening`() = runTest {
        // Turn 1 success
        val recognizedText = "Hello"
        val translatedText = "Hallo"
        whenever(translationEngine.translate(recognizedText, Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult(recognizedText, translatedText, Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult(recognizedText, Language.CHINESE)))
        
        assertEquals(recognizedText, viewModel.uiState.value.chineseText)
        assertEquals(translatedText, viewModel.uiState.value.germanText)
        
        // Start turn 2 (German speaking)
        viewModel.onMicButtonClick(Language.GERMAN)
        
        // Chinese pane should still have "Hello" from Turn 1 during LISTENING
        assertEquals(ConversationState.LISTENING, viewModel.uiState.value.state)
        assertEquals(recognizedText, viewModel.uiState.value.chineseText) 
    }

    @Test
    fun `translation success updates last successful pair`() = runTest {
        val recognizedText = "你好"
        val translatedText = "Guten Tag"
        whenever(translationEngine.translate(recognizedText, Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult(recognizedText, translatedText, Language.CHINESE, Language.GERMAN))
        )

        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult(recognizedText, Language.CHINESE)))

        assertEquals(recognizedText, viewModel.uiState.value.chineseText)
        assertEquals(translatedText, viewModel.uiState.value.germanText)
        assertEquals(recognizedText, viewModel.uiState.value.lastSuccessfulChineseText)
        assertEquals(translatedText, viewModel.uiState.value.lastSuccessfulGermanText)
    }

    @Test
    fun `translation failure preserves last successful pair`() = runTest {
        // Turn 1 success
        whenever(translationEngine.translate("Turn 1", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Turn 1", "Success 1", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Turn 1", Language.CHINESE)))
        
        val lastChinese = viewModel.uiState.value.chineseText
        val lastGerman = viewModel.uiState.value.germanText

        // Turn 2: Recognition succeeds but translation fails
        whenever(translationEngine.translate("Turn 2", Language.GERMAN, Language.CHINESE)).thenReturn(
            AppResult.Error(AppError.TranslationUnavailable)
        )
        viewModel.onMicButtonClick(Language.GERMAN)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Turn 2", Language.GERMAN)))

        assertEquals(ConversationState.ERROR, viewModel.uiState.value.state)
        // Should have reverted to last successful pair (Turn 1)
        assertEquals(lastChinese, viewModel.uiState.value.chineseText)
        assertEquals(lastGerman, viewModel.uiState.value.germanText)
    }

    @Test
    fun `cancel stops TTS and reverts to last success`() = runTest {
        // Turn 1 success
        whenever(translationEngine.translate("Turn 1", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Turn 1", "Success 1", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Turn 1", Language.CHINESE)))

        // Start Turn 2
        viewModel.onMicButtonClick(Language.GERMAN)
        clearInvocations(speechRecognitionEngine)
        clearInvocations(speechSynthesisEngine)
        
        viewModel.onCancelClick()

        verify(speechRecognitionEngine).cancelListening()
        verify(speechSynthesisEngine).stop()
        assertEquals(ConversationState.IDLE, viewModel.uiState.value.state)
        assertEquals("Turn 1", viewModel.uiState.value.chineseText)
        assertEquals("Success 1", viewModel.uiState.value.germanText)
    }

    @Test
    fun `replay cancels current job if any`() = runTest {
        viewModel.onMicButtonClick(Language.CHINESE) // Start ASR job
        clearInvocations(speechRecognitionEngine)
        
        viewModel.onReplayClick("Test", Language.GERMAN) // Start Replay job, should cancel ASR
        
        verify(speechRecognitionEngine).cancelListening()
    }

    @Test
    fun `stop listening gracefully does not cancel flow`() = runTest {
        viewModel.onMicButtonClick(Language.CHINESE)
        assertEquals(ConversationState.LISTENING, viewModel.uiState.value.state)
        clearInvocations(speechRecognitionEngine)

        // Trigger graceful stop
        viewModel.onMicButtonClick(Language.CHINESE)
        
        verify(speechRecognitionEngine).stopListening()
        verify(speechRecognitionEngine, never()).cancelListening()
        assertEquals(ConversationState.STOPPING, viewModel.uiState.value.state)
    }

    @Test
    fun `text size updates reach state`() = runTest {
        val textSizeFlow = MutableStateFlow(28)
        whenever(settingsRepository.conversationTextSize).thenReturn(textSizeFlow)
        
        // Re-init to collect from new flow
        viewModel = ConversationViewModel(settingsRepository, listenToSpeechUseCase, translateTextUseCase, speakTextUseCase)
        
        textSizeFlow.value = 36
        assertEquals(36, viewModel.uiState.value.textSize)
    }
}
