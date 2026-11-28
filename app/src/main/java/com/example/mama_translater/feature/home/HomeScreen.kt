package com.example.mama_translater.feature.home

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mama_translater.core.model.TranslationDirection
import com.example.mama_translater.core.model.TranslationMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToConversation: (TranslationDirection) -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("中德随身翻译", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "帮助妈妈轻松沟通",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            TranslationButton(
                text = "中文 → 德语",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                onClick = { onNavigateToConversation(TranslationDirection.CHINESE_TO_GERMAN) }
            )

            TranslationButton(
                text = "德语 → 中文",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                onClick = { onNavigateToConversation(TranslationDirection.GERMAN_TO_CHINESE) }
            )

            Spacer(modifier = Modifier.weight(1f))

            ModeSelector(
                currentMode = uiState.translationMode,
                onModeSelected = { viewModel.setTranslationMode(it) }
            )
        }
    }
}

@Composable
fun TranslationButton(
    text: String,
    containerColor: Color,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp),
        shape = MaterialTheme.shapes.large,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColorFor(containerColor))
    ) {
        Text(
            text = text,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ModeSelector(
    currentMode: TranslationMode,
    onModeSelected: (TranslationMode) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "当前模式：${if (currentMode == TranslationMode.ONLINE) "在线模式" else "离线模式 (暂不可用)"}", 
            fontSize = 18.sp,
            color = if (currentMode == TranslationMode.OFFLINE) MaterialTheme.colorScheme.error else Color.Unspecified
        )
        Spacer(modifier = Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow {
            SegmentedButton(
                selected = currentMode == TranslationMode.ONLINE,
                onClick = { onModeSelected(TranslationMode.ONLINE) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("在线")
            }
            SegmentedButton(
                selected = currentMode == TranslationMode.OFFLINE,
                onClick = { /* 离线模式暂未实现，点击无效或弹出提示 */ },
                enabled = false, // 明确禁用离线模式选择
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("离线")
            }
        }
    }
}
