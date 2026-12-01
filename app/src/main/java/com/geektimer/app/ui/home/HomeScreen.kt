package com.geektimer.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.foundation.selection.toggleable
import kotlinx.coroutines.launch
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geektimer.app.engine.Timings
import com.geektimer.app.AppContainer
import com.geektimer.app.ui.components.BrandLogo
import com.geektimer.app.ui.components.ChoiceChip
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtCard
import com.geektimer.app.ui.components.GtIconButton
import com.geektimer.app.ui.components.GtIcons
import com.geektimer.app.ui.components.SectionLabel
import com.geektimer.app.ui.plural
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

@Composable
fun HomeRoute(
    container: AppContainer,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onFixPermissions: () -> Unit,
) {
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.factory(container))
    val ui by vm.ui.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }
    HomeScreen(
        ui = ui,
        subject = vm.subject,
        onSubjectChange = vm::onSubjectChange,
        onStart = vm::start,
        onHideStartWarning = { container.scope.launch { container.settings.hideStartWarning() } },
        onHistory = onHistory,
        onSettings = onSettings,
        onFixPermissions = onFixPermissions,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    ui: HomeUi,
    subject: String,
    onSubjectChange: (String) -> Unit,
    onStart: (Int, Int) -> Unit,
    onHideStartWarning: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onFixPermissions: () -> Unit,
) {
    var workText by rememberSaveable { mutableStateOf(Timings.DEFAULT_WORK_MIN.toString()) }
    var breakText by rememberSaveable { mutableStateOf(Timings.DEFAULT_BREAK_MIN.toString()) }
    val workMin = workText.toIntOrNull() ?: 0
    val breakMin = breakText.toIntOrNull() ?: 0
    val canStart = subject.isNotBlank() && workMin > 0 && breakMin > 0 && ui.skipStartWarning != null
    var showWarning by rememberSaveable { mutableStateOf(false) }
    val start: () -> Unit = {
        if (canStart) {
            if (ui.skipStartWarning == true) onStart(workMin, breakMin) else showWarning = true
        }
    }
    if (showWarning) {
        var skip by rememberSaveable { mutableStateOf(false) }
        fun acceptWarning() {
            if (skip) onHideStartWarning()
            showWarning = false
        }
        AlertDialog(
            onDismissRequest = { showWarning = false },
            title = { Text("Может понадобиться другое приложение?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Если во время учёбы может срочно понадобиться заблокированное приложение, заранее включи для него «Экстренный выход» в настройках GeekTimer.")
                    Row(
                        Modifier.fillMaxWidth().toggleable(value = skip, role = Role.Checkbox, onValueChange = { skip = it }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Checkbox(checked = skip, onCheckedChange = null)
                        Text("Не предупреждать меня больше")
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = canStart, onClick = { acceptWarning(); onStart(workMin, breakMin) }) {
                    Text("Начать")
                }
            },
            dismissButton = {
                TextButton(onClick = { acceptWarning(); onSettings() }) { Text("В настройки") }
            },
        )
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(GtColors.Bg)
            .systemBarsPadding()
            .imePadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            BrandLogo()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GtIconButton(GtIcons.History, contentDescription = "История", onClick = onHistory)
                GtIconButton(GtIcons.Sliders, contentDescription = "Настройки", onClick = onSettings)
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Готов начать?", style = GtType.Display)
                Text(
                    "Выбери задачу, а GeekTimer подскажет, когда отдохнуть.",
                    style = GtType.Body,
                    color = GtColors.Muted,
                )
            }

            if (ui.missingPermissions > 0) {
                PermissionWarning(ui.missingPermissions, onFixPermissions)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SubjectField(value = subject, onValueChange = onSubjectChange, onDone = start)
                if (ui.recent.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SectionLabel("Недавние", modifier = Modifier.align(Alignment.CenterVertically))
                        ui.recent.forEach { item ->
                            ChoiceChip(label = item, selected = subject == item, onClick = { onSubjectChange(item) })
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DurationField("Занятие, мин", workText, { workText = it }, Modifier.weight(1f))
                DurationField("Перерыв, мин", breakText, { breakText = it }, Modifier.weight(1f))
            }
            HowItWorksCard(ui.demoMode)
        }

        HorizontalDivider(color = GtColors.Line)
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GtButton(text = "Начать сессию", onClick = start, enabled = canStart, modifier = Modifier.fillMaxWidth())
            Text(
                text = when {
                    subject.isBlank() -> "Напиши тему или выбери недавнюю"
                    !canStart -> "Укажи длительность занятия и перерыва в минутах"
                    else -> "Досрочное завершение сессии — через 30 секунд"
                },
                style = GtType.Caption,
                color = GtColors.Subtle,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Поле «Над чем работаешь?»: подпись сверху, лаймовая рамка в фокусе. */
@Composable
private fun SubjectField(value: String, onValueChange: (String) -> Unit, onDone: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Над чем работаешь?", style = GtType.BodyStrong.copy(fontSize = 14.sp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = GtType.Body.copy(fontSize = 16.sp, color = GtColors.Ink),
            cursorBrush = SolidColor(GtColors.Lime),
            interactionSource = interaction,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Над чем работаешь?" },
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(shape)
                        .background(GtColors.Raised)
                        .border(1.dp, if (focused) GtColors.Lime else GtColors.Line, shape)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) {
                        Text("Например, подготовка к зачёту", style = GtType.Body.copy(fontSize = 16.sp), color = GtColors.Subtle)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun PermissionWarning(missing: Int, onFix: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GtColors.Amber.copy(alpha = 0.08f))
            .border(1.dp, GtColors.Amber.copy(alpha = 0.35f), shape)
            .clickable(role = Role.Button, onClick = onFix)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(GtIcons.Alert, contentDescription = null, tint = GtColors.Amber, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Не хватает $missing ${plural(missing, "разрешения", "разрешений", "разрешений")}",
                style = GtType.BodyStrong.copy(fontSize = 14.sp),
            )
            Text("Без них блокировка и вопросы могут не сработать", style = GtType.Caption, color = GtColors.Muted)
        }
        Icon(GtIcons.ChevronRight, contentDescription = null, tint = GtColors.Subtle, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun HowItWorksCard(demoMode: Boolean) {
    GtCard(radius = 20.dp, padding = PaddingValues(16.dp)) {
        SectionLabel("Как это работает")
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HowRow(GtIcons.Target, GtColors.Amber, if (demoMode) "Раз в 40–60 секунд — вопрос о внимании" else "Раз в 7–10 минут — вопрос о внимании")
            HowRow(GtIcons.Lock, GtColors.Cyan, "Соцсети на паузе, звонки работают")
            HowRow(GtIcons.Cup, GtColors.Lime, "Когда таймер закончится, GeekTimer предложит перерыв")
        }
    }
}

@Composable
private fun HowRow(icon: ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Text(text, style = GtType.Body.copy(fontSize = 14.sp))
    }
}

@Composable
private fun DurationField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.length <= 3 && it.all { digit -> digit in '0'..'9' }) onChange(it) },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        isError = value.isNotEmpty() && value.toInt() == 0,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(12.dp),
    )
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun HomePreview() {
    GeekTimerTheme {
        HomeScreen(
            ui = HomeUi(recent = listOf("Матанализ", "Английский", "Программирование"), missingPermissions = 2),
            subject = "Матанализ",
            onSubjectChange = {}, onStart = { _, _ -> }, onHideStartWarning = {}, onHistory = {}, onSettings = {}, onFixPermissions = {},
        )
    }
}
