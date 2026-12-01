package com.geektimer.app.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.HistoryItem
import com.geektimer.app.engine.SessionStatus
import com.geektimer.app.ui.components.ChipTone
import com.geektimer.app.ui.components.GtCard
import com.geektimer.app.ui.components.GtIconButton
import com.geektimer.app.ui.components.GtIcons
import com.geektimer.app.ui.components.SectionLabel
import com.geektimer.app.ui.components.StatusChip
import com.geektimer.app.ui.formatWhen
import com.geektimer.app.ui.longDuration
import com.geektimer.app.ui.plural
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

@Composable
fun HistoryRoute(container: AppContainer, onBack: () -> Unit) {
    val vm: HistoryViewModel = viewModel(factory = HistoryViewModel.factory(container))
    val items by vm.items.collectAsStateWithLifecycle()
    HistoryScreen(items = items, onBack = onBack)
}

@Composable
fun HistoryScreen(items: List<HistoryItem>?, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding(),
    ) {
        TopBar(title = "История", onBack = onBack)
        when {
            items == null -> Unit
            items.isEmpty() -> Text(
                "Здесь появятся законченные сессии. Начни первую на главном экране.",
                style = GtType.Body,
                color = GtColors.Muted,
                modifier = Modifier.padding(20.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { TotalCard(items) }
                items(items, key = { it.id }) { HistoryCard(it) }
            }
        }
    }
}

/** Верхняя строка со стрелкой «назад» — общая для истории и настроек. */
@Composable
fun TopBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GtIconButton(GtIcons.Back, contentDescription = "Назад", onClick = onBack, bordered = false)
        Text(title, style = GtType.H2.copy(fontSize = 24.sp))
    }
}

@Composable
private fun TotalCard(items: List<HistoryItem>) {
    val totalSec = items.sumOf { it.workSec }
    GtCard(Modifier.fillMaxWidth(), radius = 20.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                SectionLabel("Всего в списке")
                Text(longDuration(totalSec), style = GtType.Number.copy(fontSize = 28.sp, lineHeight = 34.sp), color = GtColors.Lime)
            }
            Text(
                "${items.size} ${plural(items.size, "сессия", "сессии", "сессий")}",
                style = GtType.Small,
                color = GtColors.Muted,
            )
        }
    }
}

@Composable
private fun HistoryCard(item: HistoryItem) {
    GtCard(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(item.subject, style = GtType.BodyStrong, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${formatWhen(item.startedAt)} · перерывов: ${item.breaks}",
                    style = GtType.Caption,
                    color = GtColors.Muted,
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${item.workSec / 60} мин", style = GtType.Number.copy(fontSize = 18.sp, lineHeight = 22.sp))
                when (item.status) {
                    SessionStatus.STOPPED -> StatusChip("! Прервано", ChipTone.Coral)
                    SessionStatus.INTERRUPTED -> StatusChip("Оборвалась", ChipTone.Neutral)
                    else -> StatusChip("✓ Выполнено", ChipTone.Lime)
                }
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HistoryPreview() {
    val now = System.currentTimeMillis()
    GeekTimerTheme {
        HistoryScreen(
            items = listOf(
                HistoryItem(1, "Матанализ: пределы", now, 2890, 1, 3, SessionStatus.DONE),
                HistoryItem(2, "Физика: задачи", now - 3 * 86_400_000L, 1080, 0, 5, SessionStatus.STOPPED),
            ),
            onBack = {},
        )
    }
}
