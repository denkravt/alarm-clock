package com.justanalarm.clock.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.justanalarm.clock.AlarmClockApp
import com.justanalarm.clock.data.AlarmEntity
import com.justanalarm.clock.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class AlarmRingingService : Service() {
    private val soundPlayer by lazy { AlarmSoundPlayer(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
                val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
                val toneUri = intent.getStringExtra(EXTRA_TONE_URI)
                if (alarmId <= 0) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val notification = AlarmNotification.buildNotification(this, alarmId, label)
                startForeground(alarmId.toInt(), notification)
                soundPlayer.start(toneUri)
                startActivity(AlarmNotification.createRingingIntent(this, alarmId, label))
                Logger.d("AlarmRingingService", "Started ringing for alarm $alarmId")
            }
            ACTION_DISMISS -> {
                soundPlayer.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                Logger.d("AlarmRingingService", "Dismissed alarm")
            }
            ACTION_SNOOZE -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
                if (alarmId <= 0) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                soundPlayer.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                val app = application as AlarmClockApp
                val repository = app.container.alarmRepository
                val scheduler = app.container.alarmScheduler
                CoroutineScope(Dispatchers.IO).launch {
                    val alarm = repository.getAlarm(alarmId)
                    if (alarm == null) {
                        Logger.d("AlarmRingingService", "Alarm $alarmId not found for snooze")
                        stopSelf()
                        return@launch
                    }
                    val snoozeMinutes = alarm.snoozeMinutes.coerceAtLeast(1)
                    scheduler.scheduleSnooze(
                        alarmId,
                        TimeUnit.MINUTES.toMillis(snoozeMinutes.toLong())
                    )
                    Logger.d("AlarmRingingService", "Snoozed alarm $alarmId for $snoozeMinutes minutes")
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        soundPlayer.stop()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.justanalarm.clock.ACTION_START"
        const val ACTION_DISMISS = "com.justanalarm.clock.ACTION_DISMISS"
        const val ACTION_SNOOZE = "com.justanalarm.clock.ACTION_SNOOZE"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_TONE_URI = "extra_tone_uri"
        fun start(context: Context, alarm: AlarmEntity) {
            val intent = Intent(context, AlarmRingingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_ALARM_ID, alarm.id)
                .putExtra(EXTRA_LABEL, alarm.label)
                .putExtra(EXTRA_TONE_URI, alarm.toneUri)
            ContextCompat.startForegroundService(context, intent)
        }

        fun createDismissIntent(context: Context, alarmId: Long): Intent {
            return Intent(context, AlarmRingingService::class.java)
                .setAction(ACTION_DISMISS)
                .putExtra(EXTRA_ALARM_ID, alarmId)
        }

        fun createSnoozeIntent(context: Context, alarmId: Long): Intent {
            return Intent(context, AlarmRingingService::class.java)
                .setAction(ACTION_SNOOZE)
                .putExtra(EXTRA_ALARM_ID, alarmId)
        }
    }
}
