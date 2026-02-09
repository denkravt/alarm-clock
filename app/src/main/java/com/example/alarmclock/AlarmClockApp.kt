package com.example.alarmclock

import android.app.Application
import com.example.alarmclock.logging.Logger

class AlarmClockApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Logger.initialize(this)
    }
}
