package com.geektimer.app.engine

import kotlin.random.Random

/**
 * Все числа, от которых зависит поведение сессии, в одном месте.
 * Это стартовые значения, а не доказанные: их подбирают на пилоте.
 */
data class Timings(
    /** Вопрос приходит через случайное время из этого диапазона. */
    val probeMinSec: Long,
    val probeMaxSec: Long,
    /** Столько вопрос ждёт ответа, потом закрывается сам. */
    val probeTimeoutSec: Long,
    /** Первые минуты блока правило молчит и запоминает норму попыток. */
    val normWindowSec: Long,
    /** Окно, в котором считаем попытки выйти. */
    val attemptsWindowSec: Long,
    val maxBlockSec: Long,
    val breakSec: Long,
    /** Сколько правило молчит после «Продолжить учиться». */
    val quietSec: Long,
) {
    companion object {
        const val DEFAULT_WORK_MIN = 25
        const val DEFAULT_BREAK_MIN = 5

        val Normal = Timings(
            probeMinSec = 7L * 60,
            probeMaxSec = 10L * 60,
            probeTimeoutSec = 60L,
            normWindowSec = 15L * 60,
            attemptsWindowSec = 10L * 60,
            maxBlockSec = DEFAULT_WORK_MIN * 60L,
            breakSec = DEFAULT_BREAK_MIN * 60L,
            quietSec = 10L * 60,
        )

        /** Демо-режим для показа на защите: вопросы и оценка внимания приходят быстрее. */
        val Demo = Timings(
            probeMinSec = 40L,
            probeMaxSec = 60L,
            probeTimeoutSec = 20L,
            normWindowSec = 90L,
            attemptsWindowSec = 60L,
            maxBlockSec = DEFAULT_WORK_MIN * 60L,
            breakSec = DEFAULT_BREAK_MIN * 60L,
            quietSec = 60L,
        )
    }
}

/** Будильник со случайным временем: через сколько секунд задать следующий вопрос. */
class ProbeScheduler(private val random: Random = Random.Default) {
    fun nextDelaySec(t: Timings): Long = random.nextLong(t.probeMinSec, t.probeMaxSec + 1)
}
