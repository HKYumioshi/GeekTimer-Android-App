package com.geektimer.app.engine

/** Всё, что судья знает о текущем блоке учёбы. */
data class RuleInput(
    /** Учёба с последнего перерыва, с. */
    val blockSec: Long,
    /** Ответы с начала блока (или с отказа от перерыва), без пропусков. */
    val answers: List<ProbeAnswer>,
    /** Попытки выйти за последнее окно Timings.attemptsWindowSec. */
    val attemptsInWindow: Int,
    /** Обычное число попыток за такое же окно; null, пока норма не набрана. */
    val normAttemptsPerWindow: Double?,
    /** Студент недавно отказался от перерыва — правило молчит. */
    val quiet: Boolean,
)

/**
 * Правило перерыва — «судья». Чистая функция: никакого Android,
 * только числа на входе и решение на выходе. Поэтому покрыто юнит-тестами.
 */
object BreakRule {
    /** Попыток в окне должно быть не меньше этого, даже если норма почти нулевая. */
    const val MIN_ATTEMPTS = 3

    fun decide(input: RuleInput, t: Timings): BreakSuggestion? {
        // Верхняя рамка: перерыв нужен при любом фокусе.
        if (input.blockSec >= t.maxBlockSec) {
            return BreakSuggestion(SuggestReason.TOO_LONG, t.breakSec)
        }

        // Первые минуты блока — норма, правило ничего не решает.
        if (input.quiet || input.blockSec < t.normWindowSec) return null

        val last3 = input.answers.takeLast(3)

        if (last3.count { it == ProbeAnswer.BLANK } >= 2) {
            return BreakSuggestion(SuggestReason.TIRED, t.breakSec)
        }
        if (last3.count { it == ProbeAnswer.DISTRACTED } >= 2) {
            return BreakSuggestion(SuggestReason.DISTRACTED, t.breakSec)
        }

        val norm = input.normAttemptsPerWindow
        if (norm != null && input.attemptsInWindow >= maxOf(MIN_ATTEMPTS.toDouble(), 2 * norm)) {
            return BreakSuggestion(SuggestReason.RESTLESS, t.breakSec)
        }
        return null
    }
}
