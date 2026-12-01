package com.geektimer.app.ui.block

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import com.geektimer.app.engine.UserSettings
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geektimer.app.GeekTimerApp
import com.geektimer.app.MainActivity
import com.geektimer.app.engine.Phase
import com.geektimer.app.ui.theme.GeekTimerTheme

/**
 * Отдельное окно, которое сервис открывает поверх чужого приложения.
 * Живёт в своей задаче и не видно в списке недавних. «Назад» тоже ведёт в сессию.
 */
class BlockActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as GeekTimerApp).container
        val engine = container.engine

        setContent {
            GeekTimerTheme {
                val state by engine.state.collectAsStateWithLifecycle()
                // Сессия кончилась или начался перерыв — табличка больше не нужна.
                LaunchedEffect(state.phase) {
                    if (!state.phase.isActive || state.phase == Phase.BREAK) finish()
                }
                BackHandler { returnToSession() }
                val settings by container.settings.settings.collectAsStateWithLifecycle(UserSettings())
                val pkg = state.blockedPackage
                key(pkg, state.attempts) {
                    BlockScreen(
                        appLabel = state.blockedAppLabel ?: "Это приложение",
                        attempts = state.attempts,
                        workSec = state.workSec,
                        onBack = ::returnToSession,
                        onEmergency = if (pkg in settings.emergencyPackages && pkg !in settings.allowedPackages) ({
                            val current = engine.state.value
                            if (current.blockedPackage == pkg && current.phase.isActive && current.phase != Phase.BREAK) {
                                engine.finish(emergency = true)
                                finish()
                            }
                        }) else null,
                    )
                }
            }
        }
    }

    private fun returnToSession() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        fun intent(context: Context): Intent =
            Intent(context, BlockActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
    }
}
