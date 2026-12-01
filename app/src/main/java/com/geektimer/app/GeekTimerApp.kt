package com.geektimer.app

import android.app.Application
import com.geektimer.app.engine.Notifications

class GeekTimerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        container = AppContainer(this)
    }
}
