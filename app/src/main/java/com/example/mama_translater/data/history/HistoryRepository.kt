package com.example.mama_translater.data.history

import com.example.mama_translater.core.model.Language
import com.example.mama_translater.feature.conversation.ConversationTurn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class HistoryRepository(private val historyDao: HistoryDao) {

    val allSessions: Flow<List<SessionListItem>> = historyDao.getAllSessionsWithMetadata()

    fun getTurnsForSession(sessionId: String): Flow<List<ConversationTurn>> {
        return historyDao.getTurnsForSession(sessionId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun saveTurn(sessionId: String?, sourceLang: Language, sourceText: String, translatedText: String): String {
        val now = System.currentTimeMillis()
        val currentSessionId = if (sessionId == null || isSessionExpired(sessionId)) {
            val newId = UUID.randomUUID().toString()
            historyDao.insertSession(ConversationSessionEntity(newId, now, now))
            newId
        } else {
            val session = historyDao.getSessionById(sessionId)
            if (session == null) {
                val newId = UUID.randomUUID().toString()
                historyDao.insertSession(ConversationSessionEntity(newId, now, now))
                newId
            } else {
                historyDao.updateSession(session.copy(lastMessageAt = now))
                sessionId
            }
        }

        val turn = ConversationTurnEntity(
            id = UUID.randomUUID().toString(),
            sessionId = currentSessionId,
            sourceLanguage = sourceLang.name,
            sourceText = sourceText,
            translatedText = translatedText,
            timestamp = now
        )
        historyDao.insertTurn(turn)
        
        // Run cleanup
        cleanupOldSessions()
        
        return currentSessionId
    }

    private suspend fun isSessionExpired(sessionId: String): Boolean {
        val session = historyDao.getSessionById(sessionId) ?: return true
        val thirtyMinutesMillis = 30 * 60 * 1000L
        return System.currentTimeMillis() - session.lastMessageAt > thirtyMinutesMillis
    }

    suspend fun cleanupOldSessions() {
        // Retention: 30 days
        val thirtyDaysMillis = 30L * 24 * 60 * 60 * 1000L
        val cutoff = System.currentTimeMillis() - thirtyDaysMillis
        val expiredSessions = historyDao.getSessionsOlderThan(cutoff)
        expiredSessions.forEach { historyDao.deleteSession(it) }

        // Retention: max 50 sessions
        val count = historyDao.getSessionCount()
        if (count > 50) {
            val toDelete = count - 50
            val oldestSessions = historyDao.getOldestSessions(toDelete)
            oldestSessions.forEach { historyDao.deleteSession(it) }
        }
    }

    suspend fun deleteSession(sessionId: String) {
        val session = historyDao.getSessionById(sessionId)
        if (session != null) {
            historyDao.deleteSession(session)
        }
    }

    suspend fun clearAllHistory() {
        historyDao.deleteAllSessions()
    }

    private fun ConversationTurnEntity.toDomain() = ConversationTurn(
        id = id,
        sourceLanguage = Language.valueOf(sourceLanguage),
        sourceText = sourceText,
        translatedText = translatedText,
        timestamp = timestamp
    )
}
