package com.example.alarmclock.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val label: String,
    val daysOfWeekMask: Int,
    val repeatIntervalWeeks: Int,
    val repeatIntervalUnit: String,
    val startDateEpochDay: Long?,
    val calendarEventId: Long?,
    val calendarEventStartUtcMillis: Long?,
    val toneUri: String?,
    val createdAtUtcMillis: Long,
)
