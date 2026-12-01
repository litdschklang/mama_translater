package com.example.mama_translater.feature.history

import com.example.mama_translater.data.history.SessionListItem
import com.example.mama_translater.feature.conversation.ConversationTurn

data class HistoryUiState(
    val sessions: List<SessionListItem> = emptyList(),
    val isLoading: Boolean = false
)

data class HistoryDetailUiState(
    val turns: List<ConversationTurn> = emptyList(),
    val isLoading: Boolean = false
)
