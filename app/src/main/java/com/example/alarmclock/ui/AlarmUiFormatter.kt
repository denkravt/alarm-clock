package com.example.alarmclock.ui

import android.content.Context
import android.text.format.DateFormat
import com.example.alarmclock.data.DayOfWeekMask
import com.example.alarmclock.data.RepeatIntervalUnit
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

    fun formatDays(
        mask: Int,
        repeatIntervalUnit: String,
        repeatIntervalValue: Int,
        startDateEpochDay: Long? = null
    ): String {
        if (mask == 0) {
            val dateLabel = startDateEpochDay?.let {
                LocalDate.ofEpochDay(it)
                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            }
            return when (repeatIntervalUnit) {
                RepeatIntervalUnit.MINUTES -> "Every ${repeatIntervalValue} ${pluralize(repeatIntervalValue, "minute")}"
                RepeatIntervalUnit.HOURS -> "Every ${repeatIntervalValue} ${pluralize(repeatIntervalValue, "hour")}"
                else -> if (dateLabel == null) "One-time" else "One-time • $dateLabel"
            }
        }

        val days = DayOfWeekMask.toSet(mask).sortedBy { it.value }
        val allDays = DayOfWeek.values().toSet()
        val base = if (days.toSet() == allDays) {
            "Every day"
        } else {
            days.joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
        }

        return if (repeatIntervalUnit == RepeatIntervalUnit.WEEKS && repeatIntervalValue > 1) {
            "Every $repeatIntervalValue ${pluralize(repeatIntervalValue, "week")} • $base"
        } else {
            base
        }
    }

    private fun pluralize(value: Int, singular: String): String {
        return if (value == 1) singular else "${singular}s"
    }
}
