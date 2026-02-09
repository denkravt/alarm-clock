package com.example.alarmclock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.alarmclock.AlarmClockApp
import com.example.alarmclock.ui.theme.AlarmClockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AlarmClockApp).container
        setContent {
            AlarmClockTheme {
                AlarmNavGraph(container = container)
            }
        }
    }
}
