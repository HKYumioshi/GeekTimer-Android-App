package com.geektimer.app.data

import com.geektimer.app.engine.BreakReason
import com.geektimer.app.engine.HistoryItem
import com.geektimer.app.engine.ProbeAnswer
import com.geektimer.app.engine.SessionStatus
import com.geektimer.app.engine.SessionStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * «Библиотекарь»: двигатель просит его, а не лезет в базу сам.
 * Переводит язык двигателя (enum, HistoryItem) в строки и таблицы Room и обратно.
 */
class RoomSessionStore(private val dao: SessionDao) : SessionStore {

    override suspend fun startSession(subject: String, startedAt: Long): Long =
        dao.startSession(
            SessionEntity(subject = subject, startedAt = startedAt, status = SessionStatus.ACTIVE.name),
        )

    override suspend fun updateProgress(sessionId: Long, workSec: Long, attempts: Int, breaks: Int) =
        dao.updateProgress(sessionId, workSec, attempts, breaks)

    override suspend fun finishSession(
        sessionId: Long,
        endedAt: Long,
        workSec: Long,
        attempts: Int,
        breaks: Int,
        status: SessionStatus,
    ) = dao.finish(sessionId, endedAt, workSec, attempts, breaks, status.name)

    override suspend fun addProbe(sessionId: Long, at: Long, workSec: Long, answer: ProbeAnswer?) =
        dao.insertProbe(ProbeEntity(sessionId = sessionId, at = at, workSec = workSec, answer = answer?.name ?: NO_ANSWER))

    override suspend fun addAttempt(sessionId: Long, at: Long, workSec: Long, packageName: String, appLabel: String) =
        dao.insertAttempt(
            ExitAttemptEntity(sessionId = sessionId, at = at, workSec = workSec, packageName = packageName, appLabel = appLabel),
        )

    override suspend fun addBreak(sessionId: Long, startedAt: Long, plannedSec: Long, actualSec: Long, reason: BreakReason) =
        dao.insertBreak(
            BreakEntity(sessionId = sessionId, startedAt = startedAt, plannedSec = plannedSec, actualSec = actualSec, reason = reason.name),
        )

    override suspend fun closeInterrupted() {
        dao.closeActive()
    }

    override fun history(): Flow<List<HistoryItem>> =
        dao.finishedSessions().map { rows ->
            rows.map { row ->
                HistoryItem(
                    id = row.id,
                    subject = row.subject,
                    startedAt = row.startedAt,
                    workSec = row.workSec,
                    breaks = row.breaks,
                    attempts = row.attempts,
                    status = runCatching { SessionStatus.valueOf(row.status) }.getOrDefault(SessionStatus.INTERRUPTED),
                )
            }
        }

    private companion object {
        const val NO_ANSWER = "NONE"
    }
}
