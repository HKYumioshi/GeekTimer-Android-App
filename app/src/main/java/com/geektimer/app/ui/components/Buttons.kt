package com.geektimer.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType
import com.geektimer.app.ui.theme.LocalReducedMotion

/** Виды кнопок из UI-кита. */
enum class GtButtonStyle {
    Primary,        // лайм, одна на экран
    Secondary,      // тёмная с рамкой
    DangerOutline,  // «Закончить» на экране сессии
    Danger,         // «Закончить» в окне выхода
    Ghost,          // «Отмена»
    GhostDanger,    // «Экстренный выход»
    Link,           // бирюзовая текстовая ссылка
}

private data class ButtonColors(val container: Color, val pressed: Color, val content: Color, val border: Color?)

private fun colorsFor(style: GtButtonStyle): ButtonColors = when (style) {
    GtButtonStyle.Primary -> ButtonColors(GtColors.Lime, GtColors.Lime.brighter(0.12f), GtColors.LimeInk, null)
    GtButtonStyle.Secondary -> ButtonColors(GtColors.Raised, GtColors.Raised.brighter(0.08f), GtColors.Ink, GtColors.Line)
    GtButtonStyle.DangerOutline ->
        ButtonColors(Color.Transparent, GtColors.Coral.copy(alpha = 0.08f), GtColors.Coral, GtColors.Coral.copy(alpha = 0.55f))
    GtButtonStyle.Danger -> ButtonColors(GtColors.Coral, GtColors.Coral.brighter(0.12f), GtColors.CoralInk, null)
    GtButtonStyle.Ghost -> ButtonColors(Color.Transparent, GtColors.Raised, GtColors.Muted, null)
    GtButtonStyle.GhostDanger -> ButtonColors(Color.Transparent, GtColors.Coral.copy(alpha = 0.08f), GtColors.Coral, null)
    GtButtonStyle.Link -> ButtonColors(Color.Transparent, GtColors.Cyan.copy(alpha = 0.08f), GtColors.Cyan, null)
}

/** «Ярче на 12 %» из UI-кита: смешиваем цвет с белым. */
fun Color.brighter(fraction: Float): Color = lerp(this, Color.White, fraction)

/** Отклик на нажатие из UI-кита: 80 мс, масштаб 0,96. При «меньше движения» — без анимации. */
@Composable
fun pressScale(interaction: InteractionSource, enabled: Boolean = true): State<Float> {
    val pressed by interaction.collectIsPressedAsState()
    val reduced = LocalReducedMotion.current
    return animateFloatAsState(
        targetValue = if (pressed && enabled && !reduced) 0.96f else 1f,
        animationSpec = tween(80),
        label = "press",
    )
}

/**
 * Главная кнопка приложения. Неактивная — прозрачность 45 % и не принимает нажатий.
 * Фокус с клавиатуры — бирюзовая рамка.
 */
@Composable
fun GtButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: GtButtonStyle = GtButtonStyle.Primary,
    enabled: Boolean = true,
    subtitle: String? = null,
    minHeight: Dp = 52.dp,
    alignStart: Boolean = false,
    compact: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val scale by pressScale(interaction, enabled)
    val colors = colorsFor(style)
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .defaultMinSize(minHeight = minHeight)
            .clip(shape)
            .background(if (pressed && enabled) colors.pressed else colors.container)
            .then(colors.border?.let { Modifier.border(1.dp, it, shape) } ?: Modifier)
            .then(if (focused) Modifier.border(3.dp, GtColors.Cyan, shape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = 8.dp),
        contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.Center,
    ) {
        Column(horizontalAlignment = if (alignStart) Alignment.Start else Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = if (compact) GtType.ButtonSmall else GtType.Button,
                color = colors.content,
                textAlign = if (alignStart) TextAlign.Start else TextAlign.Center,
            )
            if (subtitle != null) {
                Text(subtitle, style = GtType.Caption, color = GtColors.Muted)
            }
        }
    }
}

/** Кнопка-иконка 44 × 44 (история, настройки, назад). */
@Composable
fun GtIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bordered: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by pressScale(interaction)
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        bordered && pressed -> GtColors.Raised.brighter(0.08f)
        bordered -> GtColors.Raised
        pressed -> GtColors.Raised
        else -> Color.Transparent
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background)
            .then(if (bordered) Modifier.border(1.dp, GtColors.Line, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = GtColors.Ink, modifier = Modifier.size(22.dp))
    }
}
