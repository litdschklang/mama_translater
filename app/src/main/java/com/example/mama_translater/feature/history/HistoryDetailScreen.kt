package com.example.mama_translater.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mama_translater.core.model.Language
import com.example.mama_translater.feature.conversation.ConversationBubble
import com.example.mama_translater.feature.conversation.ConversationTurn
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(
    viewModel: HistoryDetailViewModel,
    onNavigateBack: () -> Unit,
    textSize: Flow<Int>
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTextSize by textSize.collectAsState(initial = 28)
    val scale = currentTextSize / 28f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "对话详情", 
                        fontWeight = FontWeight.Bold,
                        fontSize = (22 * scale).coerceAtLeast(18f).sp
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // German Pane (Top, 180 rotated)
                HistoryPane(
                    language = Language.GERMAN,
                    turns = uiState.turns,
                    textSize = currentTextSize,
                    scale = scale,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { rotationZ = 180f }
                        .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f))
                )

                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)

                // Chinese Pane (Bottom)
                HistoryPane(
                    language = Language.CHINESE,
                    turns = uiState.turns,
                    textSize = currentTextSize,
                    scale = scale,
                    modifier = Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                )
            }
        }
    }
}

@Composable
fun HistoryPane(
    language: Language,
    turns: List<ConversationTurn>,
    textSize: Int,
    scale: Float,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (language == Language.CHINESE) "🇨🇳 中文" else "🇩🇪 Deutsch",
            fontSize = (18 * scale).coerceAtLeast(16f).sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(turns) { turn ->
                val isOriginal = turn.sourceLanguage == language
                val displayText = if (isOriginal) turn.sourceText else turn.translatedText

                ConversationBubble(
                    text = displayText,
                    isOriginal = isOriginal,
                    textSize = textSize,
                    onReplay = { /* Optional: existing TTS integration if straightforward */ },
                    showReplay = false // Keep it simple for read-only history
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
