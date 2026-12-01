package com.geektimer.app.engine

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.provider.Settings
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.geektimer.app.MainActivity
import com.geektimer.app.R

/** Уведомления: постоянное «Идёт сессия», вопрос с кнопками ответа и короткие сигналы. */
object Notifications {
    const val CHANNEL_SESSION = "session"
    const val CHANNEL_ATTENTION = "attention"
    private const val CHANNEL_PROBE = "focus_questions"

    const val ONGOING_ID = 1
    const val PROBE_ID = 2
    const val ATTENTION_ID = 3

    /** Две короткие вибрации по 40 мс, без звука — как в дизайне. */
    private val VIBRATION = longArrayOf(0, 40, 80, 40)
    private const val LIME = 0xFFA4F46A.toInt()

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val session = NotificationChannel(CHANNEL_SESSION, "Идёт сессия", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Постоянное уведомление, пока идёт учебная сессия"
            setShowBadge(false)
        }
        val attention = NotificationChannel(CHANNEL_ATTENTION, "Перерывы и блокировка", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Предложение перерыва, конец перерыва и возврат к занятию"
            enableVibration(true)
            vibrationPattern = VIBRATION
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val probe = NotificationChannel(CHANNEL_PROBE, "Проверки концентрации", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Сигнал при появлении вопроса о внимании"
            vibrationPattern = longArrayOf(0, 180, 120, 250)
            enableVibration(true)
            setSound(Settings.System.DEFAULT_NOTIFICATION_URI, AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build())
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannels(listOf(session, attention, probe))
    }

    /** Постоянное уведомление сервиса. Секунды считает сама система (хронометр). */
    fun ongoing(context: Context, state: SessionState): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_SESSION)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(LIME)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp(context))
            .setShowWhen(true)
            .setUsesChronometer(true)

        val now = System.currentTimeMillis()
        when (state.phase) {
            Phase.BREAK -> builder
                .setContentTitle("Перерыв")
                .setContentText("Блокировка на паузе. Сессия продолжится сама")
                .setChronometerCountDown(true)
                .setWhen(now + state.breakLeftSec * 1000)
            Phase.PROBE -> builder
                .setContentTitle("Вопрос о внимании")
                .setContentText("Где сейчас твои мысли? Ответь в приложении или в уведомлении")
                .setWhen(now - state.workSec * 1000)
            Phase.BREAK_SUGGESTED -> builder
                .setContentTitle("Похоже, пора на перерыв")
                .setContentText("Открой GeekTimer, чтобы отдохнуть или продолжить")
                .setWhen(now - state.workSec * 1000)
            else -> builder
                .setContentTitle("Идёт сессия")
                .setContentText("${state.subject} · отвлекающие приложения на паузе")
                .setWhen(now - state.workSec * 1000)
        }
        return builder.build()
    }

    /** Вопрос, на который можно ответить прямо из шторки. */
    fun probe(context: Context, timeoutSec: Long): Notification =
        NotificationCompat.Builder(context, CHANNEL_PROBE)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(LIME)
            .setContentTitle("Где сейчас твои мысли?")
            .setContentText("Ответь прямо отсюда — один тап")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setTimeoutAfter(timeoutSec * 1000)
            .setContentIntent(openApp(context))
            .addAction(0, "По задаче", answerIntent(context, ProbeAnswer.ON_TASK))
            .addAction(0, "Отвлёкся", answerIntent(context, ProbeAnswer.DISTRACTED))
            .addAction(0, "Пустота", answerIntent(context, ProbeAnswer.BLANK))
            .build()

    /** Короткий сигнал: предложение перерыва, конец перерыва, возврат из соцсети. */
    fun attention(context: Context, title: String, text: String): Notification =
        NotificationCompat.Builder(context, CHANNEL_ATTENTION)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setColor(LIME)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(VIBRATION)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .build()

    /** Показать уведомление, если пользователь разрешил уведомления. */
    @SuppressLint("MissingPermission")
    fun notify(context: Context, id: Int, notification: Notification) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (allowed) NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun cancel(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun answerIntent(context: Context, answer: ProbeAnswer): PendingIntent {
        val intent = Intent(context, ProbeActionReceiver::class.java)
            .setAction(ProbeActionReceiver.ACTION_ANSWER)
            .putExtra(ProbeActionReceiver.EXTRA_ANSWER, answer.name)
        return PendingIntent.getBroadcast(
            context,
            answer.ordinal + 1,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

/** Короткая вибрация, когда приложение открыто и уведомление не нужно. */
object Haptics {
    fun pulse(context: Context) {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
        if (vibrator?.hasVibrator() == true) {
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 40, 80, 40), -1))
        }
    }
}
