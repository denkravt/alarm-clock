package com.justanalarm.clock

import android.app.Application
import com.justanalarm.clock.logging.Logger

class AlarmClockApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Logger.initialize(this)
    }
}
