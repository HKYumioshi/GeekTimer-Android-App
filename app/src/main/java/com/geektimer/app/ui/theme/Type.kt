package com.geektimer.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Шрифты. По брендбуку: Space Grotesk — заголовки, Manrope — текст, JetBrains Mono — цифры.
 * Пока стоят системные замены. Как подключить фирменные — в инструкции по сборке, раздел «Шрифты».
 */
object GtFonts {
    val Display: FontFamily = FontFamily.SansSerif
    val Body: FontFamily = FontFamily.SansSerif
    val Mono: FontFamily = FontFamily.Monospace
}

object GtType {
    val Display = TextStyle(
        fontFamily = GtFonts.Display, fontWeight = FontWeight.Bold,
        fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-1).sp,
    )
    val Title = TextStyle(
        fontFamily = GtFonts.Display, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.8).sp,
    )
    val H2 = TextStyle(
        fontFamily = GtFonts.Display, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp,
    )
    val H3 = TextStyle(
        fontFamily = GtFonts.Display, fontWeight = FontWeight.Bold,
        fontSize = 18.sp, lineHeight = 24.sp,
    )
    val Body = TextStyle(
        fontFamily = GtFonts.Body, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp,
    )
    val BodyStrong = Body.copy(fontWeight = FontWeight.Bold)
    val Small = TextStyle(
        fontFamily = GtFonts.Body, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 19.sp,
    )
    val Caption = TextStyle(
        fontFamily = GtFonts.Body, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 17.sp,
    )
    val Button = TextStyle(
        fontFamily = GtFonts.Body, fontWeight = FontWeight.ExtraBold,
        fontSize = 16.sp, lineHeight = 20.sp,
    )
    val ButtonSmall = TextStyle(
        fontFamily = GtFonts.Body, fontWeight = FontWeight.Bold,
        fontSize = 13.sp, lineHeight = 18.sp,
    )
    /** Подписи капсом: «КАК ЭТО РАБОТАЕТ». */
    val Label = TextStyle(
        fontFamily = GtFonts.Mono, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.9.sp,
    )
    val Chip = TextStyle(
        fontFamily = GtFonts.Mono, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp,
    )
    /** Цифры одной ширины (tnum), чтобы таймер не «прыгал». */
    val Number = TextStyle(
        fontFamily = GtFonts.Mono, fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp, lineHeight = 28.sp, fontFeatureSettings = "tnum",
    )
    val Timer = TextStyle(
        fontFamily = GtFonts.Mono, fontWeight = FontWeight.SemiBold,
        fontSize = 60.sp, lineHeight = 64.sp, letterSpacing = (-2).sp, fontFeatureSettings = "tnum",
    )
}
