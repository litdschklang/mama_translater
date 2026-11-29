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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mama_translater.core.model.Language

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    viewModel: ConversationViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    
    // Permission handling
    var pendingLanguage by remember { mutableStateOf<Language?>(null) }
    
    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            pendingLanguage?.let {
                if (it == Language.CHINESE) viewModel.onChineseMicClick()
                else viewModel.onGermanMicClick()
            }
        }
        pendingLanguage = null
    }

    val onMicClick: (Language) -> Unit = { language ->
        when (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)) {
            PackageManager.PERMISSION_GRANTED -> {
                if (language == Language.CHINESE) viewModel.onChineseMicClick()
                else viewModel.onGermanMicClick()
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
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Status Indicator
            StatusDisplay(uiState)

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Main Content (Translation Display)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                TranslationDisplay(uiState, onReplay = { viewModel.onReplayClick() })
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Microphone Controls
            MicControlSection(
                uiState = uiState,
                onChineseMicClick = { onMicClick(Language.CHINESE) },
                onGermanMicClick = { onMicClick(Language.GERMAN) },
                onStopClick = { viewModel.onStopClick() }
            )
        }
    }
}

@Composable
fun StatusDisplay(uiState: ConversationUiState) {
    val statusColor = when (uiState.state) {
        ConversationState.LISTENING -> MaterialTheme.colorScheme.primary
        ConversationState.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = statusColor.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = uiState.status,
            style = MaterialTheme.typography.titleLarge,
            color = statusColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(12.dp),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TranslationDisplay(uiState: ConversationUiState, onReplay: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (uiState.sourceText.isNotEmpty()) {
            LanguageCard(
                label = if (uiState.sourceLanguage == Language.CHINESE) "🇨🇳 中文 (原文)" else "🇩🇪 Deutsch (Original)",
                text = uiState.sourceText,
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        if (uiState.translatedText.isNotEmpty()) {
            LanguageCard(
                label = if (uiState.targetLanguage == Language.GERMAN) "🇩🇪 Deutsch (译文)" else "🇨🇳 中文 (翻译)",
                text = uiState.translatedText,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                showReplay = uiState.state == ConversationState.IDLE,
                onReplay = onReplay
            )
        }

        if (uiState.errorMessage != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun LanguageCard(
    label: String,
    text: String,
    containerColor: Color,
    showReplay: Boolean = false,
    onReplay: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = label, style = MaterialTheme.typography.labelLarge)
                if (showReplay) {
                    IconButton(onClick = onReplay) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "重播")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.headlineSmall,
                lineHeight = 32.sp
            )
        }
    }
}

@Composable
fun MicControlSection(
    uiState: ConversationUiState,
    onChineseMicClick: () -> Unit,
    onGermanMicClick: () -> Unit,
    onStopClick: () -> Unit
) {
    val isBusy = uiState.state != ConversationState.IDLE && uiState.state != ConversationState.ERROR

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (isBusy) {
            Button(
                onClick = onStopClick,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.height(64.dp).fillMaxWidth(0.6f),
                shape = MaterialTheme.shapes.large
            ) {
                Icon(Icons.Default.Stop, contentDescription = "停止", modifier = Modifier.size(32.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("停止", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MicButton(
                    label = "🇨🇳 中文",
                    subLabel = "按住说话",
                    active = uiState.listeningLanguage == Language.CHINESE,
                    onClick = onChineseMicClick,
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
                MicButton(
                    label = "🇩🇪 Deutsch",
                    subLabel = "Sprich Deutsch",
                    active = uiState.listeningLanguage == Language.GERMAN,
                    onClick = onGermanMicClick,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            }
        }
    }
}

@Composable
fun MicButton(
    label: String,
    subLabel: String,
    active: Boolean,
    onClick: () -> Unit,
    containerColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(110.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primary else containerColor)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    Icons.Default.Mic,
                    contentDescription = label,
                    modifier = Modifier.size(56.dp),
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Text(text = subLabel, style = MaterialTheme.typography.labelSmall)
    }
}
