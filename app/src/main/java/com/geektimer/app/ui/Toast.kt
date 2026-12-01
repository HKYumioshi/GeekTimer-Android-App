package com.geektimer.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType
import com.geektimer.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/** Всплывающая подсказка на 2–3 секунды: «Записано», «С возвращением». */
@Stable
class ToastState {
    var text by mutableStateOf("")
        private set
    var visible by mutableStateOf(false)
        private set
    var id by mutableLongStateOf(0L)
        private set

    fun show(message: String) {
        text = message
        id += 1
        visible = true
    }

    fun dismiss(shownId: Long) {
        if (shownId == id) visible = false
    }
}

val LocalToast = staticCompositionLocalOf { ToastState() }

@Composable
fun ToastHost(state: ToastState, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    LaunchedEffect(state.id) {
        if (state.visible) {
            val shown = state.id
            delay(2_600)
            state.dismiss(shown)
        }
    }
    AnimatedVisibility(
        visible = state.visible,
        modifier = modifier,
        enter = fadeIn(tween(if (reduced) 0 else 150)) + slideInVertically(tween(if (reduced) 0 else 150)) { it / 3 },
        exit = fadeOut(tween(if (reduced) 0 else 150)),
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(12.dp)
            Text(
                text = state.text,
                style = GtType.Small.copy(fontWeight = FontWeight.SemiBold),
                color = GtColors.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .shadow(12.dp, shape)
                    .clip(shape)
                    .background(GtColors.Raised)
                    .border(1.dp, GtColors.Line, shape)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}
