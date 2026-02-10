package com.example.alarmclock.alarm

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.alarmclock.data.AlarmEntity
import com.example.alarmclock.logging.Logger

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
                Logger.d("AlarmRingingService", "Started ringing for alarm $alarmId")
            }
            ACTION_DISMISS -> {
                soundPlayer.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                Logger.d("AlarmRingingService", "Dismissed alarm")
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        soundPlayer.stop()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.alarmclock.ACTION_START"
        const val ACTION_DISMISS = "com.example.alarmclock.ACTION_DISMISS"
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
    }
}
