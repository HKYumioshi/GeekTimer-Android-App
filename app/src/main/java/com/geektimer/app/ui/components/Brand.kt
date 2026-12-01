package com.geektimer.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geektimer.app.ui.theme.GtColors
import com.geektimer.app.ui.theme.GtType

/** Знак GeekTimer: секундомер с разрывом в кольце. Рисуется по сетке 64 × 64 из брендбука. */
@Composable
fun BrandMark(modifier: Modifier = Modifier, color: Color = GtColors.Lime) {
    Canvas(modifier) {
        val s = size.minDimension / 64f
        val r = 23f * s
        drawArc(
            color = color,
            startAngle = -90f,
            sweepAngle = 309f,
            useCenter = false,
            topLeft = Offset(32f * s - r, 34f * s - r),
            size = Size(2 * r, 2 * r),
            style = Stroke(width = 6f * s, cap = StrokeCap.Round),
        )
        val hand = Path().apply {
            moveTo(32f * s, 19f * s)
            lineTo(32f * s, 35f * s)
            lineTo(43f * s, 42f * s)
        }
        drawPath(hand, color, style = Stroke(width = 5.5f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(color, Offset(26f * s, 4f * s), Offset(38f * s, 4f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
    }
}

/** Знак и надпись «GeekTimer», где «Timer» лаймовый. */
@Composable
fun BrandLogo(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BrandMark(Modifier.size(28.dp))
        Text(
            text = buildAnnotatedString {
                append("Geek")
                withStyle(SpanStyle(color = GtColors.Lime)) { append("Timer") }
            },
            style = GtType.H2.copy(fontSize = 20.sp, letterSpacing = (-1).sp),
        )
    }
}
