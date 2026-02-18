package com.justanalarm.clock.alarm

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.justanalarm.clock.AlarmClockApp
import com.justanalarm.clock.ui.AlarmUiFormatter
import com.justanalarm.clock.ui.theme.AlarmClockTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime

class RingingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }

        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1)
        val label = intent.getStringExtra(EXTRA_LABEL).orEmpty()
        val container = (application as AlarmClockApp).container

        setContent {
            val context = LocalContext.current
            val themeMode by container.settingsRepository.themeMode.collectAsState()
            val fallbackTime = remember { LocalTime.now() }
            val alarmTime by produceState<String?>(initialValue = null, alarmId) {
                value = withContext(Dispatchers.IO) {
                    container.alarmRepository.getAlarm(alarmId)?.let { alarm ->
                        AlarmUiFormatter.formatTime(context, alarm.hour, alarm.minute)
                    }
                }
            }
            val timeText = alarmTime
                ?: AlarmUiFormatter.formatTime(context, fallbackTime.hour, fallbackTime.minute)
            AlarmClockTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.weight(1.4f))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = timeText, style = MaterialTheme.typography.displayLarge)
                            Text(
                                text = label.ifBlank { "Alarm" },
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(160.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                shape = RoundedCornerShape(50),
                                onClick = {
                                    startService(AlarmRingingService.createSnoozeIntent(this@RingingActivity, alarmId))
                                    finish()
                                }
                            ) {
                                Text(text = "Snooze")
                            }
                            Button(
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(160.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                shape = RoundedCornerShape(50),
                                onClick = {
                                    startService(AlarmRingingService.createDismissIntent(this@RingingActivity, alarmId))
                                    finish()
                                }
                            ) {
                                Text(text = "Stop")
                            }
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_LABEL = "extra_label"
    }
}
