package com.example.alarmclock.ui

import android.content.Context
import android.text.format.DateFormat
import com.example.alarmclock.data.DayOfWeekMask
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

object AlarmUiFormatter {
    fun formatTime(context: Context, hour: Int, minute: Int): String {
        val time = LocalTime.of(hour, minute)
        val is24 = DateFormat.is24HourFormat(context)
        val pattern = if (is24) "HH:mm" else "h:mm a"
        return time.format(DateTimeFormatter.ofPattern(pattern))
    }

    fun formatDays(mask: Int, everyOtherWeek: Boolean, startDateEpochDay: Long? = null): String {
        if (mask == 0) {
            val dateLabel = startDateEpochDay?.let {
                LocalDate.ofEpochDay(it)
                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            }
            return if (dateLabel == null) "One-time" else "One-time • $dateLabel"
        }

        val days = DayOfWeekMask.toSet(mask).sortedBy { it.value }
        val allDays = DayOfWeek.values().toSet()
        val base = if (days.toSet() == allDays) {
            "Every day"
        } else {
            days.joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
        }

        return if (everyOtherWeek) {
            "Every other week • $base"
        } else {
            base
        }
    }
}
