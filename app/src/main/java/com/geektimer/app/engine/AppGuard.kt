package com.geektimer.app.engine

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Сторож — «охранник у двери». Каждые 0,7 с смотрит по статистике использования,
 * какое приложение сейчас на экране. Если оно не в белом списке — сообщает об этом.
 *
 * Сторож не считает попытки сам: он вызывает onForbidden, а двигатель решает,
 * засчитать ли попытку. Одна попытка — это один вход в приложение,
 * а не каждая секунда, пока оно открыто.
 */
class AppGuard(
    context: Context,
    private val whitelist: Whitelist,
    /** Вызывается на главном потоке. */
    private val onForbidden: (packageName: String, label: String) -> Unit,
) {
    private val usage: UsageStatsManager? = context.getSystemService(UsageStatsManager::class.java)
    private var job: Job? = null
    private var queryFrom = 0L
    private var foreground: String? = null
    private var reported: String? = null

    /** Что студент разрешил в настройках. Обновляется сервисом. */
    @Volatile
    var allowed: Set<String> = emptySet()

    val isRunning: Boolean get() = job?.isActive == true

    fun start(scope: CoroutineScope) {
        if (isRunning) return
        queryFrom = System.currentTimeMillis() - LOOKBACK_MS
        foreground = null
        reported = null
        job = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val pkg = readForeground()
                if (pkg != null && pkg != reported) {
                    reported = pkg
                    if (!whitelist.isAllowed(pkg, allowed)) {
                        val label = whitelist.label(pkg)
                        withContext(Dispatchers.Main) { onForbidden(pkg, label) }
                    }
                }
                delay(POLL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    /** Последнее приложение, вышедшее на передний план. Без доступа к статистике всегда null. */
    private fun readForeground(): String? {
        val manager = usage ?: return null
        val now = System.currentTimeMillis()
        val events = runCatching { manager.queryEvents(queryFrom, now) }.getOrNull() ?: return foreground
        // Небольшой нахлёст: события иногда записываются с опозданием.
        queryFrom = now - OVERLAP_MS
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            @Suppress("DEPRECATION")
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                foreground = event.packageName
            }
        }
        return foreground
    }

    private companion object {
        const val POLL_MS = 700L
        const val LOOKBACK_MS = 60_000L
        const val OVERLAP_MS = 2_000L
    }
}
