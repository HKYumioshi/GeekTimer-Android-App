package com.geektimer.app.engine

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * ДОГОВОР МЕЖДУ ПОЛОВИНАМИ.
 *
 * Двигатель выставляет «табло» (SessionState) и поток событий (SessionEvent).
 * Экраны только смотрят на табло и нажимают «кнопки» из SessionCommands.
 * Фазы переключает только двигатель.
 */

/** Фаза сессии. По ней экраны решают, что показать. */
enum class Phase {
    IDLE,             // сессии нет
    WORK,             // учёба
    PROBE,            // висит вопрос о внимании
    BREAK_SUGGESTED,  // правило предлагает перерыв
    BREAK,            // перерыв с обратным отсчётом
    FINISHED;         // сессия закончена, показываем итог

    /** Сессия идёт: таймер тикает, сервис должен работать. */
    val isActive: Boolean
        get() = this == WORK || this == PROBE || this == BREAK_SUGGESTED || this == BREAK
}

/** Ответ на вопрос «Где сейчас твои мысли?». */
enum class ProbeAnswer { ON_TASK, DISTRACTED, BLANK }

/** Почему начался перерыв. */
enum class BreakReason { SUGGESTED, TIRED, DISTRACTED }

/** Почему правило предложило перерыв. */
enum class SuggestReason {
    DISTRACTED,  // 2 из 3 последних ответов — «Отвлёкся»
    TIRED,       // 2 из 3 последних ответов — «Пустота в голове»
    RESTLESS,    // попыток выйти вдвое больше обычного
    TOO_LONG,    // учёба без перерыва дошла до верхней рамки
}

/** Как закончилась сессия (хранится в базе). */
enum class SessionStatus { ACTIVE, DONE, STOPPED, INTERRUPTED }

/** Решение правила: предложить перерыв такой длины. */
data class BreakSuggestion(
    val reason: SuggestReason,
    val breakSec: Long,
)

/** Итог законченной сессии — для экрана итога. */
data class SessionSummary(
    val subject: String,
    val workSec: Long,
    val breaks: Int,
    val onTask: Int,
    val distracted: Int,
    val blank: Int,
    val missed: Int,
    val attempts: Int,
    /** Сессию прервали экстренным выходом. */
    val emergency: Boolean,
) {
    val answered: Int get() = onTask + distracted + blank
}

/** Строка истории. */
data class HistoryItem(
    val id: Long,
    val subject: String,
    val startedAt: Long,
    val workSec: Long,
    val breaks: Int,
    val attempts: Int,
    val status: SessionStatus,
)

/** «Табло»: всё, что экраны знают о текущей сессии. */
data class SessionState(
    val phase: Phase = Phase.IDLE,
    val subject: String = "",
    /** Тайминги этой сессии (обычные или ускоренные демо). */
    val timings: Timings = Timings.Normal,
    /** Чистое время учёбы, без перерывов. */
    val workSec: Long = 0,
    /** Учёба с последнего перерыва — по нему растёт кольцо. */
    val blockSec: Long = 0,
    val breakLeftSec: Long = 0,
    val breakTotalSec: Long = 0,
    /** Сколько секунд вопрос ещё подождёт ответа. */
    val probeLeftSec: Long = 0,
    val attempts: Int = 0,
    val breaks: Int = 0,
    /** Сколько вопросов получили ответ (без пропущенных). */
    val answered: Int = 0,
    /** До трёх последних ответов, на которые смотрит правило. */
    val recentAnswers: List<ProbeAnswer> = emptyList(),
    val suggestion: BreakSuggestion? = null,
    /** Какое приложение сторож вернул последним. */
    val blockedAppLabel: String? = null,
    val blockedPackage: String? = null,
    /** Заполнен только в фазе FINISHED. */
    val summary: SessionSummary? = null,
)

/** Разовые события. Экраны показывают по ним подсказки, сервис — уведомления. */
sealed interface SessionEvent {
    data object ProbeShown : SessionEvent
    data object ProbeTimedOut : SessionEvent
    data object BreakSuggested : SessionEvent
    data object BreakEnded : SessionEvent
    data class ExitBlocked(val appLabel: String) : SessionEvent
}

/** «Кнопки»: что экраны могут попросить у двигателя. Вызывать с главного потока. */
interface SessionCommands {
    val state: StateFlow<SessionState>
    val events: SharedFlow<SessionEvent>

    fun start(subject: String, workMin: Int = Timings.DEFAULT_WORK_MIN, breakMin: Int = Timings.DEFAULT_BREAK_MIN)
    fun answerProbe(answer: ProbeAnswer)
    fun takeBreak(reason: BreakReason)

    /** Вернуться к учёбе: досрочно из перерыва или отказавшись от предложенного. */
    fun resumeWork()

    /** Закончить сессию. emergency = экстренный выход, в истории пометка «Прервано». */
    fun finish(emergency: Boolean = false)

    /** Закрыть итог и вернуться в фазу IDLE. */
    fun reset()
}
