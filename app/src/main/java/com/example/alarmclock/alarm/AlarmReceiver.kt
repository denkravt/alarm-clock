package com.example.alarmclock.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.alarmclock.AlarmClockApp
import com.example.alarmclock.data.RepeatIntervalUnit
import com.example.alarmclock.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        if (alarmId <= 0) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            val app = context.applicationContext as AlarmClockApp
            val repository = app.container.alarmRepository
            val scheduler = app.container.alarmScheduler
            val alarm = repository.getAlarm(alarmId)
            if (alarm == null) {
                Logger.d("AlarmReceiver", "Alarm $alarmId not found")
                pendingResult.finish()
                return@launch
            }

            AlarmRingingService.start(context, alarm)

            val shouldDisable = alarm.daysOfWeekMask == 0 &&
                alarm.repeatIntervalUnit == RepeatIntervalUnit.NONE
            if (shouldDisable) {
                repository.setEnabled(alarmId, false)
                scheduler.cancel(alarmId)
            } else {
                scheduler.schedule(alarm)
            }

            pendingResult.finish()
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.example.alarmclock.ACTION_TRIGGER"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
    }
}
