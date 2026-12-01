package com.example.mama_translater.data.history

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversation_turns",
    foreignKeys = [
        ForeignKey(
            entity = ConversationSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class ConversationTurnEntity(
    @PrimaryKey
    val id: String,
    val sessionId: String,
    val sourceLanguage: String,
    val sourceText: String,
    val translatedText: String,
    val timestamp: Long
)
