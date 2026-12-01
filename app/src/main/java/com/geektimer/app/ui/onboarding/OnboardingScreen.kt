package com.geektimer.app.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.PermissionKind
import com.geektimer.app.engine.Permissions
import com.geektimer.app.ui.LocalToast
import com.geektimer.app.ui.components.BrandLogo
import com.geektimer.app.ui.components.GtButton
import com.geektimer.app.ui.components.GtButtonStyle
import com.geektimer.app.ui.components.GtCard
import com.geektimer.app.ui.components.GtIcons
import com.geektimer.app.ui.components.PermissionStepRow
import com.geektimer.app.ui.theme.GeekTimerTheme
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

@Composable
fun OnboardingRoute(container: AppContainer, onDone: () -> Unit) {
    val vm: OnboardingViewModel = viewModel(factory = OnboardingViewModel.factory(container))
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = LocalToast.current

    // Уведомления на Android 13+ просим системным окном один раз, дальше — через настройки.
    var askedNotifications by rememberSaveable { mutableStateOf(false) }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refresh()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refresh() }

    // Студент вернулся из настроек с новым разрешением — короткая подсказка.
    var previousLeft by remember { mutableIntStateOf(ui.left) }
    LaunchedEffect(ui.left) {
        if (ui.left < previousLeft) toast.show("Готово: разрешение выдано")
        previousLeft = ui.left
    }

    OnboardingScreen(
        ui = ui,
        onOpen = { kind ->
            if (kind == PermissionKind.NOTIFICATIONS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotifications) {
                askedNotifications = true
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                Permissions.open(context, kind)
            }
        },
        onXiaomiSettings = {
            if (!Permissions.openXiaomiAutostart(context)) Permissions.openAppDetails(context)
        },
        onDone = { vm.finish(onDone) },
    )
}

private data class Step(val kind: PermissionKind, val title: String, val text: String)

private val STEPS = listOf(
    Step(PermissionKind.NOTIFICATIONS, "Уведомления", "Чтобы в шторке было видно, что идёт сессия"),
    Step(PermissionKind.USAGE_ACCESS, "История использования", "Чтобы понимать, какое приложение открыто"),
    Step(PermissionKind.OVERLAY, "Поверх других приложений", "Чтобы показать табличку «Сейчас время учёбы»"),
    Step(PermissionKind.BATTERY, "Батарея без ограничений", "Чтобы телефон не усыпил таймер"),
)

@Composable
fun OnboardingScreen(
    ui: OnboardingUi,
    onOpen: (PermissionKind) -> Unit,
    onXiaomiSettings: () -> Unit,
    onDone: () -> Unit,
) {
    var xiaomiOpen by rememberSaveable { mutableStateOf(ui.isXiaomi) }
    val arrow by animateFloatAsState(if (xiaomiOpen) 180f else 0f, label = "arrow")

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
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            BrandLogo()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Четыре разрешения — и можно учиться", style = GtType.Title.copy(fontSize = 28.sp, lineHeight = 32.sp))
                Text(
                    "GeekTimer работает в фоне и мягко возвращает к задаче. Разрешения нужны только во время сессии.",
                    style = GtType.Body.copy(fontSize = 14.sp),
                    color = GtColors.Muted,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                STEPS.forEachIndexed { index, step ->
                    PermissionStepRow(
                        number = index + 1,
                        title = step.title,
                        text = step.text,
                        granted = ui.granted[step.kind] == true,
                        onOpen = { onOpen(step.kind) },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    Modifier
                        .heightIn(min = 44.dp)
                        .toggleable(value = xiaomiOpen, role = Role.Button, onValueChange = { xiaomiOpen = it }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("У меня Xiaomi, Redmi или POCO", style = GtType.BodyStrong.copy(fontSize = 14.sp), color = GtColors.Cyan)
                    Icon(
                        GtIcons.ChevronDown,
                        contentDescription = null,
                        tint = GtColors.Cyan,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(arrow),
                    )
                }
                AnimatedVisibility(visible = xiaomiOpen) {
                    GtCard {
                        Text(xiaomiHint(), style = GtType.Small, color = GtColors.Muted)
                        GtButton(
                            text = "Открыть автозапуск",
                            onClick = onXiaomiSettings,
                            style = GtButtonStyle.Link,
                            minHeight = 44.dp,
                            compact = true,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            Text(
                "Полностью запретить выход нельзя: звонки, разрешённые приложения и экстренный выход работают всегда.",
                style = GtType.Caption,
                color = GtColors.Subtle,
            )
        }

        HorizontalDivider(color = GtColors.Line)
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            GtButton(
                text = if (ui.left > 0) "Готово · осталось ${ui.left}" else "Готово",
                onClick = onDone,
                enabled = ui.left == 0,
                modifier = Modifier.fillMaxWidth(),
            )
            if (ui.left > 0) {
                GtButton(
                    text = "Пропустить — блокировка может не сработать",
                    onClick = onDone,
                    style = GtButtonStyle.Ghost,
                    minHeight = 44.dp,
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun xiaomiHint() = buildAnnotatedString {
    append("Эти телефоны сами закрывают фоновые приложения. Открой ")
    bold("Настройки → Приложения → GeekTimer")
    append(" и включи ")
    bold("Автозапуск")
    append(", в разделе батареи выбери ")
    bold("«Нет ограничений»")
    append(", а в «Других разрешениях» — ")
    bold("«Всплывающие окна в фоне»")
    append(".")
}

private fun androidx.compose.ui.text.AnnotatedString.Builder.bold(text: String) {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = GtColors.Ink)) { append(text) }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingPreview() {
    GeekTimerTheme {
        OnboardingScreen(
            ui = OnboardingUi(
                granted = mapOf(
                    PermissionKind.NOTIFICATIONS to true,
                    PermissionKind.USAGE_ACCESS to true,
                    PermissionKind.OVERLAY to false,
                    PermissionKind.BATTERY to false,
                ),
            ),
            onOpen = {}, onXiaomiSettings = {}, onDone = {},
        )
    }
}
