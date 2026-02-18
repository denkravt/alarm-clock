package com.justanalarm.clock

import com.justanalarm.clock.data.AlarmEntity
import com.justanalarm.clock.data.AlarmTimeCalculator
import com.justanalarm.clock.data.DayOfWeekMask
import com.justanalarm.clock.data.RepeatIntervalUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTimeCalculatorTest {
    private val zoneId = ZoneId.of("UTC")
    private val calculator = AlarmTimeCalculator(zoneId)

    @Test
    fun oneTimeAlarmSchedulesNextDayIfTimePassed() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(10, 0),
            zoneId
        )
        val alarm = AlarmEntity(
            hour = 9,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = 0,
            repeatIntervalWeeks = 1,
            repeatIntervalUnit = RepeatIntervalUnit.NONE,
            startDateEpochDay = null,
            calendarEventId = null,
            calendarEventStartUtcMillis = null,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        val expected = ZonedDateTime.of(
            LocalDate.of(2026, 2, 10),
            LocalTime.of(9, 0),
            zoneId
        ).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun oneTimeAlarmUsesStartDateWhenProvided() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 10),
            LocalTime.of(6, 0),
            zoneId
        )
        val startDate = LocalDate.of(2026, 2, 15)
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = 0,
            repeatIntervalWeeks = 1,
            repeatIntervalUnit = RepeatIntervalUnit.NONE,
            startDateEpochDay = startDate.toEpochDay(),
            calendarEventId = null,
            calendarEventStartUtcMillis = null,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        val expected = ZonedDateTime.of(startDate, LocalTime.of(7, 0), zoneId)
            .toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun calendarEventStartIsIgnoredWhenStartDateSet() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(6, 0),
            zoneId
        )
        val startDate = LocalDate.of(2026, 2, 10)
        val calendarStart = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(7, 0),
            zoneId
        ).toInstant().toEpochMilli()
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = 0,
            repeatIntervalWeeks = 1,
            repeatIntervalUnit = RepeatIntervalUnit.NONE,
            startDateEpochDay = startDate.toEpochDay(),
            calendarEventId = 99,
            calendarEventStartUtcMillis = calendarStart,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        val expected = ZonedDateTime.of(startDate, LocalTime.of(7, 0), zoneId)
            .toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun weeklyAlarmSchedulesNextMatchingDay() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(6, 0),
            zoneId
        )
        val mask = DayOfWeekMask.toMask(setOf(DayOfWeek.TUESDAY))
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = mask,
            repeatIntervalWeeks = 1,
            repeatIntervalUnit = RepeatIntervalUnit.WEEKS,
            startDateEpochDay = LocalDate.of(2026, 2, 9).toEpochDay(),
            calendarEventId = null,
            calendarEventStartUtcMillis = null,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        val expected = ZonedDateTime.of(
            LocalDate.of(2026, 2, 10),
            LocalTime.of(7, 0),
            zoneId
        ).toInstant().toEpochMilli()

        assertEquals(expected, trigger)
    }

    @Test
    fun everyOtherWeekRespectsAnchorWeek() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(6, 0),
            zoneId
        )
        val mask = DayOfWeekMask.toMask(setOf(DayOfWeek.MONDAY))
        val anchor = LocalDate.of(2026, 2, 2).toEpochDay()
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = mask,
            repeatIntervalWeeks = 2,
            repeatIntervalUnit = RepeatIntervalUnit.WEEKS,
            startDateEpochDay = anchor,
            calendarEventId = null,
            calendarEventStartUtcMillis = null,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        assertNotNull(trigger)
        val expectedDate = LocalDate.of(2026, 2, 16)
        val expected = ZonedDateTime.of(expectedDate, LocalTime.of(7, 0), zoneId)
            .toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun startDateSkipsEarlierOccurrences() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(6, 0),
            zoneId
        )
        val mask = DayOfWeekMask.toMask(setOf(DayOfWeek.MONDAY))
        val startDate = LocalDate.of(2026, 2, 16)
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = mask,
            repeatIntervalWeeks = 1,
            repeatIntervalUnit = RepeatIntervalUnit.WEEKS,
            startDateEpochDay = startDate.toEpochDay(),
            calendarEventId = null,
            calendarEventStartUtcMillis = null,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        val expected = ZonedDateTime.of(startDate, LocalTime.of(7, 0), zoneId)
            .toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun oneTimeMinuteIntervalRepeatsFromStartTime() {
        val now = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(10, 10),
            zoneId
        )
        val alarm = AlarmEntity(
            hour = 10,
            minute = 0,
            enabled = true,
            label = "",
            daysOfWeekMask = 0,
            repeatIntervalWeeks = 30,
            repeatIntervalUnit = RepeatIntervalUnit.MINUTES,
            startDateEpochDay = LocalDate.of(2026, 2, 9).toEpochDay(),
            calendarEventId = null,
            calendarEventStartUtcMillis = null,
            toneUri = null,
            snoozeMinutes = 10,
            createdAtUtcMillis = 0
        )

        val trigger = calculator.nextTriggerMillis(alarm, now)
        val expected = ZonedDateTime.of(
            LocalDate.of(2026, 2, 9),
            LocalTime.of(10, 30),
            zoneId
        ).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }
}
