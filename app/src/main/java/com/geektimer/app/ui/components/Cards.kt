package com.geektimer.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Карточка: поверхность, рамка, скругление 16 (карточка) или 20 (панель). */
@Composable
fun GtCard(
    modifier: Modifier = Modifier,
    background: Color = GtColors.Surface,
    radius: Dp = 16.dp,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(1.dp, GtColors.Line, shape)
            .padding(padding),
        content = content,
    )
}

/** Подпись капсом моноширинным шрифтом: «КАК ЭТО РАБОТАЕТ». */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = GtColors.Subtle) {
    Text(text.uppercase(), style = GtType.Label, color = color, modifier = modifier)
}

/** Число и подпись: «2 / попыток выйти». */
@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    GtCard(modifier = modifier, padding = PaddingValues(12.dp)) {
        Text(value, style = GtType.Number)
        Text(label, style = GtType.Caption, color = GtColors.Muted)
    }
}
