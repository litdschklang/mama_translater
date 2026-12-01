package com.example.mama_translater.data.history

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("""
        SELECT s.*, 
               (SELECT COUNT(*) FROM conversation_turns WHERE sessionId = s.id) as turnCount,
               (SELECT sourceText FROM conversation_turns WHERE sessionId = s.id ORDER BY timestamp DESC LIMIT 1) as lastTurnText
        FROM conversation_sessions s
        ORDER BY s.lastMessageAt DESC
    """)
    fun getAllSessionsWithMetadata(): Flow<List<SessionListItem>>

    @Query("SELECT * FROM conversation_sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: String): ConversationSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ConversationSessionEntity)

    @Update
    suspend fun updateSession(session: ConversationSessionEntity)

    @Delete
    suspend fun deleteSession(session: ConversationSessionEntity)

    @Query("DELETE FROM conversation_sessions")
    suspend fun deleteAllSessions()

    @Query("SELECT * FROM conversation_turns WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getTurnsForSession(sessionId: String): Flow<List<ConversationTurnEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTurn(turn: ConversationTurnEntity)

    @Query("SELECT COUNT(*) FROM conversation_sessions")
    suspend fun getSessionCount(): Int

    @Query("SELECT * FROM conversation_sessions ORDER BY lastMessageAt ASC LIMIT :limit")
    suspend fun getOldestSessions(limit: Int): List<ConversationSessionEntity>

    @Query("SELECT * FROM conversation_sessions WHERE lastMessageAt < :timestamp")
    suspend fun getSessionsOlderThan(timestamp: Long): List<ConversationSessionEntity>
}

data class SessionListItem(
    @Embedded val session: ConversationSessionEntity,
    val turnCount: Int,
    val lastTurnText: String?
)
