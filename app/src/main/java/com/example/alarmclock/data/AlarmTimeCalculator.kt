package com.example.alarmclock.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.Duration
import com.example.alarmclock.data.RepeatIntervalUnit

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
            if (alarm.repeatIntervalUnit == RepeatIntervalUnit.MINUTES ||
                alarm.repeatIntervalUnit == RepeatIntervalUnit.HOURS
            ) {
                val intervalValue = alarm.repeatIntervalWeeks.coerceAtLeast(1)
                val intervalMinutes = if (alarm.repeatIntervalUnit == RepeatIntervalUnit.MINUTES) {
                    intervalValue
                } else {
                    intervalValue * 60
                }
                val intervalMillis = Duration.ofMinutes(intervalMinutes.toLong()).toMillis()
                val anchorDate = alarm.startDateEpochDay?.let { LocalDate.ofEpochDay(it) }
                    ?: adjustedNow.toLocalDate()
                val anchorDateTime = anchorDate.atTime(time).atZone(zoneId)
                val anchorMillis = anchorDateTime.toInstant().toEpochMilli()
                val nowMillis = adjustedNow.toInstant().toEpochMilli()
                val nextMillis = if (nowMillis <= anchorMillis) {
                    anchorMillis
                } else {
                    val elapsed = nowMillis - anchorMillis
                    val intervals = elapsed / intervalMillis + 1
                    anchorMillis + intervals * intervalMillis
                }
                return nextMillis
            }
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

        val intervalWeeks = if (alarm.repeatIntervalUnit == RepeatIntervalUnit.WEEKS) {
            alarm.repeatIntervalWeeks.coerceAtLeast(1)
        } else {
            1
        }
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
