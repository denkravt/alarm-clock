package com.example.alarmclock.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

class AlarmTimeCalculator(private val zoneId: ZoneId = ZoneId.systemDefault()) {
    fun nextTriggerMillis(alarm: AlarmEntity, now: ZonedDateTime): Long? {
        if (!alarm.enabled) return null

        val adjustedNow = now.withZoneSameInstant(zoneId)
        val calendarStart = alarm.calendarEventStartUtcMillis
        if (calendarStart != null) {
            return if (calendarStart > adjustedNow.toInstant().toEpochMilli()) calendarStart else null
        }

        val time = LocalTime.of(alarm.hour, alarm.minute)
        val mask = alarm.daysOfWeekMask
        if (mask == 0) {
            var candidate = adjustedNow.toLocalDate().atTime(time).atZone(zoneId)
            if (!candidate.isAfter(adjustedNow)) {
                candidate = candidate.plusDays(1)
            }
            return candidate.toInstant().toEpochMilli()
        }

        val intervalWeeks = alarm.repeatIntervalWeeks.coerceAtLeast(1)
        val anchorDate = alarm.startDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: adjustedNow.toLocalDate()
        val weekAnchor = anchorDate.with(DayOfWeek.MONDAY)
        val startDate = adjustedNow.toLocalDate()

        for (offset in 0..365) {
            val candidateDate = startDate.plusDays(offset.toLong())
            if (!DayOfWeekMask.isEnabled(mask, candidateDate.dayOfWeek)) continue

            val weekStart = candidateDate.with(DayOfWeek.MONDAY)
            val weeksBetween = ChronoUnit.WEEKS.between(weekAnchor, weekStart)
            if (weeksBetween % intervalWeeks != 0L) continue

            val candidateDateTime = candidateDate.atTime(time).atZone(zoneId)
            if (candidateDateTime.isAfter(adjustedNow)) {
                return candidateDateTime.toInstant().toEpochMilli()
            }
        }

        return null
    }
}
