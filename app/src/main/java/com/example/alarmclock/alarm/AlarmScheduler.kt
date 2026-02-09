package com.example.alarmclock.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.alarmclock.data.AlarmEntity
import com.example.alarmclock.data.AlarmTimeCalculator
import com.example.alarmclock.data.TimeProvider
import com.example.alarmclock.logging.Logger
import com.example.alarmclock.ui.MainActivity

class AlarmScheduler(
    private val context: Context,
    private val timeProvider: TimeProvider,
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val timeCalculator = AlarmTimeCalculator()

    fun schedule(alarm: AlarmEntity) {
        val now = timeProvider.now()
        val triggerAtMillis = timeCalculator.nextTriggerMillis(alarm, now) ?: run {
            Logger.d("AlarmScheduler", "No trigger for alarm ${alarm.id}")
            return
        }

        val alarmIntent = createAlarmPendingIntent(alarm.id)
        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        alarmManager.setAlarmClock(alarmClockInfo, alarmIntent)
        Logger.d("AlarmScheduler", "Scheduled alarm ${alarm.id} at $triggerAtMillis")
    }

    fun cancel(alarmId: Long) {
        alarmManager.cancel(createAlarmPendingIntent(alarmId))
        Logger.d("AlarmScheduler", "Cancelled alarm $alarmId")
    }

    fun createAlarmPendingIntent(alarmId: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_TRIGGER)
            .putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
