package com.geektimer.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * «Графы тетради»: четыре таблицы базы данных.
 * Статусы и ответы хранятся строками (имя enum), чтобы база читалась без конвертеров.
 */

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val workSec: Long = 0,
    val attempts: Int = 0,
    val breaks: Int = 0,
    /** Имя SessionStatus. */
    val status: String,
)

@Entity(
    tableName = "probes",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class ProbeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val at: Long,
    val workSec: Long,
    /** Имя ProbeAnswer или NONE, если вопрос остался без ответа. */
    val answer: String,
)

@Entity(
    tableName = "exit_attempts",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class ExitAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val at: Long,
    val workSec: Long,
    val packageName: String,
    val appLabel: String,
)

@Entity(
    tableName = "breaks",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class BreakEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val startedAt: Long,
    val plannedSec: Long,
    val actualSec: Long,
    /** Имя BreakReason. */
    val reason: String,
)
