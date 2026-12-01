package com.geektimer.app.engine

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class SessionEngineTest {

    private val time = FakeTime()
    private val store = FakeStore()

    private fun TestScope.newEngine(t: Timings = Timings.Normal) = SessionEngine(
        store = store,
        scope = this,
        timings = { t },
        time = time,
        scheduler = ProbeScheduler(Random(42)),
        autoTick = false,
    )

    private fun TestScope.started(): SessionEngine {
        val engine = newEngine()
        engine.start("  Матанализ ")
        runCurrent()
        return engine
    }

    @Test
    fun configuredIntervalsRepeatAndControlBlocking() = runTest {
        val engine = newEngine(Timings.Demo.copy(probeMinSec = 59, probeMaxSec = 59))
        engine.start("Линал", workMin = 1, breakMin = 2)
        runCurrent()
        time.advanceSec(59)
        engine.tick()
        assertEquals(Phase.PROBE, engine.state.value.phase)
        time.advanceSec(1)
        engine.tick()
        assertEquals(SuggestReason.TOO_LONG, engine.state.value.suggestion?.reason)
        assertEquals(120L, engine.state.value.suggestion?.breakSec)

        engine.resumeWork()
        time.advanceSec(1)
        engine.tick()
        assertEquals(Phase.WORK, engine.state.value.phase)
        time.advanceSec(59)
        engine.tick()
        assertEquals(Phase.BREAK_SUGGESTED, engine.state.value.phase)
        engine.takeBreak(BreakReason.SUGGESTED)
        assertEquals(120L, engine.state.value.breakLeftSec)
        assertFalse(engine.registerExitAttempt("test.app", "Test"))
        time.advanceSec(119)
        engine.tick()
        assertEquals(1L, engine.state.value.breakLeftSec)
        time.advanceSec(1)
        engine.tick()
        assertEquals(Phase.WORK, engine.state.value.phase)
        assertEquals(0L, engine.state.value.blockSec)
        assertEquals(120L, engine.state.value.workSec)
        assertTrue(engine.registerExitAttempt("test.app", "Test"))
        engine.takeBreak(BreakReason.TIRED)
        assertEquals(120L, engine.state.value.breakTotalSec)
    }

    /** Довести сессию до вопроса и ответить. */
    private fun SessionEngine.answerAfter(minutes: Long, answer: ProbeAnswer) {
        time.advanceMin(minutes)
        tick()
        assertEquals(Phase.PROBE, state.value.phase)
        answerProbe(answer)
    }

    @Test
    fun `старт переводит в учёбу и создаёт запись`() = runTest {
        val engine = started()
        assertEquals(Phase.WORK, engine.state.value.phase)
        assertEquals("Матанализ", engine.state.value.subject)
        assertEquals(1, store.sessions.size)
    }

    @Test
    fun `вопрос приходит не позже чем через 10 минут`() = runTest {
        val engine = started()
        time.advanceMin(6)
        engine.tick()
        assertEquals(Phase.WORK, engine.state.value.phase)
        time.advanceMin(4)
        engine.tick()
        assertEquals(Phase.PROBE, engine.state.value.phase)
    }

    @Test
    fun `вопрос без ответа закрывается сам через минуту`() = runTest {
        val engine = started()
        val events = mutableListOf<SessionEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { engine.events.collect { events += it } }

        time.advanceMin(10)
        engine.tick()
        time.advanceSec(60)
        engine.tick()
        runCurrent()

        assertEquals(Phase.WORK, engine.state.value.phase)
        assertTrue(SessionEvent.ProbeTimedOut in events)
        assertNull(store.probes.last())
        assertEquals(0, engine.state.value.answered)
    }

    @Test
    fun `два отвлечения после нормы — предложение перерыва`() = runTest {
        val engine = started()
        engine.answerAfter(10, ProbeAnswer.DISTRACTED)
        assertEquals(Phase.WORK, engine.state.value.phase) // 10 минут — ещё норма
        engine.answerAfter(10, ProbeAnswer.DISTRACTED)

        val s = engine.state.value
        assertEquals(Phase.BREAK_SUGGESTED, s.phase)
        assertEquals(SuggestReason.DISTRACTED, s.suggestion?.reason)
        assertEquals(300L, s.suggestion?.breakSec)
    }

    @Test
    fun `отказ от перерыва — правило молчит`() = runTest {
        val engine = started()
        engine.answerAfter(10, ProbeAnswer.DISTRACTED)
        engine.answerAfter(10, ProbeAnswer.DISTRACTED)
        engine.resumeWork()
        assertEquals(Phase.WORK, engine.state.value.phase)

        time.advanceSec(30)
        engine.tick()
        assertEquals(Phase.WORK, engine.state.value.phase)
    }

    @Test
    fun `перерыв не входит во время учёбы и заканчивается сам`() = runTest {
        val engine = started()
        time.advanceMin(5)
        engine.takeBreak(BreakReason.TIRED)

        var s = engine.state.value
        assertEquals(Phase.BREAK, s.phase)
        assertEquals(300L, s.breakTotalSec)

        time.advanceMin(2)
        engine.tick()
        s = engine.state.value
        assertEquals(Phase.BREAK, s.phase)
        assertEquals(300L, s.workSec)
        assertEquals(180L, s.breakLeftSec)

        time.advanceMin(3)
        engine.tick()
        runCurrent()
        s = engine.state.value
        assertEquals(Phase.WORK, s.phase)
        assertEquals(1, store.breaks.size)

        time.advanceMin(1)
        engine.tick()
        assertEquals(360L, engine.state.value.workSec)
        assertEquals(60L, engine.state.value.blockSec)
    }

    @Test
    fun `частые попытки выйти — предложение перерыва`() = runTest {
        val engine = started()
        time.advanceMin(16) // без tick: вопрос не успевает прийти
        assertTrue(engine.registerExitAttempt("org.telegram.messenger", "Telegram"))
        assertTrue(engine.registerExitAttempt("org.telegram.messenger", "Telegram"))
        assertEquals(Phase.WORK, engine.state.value.phase)
        assertTrue(engine.registerExitAttempt("com.google.android.youtube", "YouTube"))

        val s = engine.state.value
        assertEquals(Phase.BREAK_SUGGESTED, s.phase)
        assertEquals(SuggestReason.RESTLESS, s.suggestion?.reason)
        assertEquals(3, s.attempts)
        assertEquals("YouTube", s.blockedAppLabel)
    }

    @Test
    fun `на перерыве попытки не считаются`() = runTest {
        val engine = started()
        time.advanceMin(1)
        engine.takeBreak(BreakReason.DISTRACTED)
        assertFalse(engine.registerExitAttempt("org.telegram.messenger", "Telegram"))
        assertEquals(0, engine.state.value.attempts)
    }

    @Test
    fun `экстренный выход даёт итог с пометкой`() = runTest {
        val engine = started()
        engine.answerAfter(10, ProbeAnswer.ON_TASK)
        time.advanceMin(10)
        engine.finish(emergency = true)
        runCurrent()

        val s = engine.state.value
        assertEquals(Phase.FINISHED, s.phase)
        assertNotNull(s.summary)
        val summary = s.summary!!
        assertTrue(summary.emergency)
        assertEquals(1200L, summary.workSec)
        assertEquals(1, summary.onTask)
        assertEquals(SessionStatus.STOPPED, store.finishedStatus)

        engine.reset()
        assertEquals(Phase.IDLE, engine.state.value.phase)
    }
}

private class FakeTime : TimeSource {
    var now = 1_000_000L
    override fun elapsedRealtime() = now
    override fun wallClock() = 1_700_000_000_000L + now
    fun advanceMin(m: Long) { now += m * 60_000 }
    fun advanceSec(s: Long) { now += s * 1_000 }
}

private class FakeStore : SessionStore {
    val sessions = mutableListOf<String>()
    val probes = mutableListOf<ProbeAnswer?>()
    val breaks = mutableListOf<BreakReason>()
    var finishedStatus: SessionStatus? = null

    override suspend fun startSession(subject: String, startedAt: Long): Long {
        sessions += subject
        return sessions.size.toLong()
    }
    override suspend fun updateProgress(sessionId: Long, workSec: Long, attempts: Int, breaks: Int) = Unit
    override suspend fun finishSession(sessionId: Long, endedAt: Long, workSec: Long, attempts: Int, breaks: Int, status: SessionStatus) {
        finishedStatus = status
    }
    override suspend fun addProbe(sessionId: Long, at: Long, workSec: Long, answer: ProbeAnswer?) {
        probes += answer
    }
    override suspend fun addAttempt(sessionId: Long, at: Long, workSec: Long, packageName: String, appLabel: String) = Unit
    override suspend fun addBreak(sessionId: Long, startedAt: Long, plannedSec: Long, actualSec: Long, reason: BreakReason) {
        breaks += reason
    }
    override suspend fun closeInterrupted() = Unit
    override fun history(): Flow<List<HistoryItem>> = flowOf(emptyList())
}
