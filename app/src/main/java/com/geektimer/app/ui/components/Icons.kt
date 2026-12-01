package com.geektimer.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Иконки из UI-кита: линия 2 px, скруглённые концы. Пути взяты из SVG дизайна.
 * Цвет задаёт Icon(tint = …), поэтому здесь все линии чёрные.
 */
object GtIcons {
    val History = icon("history", "M3.5,12a8.5,8.5 0 1,0 2.6,-6.1", "M3.5,4.5v4h4", "M12,7.5V12l3,2")
    val Sliders = icon(
        "sliders",
        "M4,7h9M17,7h3M4,17h3M11,17h9",
        "M13,7a2,2 0 1,0 4,0a2,2 0 1,0 -4,0",
        "M7,17a2,2 0 1,0 4,0a2,2 0 1,0 -4,0",
    )
    val Back = icon("back", "M15,5l-7,7 7,7", width = 2.2f)
    val ChevronRight = icon("chevron_right", "M9,5l7,7 -7,7", width = 2.2f)
    val ChevronDown = icon("chevron_down", "M6,9l6,6 6,-6", width = 2.4f)
    val Lock = icon(
        "lock",
        "M7,11h10a2,2 0 0,1 2,2v5a2,2 0 0,1 -2,2h-10a2,2 0 0,1 -2,-2v-5a2,2 0 0,1 2,-2z",
        "M8,11V8a4,4 0 0,1 8,0v3",
    )
    val Phone = icon("phone", "M6.5,3.5h3l1.5,4 -2,1.5a11,11 0 0,0 6,6l1.5,-2 4,1.5v3a2,2 0 0,1 -2,2A16,16 0 0,1 4.5,5.5a2,2 0 0,1 2,-2z")
    val Target = icon("target", "M4,12a8,8 0 1,0 16,0a8,8 0 1,0 -16,0", "M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0")
    val Cup = icon(
        "cup",
        "M5,9h11v5a5,5 0 0,1 -5,5h-1a5,5 0 0,1 -5,-5z",
        "M16,11h1.5a2.5,2.5 0 0,1 0,5H16",
        "M8.5,3.5v3M12,3.5v3",
    )
    val Check = icon("check", "M5,12.5l4.5,4.5L19,7.5", width = 3f)
    val Alert = icon("alert", "M4,12a8,8 0 1,0 16,0a8,8 0 1,0 -16,0", "M12,8v5", "M12,16.5v0.5")

    private fun icon(name: String, vararg paths: String, width: Float = 2f): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
        paths.forEach { d ->
            builder.addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        return builder.build()
    }
}
