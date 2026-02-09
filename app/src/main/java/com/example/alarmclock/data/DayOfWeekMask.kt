package com.example.alarmclock.data

import java.time.DayOfWeek

object DayOfWeekMask {
    private val orderedDays = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY
    )

    fun toMask(days: Set<DayOfWeek>): Int {
        var mask = 0
        orderedDays.forEachIndexed { index, day ->
            if (days.contains(day)) {
                mask = mask or (1 shl index)
            }
        }
        return mask
    }

    fun toSet(mask: Int): Set<DayOfWeek> {
        val result = mutableSetOf<DayOfWeek>()
        orderedDays.forEachIndexed { index, day ->
            if (mask and (1 shl index) != 0) {
                result.add(day)
            }
        }
        return result
    }

    fun isEnabled(mask: Int, day: DayOfWeek): Boolean {
        val index = orderedDays.indexOf(day)
        return index >= 0 && (mask and (1 shl index)) != 0
    }

    fun orderedDays(): List<DayOfWeek> = orderedDays
}
