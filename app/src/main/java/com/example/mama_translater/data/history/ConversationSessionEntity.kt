package com.example.mama_translater.data.history

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversation_sessions")
data class ConversationSessionEntity(
    @PrimaryKey
    val id: String,
    val startedAt: Long,
    val lastMessageAt: Long
)
