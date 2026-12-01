package com.geektimer.app.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geektimer.app.AppContainer
import com.geektimer.app.ui.LocalToast
import com.geektimer.app.ui.components.GtIcons
import com.geektimer.app.ui.components.SwitchRow
import com.geektimer.app.ui.history.TopBar
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

@Composable
fun SettingsRoute(container: AppContainer, onBack: () -> Unit, onPermissions: () -> Unit) {
    val vm: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(container))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }
    SettingsScreen(
        ui = ui,
        onBack = onBack,
        onToggleApp = { row, allowed ->
            vm.setAllowed(row.packageName, allowed)
            toast.show(if (allowed) "${row.label}: разрешено во время сессии" else "${row.label}: на паузе во время сессии")
        },
        onPhoneTap = { toast.show("Звонки работают всегда — их нельзя запретить") },
        onDemoMode = { on ->
            vm.setDemoMode(on)
            toast.show(if (on) "Демо-режим включится со следующей сессии" else "Обычный режим со следующей сессии")
        },
        onEmergency = { row, enabled -> vm.setEmergency(row.packageName, enabled) },
        onPermissions = onPermissions,
    )
}

@Composable
fun SettingsScreen(
    ui: SettingsUi,
    onBack: () -> Unit,
    onToggleApp: (AppRow, Boolean) -> Unit,
    onPhoneTap: () -> Unit,
    onDemoMode: (Boolean) -> Unit,
    onPermissions: () -> Unit,
    onEmergency: (AppRow, Boolean) -> Unit = { _, _ -> },
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding(),
    ) {
        TopBar(title = "Настройки", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp)) {
            item {
                Section("Разрешены во время сессии", "Остальные приложения на паузе, пока идёт учёба. Звонки работают всегда.")
            }
            appList(ui.apps, onToggleApp, onPhoneTap, onEmergency)
            item {
                Section("Разрешения", null, Modifier.padding(top = 26.dp))
                PermissionsRow(ui.grantedPermissions, onPermissions)
                Section(
                    "Для показа",
                    "В демо-режиме вопросы о внимании появляются каждые 40–60 секунд.",
                    Modifier.padding(top = 26.dp),
                )
                Box(
                    Modifier
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GtColors.Surface)
                        .border(1.dp, GtColors.Line, RoundedCornerShape(16.dp)),
                ) {
                    SwitchRow(
                        title = "Демо-режим",
                        subtitle = if (ui.demoMode) "Включён · действует со следующей сессии" else "Выключен",
                        checked = ui.demoMode,
                        onCheckedChange = onDemoMode,
                    )
                }
                Text(
                    "GeekTimer · версия 0.1",
                    style = GtType.Caption,
                    color = GtColors.Subtle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Section(title: String, text: String?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = GtType.H3)
        if (text != null) Text(text, style = GtType.Small, color = GtColors.Muted)
    }
}

/** Список приложений одной карточкой: «Телефон» закреплён сверху, дальше всё по алфавиту. */
private fun LazyListScope.appList(apps: List<AppRow>?, onToggle: (AppRow, Boolean) -> Unit, onPhoneTap: () -> Unit, onEmergency: (AppRow, Boolean) -> Unit) {
    item {
        CardTop {
            SwitchRow(
                title = "Телефон",
                subtitle = "Нельзя выключить: звонки работают всегда",
                checked = true,
                locked = true,
                onCheckedChange = { onPhoneTap() },
                leading = { LetterIcon("Т", GtColors.Lime) },
            )
        }
    }
    if (apps.isNullOrEmpty()) {
        item {
            CardBottom {
                HorizontalDivider(color = GtColors.LineSoft)
                Text(
                    if (apps == null) "Загружаем список приложений…" else "Других приложений не нашлось",
                    style = GtType.Small,
                    color = GtColors.Muted,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        return
    }
    itemsIndexed(apps, key = { _, row -> row.packageName }) { index, row ->
        val last = index == apps.lastIndex
        val body: @Composable () -> Unit = {
            HorizontalDivider(color = GtColors.LineSoft)
            SwitchRow(
                title = row.label,
                subtitle = if (row.allowed) "Разрешено" else "На паузе во время сессии",
                checked = row.allowed,
                onCheckedChange = { onToggle(row, it) },
                leading = { AppIcon(row) },
            )
            if (!row.allowed) {
                SwitchRow(
                    title = "Экстренный выход",
                    subtitle = "Завершить сессию для входа в ${row.label} после ввода фразы",
                    checked = row.emergency,
                    onCheckedChange = { onEmergency(row, it) },
                )
            }
        }
        if (last) CardBottom(body) else CardMiddle(body)
    }
}

@Composable
private fun CardTop(content: @Composable () -> Unit) =
    CardPiece(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp), topPadding = 12.dp, content = content)

@Composable
private fun CardMiddle(content: @Composable () -> Unit) =
    CardPiece(RoundedCornerShape(0.dp), topPadding = 0.dp, content = content)

@Composable
private fun CardBottom(content: @Composable () -> Unit) =
    CardPiece(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp), topPadding = 0.dp, content = content)

/** Кусок общей карточки: у ленивого списка каждая строка — отдельный элемент. */
@Composable
private fun CardPiece(shape: RoundedCornerShape, topPadding: Dp, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = topPadding)
            .clip(shape)
            .background(GtColors.Surface),
    ) { content() }
}

@Composable
private fun AppIcon(row: AppRow) {
    val bitmap = row.icon
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
    } else {
        LetterIcon(row.label.take(1).uppercase(), GtColors.Cyan)
    }
}

@Composable
private fun LetterIcon(letter: String, color: Color) {
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(GtColors.Raised),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, style = GtType.BodyStrong.copy(fontSize = 14.sp), color = color)
    }
}

@Composable
private fun PermissionsRow(granted: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(GtColors.Raised)
            .border(1.dp, GtColors.Line, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Проверить разрешения", style = GtType.BodyStrong)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "$granted из 4",
                style = GtType.Chip,
                color = if (granted == 4) GtColors.Lime else GtColors.Amber,
            )
            Icon(GtIcons.ChevronRight, contentDescription = null, tint = GtColors.Subtle, modifier = Modifier.size(18.dp))
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun SettingsPreview() {
    GeekTimerTheme {
        SettingsScreen(
            ui = SettingsUi(
                apps = listOf(
                    AppRow("com.android.calculator2", "Калькулятор", null, true),
                    AppRow("org.telegram.messenger", "Telegram", null, false),
                    AppRow("com.google.android.youtube", "YouTube", null, false),
                ),
                grantedPermissions = 3,
            ),
            onBack = {}, onToggleApp = { _, _ -> }, onPhoneTap = {}, onDemoMode = {}, onPermissions = {},
        )
    }
}
