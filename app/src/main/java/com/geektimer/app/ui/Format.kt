package com.geektimer.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.geektimer.app.engine.Timings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** 32:14 или 1:05:09. */
fun formatClock(totalSec: Long): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, sec)
    else String.format(Locale.ROOT, "%02d:%02d", m, sec)
}

/** Русские окончания: 1 ответ, 2 ответа, 5 ответов. */
fun plural(n: Long, one: String, few: String, many: String): String {
    val a = n % 10
    val b = n % 100
    return when {
        a == 1L && b != 11L -> one
        a in 2L..4L && (b < 12L || b > 14L) -> few
        else -> many
    }
}

fun plural(n: Int, one: String, few: String, many: String): String = plural(n.toLong(), one, few, many)

/** «5 мин» или «30 с» для коротких демо-перерывов. */
fun shortDuration(sec: Long): String = if (sec < 60) "$sec с" else "${sec / 60} мин"

/** «3 ч 12 мин». */
fun longDuration(sec: Long): String {
    val totalMin = sec / 60
    val h = totalMin / 60
    val m = totalMin % 60
    return if (h > 0) "$h ч $m мин" else "$m мин"
}

/** «Следующий вопрос — … через 7–10 минут» с учётом демо-режима. */
fun probeRangeText(t: Timings): String =
    if (t.probeMaxSec < 120) "${t.probeMinSec}–${t.probeMaxSec} секунд"
    else "${t.probeMinSec / 60}–${t.probeMaxSec / 60} минут"

private val MONTHS = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

/** «Сегодня, 18:20», «Вчера, 19:40», «20 ноя, 16:05». */
fun formatWhen(epochMs: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val dateTime = Instant.ofEpochMilli(epochMs).atZone(zone)
    val time = String.format(Locale.ROOT, "%02d:%02d", dateTime.hour, dateTime.minute)
    val today = LocalDate.now(zone)
    return when (dateTime.toLocalDate()) {
        today -> "Сегодня, $time"
        today.minusDays(1) -> "Вчера, $time"
        else -> "${dateTime.dayOfMonth} ${MONTHS[dateTime.monthValue - 1]}, $time"
    }
}

/** Найти Activity по контексту экрана (нужно, чтобы свернуть приложение кнопкой «назад»). */
fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
