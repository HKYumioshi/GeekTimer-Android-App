package com.geektimer.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.geektimer.app.ui.AppNavigation
import com.geektimer.app.ui.theme.GeekTimerTheme

/** Входная дверь: Android открывает приложение через неё. Дальше — навигация на Compose. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as GeekTimerApp).container
        setContent {
            GeekTimerTheme {
                AppNavigation(container)
            }
        }
    }
}
