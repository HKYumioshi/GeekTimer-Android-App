package com.geektimer.app.engine

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * «Мозг смены»: машина состояний учебной сессии.
 *
 * Время не накапливается по тикам, а считается от монотонных часов: даже если
 * телефон заснул и тик опоздал, учёба посчитается точно. Тик раз в секунду
 * только проверяет, не пора ли что-то сделать (вопрос, конец перерыва, правило),
 * и обновляет табло.
 *
 * Все методы нужно вызывать с главного потока: так состояние меняется по очереди,
 * без гонок. Записи в базу уходят в фон через scope.
 *
 * Здесь нет ни одного класса Android — поэтому двигатель покрыт юнит-тестами.
 */
class SessionEngine(
    private val store: SessionStore,
    private val scope: CoroutineScope,
    /** Тайминги читаются в момент старта: так демо-режим включается со следующей сессии. */
    private val timings: suspend () -> Timings,
    private val time: TimeSource = SystemTimeSource,
    private val scheduler: ProbeScheduler = ProbeScheduler(),
    /** В тестах false: тест сам вызывает tick() и двигает часы. */
    private val autoTick: Boolean = true,
) : SessionCommands {

    private val _state = MutableStateFlow(SessionState())
    override val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    private var run: Run? = null
    private var starting = false
    private var ticker: Job? = null

    private val phase: Phase get() = _state.value.phase

    // ───────────────────────── команды из договора ─────────────────────────

    override fun start(subject: String, workMin: Int, breakMin: Int) {
        if (starting || phase.isActive) return
        require(workMin > 0 && breakMin > 0)
        starting = true
        val clean = subject.replace('\n', ' ').trim().ifEmpty { "Без темы" }
        scope.launch {
            try {
                val t = timings().copy(maxBlockSec = workMin * 60L, breakSec = breakMin * 60L)
                val id = store.startSession(clean, time.wallClock())
                val now = time.elapsedRealtime()
                val r = Run(sessionId = id, subject = clean, timings = t)
                r.segmentStart = now
                r.lastPersistAt = now
                r.nextProbeAtMs = scheduler.nextDelaySec(t) * 1000
                run = r
                publish(Phase.WORK)
                if (autoTick) startTicker()
            } finally {
                starting = false
            }
        }
    }

    override fun answerProbe(answer: ProbeAnswer) {
        val r = run ?: return
        if (phase != Phase.PROBE) return
        recordAnswer(r, answer, time.elapsedRealtime())
    }

    override fun takeBreak(reason: BreakReason) {
        val r = run ?: return
        if (phase != Phase.WORK && phase != Phase.BREAK_SUGGESTED) return
        val now = time.elapsedRealtime()
        val work = r.workMs(now)
        val length = r.timings.breakSec

        // Останавливаем учёбу: время перерыва в учёбу не входит.
        r.workBeforeMs = work
        r.segmentStart = null

        r.breakStartedAt = now
        r.breakStartedWall = time.wallClock()
        r.breakEndsAt = now + length * 1000
        r.breakPlannedSec = length
        r.breakReason = reason
        r.breaks += 1
        r.suggestion = null
        publish(Phase.BREAK)
    }

    override fun resumeWork() {
        val r = run ?: return
        val now = time.elapsedRealtime()
        when (phase) {
            Phase.BREAK -> endBreak(r, now)
            Phase.BREAK_SUGGESTED -> {
                // Студент отказался от перерыва: правило молчит quietSec
                // и забывает старые ответы, чтобы не предложить то же самое сразу.
                val work = r.workMs(now)
                if (work - r.blockStartMs >= r.timings.maxBlockSec * 1000) r.blockStartMs = work
                r.suggestion = null
                r.quietUntilMs = work + r.timings.quietSec * 1000
                r.recentAnswers = emptyList()
                publish(Phase.WORK)
            }
            else -> Unit
        }
    }

    override fun finish(emergency: Boolean) {
        val r = run ?: return
        if (!phase.isActive) return
        val now = time.elapsedRealtime()
        if (phase == Phase.BREAK) saveBreak(r, now)
        val workSec = r.workMs(now) / 1000

        val summary = SessionSummary(
            subject = r.subject,
            workSec = workSec,
            breaks = r.breaks,
            onTask = r.answers.count { it == ProbeAnswer.ON_TASK },
            distracted = r.answers.count { it == ProbeAnswer.DISTRACTED },
            blank = r.answers.count { it == ProbeAnswer.BLANK },
            missed = r.answers.count { it == null },
            attempts = r.attemptsAtMs.size,
            emergency = emergency,
        )
        val status = if (emergency) SessionStatus.STOPPED else SessionStatus.DONE
        val endedAt = time.wallClock()
        scope.launch {
            store.finishSession(r.sessionId, endedAt, workSec, r.attemptsAtMs.size, r.breaks, status)
        }

        ticker?.cancel()
        ticker = null
        run = null
        _state.value = SessionState(phase = Phase.FINISHED, subject = r.subject, timings = r.timings, summary = summary)
    }

    override fun reset() {
        if (phase == Phase.FINISHED) _state.value = SessionState()
    }

    // ───────────────────────── вход от сторожа ─────────────────────────

    /**
     * Сторож поймал запрещённое приложение. Возвращает true, если попытка засчитана
     * и надо показать табличку «Сейчас время учёбы». На перерыве сторож спит.
     */
    fun registerExitAttempt(packageName: String, appLabel: String): Boolean {
        val r = run ?: return false
        if (phase != Phase.WORK && phase != Phase.PROBE && phase != Phase.BREAK_SUGGESTED) return false
        val now = time.elapsedRealtime()
        val work = r.workMs(now)
        r.attemptsAtMs += work
        r.blockedPackage = packageName
        r.blockedAppLabel = appLabel
        val id = r.sessionId
        val wall = time.wallClock()
        scope.launch { store.addAttempt(id, wall, work / 1000, packageName, appLabel) }
        publish()
        emit(SessionEvent.ExitBlocked(appLabel))
        evaluateRule(r, now)
        return true
    }

    // ───────────────────────── тик ─────────────────────────

    /** Проверить, не пора ли что-то сделать, и обновить табло. Вызывается раз в секунду. */
    fun tick() {
        val r = run ?: return
        val now = time.elapsedRealtime()
        when (phase) {
            Phase.WORK -> {
                if (evaluateRule(r, now)) return
                if (r.workMs(now) >= r.nextProbeAtMs) {
                    r.probeShownAt = now
                    publish(Phase.PROBE)
                    emit(SessionEvent.ProbeShown)
                    return
                }
            }
            Phase.PROBE -> {
                val shown = r.probeShownAt ?: now
                val intervalEnded = r.workMs(now) - r.blockStartMs >= r.timings.maxBlockSec * 1000
                if (intervalEnded || now - shown >= r.timings.probeTimeoutSec * 1000) {
                    emit(SessionEvent.ProbeTimedOut)
                    recordAnswer(r, null, now)
                    return
                }
            }
            Phase.BREAK -> {
                val ends = r.breakEndsAt ?: now
                if (now >= ends) {
                    endBreak(r, now)
                    emit(SessionEvent.BreakEnded)
                    return
                }
            }
            else -> Unit
        }
        persistIfDue(r, now)
        publish()
    }

    // ───────────────────────── внутренняя кухня ─────────────────────────

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (isActive) {
                delay(TICK_MS)
                tick()
            }
        }
    }

    private fun recordAnswer(r: Run, answer: ProbeAnswer?, now: Long) {
        val work = r.workMs(now)
        r.answers += answer
        if (answer != null) {
            r.answered += 1
            r.recentAnswers = r.recentAnswers.takeLast(2) + answer
        }
        r.probeShownAt = null
        r.nextProbeAtMs = work + scheduler.nextDelaySec(r.timings) * 1000
        val id = r.sessionId
        val wall = time.wallClock()
        scope.launch { store.addProbe(id, wall, work / 1000, answer) }
        publish(Phase.WORK)
        evaluateRule(r, now)
    }

    /** Спросить судью. Возвращает true, если он предложил перерыв. */
    private fun evaluateRule(r: Run, now: Long): Boolean {
        if (phase != Phase.WORK) return false
        val t = r.timings
        val work = r.workMs(now)
        val windowMs = t.attemptsWindowSec * 1000
        val normWindowMs = t.normWindowSec * 1000

        // Норма: сколько попыток было за первые normWindowSec сессии, в пересчёте на окно.
        val norm = if (work >= normWindowMs) {
            r.attemptsAtMs.count { it <= normWindowMs } * t.attemptsWindowSec.toDouble() / t.normWindowSec
        } else {
            null
        }

        val input = RuleInput(
            blockSec = (work - r.blockStartMs) / 1000,
            answers = r.recentAnswers,
            attemptsInWindow = r.attemptsAtMs.count { it > work - windowMs },
            normAttemptsPerWindow = norm,
            quiet = work < r.quietUntilMs,
        )
        val decision = BreakRule.decide(input, t) ?: return false
        r.suggestion = decision
        publish(Phase.BREAK_SUGGESTED)
        emit(SessionEvent.BreakSuggested)
        return true
    }

    private fun endBreak(r: Run, now: Long) {
        saveBreak(r, now)
        r.segmentStart = now
        r.blockStartMs = r.workBeforeMs
        r.recentAnswers = emptyList()
        r.quietUntilMs = 0
        r.nextProbeAtMs = r.workBeforeMs + scheduler.nextDelaySec(r.timings) * 1000
        publish(Phase.WORK)
    }

    private fun saveBreak(r: Run, now: Long) {
        val started = r.breakStartedAt ?: return
        val actualSec = (now - started) / 1000
        val id = r.sessionId
        val wallStart = r.breakStartedWall
        val planned = r.breakPlannedSec
        val reason = r.breakReason
        scope.launch { store.addBreak(id, wallStart, planned, actualSec, reason) }
        r.breakStartedAt = null
        r.breakEndsAt = null
        r.breakPlannedSec = 0
    }

    /** Раз в полминуты сохраняем прогресс: если систему закроет приложение, данные не пропадут. */
    private fun persistIfDue(r: Run, now: Long) {
        if (now - r.lastPersistAt < PERSIST_MS) return
        r.lastPersistAt = now
        val id = r.sessionId
        val workSec = r.workMs(now) / 1000
        val attempts = r.attemptsAtMs.size
        val breaks = r.breaks
        scope.launch { store.updateProgress(id, workSec, attempts, breaks) }
    }

    /** Собрать табло из внутреннего состояния. */
    private fun publish(newPhase: Phase = phase) {
        val r = run ?: return
        val now = time.elapsedRealtime()
        val work = r.workMs(now)
        _state.value = SessionState(
            phase = newPhase,
            subject = r.subject,
            timings = r.timings,
            workSec = work / 1000,
            blockSec = (work - r.blockStartMs) / 1000,
            breakLeftSec = r.breakEndsAt?.let { ((it - now).coerceAtLeast(0) + 999) / 1000 } ?: 0,
            breakTotalSec = r.breakPlannedSec,
            probeLeftSec = r.probeShownAt?.let { (r.timings.probeTimeoutSec - (now - it) / 1000).coerceAtLeast(0) } ?: 0,
            attempts = r.attemptsAtMs.size,
            breaks = r.breaks,
            answered = r.answered,
            recentAnswers = r.recentAnswers,
            suggestion = r.suggestion,
            blockedAppLabel = r.blockedAppLabel,
            blockedPackage = r.blockedPackage,
        )
    }

    private fun emit(event: SessionEvent) {
        _events.tryEmit(event)
    }

    /** Внутренние часы и счётчики одной сессии. Снаружи не видны. */
    private class Run(
        val sessionId: Long,
        val subject: String,
        val timings: Timings,
    ) {
        /** Учёба, накопленная до текущего отрезка, мс. */
        var workBeforeMs = 0L
        /** Начало текущего отрезка учёбы по монотонным часам; null во время перерыва. */
        var segmentStart: Long? = null
        /** Сколько было учёбы, когда начался текущий блок (после последнего перерыва). */
        var blockStartMs = 0L
        /** Когда (по времени учёбы) задать следующий вопрос. */
        var nextProbeAtMs = 0L
        var probeShownAt: Long? = null

        var breakStartedAt: Long? = null
        var breakStartedWall = 0L
        var breakEndsAt: Long? = null
        var breakPlannedSec = 0L
        var breakReason = BreakReason.SUGGESTED
        var breaks = 0

        var suggestion: BreakSuggestion? = null
        var blockedAppLabel: String? = null
        var blockedPackage: String? = null
        var quietUntilMs = 0L
        var answered = 0
        var recentAnswers = emptyList<ProbeAnswer>()
        var lastPersistAt = 0L

        /** Все ответы сессии; null — вопрос остался без ответа. */
        val answers = mutableListOf<ProbeAnswer?>()
        /** Когда (по времени учёбы, мс) были попытки выйти. */
        val attemptsAtMs = mutableListOf<Long>()

        fun workMs(now: Long): Long = workBeforeMs + (segmentStart?.let { now - it } ?: 0L)

    }

    private companion object {
        const val TICK_MS = 1_000L
        const val PERSIST_MS = 30_000L
    }
}
