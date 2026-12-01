package com.geektimer.app.ui.session

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.plural
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType
import com.geektimer.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/** Затемнение. Тап по нему закрывает окно. Само окно лежит сверху и забирает свои нажатия. */
@Composable
private fun ScrimLayer(onDismiss: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(GtColors.Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "Закрыть",
                    onClick = onDismiss,
                ),
        )
        content()
    }
}

/** Пустой обработчик: нажатия по фону окна не проваливаются на затемнение. */
private fun Modifier.consumeTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }

/** Лист снизу после кнопки «Перерыв»: устал или отвлекает. */
@Composable
fun ReasonSheet(onTired: () -> Unit, onDistracted: () -> Unit, onCancel: () -> Unit) {
    val reduced = LocalReducedMotion.current
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    ScrimLayer(onDismiss = onCancel) {
        AnimatedVisibility(
            visibleState = shown,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(if (reduced) 0 else 240)) { it },
        ) {
            val shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(GtColors.Surface)
                    .border(1.dp, GtColors.Line, shape)
                    .consumeTaps()
                    .semantics { paneTitle = "Почему перерыв?" }
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 40.dp, height = 4.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(GtColors.Line),
                )
                Text("Почему перерыв?", style = GtType.H2, modifier = Modifier.padding(top = 6.dp))
                Text(
                    "Так GeekTimer лучше поймёт, когда предлагать отдых. Ответ попадёт в статистику сессии.",
                    style = GtType.Small.copy(lineHeight = GtType.Body.lineHeight),
                    color = GtColors.Muted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GtButton(
                        text = "Устал",
                        subtitle = "Голова не варит",
                        onClick = onTired,
                        style = GtButtonStyle.Secondary,
                        alignStart = true,
                        minHeight = 76.dp,
                        modifier = Modifier.weight(1f),
                    )
                    GtButton(
                        text = "Отвлекает",
                        subtitle = "Тянет в телефон",
                        onClick = onDistracted,
                        style = GtButtonStyle.Secondary,
                        alignStart = true,
                        minHeight = 76.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                GtButton(
                    text = "Отмена",
                    onClick = onCancel,
                    style = GtButtonStyle.Ghost,
                    minHeight = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private const val EXIT_DELAY_SEC = 30

@Composable
fun FinishEarlyDialog(
    workSec: Long,
    answered: Int,
    onStay: () -> Unit,
    onFinish: () -> Unit,
) {
    var left by rememberSaveable { mutableIntStateOf(EXIT_DELAY_SEC) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1_000)
            left -= 1
        }
    }
    val locked = left > 0
    val progress by animateFloatAsState(
        targetValue = (EXIT_DELAY_SEC - left).toFloat() / EXIT_DELAY_SEC,
        animationSpec = tween(900, easing = LinearEasing),
        label = "delay",
    )
    val minutes = (workSec / 60).coerceAtLeast(1)
    val reduced = LocalReducedMotion.current
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }

    ScrimLayer(onDismiss = onStay) {
        AnimatedVisibility(
            visibleState = shown,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(20.dp),
            enter = fadeIn(tween(if (reduced) 0 else 200)),
        ) {
            val shape = RoundedCornerShape(20.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(GtColors.Surface)
                    .border(1.dp, GtColors.Line, shape)
                    .consumeTaps()
                    .semantics { paneTitle = "Досрочный выход" }
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Закончить сессию?", style = GtType.H2)
                Text(
                    "Сделано: $minutes мин учёбы и $answered ${plural(answered, "ответ", "ответа", "ответов")} на вопросы. " +
                        "Если просто отвлёкся, проще вернуться, чем начинать заново.",
                    style = GtType.Small.copy(lineHeight = GtType.Body.lineHeight),
                    color = GtColors.Muted,
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(GtColors.Raised),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress)
                                .clip(RoundedCornerShape(99.dp))
                                .background(GtColors.Cyan),
                        )
                    }
                    Text(
                        if (locked) "КНОПКА ОТКРОЕТСЯ ЧЕРЕЗ $left С" else "МОЖНО ЗАКОНЧИТЬ",
                        style = GtType.Label,
                        color = GtColors.Subtle,
                    )
                }
                GtButton("Остаться", onStay, Modifier.fillMaxWidth())
                GtButton(
                    text = if (locked) "Закончить через $left с" else "Закончить",
                    onClick = onFinish,
                    enabled = !locked,
                    style = GtButtonStyle.Danger,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun FinishDialogPreview() {
    GeekTimerTheme {
        FinishEarlyDialog(workSec = 1934, answered = 4, onStay = {}, onFinish = {})
    }
}
