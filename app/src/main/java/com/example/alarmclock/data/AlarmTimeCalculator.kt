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
        if (calendarStart != null && alarm.startDateEpochDay == null) {
            return if (calendarStart > adjustedNow.toInstant().toEpochMilli()) calendarStart else null
        }

        val time = LocalTime.of(alarm.hour, alarm.minute)
        val mask = alarm.daysOfWeekMask
        if (mask == 0) {
            val fixedDate = alarm.startDateEpochDay?.let { LocalDate.ofEpochDay(it) }
            var candidate = (fixedDate ?: adjustedNow.toLocalDate()).atTime(time).atZone(zoneId)
            if (fixedDate == null) {
                if (!candidate.isAfter(adjustedNow)) {
                    candidate = candidate.plusDays(1)
                }
                return candidate.toInstant().toEpochMilli()
            }
            return if (!candidate.isBefore(adjustedNow)) candidate.toInstant().toEpochMilli() else null
        }

        val intervalWeeks = alarm.repeatIntervalWeeks.coerceAtLeast(1)
        val startDateLimit = alarm.startDateEpochDay?.let { LocalDate.ofEpochDay(it) }
        val anchorDate = startDateLimit ?: adjustedNow.toLocalDate()
        val weekAnchor = anchorDate.with(DayOfWeek.MONDAY)
        val searchStartDate = adjustedNow.toLocalDate()

        for (offset in 0..365) {
            val candidateDate = searchStartDate.plusDays(offset.toLong())
            if (startDateLimit != null && candidateDate.isBefore(startDateLimit)) continue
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
