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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.kotlin.any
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
    fun `initial state is IDLE`() {
        assertEquals(ConversationState.IDLE, viewModel.uiState.value.state)
        assertNull(viewModel.uiState.value.listeningLanguage)
    }

    @Test
    fun `onChineseMicClick starts listening in Chinese`() = runTest {
        whenever(speechRecognitionEngine.startListening(Language.CHINESE)).thenReturn(flowOf())

        viewModel.onChineseMicClick()

        assertEquals(ConversationState.LISTENING, viewModel.uiState.value.state)
        assertEquals(Language.CHINESE, viewModel.uiState.value.listeningLanguage)
    }

    @Test
    fun `successful Chinese recognition flow`() = runTest {
        val recognizedText = "你好"
        val translatedText = "Hallo"
        
        whenever(speechRecognitionEngine.startListening(Language.CHINESE)).thenReturn(
            flowOf(SpeechRecognitionEvent.Success(SpeechRecognitionResult(recognizedText, Language.CHINESE)))
        )
        whenever(translationEngine.translate(recognizedText, Language.CHINESE, Language.GERMAN)).thenReturn(
            AppResult.Success(TranslationResult(recognizedText, translatedText, Language.CHINESE, Language.GERMAN))
        )

        viewModel.onChineseMicClick()

        // In the flow, performTranslation is called which then calls speakTextUseCase
        verify(speechSynthesisEngine).speak(any(), any())
        
        assertEquals(ConversationState.IDLE, viewModel.uiState.value.state)
        assertEquals(translatedText, viewModel.uiState.value.translatedText)
    }

    @Test
    fun `recognition error sets ERROR state`() = runTest {
        whenever(speechRecognitionEngine.startListening(Language.GERMAN)).thenReturn(
            flowOf(SpeechRecognitionEvent.Error(AppResult.Error(AppError.SpeechRecognitionUnavailable)))
        )

        viewModel.onGermanMicClick()

        assertEquals(ConversationState.ERROR, viewModel.uiState.value.state)
        assertEquals("语音识别功能目前不可用，请稍后再试。", viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `stop stops all engines and returns to IDLE`() {
        whenever(speechRecognitionEngine.startListening(Language.CHINESE)).thenReturn(flowOf())

        viewModel.onChineseMicClick()
        viewModel.onStopClick()

        verify(speechRecognitionEngine).stopListening()
        verify(speechSynthesisEngine).stop()
        assertEquals(ConversationState.IDLE, viewModel.uiState.value.state)
    }
}
