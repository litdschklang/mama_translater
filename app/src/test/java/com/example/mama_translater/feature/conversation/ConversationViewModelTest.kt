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
    fun `starting turn preserves previous translation`() = runTest {
        // Setup turn 1 success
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
        
        // Pane Chinese should still have "Hello" from Turn 1
        assertEquals(ConversationState.LISTENING, viewModel.uiState.value.state)
        assertEquals(recognizedText, viewModel.uiState.value.chineseText) 
    }

    @Test
    fun `translation success updates correct target language`() = runTest {
        val recognizedText = "你好"
        val translatedText = "Guten Tag"
        
        whenever(translationEngine.translate(recognizedText, Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult(recognizedText, translatedText, Language.CHINESE, Language.GERMAN))
        )

        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult(recognizedText, Language.CHINESE)))

        assertEquals(recognizedText, viewModel.uiState.value.chineseText)
        assertEquals(translatedText, viewModel.uiState.value.germanText)
        assertEquals(translatedText, viewModel.uiState.value.lastTranslation)
        assertEquals(Language.GERMAN, viewModel.uiState.value.lastTargetLanguage)
    }

    @Test
    fun `translation failure preserves previous successful data`() = runTest {
        // Turn 1 success
        whenever(translationEngine.translate("Turn 1", Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult("Turn 1", "Success 1", Language.CHINESE, Language.GERMAN))
        )
        viewModel.onMicButtonClick(Language.CHINESE)
        asrFlow.emit(SpeechRecognitionEvent.Success(SpeechRecognitionResult("Turn 1", Language.CHINESE)))
        
        assertEquals("Turn 1", viewModel.uiState.value.chineseText)
        assertEquals("Success 1", viewModel.uiState.value.germanText)

        // Turn 2 failure in recognition
        viewModel.onMicButtonClick(Language.GERMAN)
        asrFlow.emit(SpeechRecognitionEvent.Error(AppResult.Error(AppError.Unknown("Recognition Failed"))))

        assertEquals(ConversationState.ERROR, viewModel.uiState.value.state)
        // Values from Turn 1 should be preserved in the panes
        assertEquals("Turn 1", viewModel.uiState.value.chineseText)
        assertEquals("Success 1", viewModel.uiState.value.germanText)
    }

    @Test
    fun `replay cancels current job if any`() = runTest {
        viewModel.onMicButtonClick(Language.CHINESE) // Start ASR job
        
        // Reset invocations from startConversationFlow
        clearInvocations(speechRecognitionEngine)
        
        viewModel.onReplayClick("Test", Language.GERMAN) // Start Replay job, should cancel ASR
        
        verify(speechRecognitionEngine).cancelListening()
        assertEquals(ConversationState.SPEAKING, viewModel.uiState.value.state)
    }

    @Test
    fun `cancel stops TTS and returns to IDLE`() = runTest {
        viewModel.onMicButtonClick(Language.CHINESE)
        
        // Reset invocations from startConversationFlow
        clearInvocations(speechRecognitionEngine)
        
        viewModel.onCancelClick()

        verify(speechRecognitionEngine).cancelListening()
        verify(speechSynthesisEngine).stop()
        assertEquals(ConversationState.IDLE, viewModel.uiState.value.state)
    }

    @Test
    fun `stop listening gracefully does not cancel flow`() = runTest {
        viewModel.onMicButtonClick(Language.CHINESE)
        assertEquals(ConversationState.LISTENING, viewModel.uiState.value.state)
        
        // Reset invocations from startConversationFlow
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
