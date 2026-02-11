package com.justanalarm.clock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.justanalarm.clock.AlarmClockApp
import com.justanalarm.clock.ui.theme.AlarmClockTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AlarmClockApp).container
        setContent {
            val themeMode by container.settingsRepository.themeMode.collectAsState()
            AlarmClockTheme(themeMode = themeMode) {
                AlarmNavGraph(container = container)
            }
        }
    }
}
