package com.geektimer.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Тон чипа. Цвет никогда не единственный носитель смысла: у чипа всегда есть знак и подпись. */
enum class ChipTone(val color: Color) {
    Lime(GtColors.Lime),
    Amber(GtColors.Amber),
    Cyan(GtColors.Cyan),
    Coral(GtColors.Coral),
    Blue(GtColors.Blue),
    Neutral(GtColors.Muted),
}

/** Статус: «● Фокус», «◇ Проверка внимания», «! Прервано» и т. п. */
@Composable
fun StatusChip(text: String, tone: ChipTone, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val shape = RoundedCornerShape(8.dp)
    val neutral = tone == ChipTone.Neutral
    Row(
        modifier = modifier
            .clip(shape)
            .background(if (neutral) Color.Transparent else tone.color.copy(alpha = 0.1f))
            .border(1.dp, if (neutral) GtColors.Line else tone.color.copy(alpha = 0.38f), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tone.color, modifier = Modifier.size(13.dp))
        Text(text, style = GtType.Chip, color = tone.color)
    }
}

/** Чип выбора: «Недавние» темы на главном экране. */
@Composable
fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val isSelected = selected
    val interaction = remember { MutableInteractionSource() }
    val scale by pressScale(interaction)
    val shape = RoundedCornerShape(8.dp)
    val background by animateColorAsState(
        if (isSelected) GtColors.Lime.copy(alpha = 0.12f) else GtColors.Surface,
        label = "chipBg",
    )
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(background)
            .border(1.dp, if (isSelected) GtColors.Lime.copy(alpha = 0.6f) else GtColors.Line, shape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .semantics { this.selected = isSelected }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = GtType.ButtonSmall, color = if (isSelected) GtColors.Lime else GtColors.Ink)
    }
}
