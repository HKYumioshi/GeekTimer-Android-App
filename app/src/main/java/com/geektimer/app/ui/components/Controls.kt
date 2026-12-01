package com.geektimer.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType
import com.geektimer.app.ui.theme.LocalReducedMotion

/** Переключатель 46 × 28. Только рисунок: нажатия ловит строка целиком. */
@Composable
fun GtSwitch(checked: Boolean, modifier: Modifier = Modifier, locked: Boolean = false) {
    val reduced = LocalReducedMotion.current
    val offset by animateDpAsState(if (checked) 18.dp else 0.dp, tween(if (reduced) 0 else 150), label = "knob")
    val track by animateColorAsState(if (checked) GtColors.Lime else GtColors.Line, label = "track")
    Box(
        modifier = modifier
            .alpha(if (locked) 0.55f else 1f)
            .size(width = 46.dp, height = 28.dp)
            .clip(CircleShape)
            .background(track)
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) GtColors.LimeInk else GtColors.Muted),
        )
    }
}

/** Строка настроек с переключателем: значок, название, подпись. Вся строка — одна цель нажатия. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    locked: Boolean = false,
    leading: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(title, style = GtType.BodyStrong)
            Text(subtitle, style = GtType.Caption, color = GtColors.Muted)
        }
        GtSwitch(checked = checked, locked = locked)
    }
}

/** Выбор одного варианта из нескольких: 10 / 30 / 60 с. */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GtColors.Surface)
            .border(1.dp, GtColors.Line, shape)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val background by animateColorAsState(if (isSelected) GtColors.Lime else Color.Transparent, label = "segment")
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(background)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = GtType.Chip.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    color = if (isSelected) GtColors.LimeInk else GtColors.Muted,
                )
            }
        }
    }
}

/** Шаг экрана знакомства: номер, что и зачем, кнопка «Открыть» или галочка. */
@Composable
fun PermissionStepRow(
    number: Int,
    title: String,
    text: String,
    granted: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GtCard(modifier = modifier.fillMaxWidth(), padding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GtColors.Cyan.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("$number", style = GtType.Number.copy(fontSize = 15.sp), color = GtColors.Cyan)
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = GtType.BodyStrong.copy(fontSize = 14.sp, lineHeight = 18.sp))
                Text(text, style = GtType.Caption, color = GtColors.Muted)
            }
            if (granted) {
                StatusChip("Есть", ChipTone.Lime, icon = GtIcons.Check)
            } else {
                GtButton(
                    text = "Открыть",
                    onClick = onOpen,
                    style = GtButtonStyle.Secondary,
                    minHeight = 44.dp,
                    compact = true,
                )
            }
        }
    }
}
