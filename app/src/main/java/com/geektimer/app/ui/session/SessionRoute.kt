package com.geektimer.app.ui.session

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.BreakReason
import com.geektimer.app.engine.Phase
import com.geektimer.app.engine.ProbeAnswer
import com.geektimer.app.ui.LocalToast
import com.geektimer.app.ui.findActivity
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.LocalReducedMotion

/** Что открыто поверх экрана сессии. */
enum class SessionOverlay { NONE, REASON, FINISH }

/**
 * Один маршрут на всю сессию. Какую «табличку» показать, решает фаза на табло:
 * учёба, вопрос, предложение перерыва или перерыв.
 */
@Composable
fun SessionRoute(container: AppContainer) {
    val vm: SessionViewModel = viewModel(factory = SessionViewModel.factory(container))
    val state by vm.state.collectAsStateWithLifecycle()
    val toast = LocalToast.current
    val activity = LocalContext.current.findActivity()
    val reduced = LocalReducedMotion.current

    var overlay by rememberSaveable { mutableStateOf(SessionOverlay.NONE) }

    // Выбор причины относится только к учёбе. Отсчёт выхода переживает смену фазы.
    LaunchedEffect(state.phase) {
        if (state.phase != Phase.WORK && overlay == SessionOverlay.REASON) overlay = SessionOverlay.NONE
    }

    // «Назад» закрывает окно, а без окна — сворачивает приложение. Сессия при этом идёт.
    BackHandler(enabled = overlay != SessionOverlay.NONE) { overlay = SessionOverlay.NONE }
    BackHandler(enabled = overlay == SessionOverlay.NONE) { activity?.moveTaskToBack(true) }

    Box(Modifier.fillMaxSize()) {
        Crossfade(targetState = state.phase, animationSpec = tween(if (reduced) 0 else 200), label = "phase") { phase ->
            when (phase) {
                Phase.WORK -> Box(Modifier.fillMaxSize()) {
                    SessionScreen(
                        state = state,
                        onBreak = { overlay = SessionOverlay.REASON },
                        onFinish = { overlay = SessionOverlay.FINISH },
                    )
                    if (overlay == SessionOverlay.REASON) {
                        ReasonSheet(
                            onTired = { vm.takeBreak(BreakReason.TIRED) },
                            onDistracted = { vm.takeBreak(BreakReason.DISTRACTED) },
                            onCancel = { overlay = SessionOverlay.NONE },
                        )
                    }
                }
                Phase.PROBE -> ProbeScreen(
                    workSec = state.workSec,
                    probeLeftSec = state.probeLeftSec,
                    onAnswer = { answer ->
                        vm.answer(answer)
                        // Если правило сразу предложило перерыв, подсказка не нужна.
                        if (vm.state.value.phase == Phase.WORK) {
                            toast.show(if (answer == ProbeAnswer.DISTRACTED) "Бывает. Вернись к задаче, когда будешь готов" else "Записано")
                        }
                    },
                )
                Phase.BREAK_SUGGESTED -> SuggestScreen(
                    state = state,
                    onRest = { vm.takeBreak(BreakReason.SUGGESTED) },
                    onContinue = { vm.resume() },
                )
                Phase.BREAK -> BreakScreen(
                    breakLeftSec = state.breakLeftSec,
                    breakTotalSec = state.breakTotalSec,
                    onReturn = { vm.resume() },
                )
                Phase.IDLE, Phase.FINISHED -> Box(Modifier.fillMaxSize().background(GtColors.Bg))
            }
        }
        if (overlay == SessionOverlay.FINISH && state.phase.isActive) {
            FinishEarlyDialog(
                workSec = state.workSec,
                answered = state.answered,
                onStay = { overlay = SessionOverlay.NONE },
                onFinish = { vm.finish() },
            )
        }
    }
}
