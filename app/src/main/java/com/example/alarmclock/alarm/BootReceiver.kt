package com.example.alarmclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.alarmclock.AlarmClockApp
import com.example.alarmclock.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val app = context.applicationContext as AlarmClockApp
            val repository = app.container.alarmRepository
            val scheduler = app.container.alarmScheduler
            val alarms = repository.getEnabled()
            alarms.forEach { scheduler.schedule(it) }
            Logger.d("BootReceiver", "Rescheduled ${alarms.size} alarms after $action")
            pendingResult.finish()
        }
    }
}
