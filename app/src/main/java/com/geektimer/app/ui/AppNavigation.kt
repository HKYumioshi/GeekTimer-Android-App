package com.geektimer.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.geektimer.app.AppContainer
import com.geektimer.app.engine.Phase
import com.geektimer.app.engine.SessionCommands
import com.geektimer.app.engine.SessionEvent
import com.geektimer.app.ui.history.HistoryRoute
import com.geektimer.app.ui.home.HomeRoute
import com.geektimer.app.ui.onboarding.OnboardingRoute
import com.geektimer.app.ui.session.SessionRoute
import com.geektimer.app.ui.settings.SettingsRoute
import com.geektimer.app.ui.summary.SummaryRoute
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Адреса экранов — «комнаты» приложения. */
object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val SESSION = "session"
    const val SUMMARY = "summary"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

/**
 * Карта комнат и коридоров. Переходы в сессию и в итог делает не кнопка,
 * а смена фазы на табло двигателя — так экран всегда совпадает с тем, что происходит.
 */
@Composable
fun AppNavigation(container: AppContainer) {
    val toast = remember { ToastState() }
    val reduced = LocalReducedMotion.current

    // С какого экрана начать: идёт сессия — с неё, иначе знакомство или главный.
    val start by produceState<String?>(initialValue = null) {
        val phase = container.engine.state.value.phase
        value = when {
            phase.isActive -> Routes.SESSION
            phase == Phase.FINISHED -> Routes.SUMMARY
            container.settings.current().onboardingDone -> Routes.HOME
            else -> Routes.ONBOARDING
        }
    }

    CompositionLocalProvider(LocalToast provides toast) {
        Box(
            Modifier
                .fillMaxSize()
                .background(GtColors.Bg),
        ) {
            val startRoute = start
            if (startRoute != null) {
                val nav = rememberNavController()
                val duration = if (reduced) 0 else 200
                NavHost(
                    navController = nav,
                    startDestination = startRoute,
                    enterTransition = { fadeIn(tween(duration)) },
                    exitTransition = { fadeOut(tween(duration)) },
                    popEnterTransition = { fadeIn(tween(duration)) },
                    popExitTransition = { fadeOut(tween(duration)) },
                ) {
                    composable(Routes.ONBOARDING) {
                        OnboardingRoute(container, onDone = { nav.backOr { nav.goHome() } })
                    }
                    composable(Routes.HOME) {
                        HomeRoute(
                            container = container,
                            onHistory = { nav.navigate(Routes.HISTORY) },
                            onSettings = { nav.navigate(Routes.SETTINGS) },
                            onFixPermissions = { nav.navigate(Routes.ONBOARDING) },
                        )
                    }
                    composable(Routes.SESSION) { SessionRoute(container) }
                    composable(Routes.SUMMARY) {
                        SummaryRoute(
                            container = container,
                            onHome = { nav.goHome() },
                            onHistory = {
                                nav.goHome()
                                nav.navigate(Routes.HISTORY)
                            },
                        )
                    }
                    composable(Routes.HISTORY) {
                        HistoryRoute(container, onBack = { nav.backOr { nav.goHome() } })
                    }
                    composable(Routes.SETTINGS) {
                        SettingsRoute(
                            container = container,
                            onBack = { nav.backOr { nav.goHome() } },
                            onPermissions = { nav.navigate(Routes.ONBOARDING) },
                        )
                    }
                }
                FollowSessionPhase(container.engine, nav)
                EngineToasts(container.engine, toast)
            }
            ToastHost(
                toast,
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 100.dp),
            )
        }
    }
}

/** Двигатель сменил фазу — переходим в нужную комнату и чистим историю переходов. */
@Composable
private fun FollowSessionPhase(engine: SessionCommands, nav: NavHostController) {
    LaunchedEffect(engine, nav) {
        engine.state.map { it.phase }.distinctUntilChanged().collect { phase ->
            val route = nav.currentDestination?.route
            when {
                phase.isActive && route != Routes.SESSION -> nav.navigate(Routes.SESSION) {
                    popUpTo(nav.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
                phase == Phase.FINISHED && route != Routes.SUMMARY -> nav.navigate(Routes.SUMMARY) {
                    popUpTo(nav.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }
}

/** Подсказки по событиям двигателя, которые случаются без нажатия. */
@Composable
private fun EngineToasts(engine: SessionCommands, toast: ToastState) {
    LaunchedEffect(engine) {
        engine.events.collect { event ->
            when (event) {
                SessionEvent.ProbeTimedOut -> toast.show("Вопрос закрылся без ответа — не страшно")
                SessionEvent.BreakEnded -> toast.show("Перерыв закончился. С возвращением")
                else -> Unit
            }
        }
    }
}

private fun NavHostController.goHome() {
    navigate(Routes.HOME) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/** Назад, если есть куда; иначе — запасной вариант. */
private fun NavHostController.backOr(fallback: () -> Unit) {
    if (previousBackStackEntry != null) popBackStack() else fallback()
}
