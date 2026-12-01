package com.geektimer.app.ui.theme

import android.provider.Settings
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

/** true, если в настройках телефона отключена анимация («меньше движения»). */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun GeekTimerTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val scheme = darkColorScheme(
        primary = GtColors.Lime,
        onPrimary = GtColors.LimeInk,
        secondary = GtColors.Cyan,
        background = GtColors.Bg,
        onBackground = GtColors.Ink,
        surface = GtColors.Surface,
        onSurface = GtColors.Ink,
        surfaceVariant = GtColors.Raised,
        onSurfaceVariant = GtColors.Muted,
        outline = GtColors.Line,
        error = GtColors.Coral,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalReducedMotion provides reducedMotion,
            LocalContentColor provides GtColors.Ink,
            LocalTextStyle provides GtType.Body,
            content = content,
        )
    }
}
