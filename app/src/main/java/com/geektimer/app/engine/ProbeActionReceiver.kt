package com.geektimer.app.engine

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.geektimer.app.GeekTimerApp

/** Принимает ответ на вопрос, нажатый прямо в уведомлении. Работает на главном потоке. */
class ProbeActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ANSWER) return
        val answer = intent.getStringExtra(EXTRA_ANSWER)
            ?.let { name -> ProbeAnswer.entries.firstOrNull { it.name == name } }
            ?: return
        val app = context.applicationContext as GeekTimerApp
        app.container.engine.answerProbe(answer)
        Notifications.cancel(context, Notifications.PROBE_ID)
    }

    companion object {
        const val ACTION_ANSWER = "com.geektimer.app.ANSWER_PROBE"
        const val EXTRA_ANSWER = "answer"
    }
}
