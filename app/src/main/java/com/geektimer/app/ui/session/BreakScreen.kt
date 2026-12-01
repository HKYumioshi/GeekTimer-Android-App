package com.geektimer.app.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geektimer.app.ui.components.ChipTone
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.GtCard
import com.geektimer.app.ui.components.SectionLabel
import com.geektimer.app.ui.components.StatusChip
import com.geektimer.app.ui.components.TimerRing
import com.geektimer.app.ui.formatClock
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Перерыв: дуга тает до нуля, блокировка спит, сессия продолжится сама. */
@Composable
fun BreakScreen(breakLeftSec: Long, breakTotalSec: Long, onReturn: () -> Unit) {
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
            StatusChip("‖ Перерыв", ChipTone.Cyan)
            StatusChip("Блокировка на паузе", ChipTone.Neutral)
        }

        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val ring = minOf(240.dp, maxHeight - 60.dp, maxWidth).coerceAtLeast(24.dp)
            val clock = formatClock(breakLeftSec)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TimerRing(
                    progress = if (breakTotalSec > 0) breakLeftSec.toFloat() / breakTotalSec else 0f,
                    color = GtColors.Cyan,
                    diameter = ring,
                    stroke = 12.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            clock,
                            style = GtType.Timer.copy(fontSize = if (clock.length > 5) 40.sp else 52.sp, lineHeight = 56.sp),
                            maxLines = 1,
                            modifier = Modifier.semantics { contentDescription = "Осталось перерыва $clock" },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("ОСТАЛОСЬ", style = GtType.Label, color = GtColors.Cyan)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Когда время выйдет, сессия продолжится сама",
                    style = GtType.Small.copy(fontSize = 14.sp),
                    color = GtColors.Muted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        GtCard(Modifier.fillMaxWidth()) {
            SectionLabel("Чем заняться")
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Tip("Встань и пройдись по комнате")
                Tip("Посмотри вдаль 20 секунд")
                Tip("Выпей воды, телефон отложи")
            }
        }
        GtButton(
            text = "Вернуться раньше",
            onClick = onReturn,
            style = GtButtonStyle.Secondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
        )
    }
}

@Composable
private fun Tip(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(GtColors.Lime),
        )
        Text(text, style = GtType.Body.copy(fontSize = 14.sp))
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun BreakPreview() {
    GeekTimerTheme { BreakScreen(breakLeftSec = 252, breakTotalSec = 300, onReturn = {}) }
}
