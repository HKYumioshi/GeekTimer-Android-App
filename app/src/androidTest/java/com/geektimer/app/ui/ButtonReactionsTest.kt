package com.geektimer.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.geektimer.app.engine.BreakSuggestion
import com.geektimer.app.engine.PermissionKind
import com.geektimer.app.engine.Phase
import com.geektimer.app.engine.ProbeAnswer
import com.geektimer.app.engine.SessionState
import com.geektimer.app.engine.SessionSummary
import com.geektimer.app.engine.SuggestReason
import com.geektimer.app.ui.block.BlockScreen
import com.geektimer.app.ui.home.HomeScreen
import com.geektimer.app.ui.home.HomeUi
import com.geektimer.app.ui.onboarding.OnboardingScreen
import com.geektimer.app.ui.onboarding.OnboardingUi
import com.geektimer.app.ui.session.BreakScreen
import com.geektimer.app.ui.session.FinishEarlyDialog
import com.geektimer.app.ui.session.ProbeScreen
import com.geektimer.app.ui.session.ReasonSheet
import com.geektimer.app.ui.session.SessionScreen
import com.geektimer.app.ui.session.SuggestScreen
import com.geektimer.app.ui.settings.AppRow
import com.geektimer.app.ui.settings.SettingsScreen
import com.geektimer.app.ui.settings.SettingsUi
import com.geektimer.app.ui.summary.SummaryScreen
import com.geektimer.app.ui.theme.GeekTimerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Тесты реакции кнопок: каждая кнопка вызывает свою команду, неактивные не нажимаются.
 * Экраны проверяются отдельно от двигателя — им подаётся готовое табло.
 * Запуск: подключённый телефон или эмулятор → правый клик по файлу → Run.
 */
@RunWith(AndroidJUnit4::class)
class ButtonReactionsTest {

    @get:Rule
    val rule = createComposeRule()

    private val log = mutableListOf<String>()

    private fun show(content: @Composable () -> Unit) {
        rule.setContent { GeekTimerTheme { content() } }
    }

    private fun tap(text: String) {
        rule.onNodeWithText(text).performClick()
    }

    @Test
    fun onboarding_doneLockedUntilAllGranted() {
        show {
            OnboardingScreen(
                ui = OnboardingUi(granted = PermissionKind.entries.associateWith { it != PermissionKind.BATTERY }),
                onOpen = { log += "open:$it" },
                onXiaomiSettings = {},
                onDone = { log += "done" },
            )
        }
        rule.onNodeWithText("Готово · осталось 1").assertIsNotEnabled()
        tap("Открыть")
        assertEquals(listOf("open:BATTERY"), log)
    }

    @Test
    fun onboarding_doneWhenAllGranted() {
        show {
            OnboardingScreen(
                ui = OnboardingUi(granted = PermissionKind.entries.associateWith { true }),
                onOpen = {}, onXiaomiSettings = {}, onDone = { log += "done" },
            )
        }
        rule.onNodeWithText("Готово").assertIsEnabled().performClick()
        assertEquals(listOf("done"), log)
    }

    @Test
    fun home_startDisabledWithoutSubject() {
        show { home(subject = "") }
        rule.onNodeWithText("Начать сессию").assertIsNotEnabled()
        rule.onNodeWithText("Напиши тему или выбери недавнюю").assertExists()
    }

    @Test
    fun home_buttonsReact() {
        show { home(subject = "Матанализ") }
        rule.onNodeWithText("Начать сессию").assertIsEnabled().performClick()
        assertEquals(emptyList<String>(), log)
        tap("Не предупреждать меня больше")
        tap("Начать")
        rule.onNodeWithContentDescription("История").performClick()
        rule.onNodeWithContentDescription("Настройки").performClick()
        rule.onNodeWithText("Досрочный выход").assertDoesNotExist()
        tap("Английский")
        assertEquals(listOf("skip", "start:25/5", "history", "settings", "subject:Английский"), log)
    }

    @Test
    fun home_customDurationsReachStart() {
        show { home(subject = "Линал", skipWarning = true) }
        val work = rule.onNodeWithText("Занятие, мин")
        val rest = rule.onNodeWithText("Перерыв, мин")
        work.performScrollTo().performTextReplacement("0")
        rule.onNodeWithText("Начать сессию").assertIsNotEnabled()
        work.performTextReplacement("12")
        rest.performScrollTo().performTextReplacement("3")
        tap("Начать сессию")
        assertEquals(listOf("start:12/3"), log)
    }

    @Composable
    private fun home(subject: String, skipWarning: Boolean = false) = HomeScreen(
        ui = HomeUi(recent = listOf("Матанализ", "Английский"), skipStartWarning = skipWarning),
        subject = subject,
        onSubjectChange = { log += "subject:$it" },
        onStart = { work, rest -> log += "start:$work/$rest" },
        onHideStartWarning = { log += "skip" },
        onHistory = { log += "history" },
        onSettings = { log += "settings" },
        onFixPermissions = { log += "permissions" },
    )

    @Test
    fun session_breakAndFinish() {
        show {
            SessionScreen(
                state = SessionState(phase = Phase.WORK, subject = "Матанализ", workSec = 600, blockSec = 600),
                onBreak = { log += "break" },
                onFinish = { log += "finish" },
            )
        }
        rule.onNodeWithText("15:00").assertExists()
        rule.onNodeWithText("Блокировка вкл.").assertDoesNotExist()
        rule.onNodeWithText("попыток выйти").assertDoesNotExist()
        tap("Перерыв")
        tap("Закончить")
        assertEquals(listOf("break", "finish"), log)
    }

    @Test
    fun probe_eachAnswerReportsItsKind() {
        val answers = mutableListOf<ProbeAnswer>()
        show { ProbeScreen(workSec = 600, probeLeftSec = 42, onAnswer = { answers += it }) }
        tap("По задаче")
        tap("Отвлёкся")
        tap("Пустота в голове")
        assertEquals(listOf(ProbeAnswer.ON_TASK, ProbeAnswer.DISTRACTED, ProbeAnswer.BLANK), answers)
    }

    @Test
    fun reasonSheet_threeButtons() {
        show { ReasonSheet(onTired = { log += "tired" }, onDistracted = { log += "distracted" }, onCancel = { log += "cancel" }) }
        tap("Устал")
        tap("Отвлекает")
        tap("Отмена")
        assertEquals(listOf("tired", "distracted", "cancel"), log)
    }

    @Test
    fun finishDialog_finishLockedDuringDelay() {
        rule.mainClock.autoAdvance = false
        show {
            FinishEarlyDialog(
                workSec = 1934, answered = 4,
                onStay = { log += "stay" }, onFinish = { log += "finish" },
            )
        }
        rule.onNodeWithText("Закончить через 30 с").assertIsNotEnabled()
        rule.mainClock.advanceTimeBy(29_000)
        rule.onNodeWithText("Закончить").assertDoesNotExist()
        rule.mainClock.advanceTimeBy(1_100)
        rule.mainClock.autoAdvance = true
        rule.onNodeWithText("Закончить").assertIsEnabled().performClick()
        tap("Остаться")
        rule.onNodeWithText("Срочно? Экстренный выход").assertDoesNotExist()
        assertEquals(listOf("finish", "stay"), log)
    }

    @Test
    fun suggest_restAndContinue() {
        show {
            SuggestScreen(
                state = SessionState(
                    phase = Phase.BREAK_SUGGESTED,
                    blockSec = 1200,
                    recentAnswers = listOf(ProbeAnswer.DISTRACTED, ProbeAnswer.DISTRACTED),
                    suggestion = BreakSuggestion(SuggestReason.DISTRACTED, 300),
                ),
                onRest = { log += "rest" },
                onContinue = { log += "continue" },
            )
        }
        tap("Отдохнуть 5 мин")
        tap("Продолжить учиться")
        assertEquals(listOf("rest", "continue"), log)
    }

    @Test
    fun break_returnEarly() {
        show { BreakScreen(breakLeftSec = 252, breakTotalSec = 300, onReturn = { log += "return" }) }
        tap("Вернуться раньше")
        assertEquals(listOf("return"), log)
    }

    @Test
    fun block_backAndEmergency() {
        show { BlockScreen("Telegram", 3, 1934, onBack = { log += "back" }, onEmergency = { log += "emergency" }) }
        tap("Вернуться к учёбе")
        tap("Экстренный выход")
        val confirm = rule.onNodeWithText("Завершить сессию")
        confirm.assertIsNotEnabled()
        val field = rule.onNodeWithText("Фраза подтверждения")
        field.performTextReplacement("this is urgent")
        confirm.assertIsNotEnabled()
        field.performTextReplacement("THIS IS URGENT")
        confirm.assertIsEnabled().performClick()
        assertEquals(listOf("back", "emergency"), log)
    }

    @Test
    fun block_withoutEmergencyPermission() {
        show { BlockScreen("Telegram", 1, 60, onBack = {}, onEmergency = null) }
        rule.onNodeWithText("Экстренный выход").assertDoesNotExist()
    }

    @Test
    fun summary_homeAndHistory() {
        show {
            SummaryScreen(
                summary = SessionSummary("Матанализ", 2890, 1, 4, 1, 1, 0, 3, emergency = false),
                onHome = { log += "home" },
                onHistory = { log += "history" },
            )
        }
        tap("На главную")
        tap("История")
        assertEquals(listOf("home", "history"), log)
    }

    @Test
    fun settings_appsAndPhone() {
        show {
            SettingsScreen(
                ui = SettingsUi(apps = listOf(AppRow("org.telegram.messenger", "Telegram", null, allowed = false))),
                onBack = { log += "back" },
                onToggleApp = { row, allowed -> log += "${row.label}:$allowed" },
                onPhoneTap = { log += "phone" },
                onDemoMode = {},
                onPermissions = { log += "permissions" },
            )
        }
        rule.onNodeWithText("Досрочный выход").assertDoesNotExist()
        tap("Telegram")
        tap("Телефон")
        rule.onNodeWithContentDescription("Назад").performClick()
        assertEquals(listOf("Telegram:true", "phone", "back"), log)
    }
}
