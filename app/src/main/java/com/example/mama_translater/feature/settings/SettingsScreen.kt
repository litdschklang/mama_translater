package com.example.mama_translater.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mama_translater.core.model.TranslationMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置", fontWeight = FontWeight.Bold) },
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            SettingsSection(title = "翻译模式") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("在线模式", fontSize = 20.sp)
                    Switch(
                        checked = uiState.translationMode == TranslationMode.ONLINE,
                        onCheckedChange = { 
                            // Only allow switching to ONLINE as OFFLINE is not implemented
                            if (it) {
                                viewModel.setTranslationMode(TranslationMode.ONLINE)
                            }
                        },
                        enabled = uiState.translationMode == TranslationMode.OFFLINE // Only enable if somehow stuck in offline
                    )
                }
                Text(
                    text = "在线模式：目前仅支持在线模式，翻译速度快，质量高。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "离线模式：暂未开放，敬请期待。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            SettingsSection(title = "语音设置") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("自动播放翻译结果", fontSize = 20.sp)
                    Switch(
                        checked = uiState.autoPlay,
                        onCheckedChange = { viewModel.setAutoPlay(it) }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text("语速: ${"%.1f".format(uiState.speechSpeed)}x", fontSize = 20.sp)
                Slider(
                    value = uiState.speechSpeed,
                    onValueChange = { viewModel.setSpeechSpeed(it) },
                    valueRange = 0.5f..2.0f,
                    steps = 5
                )
            }

            SettingsSection(title = "离线数据") {
                Button(
                    onClick = { /* Placeholder */ },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false
                ) {
                    Text("下载离线语言包 (暂未开放)", fontSize = 18.sp)
                }
            }
        }
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        content()
        HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
    }
}
