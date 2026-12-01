package com.geektimer.app.engine

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.geektimer.app.AppContainer
import com.geektimer.app.GeekTimerApp
import com.geektimer.app.ui.block.BlockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Сервис сессии — «сердце, которое тикает в фоне».
 *
 * Сам таймер живёт в двигателе. Сервис нужен, чтобы Android не закрыл приложение,
 * пока экран свёрнут: для этого в шторке висит уведомление. Ещё сервис включает
 * и выключает сторожа, держит процессор бодрым и показывает уведомления по событиям.
 * Когда сессия кончилась, сервис останавливает себя сам.
 */
class SessionService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var container: AppContainer
    private lateinit var guard: AppGuard
    private var observing: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var notificationKey: String? = null

    override fun onCreate() {
        super.onCreate()
        container = (application as GeekTimerApp).container
        guard = AppGuard(this, container.whitelist) { pkg, label -> onForbiddenApp(pkg, label) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val state = container.engine.state.value
        // Android требует вызвать startForeground сразу, даже если сессия уже кончилась.
        goForeground(Notifications.ongoing(this, state))
        if (!state.phase.isActive) {
            shutDown()
            return START_NOT_STICKY
        }
        if (observing == null) observe()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        guard.stop()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    private fun observe() {
        acquireWakeLock()
        observing = scope.launch {
            launch {
                container.settings.settings
                    .map { it.allowedPackages }
                    .distinctUntilChanged()
                    .collect { guard.allowed = it }
            }
            launch {
                container.engine.state.collect { s ->
                    if (!s.phase.isActive) {
                        shutDown()
                        return@collect
                    }
                    updateOngoing(s)
                    if (s.phase == Phase.BREAK) guard.stop() else guard.start(scope)
                    if (s.phase != Phase.PROBE) Notifications.cancel(this@SessionService, Notifications.PROBE_ID)
                }
            }
            launch {
                container.engine.events.collect { onEvent(it) }
            }
        }
    }

    /** Обновляем уведомление только при смене фазы: секунды система считает сама. */
    private fun updateOngoing(s: SessionState) {
        val key = "${s.phase}|${s.breaks}|${s.subject}"
        if (key == notificationKey) return
        notificationKey = key
        Notifications.notify(this, Notifications.ONGOING_ID, Notifications.ongoing(this, s))
    }

    private fun onEvent(event: SessionEvent) {
        val appVisible = ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        when (event) {
            SessionEvent.ProbeShown -> {
                val timeout = container.engine.state.value.timings.probeTimeoutSec
                Notifications.notify(this, Notifications.PROBE_ID, Notifications.probe(this, timeout))
            }
            SessionEvent.BreakSuggested ->
                if (appVisible) {
                    Haptics.pulse(this)
                } else {
                    Notifications.notify(
                        this,
                        Notifications.ATTENTION_ID,
                        Notifications.attention(this, "Похоже, пора на перерыв", "Открой GeekTimer, чтобы начать перерыв или продолжить занятие."),
                    )
                }
            SessionEvent.BreakEnded ->
                if (appVisible) {
                    Haptics.pulse(this)
                } else {
                    Notifications.notify(
                        this,
                        Notifications.ATTENTION_ID,
                        Notifications.attention(this, "Перерыв закончился", "Сессия продолжается. Возвращайся к задаче."),
                    )
                }
            SessionEvent.ProbeTimedOut -> Notifications.cancel(this, Notifications.PROBE_ID)
            is SessionEvent.ExitBlocked -> Unit
        }
    }

    /** Сторож поймал запрещённое приложение. */
    private fun onForbiddenApp(packageName: String, label: String) {
        if (!container.engine.registerExitAttempt(packageName, label)) return
        val opened = Settings.canDrawOverlays(this) &&
            runCatching { startActivity(BlockActivity.intent(this)) }.isSuccess
        if (!opened) {
            // Без разрешения «поверх других приложений» Android не даст открыть табличку из фона.
            Notifications.notify(
                this,
                Notifications.ATTENTION_ID,
                Notifications.attention(this, "Сейчас время учёбы", "$label на паузе до конца сессии. Нажми, чтобы вернуться."),
            )
        }
    }

    private fun goForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(Notifications.ONGOING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Notifications.ONGOING_ID, notification)
        }
    }

    private fun shutDown() {
        observing?.cancel()
        observing = null
        notificationKey = null
        guard.stop()
        releaseWakeLock()
        Notifications.cancel(this, Notifications.PROBE_ID)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    /** Не даём процессору уснуть, чтобы вопрос пришёл вовремя и при выключенном экране. */
    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java) ?: return
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "GeekTimer:session").apply {
            setReferenceCounted(false)
            acquire(MAX_WAKE_MS)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    companion object {
        private const val MAX_WAKE_MS = 4L * 60 * 60 * 1000

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, SessionService::class.java))
        }
    }
}
