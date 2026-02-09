package com.example.alarmclock.data

data class CalendarEvent(
    val id: Long,
    val title: String,
    val startUtcMillis: Long,
    val endUtcMillis: Long,
    val calendarName: String,
    val allDay: Boolean,
)
