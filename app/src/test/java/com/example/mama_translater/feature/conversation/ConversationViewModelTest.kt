package com.example.mama_translater.feature.conversation

import com.example.mama_translater.core.common.AppError
import com.example.mama_translater.core.common.AppResult
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.core.model.SpeechRecognitionResult
import com.example.mama_translater.core.model.TranslationMode
import com.example.mama_translater.core.model.TranslationResult
import com.example.mama_translater.data.history.HistoryRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.clearInvocations
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.atLeastOnce
import org.mockito.kotlin.eq
import org.mockito.kotlin.inOrder
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever

@OptIn(ExperimentalCoroutinesApi::class)
class ConversationViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private lateinit var viewModel: ConversationViewModel
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var historyRepository: HistoryRepository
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
        historyRepository = mock()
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
            settingsRepository = settingsRepository,
            historyRepository = historyRepository,
            listenToSpeechUseCase = listenToSpeechUseCase,
            translateTextUseCase = translateTextUseCase,
            speakTextUseCase = speakTextUseCase
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is IDLE with empty history`() {
        val state = viewModel.uiState.value
        assertEquals(ConversationState.IDLE, state.state)
        assertTrue(state.history.isEmpty())
        assertNull(state.listeningLanguage)
    }

    @Test
    fun `successful translation appends exactly one turn and persists it`() = runTest {
        val recognizedText = "Hello"
        val translatedText = "Hallo"
        whenever(translationEngine.translate(recognizedText, Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult(recognizedText, translatedText, Language.CHINESE, Language.GERMAN))
        )
        whenever(historyRepository.saveTurn(anyOrNull(), any(), any(), any())).thenReturn("session-1")

        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult(recognizedText, Language.CHINESE)))

        val state = viewModel.uiState.value
        assertEquals(1, state.history.size)
        val turn = state.history.first()
        assertEquals(Language.CHINESE, turn.sourceLanguage)
        assertEquals(recognizedText, turn.sourceText)
        assertEquals(translatedText, turn.translatedText)
        
        verify(historyRepository).saveTurn(anyOrNull(), eq(Language.CHINESE), eq(recognizedText), eq(translatedText))
    }

    @Test
    fun `translation failure does not append a turn and preserves history`() = runTest {
        // First turn success
        whenever(translationEngine.translate("Hello", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Hello", "Hallo", Language.CHINESE, Language.GERMAN))
        )
        whenever(historyRepository.saveTurn(anyOrNull(), any(), any(), any())).thenReturn("session-1")
        
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Hello", Language.CHINESE)))
        
        assertEquals(1, viewModel.uiState.value.history.size)

        // Second turn failure
        whenever(translationEngine.translate("Failure", Language.GERMAN, Language.CHINESE)).thenReturn(
            AppResult.Error(AppError.TranslationUnavailable)
        )
        viewModel.onMicButtonClick(Language.GERMAN)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Failure", Language.GERMAN)))

        assertEquals(ConversationState.ERROR, viewModel.uiState.value.state)
        assertEquals(1, viewModel.uiState.value.history.size)
        assertEquals("Hello", viewModel.uiState.value.history.first().sourceText)
    }

    @Test
    fun `cancel stops operation but keeps history`() = runTest {
        // First turn success
        whenever(translationEngine.translate("Hello", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Hello", "Hallo", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Hello", Language.CHINESE)))

        // Start second turn
        viewModel.onMicButtonClick(Language.GERMAN)
        
        // Clear previous invocations to focus on the cancel action
        clearInvocations(speechRecognitionEngine)
        clearInvocations(speechSynthesisEngine)
        
        viewModel.onCancelClick()

        verify(speechRecognitionEngine, atLeastOnce()).cancelListening()
        verify(speechSynthesisEngine, atLeastOnce()).stop()
        assertEquals(ConversationState.IDLE, viewModel.uiState.value.state)
        assertEquals(1, viewModel.uiState.value.history.size)
    }

    @Test
    fun `session continues and then resets after new conversation click`() = runTest {
        whenever(historyRepository.saveTurn(anyOrNull(), any(), any(), any())).thenReturn("session-1")
        
        // Turn 1
        whenever(translationEngine.translate("One", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("One", "Eins", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("One", Language.CHINESE)))
        
        // Turn 2 (Session should continue)
        whenever(translationEngine.translate("Two", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Two", "Zwei", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Two", Language.CHINESE)))
        
        // Explicitly start new conversation
        viewModel.onNewConversationClick()
        assertEquals(0, viewModel.uiState.value.history.size)

        // Turn 3 (Session should be new/null)
        whenever(translationEngine.translate("Three", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Three", "Drei", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Three", Language.CHINESE)))

        val inOrder = inOrder(historyRepository)
        // 1st turn: null sessionId
        inOrder.verify(historyRepository).saveTurn(eq(null), eq(Language.CHINESE), eq("One"), eq("Eins"))
        // 2nd turn: "session-1" sessionId
        inOrder.verify(historyRepository).saveTurn(eq("session-1"), eq(Language.CHINESE), eq("Two"), eq("Zwei"))
        // 3rd turn (after reset): null sessionId
        inOrder.verify(historyRepository).saveTurn(eq(null), eq(Language.CHINESE), eq("Three"), eq("Drei"))
    }

    @Test
    fun `replay cancels current job if any`() = runTest {
        viewModel.onMicButtonClick(Language.CHINESE)
        clearInvocations(speechRecognitionEngine)
        
        viewModel.onReplayClick("Test", Language.GERMAN)
        
        verify(speechRecognitionEngine).cancelListening()
    }
}
