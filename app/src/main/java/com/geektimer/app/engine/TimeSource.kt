package com.geektimer.app.engine

import android.os.SystemClock

/** Источник времени. Отдельный интерфейс, чтобы в тестах подменять часы. */
interface TimeSource {
    /** Монотонные часы в мс: не прыгают при смене времени и идут, пока телефон спит. */
    fun elapsedRealtime(): Long

    /** Календарное время в мс — для записи в базу. */
    fun wallClock(): Long
}

object SystemTimeSource : TimeSource {
    override fun elapsedRealtime(): Long = SystemClock.elapsedRealtime()
    override fun wallClock(): Long = System.currentTimeMillis()
}
