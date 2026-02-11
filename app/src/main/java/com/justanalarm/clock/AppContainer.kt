package com.justanalarm.clock

import android.content.Context
import com.justanalarm.clock.alarm.AlarmScheduler
import com.justanalarm.clock.data.AlarmDatabase
import com.justanalarm.clock.data.AlarmRepository
import com.justanalarm.clock.data.CalendarRepository
import com.justanalarm.clock.data.SettingsRepository
import com.justanalarm.clock.data.TimeProvider

class AppContainer(context: Context) {
    private val database = AlarmDatabase.create(context)
    private val calendarPreferences =
        context.getSharedPreferences("calendar_prefs", Context.MODE_PRIVATE)
    private val settingsPreferences =
        context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
    val timeProvider = TimeProvider()

    val alarmRepository = AlarmRepository(database.alarmDao())
    val calendarRepository = CalendarRepository(context.contentResolver, calendarPreferences)
    val settingsRepository = SettingsRepository(settingsPreferences)
    val alarmScheduler = AlarmScheduler(context, timeProvider)
}
