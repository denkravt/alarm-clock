package com.example.alarmclock.data

import java.time.ZoneId
import java.time.ZonedDateTime

class TimeProvider {
    fun now(zoneId: ZoneId = ZoneId.systemDefault()): ZonedDateTime = ZonedDateTime.now(zoneId)
}
