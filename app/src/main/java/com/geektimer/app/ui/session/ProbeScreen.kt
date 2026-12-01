package com.geektimer.app.ui.session

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.geektimer.app.engine.ProbeAnswer
import com.geektimer.app.ui.components.ChipTone
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.GtIcons
import com.geektimer.app.ui.components.StatusChip
import com.geektimer.app.ui.formatClock
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Вопрос о внимании: три ответа, один тап. Таймер учёбы в это время идёт. */
@Composable
fun ProbeScreen(workSec: Long, probeLeftSec: Long, onAnswer: (ProbeAnswer) -> Unit) {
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
            StatusChip("◇ Проверка внимания", ChipTone.Amber)
            Text("${formatClock(workSec)} · идёт", style = GtType.Chip, color = GtColors.Muted)
        }

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(GtColors.Amber.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GtIcons.Target, contentDescription = null, tint = GtColors.Amber, modifier = Modifier.size(32.dp))
            }
            Text("Где сейчас твои мысли?", style = GtType.Title, modifier = Modifier.semantics { heading() })
            Text(
                "Честный ответ помогает понять, когда тебе нужен перерыв. Неправильных ответов здесь нет.",
                style = GtType.Body,
                color = GtColors.Muted,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GtButton(
                text = "По задаче",
                onClick = { onAnswer(ProbeAnswer.ON_TASK) },
                modifier = Modifier.fillMaxWidth(),
                minHeight = 60.dp,
                alignStart = true,
            )
            GtButton(
                text = "Отвлёкся",
                subtitle = "Телефон, мысли о другом",
                onClick = { onAnswer(ProbeAnswer.DISTRACTED) },
                style = GtButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 64.dp,
                alignStart = true,
            )
            GtButton(
                text = "Пустота в голове",
                subtitle = "Читаю, но не понимаю",
                onClick = { onAnswer(ProbeAnswer.BLANK) },
                style = GtButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 64.dp,
                alignStart = true,
            )
            Text(
                "Закроется сам через ${formatClock(probeLeftSec)} — пропуск не считается ошибкой",
                style = GtType.Caption,
                color = GtColors.Subtle,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun ProbePreview() {
    GeekTimerTheme { ProbeScreen(workSec = 1934, probeLeftSec = 42, onAnswer = {}) }
}
