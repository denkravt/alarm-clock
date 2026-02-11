package com.example.alarmclock

import android.content.Context
import com.example.alarmclock.alarm.AlarmScheduler
import com.example.alarmclock.data.AlarmDatabase
import com.example.alarmclock.data.AlarmRepository
import com.example.alarmclock.data.CalendarRepository
import com.example.alarmclock.data.SettingsRepository
import com.example.alarmclock.data.TimeProvider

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
