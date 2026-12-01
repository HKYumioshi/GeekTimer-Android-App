package com.geektimer.app.engine

import com.geektimer.app.engine.ProbeAnswer.BLANK
import com.geektimer.app.engine.ProbeAnswer.DISTRACTED
import com.geektimer.app.engine.ProbeAnswer.ON_TASK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BreakRuleTest {
    private val t = Timings.Normal.copy(maxBlockSec = 90 * 60L, breakSec = 7 * 60L)
    private val min = 60L

    private fun input(
        blockMin: Long,
        answers: List<ProbeAnswer> = emptyList(),
        attempts: Int = 0,
        norm: Double? = null,
        quiet: Boolean = false,
    ) = RuleInput(blockMin * min, answers, attempts, norm, quiet)

    @Test
    fun `в первые 15 минут правило молчит даже при плохих ответах`() {
        assertNull(BreakRule.decide(input(10, listOf(DISTRACTED, DISTRACTED, DISTRACTED)), t))
    }

    @Test
    fun `ровно на 15-й минуте правило уже работает`() {
        val d = BreakRule.decide(input(15, listOf(DISTRACTED, DISTRACTED)), t)
        assertEquals(SuggestReason.DISTRACTED, d?.reason)
    }

    @Test
    fun `два отвлечения из трёх — предложение отдохнуть`() {
        val d = BreakRule.decide(input(20, listOf(ON_TASK, DISTRACTED, DISTRACTED)), t)!!
        assertEquals(SuggestReason.DISTRACTED, d.reason)
        assertEquals(7 * min, d.breakSec)
    }

    @Test
    fun `две пустоты из трёх — предложение отдохнуть из-за усталости`() {
        val d = BreakRule.decide(input(30, listOf(BLANK, ON_TASK, BLANK)), t)!!
        assertEquals(SuggestReason.TIRED, d.reason)
    }

    @Test
    fun `смотрим только на три последних ответа`() {
        assertNull(BreakRule.decide(input(30, listOf(DISTRACTED, DISTRACTED, ON_TASK, ON_TASK, DISTRACTED)), t))
    }

    @Test
    fun `одно отвлечение и одна пустота — не повод`() {
        assertNull(BreakRule.decide(input(30, listOf(DISTRACTED, BLANK, ON_TASK)), t))
    }

    @Test
    fun `длительность отдыха сохраняется после длинного занятия`() {
        val d = BreakRule.decide(input(50, listOf(DISTRACTED, DISTRACTED)), t)!!
        assertEquals(7 * min, d.breakSec)
    }

    @Test
    fun `на 90-й минуте перерыв предлагается в любом случае`() {
        val d = BreakRule.decide(input(90, listOf(ON_TASK, ON_TASK, ON_TASK)), t)!!
        assertEquals(SuggestReason.TOO_LONG, d.reason)
        assertEquals(7 * min, d.breakSec)
    }

    @Test
    fun `отказ от раннего совета не отменяет запланированный перерыв`() {
        assertEquals(SuggestReason.TOO_LONG, BreakRule.decide(input(90, quiet = true), t)?.reason)
    }

    @Test
    fun `попыток вдвое больше нормы — беспокойство`() {
        val d = BreakRule.decide(input(25, attempts = 4, norm = 2.0), t)
        assertEquals(SuggestReason.RESTLESS, d?.reason)
    }

    @Test
    fun `попыток меньше двойной нормы — молчим`() {
        assertNull(BreakRule.decide(input(25, attempts = 3, norm = 2.0), t))
    }

    @Test
    fun `при нулевой норме нужно минимум три попытки`() {
        assertNull(BreakRule.decide(input(25, attempts = 2, norm = 0.0), t))
        assertEquals(SuggestReason.RESTLESS, BreakRule.decide(input(25, attempts = 3, norm = 0.0), t)?.reason)
    }

    @Test
    fun `пока норма не набрана, попытки не учитываются`() {
        assertNull(BreakRule.decide(input(25, attempts = 10, norm = null), t))
    }
}
