package com.geektimer.app.ui.summary

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.SessionSummary
import com.geektimer.app.ui.components.ChipTone
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.GtCard
import com.geektimer.app.ui.components.SectionLabel
import com.geektimer.app.ui.components.StatCard
import com.geektimer.app.ui.components.StatusChip
import com.geektimer.app.ui.plural
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtFonts
import com.geektimer.app.ui.theme.GtType

@Composable
fun SummaryRoute(container: AppContainer, onHome: () -> Unit, onHistory: () -> Unit) {
    val state by container.engine.state.collectAsStateWithLifecycle()
    // Итог исчезает с табло после reset(), а экран ещё уезжает — держим последний.
    var shown by remember { mutableStateOf(state.summary) }
    LaunchedEffect(state.summary) { state.summary?.let { shown = it } }

    val close: (() -> Unit) -> Unit = { next ->
        container.engine.reset()
        next()
    }
    BackHandler { close(onHome) }

    val summary = state.summary ?: shown
    if (summary == null) {
        Box(Modifier.fillMaxSize().background(GtColors.Bg))
    } else {
        SummaryScreen(summary, onHome = { close(onHome) }, onHistory = { close(onHistory) })
    }
}

@Composable
fun SummaryScreen(summary: SessionSummary, onHome: () -> Unit, onHistory: () -> Unit) {
    val short = summary.workSec < 60
    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (summary.emergency) {
                StatusChip("! Прервано экстренным выходом", ChipTone.Coral)
            } else {
                StatusChip("✓ Сессия завершена", ChipTone.Lime)
            }

            Column {
                Text(summary.subject, style = GtType.Body, color = GtColors.Muted)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (short) "${summary.workSec}" else "${summary.workSec / 60}",
                        style = TextStyle(
                            fontFamily = GtFonts.Mono,
                            fontWeight = GtType.Number.fontWeight,
                            fontSize = 72.sp,
                            lineHeight = 78.sp,
                            letterSpacing = (-3).sp,
                        ),
                        color = GtColors.Lime,
                    )
                    Text(if (short) "с" else "мин", style = GtType.H2, modifier = Modifier.padding(bottom = 12.dp))
                }
                Text("работы над задачей", style = GtType.Body.copy(fontSize = 14.sp), color = GtColors.Muted)
            }

            AnswersCard(summary)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("${summary.breaks}", plural(summary.breaks, "перерыв", "перерыва", "перерывов"), Modifier.weight(1f))
                StatCard("${summary.attempts}", "попыток выйти", Modifier.weight(1f))
            }

            Text(
                "Отвлечения — это данные, а не провал. По ним GeekTimer учится предлагать перерыв вовремя.",
                style = GtType.Small,
                color = GtColors.Muted,
            )
        }

        HorizontalDivider(color = GtColors.Line)
        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GtButton("История", onHistory, Modifier.weight(1f), style = GtButtonStyle.Secondary)
            GtButton("На главную", onHome, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AnswersCard(summary: SessionSummary) {
    val total = summary.answered
    GtCard(Modifier.fillMaxWidth(), radius = 20.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SectionLabel("Ответы на вопросы")
            Text(
                if (total > 0) "$total ${plural(total, "ответ", "ответа", "ответов")}" else "вопросов не было",
                style = GtType.Chip,
                color = GtColors.Muted,
            )
        }
        Row(
            Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(GtColors.Raised),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (total > 0) {
                listOf(
                    summary.onTask to GtColors.Lime,
                    summary.distracted to GtColors.Amber,
                    summary.blank to GtColors.Blue,
                ).filter { it.first > 0 }.forEach { (count, color) ->
                    Box(
                        Modifier
                            .weight(count.toFloat())
                            .fillMaxHeight()
                            .background(color),
                    )
                }
            }
        }
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LegendRow(GtColors.Lime, "По задаче", summary.onTask)
            LegendRow(GtColors.Amber, "Отвлёкся", summary.distracted)
            LegendRow(GtColors.Blue, "Пустота в голове", summary.blank)
            if (summary.missed > 0) LegendRow(GtColors.Line, "Без ответа", summary.missed)
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String, count: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(label, style = GtType.Small, modifier = Modifier.weight(1f))
        Text("$count", style = GtType.Chip.copy(fontSize = 13.sp))
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SummaryPreview() {
    GeekTimerTheme {
        SummaryScreen(
            summary = SessionSummary("Матанализ: пределы", 2890, 1, 4, 1, 1, 0, 3, emergency = false),
            onHome = {}, onHistory = {},
        )
    }
}
