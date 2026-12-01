package com.example.mama_translater.feature.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mama_translater.data.history.SessionListItem
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryListScreen(
    viewModel: HistoryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    textSize: Flow<Int>
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTextSize by textSize.collectAsState(initial = 28)
    val scale = currentTextSize / 28f

    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var sessionToDelete by remember { mutableStateOf<SessionListItem?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "历史记录", 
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
                    if (uiState.sessions.isNotEmpty()) {
                        TextButton(onClick = { showDeleteAllDialog = true }) {
                            Text(
                                "清空", 
                                color = MaterialTheme.colorScheme.error,
                                fontSize = (18 * scale).coerceAtLeast(16f).sp
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.sessions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = Color.Gray.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "暂无记录", 
                        color = Color.Gray,
                        fontSize = (20 * scale).coerceAtLeast(16f).sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(uiState.sessions) { sessionItem ->
                    HistoryItem(
                        sessionItem = sessionItem,
                        scale = scale,
                        onClick = { onNavigateToDetail(sessionItem.session.id) },
                        onDelete = { sessionToDelete = sessionItem }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { 
                Text(
                    "清空记录",
                    fontSize = (20 * scale).coerceAtLeast(18f).sp
                ) 
            },
            text = { 
                Text(
                    "确认要清空所有的对话历史吗？此操作无法撤销。",
                    fontSize = (18 * scale).coerceAtLeast(16f).sp
                ) 
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllHistory()
                    showDeleteAllDialog = false
                }) {
                    Text(
                        "清空", 
                        color = MaterialTheme.colorScheme.error,
                        fontSize = (18 * scale).coerceAtLeast(16f).sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text(
                        "取消",
                        fontSize = (18 * scale).coerceAtLeast(16f).sp
                    )
                }
            }
        )
    }

    sessionToDelete?.let { sessionItem ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { 
                Text(
                    "删除记录",
                    fontSize = (20 * scale).coerceAtLeast(18f).sp
                ) 
            },
            text = { 
                Text(
                    "确认要删除这条对话记录吗？",
                    fontSize = (18 * scale).coerceAtLeast(16f).sp
                ) 
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSession(sessionItem.session.id)
                    sessionToDelete = null
                }) {
                    Text(
                        "删除", 
                        color = MaterialTheme.colorScheme.error,
                        fontSize = (18 * scale).coerceAtLeast(16f).sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text(
                        "取消",
                        fontSize = (18 * scale).coerceAtLeast(16f).sp
                    )
                }
            }
        )
    }
}

@Composable
fun HistoryItem(
    sessionItem: SessionListItem,
    scale: Float,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val session = sessionItem.session
    val dateStr = remember(session.lastMessageAt) {
        formatSessionDate(session.lastMessageAt)
    }
    val timeStr = remember(session.lastMessageAt) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(session.lastMessageAt))
    }

    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = {
            Text(
                text = dateStr,
                fontWeight = FontWeight.Bold,
                fontSize = (20 * scale).coerceAtLeast(18f).sp
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = "最后通话: $timeStr · ${sessionItem.turnCount} 条对话",
                    fontSize = (16 * scale).coerceAtLeast(14f).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                sessionItem.lastTurnText?.let {
                    Text(
                        text = it,
                        fontSize = (16 * scale).coerceAtLeast(14f).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "删除",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    )
}

fun formatSessionDate(timestamp: Long): String {
    val now = Calendar.getInstance()
    val sessionDate = Calendar.getInstance().apply { timeInMillis = timestamp }

    return if (now.get(Calendar.YEAR) == sessionDate.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == sessionDate.get(Calendar.DAY_OF_YEAR)
    ) {
        "今天"
    } else if (now.get(Calendar.YEAR) == sessionDate.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) - 1 == sessionDate.get(Calendar.DAY_OF_YEAR)
    ) {
        "昨天"
    } else {
        SimpleDateFormat("yyyy年MM月dd日", Locale.CHINESE).format(Date(timestamp))
    }
}
