package com.example.mama_translater.feature.conversation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatSize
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
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showTextSizeDialog by remember { mutableStateOf(false) }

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
                title = { Text("中德对话", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { showTextSizeDialog = true }) {
                        Icon(Icons.Default.FormatSize, contentDescription = "调节字号")
                    }
                    if (uiState.state != ConversationState.IDLE) {
                        TextButton(onClick = { viewModel.onCancelClick() }) {
                            Text("取消", color = MaterialTheme.colorScheme.error)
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
                text = uiState.germanText,
                isActiveListener = uiState.state == ConversationState.LISTENING && uiState.listeningLanguage == Language.GERMAN,
                isProcessing = (uiState.state == ConversationState.STOPPING || uiState.state == ConversationState.RECOGNIZING) && uiState.listeningLanguage == Language.GERMAN,
                isBusy = uiState.state != ConversationState.IDLE && uiState.state != ConversationState.ERROR,
                status = if (uiState.listeningLanguage == Language.GERMAN) uiState.status else "",
                textSize = uiState.textSize,
                onMicClick = { onMicClick(Language.GERMAN) },
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer { rotationZ = 180f }
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)),
                onReplay = { viewModel.onReplayClick(uiState.germanText, Language.GERMAN) }
            )

            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Chinese Speaker Pane (Bottom half, normal orientation)
            ConversationPane(
                language = Language.CHINESE,
                text = uiState.chineseText,
                isActiveListener = uiState.state == ConversationState.LISTENING && uiState.listeningLanguage == Language.CHINESE,
                isProcessing = (uiState.state == ConversationState.STOPPING || uiState.state == ConversationState.RECOGNIZING) && uiState.listeningLanguage == Language.CHINESE,
                isBusy = uiState.state != ConversationState.IDLE && uiState.state != ConversationState.ERROR,
                status = if (uiState.listeningLanguage == Language.CHINESE) uiState.status else "",
                textSize = uiState.textSize,
                onMicClick = { onMicClick(Language.CHINESE) },
                modifier = Modifier
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                onReplay = { viewModel.onReplayClick(uiState.chineseText, Language.CHINESE) }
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
    text: String,
    isActiveListener: Boolean,
    isProcessing: Boolean,
    isBusy: Boolean,
    status: String,
    textSize: Int,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier,
    onReplay: () -> Unit
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header: Language Label and Replay
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (language == Language.CHINESE) "🇨🇳 中文" else "🇩🇪 Deutsch",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (text.isNotEmpty() && !isBusy) {
                    IconButton(onClick = onReplay, modifier = Modifier.padding(start = 8.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "重播",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Content Area: Status or Translation Text
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center
            ) {
                if (status.isNotEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isProcessing) {
                            CircularProgressIndicator(modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        Text(
                            text = status,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (isActiveListener) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Text(
                        text = text.ifEmpty { if (isBusy) "" else "等待说话..." },
                        fontSize = textSize.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = if (text.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (text.isEmpty()) Color.Gray.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                        lineHeight = (textSize * 1.3).sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer: Microphone Action Button
            val buttonColor = if (isActiveListener) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(buttonColor.copy(alpha = 0.15f))
                        .padding(8.dp),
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
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
                Text(
                    text = if (isActiveListener) "说完了点这里" else "点击说话",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 12.dp),
                    color = if (isActiveListener) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isActiveListener) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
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
                            // Fix 1: Normalize to nearest valid step of 2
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
