package com.geektimer.app.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geektimer.app.engine.BreakSuggestion
import com.geektimer.app.engine.Phase
import com.geektimer.app.engine.ProbeAnswer
import com.geektimer.app.engine.SessionState
import com.geektimer.app.engine.SuggestReason
import com.geektimer.app.ui.components.ChipTone
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.GtCard
import com.geektimer.app.ui.components.SectionLabel
import com.geektimer.app.ui.components.StatusChip
import com.geektimer.app.ui.formatClock
import com.geektimer.app.ui.shortDuration
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Правило предлагает перерыв. Решает студент: отдохнуть или продолжить. */
@Composable
fun SuggestScreen(state: SessionState, onRest: () -> Unit, onContinue: () -> Unit) {
    val suggestion = state.suggestion
    val breakSec = suggestion?.breakSec ?: state.timings.breakSec
    val (title, text) = suggestionCopy(suggestion?.reason, state.blockSec)

    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 24.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusChip("◇ Совет", ChipTone.Cyan)
            Text("${formatClock(state.workSec)} · идёт", style = GtType.Chip, color = GtColors.Muted)
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            Text(title, style = GtType.Title, modifier = Modifier.semantics { heading() })
            Text(text, style = GtType.Body, color = GtColors.Muted)
            if (state.recentAnswers.isNotEmpty()) {
                GtCard(Modifier.fillMaxWidth()) {
                    SectionLabel("Последние ответы")
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.recentAnswers.forEach { AnswerChip(it) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    formatClock(breakSec),
                    style = TextStyle(
                        fontFamily = GtType.Number.fontFamily,
                        fontWeight = GtType.Number.fontWeight,
                        fontSize = 46.sp,
                        lineHeight = 50.sp,
                        letterSpacing = (-1.5).sp,
                    ),
                    color = GtColors.Lime,
                )
                Text(
                    "перерыв, учишься ${state.blockSec / 60} мин подряд",
                    style = GtType.Body,
                    color = GtColors.Muted,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GtButton("Отдохнуть ${shortDuration(breakSec)}", onRest, Modifier.fillMaxWidth())
            GtButton("Продолжить учиться", onContinue, Modifier.fillMaxWidth(), style = GtButtonStyle.Secondary)
        }
    }
}

@Composable
private fun AnswerChip(answer: ProbeAnswer) = when (answer) {
    ProbeAnswer.ON_TASK -> StatusChip("✓ По задаче", ChipTone.Lime)
    ProbeAnswer.DISTRACTED -> StatusChip("✕ Отвлёкся", ChipTone.Amber)
    ProbeAnswer.BLANK -> StatusChip("○ Пустота", ChipTone.Blue)
}

/** Заголовок и объяснение — честно говорим, почему правило так решило. */
private fun suggestionCopy(reason: SuggestReason?, blockSec: Long): Pair<String, String> = when (reason) {
    SuggestReason.TIRED -> "Похоже, голова устала" to
        "2 из 3 последних ответов — «Пустота в голове». Это похоже на усталость: лучше отдохнуть сейчас, чем досиживать."
    SuggestReason.DISTRACTED -> "Похоже, внимание падает" to
        "2 из 3 последних ответов — «Отвлёкся». Короткий перерыв обычно помогает лучше, чем силой держать фокус."
    SuggestReason.RESTLESS -> "Тянет выйти из учёбы" to
        "Попыток открыть другие приложения стало вдвое больше обычного. Короткий перерыв поможет вернуть фокус."
    SuggestReason.TOO_LONG -> "Ты учишься ${blockSec / 60} мин подряд" to
        "Запланированное время занятия прошло. Начать перерыв?"
    null -> "Пора на перерыв" to "Короткий перерыв обычно помогает лучше, чем силой держать фокус."
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SuggestPreview() {
    GeekTimerTheme {
        SuggestScreen(
            state = SessionState(
                phase = Phase.BREAK_SUGGESTED,
                workSec = 1934,
                blockSec = 1934,
                recentAnswers = listOf(ProbeAnswer.ON_TASK, ProbeAnswer.DISTRACTED, ProbeAnswer.DISTRACTED),
                suggestion = BreakSuggestion(SuggestReason.DISTRACTED, 300),
            ),
            onRest = {}, onContinue = {},
        )
    }
}
