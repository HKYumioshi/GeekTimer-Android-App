package com.geektimer.app.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geektimer.app.engine.Phase
import com.geektimer.app.engine.SessionState
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.TimerRing
import com.geektimer.app.ui.formatClock
import com.geektimer.app.ui.probeRangeText
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Табло учёбы: обратный отсчёт до перерыва. */
@Composable
fun SessionScreen(state: SessionState, onBreak: () -> Unit, onFinish: () -> Unit) {
    val t = state.timings
    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding(),
    ) {
        Text(
            state.subject,
            style = GtType.H2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp),
        )

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            // На маленьких экранах кольцо уменьшается, чтобы влезли кнопки.
            val ring = minOf(280.dp, maxHeight - 64.dp, maxWidth - 40.dp).coerceAtLeast(28.dp)
            val clock = formatClock(t.maxBlockSec - state.blockSec)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimerRing(
                    progress = state.blockSec.toFloat() / t.maxBlockSec,
                    color = GtColors.Lime,
                    diameter = ring,
                ) {
                    Text(clock, style = GtType.Timer, fontSize = if (clock.length > 5) 44.sp else 60.sp, maxLines = 1)
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Следующий вопрос — в случайный момент через ${probeRangeText(t)}",
                    style = GtType.Small,
                    color = GtColors.Muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
            }
        }

        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GtButton("Перерыв", onBreak, Modifier.weight(1f), style = GtButtonStyle.Secondary)
            GtButton("Закончить", onFinish, Modifier.weight(1f), style = GtButtonStyle.DangerOutline)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SessionPreview() {
    GeekTimerTheme {
        SessionScreen(
            state = SessionState(phase = Phase.WORK, subject = "Матанализ: пределы", workSec = 1934, blockSec = 934),
            onBreak = {}, onFinish = {},
        )
    }
}
