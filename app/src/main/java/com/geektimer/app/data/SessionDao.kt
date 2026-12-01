package com.geektimer.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** «Правила записи и чтения» тетради. Room сам пишет код по этим объявлениям. */
@Dao
abstract class SessionDao {

    @Insert
    abstract suspend fun insertSession(session: SessionEntity): Long

    @Query("UPDATE sessions SET workSec = :workSec, attempts = :attempts, breaks = :breaks WHERE id = :id")
    abstract suspend fun updateProgress(id: Long, workSec: Long, attempts: Int, breaks: Int)

    @Query(
        "UPDATE sessions SET endedAt = :endedAt, workSec = :workSec, attempts = :attempts, " +
            "breaks = :breaks, status = :status WHERE id = :id",
    )
    abstract suspend fun finish(id: Long, endedAt: Long, workSec: Long, attempts: Int, breaks: Int, status: String)

    /** Незакрытые сессии остаются, если систему закрыла приложение посреди учёбы. */
    @Query("UPDATE sessions SET status = 'INTERRUPTED', endedAt = startedAt + workSec * 1000 WHERE status = 'ACTIVE'")
    abstract suspend fun closeActive(): Int

    /** Одна сессия за раз: перед новой закрываем все висящие. */
    @Transaction
    open suspend fun startSession(session: SessionEntity): Long {
        closeActive()
        return insertSession(session)
    }

    @Insert
    abstract suspend fun insertProbe(probe: ProbeEntity)

    @Insert
    abstract suspend fun insertAttempt(attempt: ExitAttemptEntity)

    @Insert
    abstract suspend fun insertBreak(item: BreakEntity)

    @Query("SELECT * FROM sessions WHERE status != 'ACTIVE' ORDER BY startedAt DESC")
    abstract fun finishedSessions(): Flow<List<SessionEntity>>
}
