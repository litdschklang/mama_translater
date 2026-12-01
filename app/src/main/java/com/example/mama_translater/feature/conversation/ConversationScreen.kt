package com.example.mama_translater.feature.conversation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.data.settings.SettingsRepository

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    viewModel: ConversationViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToHistory: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showTextSizeDialog by remember { mutableStateOf(false) }
    
    val scale = uiState.textSize / 28f

    // Permission handling
    var pendingLanguage by remember { mutableStateOf<Language?>(null) }
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            pendingLanguage?.let { viewModel.onMicButtonClick(it) }
        }
        pendingLanguage = null
    }

    val onMicClick: (Language) -> Unit = { language ->
        when (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)) {
            PackageManager.PERMISSION_GRANTED -> {
                viewModel.onMicButtonClick(language)
            }
            else -> {
                pendingLanguage = language
                requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "中德对话", 
                        fontWeight = FontWeight.Bold,
                        fontSize = (22 * scale).coerceAtLeast(18f).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToHistory) {
                        Icon(Icons.Default.History, contentDescription = "历史记录")
                    }
                    IconButton(onClick = { showTextSizeDialog = true }) {
                        Icon(Icons.Default.FormatSize, contentDescription = "调节字号")
                    }
                    TextButton(onClick = { viewModel.onNewConversationClick() }) {
                        Text(
                            "新对话",
                            fontSize = (18 * scale).coerceAtLeast(16f).sp
                        )
                    }
                    if (uiState.state != ConversationState.IDLE) {
                        TextButton(onClick = { viewModel.onCancelClick() }) {
                            Text(
                                "取消", 
                                color = MaterialTheme.colorScheme.error,
                                fontSize = (18 * scale).coerceAtLeast(16f).sp
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. German Speaker Pane (Top half, rotated 180)
            ConversationPane(
                language = Language.GERMAN,
                uiState = uiState,
                onMicClick = { onMicClick(Language.GERMAN) },
                onReplay = { text -> viewModel.onReplayClick(text, Language.GERMAN) },
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { rotationZ = 180f }
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f))
            )

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Chinese Speaker Pane (Bottom half, normal orientation)
            ConversationPane(
                language = Language.CHINESE,
                uiState = uiState,
                onMicClick = { onMicClick(Language.CHINESE) },
                onReplay = { text -> viewModel.onReplayClick(text, Language.CHINESE) },
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
            )
        }
    }

    if (showTextSizeDialog) {
        TextSizeDialog(
            currentSize = uiState.textSize,
            onSizeChange = { viewModel.updateTextSize(it) },
            onDismiss = { showTextSizeDialog = false }
        )
    }
}

@Composable
fun ConversationPane(
    language: Language,
    uiState: ConversationUiState,
    onMicClick: () -> Unit,
    onReplay: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isActiveListener = uiState.state == ConversationState.LISTENING && uiState.listeningLanguage == language
    val isProcessingForThisPane = uiState.listeningLanguage == language && 
            (uiState.state == ConversationState.STOPPING || uiState.state == ConversationState.RECOGNIZING || uiState.state == ConversationState.TRANSLATING)
    val isBusy = uiState.state != ConversationState.IDLE && uiState.state != ConversationState.ERROR
    
    val listState = rememberLazyListState()
    val scale = uiState.textSize / 28f

    // Auto-scroll to bottom when history changes or new recognized text arrives
    LaunchedEffect(uiState.history.size, uiState.currentRecognizedText) {
        if (uiState.history.isNotEmpty() || uiState.currentRecognizedText.isNotEmpty()) {
            listState.animateScrollToItem((uiState.history.size * 2).coerceAtLeast(0))
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Language Label
            Text(
                text = if (language == Language.CHINESE) "🇨🇳 中文" else "🇩🇪 Deutsch",
                fontSize = (18 * scale).coerceAtLeast(16f).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Main Content Area: Conversation History
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(uiState.history) { turn ->
                    val isOriginal = turn.sourceLanguage == language
                    val displayText = if (isOriginal) turn.sourceText else turn.translatedText
                    
                    ConversationBubble(
                        text = displayText,
                        isOriginal = isOriginal,
                        textSize = uiState.textSize,
                        onReplay = { onReplay(displayText) },
                        showReplay = !isBusy
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Show current recognized text if it's for this pane's language
                if (uiState.currentSourceLanguage == language && uiState.currentRecognizedText.isNotEmpty()) {
                    item {
                        ConversationBubble(
                            text = uiState.currentRecognizedText,
                            isOriginal = true,
                            textSize = uiState.textSize,
                            onReplay = {}, // Pending items don't have replay
                            showReplay = false,
                            isPending = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Status Area
            val statusText = getLocalizedStatus(uiState.state, language, uiState.listeningLanguage)
            val captionText = getMicCaption(isActiveListener, language)
            val captionFontSize = (uiState.textSize * 0.6f).coerceIn(16f, 26f).sp

            if (statusText.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    if (isProcessingForThisPane) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = statusText,
                        fontSize = captionFontSize,
                        color = if (uiState.state == ConversationState.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Footer: Microphone Action Button
            val buttonColor = if (isActiveListener) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(buttonColor.copy(alpha = 0.15f))
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onMicClick,
                        modifier = Modifier.fillMaxSize(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = buttonColor,
                            disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                        ),
                        enabled = !isBusy || isActiveListener
                    ) {
                        Icon(
                            imageVector = if (isActiveListener) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isActiveListener) "停止" else "录音",
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
                Text(
                    text = captionText,
                    fontSize = captionFontSize,
                    modifier = Modifier.padding(top = 8.dp),
                    color = if (isActiveListener) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isActiveListener) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun ConversationBubble(
    text: String,
    isOriginal: Boolean,
    textSize: Int,
    onReplay: () -> Unit,
    showReplay: Boolean,
    isPending: Boolean = false
) {
    val backgroundColor = if (isOriginal) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    }
    
    val textColor = if (isOriginal) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isPending) backgroundColor.copy(alpha = 0.5f) else backgroundColor,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = text,
                    fontSize = textSize.sp,
                    color = if (isPending) textColor.copy(alpha = 0.6f) else textColor,
                    fontWeight = if (!isOriginal) FontWeight.SemiBold else FontWeight.Normal,
                    lineHeight = (textSize * 1.3).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false)
                )
                
                if (showReplay && !isPending) {
                    IconButton(
                        onClick = onReplay,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "重播",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun getLocalizedStatus(state: ConversationState, paneLang: Language, listeningLang: Language?): String {
    // Only show status in the relevant pane if it's a specific active state
    val isError = state == ConversationState.ERROR
    val isRelevant = isError || (listeningLang != null && listeningLang == paneLang) || (state == ConversationState.SPEAKING)
    
    if (!isRelevant && state != ConversationState.IDLE) return ""

    return when (paneLang) {
        Language.CHINESE -> when (state) {
            ConversationState.IDLE -> ""
            ConversationState.LISTENING -> "正在听..."
            ConversationState.STOPPING -> "正在整理语音..."
            ConversationState.RECOGNIZING -> "正在识别..."
            ConversationState.TRANSLATING -> "正在翻译..."
            ConversationState.SPEAKING -> "正在播放翻译..."
            ConversationState.ERROR -> "出错，请重试"
        }
        Language.GERMAN -> when (state) {
            ConversationState.IDLE -> ""
            ConversationState.LISTENING -> "Ich höre zu..."
            ConversationState.STOPPING -> "Sprache wird verarbeitet..."
            ConversationState.RECOGNIZING -> "Erkenne Sprache..."
            ConversationState.TRANSLATING -> "Übersetze..."
            ConversationState.SPEAKING -> "Übersetzung wird vorgelesen..."
            ConversationState.ERROR -> "Fehler. Bitte erneut versuchen."
        }
    }
}

private fun getMicCaption(isActiveListener: Boolean, language: Language): String {
    return if (isActiveListener) {
        if (language == Language.CHINESE) "说完了点这里" else "Tippen, wenn du fertig bist"
    } else {
        if (language == Language.CHINESE) "点击说话" else "Tippen zum Sprechen"
    }
}

@Composable
fun TextSizeDialog(
    currentSize: Int,
    onSizeChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "调节对话文字大小",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Text(
                    text = "$currentSize sp",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { 
                            onSizeChange(currentSize - SettingsRepository.TEXT_SIZE_STEP) 
                        },
                        enabled = currentSize > SettingsRepository.MIN_TEXT_SIZE
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "减小")
                    }
                    
                    Slider(
                        value = currentSize.toFloat(),
                        onValueChange = { 
                            onSizeChange(SettingsRepository.normalizeTextSize(it))
                        },
                        valueRange = SettingsRepository.MIN_TEXT_SIZE.toFloat()..SettingsRepository.MAX_TEXT_SIZE.toFloat(),
                        steps = (SettingsRepository.MAX_TEXT_SIZE - SettingsRepository.MIN_TEXT_SIZE) / SettingsRepository.TEXT_SIZE_STEP - 1,
                        modifier = Modifier.weight(1f)
                    )
                    
                    IconButton(
                        onClick = { 
                            onSizeChange(currentSize + SettingsRepository.TEXT_SIZE_STEP) 
                        },
                        enabled = currentSize < SettingsRepository.MAX_TEXT_SIZE
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "增大")
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { 
                        onSizeChange(SettingsRepository.DEFAULT_TEXT_SIZE) 
                    }) {
                        Text("重置默认")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = onDismiss) {
                        Text("确定")
                    }
                }
            }
        }
    }
}
