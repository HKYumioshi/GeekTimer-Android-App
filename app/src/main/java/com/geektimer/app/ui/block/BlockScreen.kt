package com.geektimer.app.ui.block

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.geektimer.app.ui.components.ChipTone
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.GtIcons
import com.geektimer.app.ui.components.StatusChip
import com.geektimer.app.ui.formatClock
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Табличка поверх соцсети. Спокойно, без стыда: попытка просто записана. */
@Composable
fun BlockScreen(appLabel: String, attempts: Int, workSec: Long, onBack: () -> Unit, onEmergency: (() -> Unit)?) {
    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        StatusChip("● Идёт сессия · ${formatClock(workSec)}", ChipTone.Lime)

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            Box(
                Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(GtColors.Cyan.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(GtIcons.Lock, contentDescription = null, tint = GtColors.Cyan, modifier = Modifier.size(34.dp))
            }
            Text(
                "Сейчас время учёбы",
                style = GtType.Title,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "$appLabel на паузе до конца сессии. Это попытка выйти № $attempts — она просто записана, без штрафов.",
                style = GtType.Body,
                color = GtColors.Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp),
            )
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .clip(shape)
                    .background(GtColors.Surface)
                    .border(1.dp, GtColors.Line, shape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(GtIcons.Phone, contentDescription = null, tint = GtColors.Cyan, modifier = Modifier.size(16.dp))
                Text("Звонки и разрешённые приложения работают", style = GtType.Small, color = GtColors.Muted)
            }
        }

        GtButton("Вернуться к учёбе", onBack, Modifier.fillMaxWidth())
        if (onEmergency != null) {
            var confirming by rememberSaveable { mutableStateOf(false) }
            GtButton(
                text = "Экстренный выход",
                onClick = { confirming = true },
                style = GtButtonStyle.GhostDanger,
                minHeight = 44.dp,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (confirming) {
                var phrase by rememberSaveable { mutableStateOf("") }
                AlertDialog(
                    onDismissRequest = { confirming = false },
                    title = { Text("Завершить сессию?") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Чтобы перейти в $appLabel, введите THIS IS URGENT заглавными буквами.")
                            OutlinedTextField(
                                value = phrase,
                                onValueChange = { phrase = it },
                                singleLine = true,
                                label = { Text("Фраза подтверждения") },
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = onEmergency, enabled = phrase == "THIS IS URGENT") {
                            Text("Завершить сессию")
                        }
                    },
                    dismissButton = { TextButton(onClick = { confirming = false }) { Text("Отмена") } },
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun BlockPreview() {
    GeekTimerTheme { BlockScreen("Telegram", 3, 1934, onBack = {}, onEmergency = {}) }
}
