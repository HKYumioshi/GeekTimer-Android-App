package com.geektimer.app.engine

import kotlinx.coroutines.flow.Flow

/**
 * Что двигателю нужно от «тетради». Реализация на Room — в пакете data.
 * Интерфейс позволяет тестировать двигатель без базы.
 */
interface SessionStore {
    /** Создаёт запись сессии и возвращает её id. Незакрытые старые сессии помечаются прерванными. */
    suspend fun startSession(subject: String, startedAt: Long): Long

    suspend fun updateProgress(sessionId: Long, workSec: Long, attempts: Int, breaks: Int)

    suspend fun finishSession(
        sessionId: Long,
        endedAt: Long,
        workSec: Long,
        attempts: Int,
        breaks: Int,
        status: SessionStatus,
    )

    /** answer = null — вопрос остался без ответа. */
    suspend fun addProbe(sessionId: Long, at: Long, workSec: Long, answer: ProbeAnswer?)

    suspend fun addAttempt(sessionId: Long, at: Long, workSec: Long, packageName: String, appLabel: String)

    suspend fun addBreak(sessionId: Long, startedAt: Long, plannedSec: Long, actualSec: Long, reason: BreakReason)

    /** Сессии, оборванные из-за закрытия приложения системой, помечаются INTERRUPTED. */
    suspend fun closeInterrupted()

    fun history(): Flow<List<HistoryItem>>
}
