package com.example.alarmclock.data

import android.content.ContentResolver
import android.provider.CalendarContract
import java.util.concurrent.TimeUnit

class CalendarRepository(private val contentResolver: ContentResolver) {
    fun getUpcomingEvents(nowUtcMillis: Long, horizonDays: Int = 30): List<CalendarEvent> {
        val endMillis = nowUtcMillis + TimeUnit.DAYS.toMillis(horizonDays.toLong())
        val selection = "${CalendarContract.Instances.BEGIN} >= ? AND ${CalendarContract.Instances.BEGIN} <= ?"
        val selectionArgs = arrayOf(nowUtcMillis.toString(), endMillis.toString())
        val projection = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.ALL_DAY
        )

        val events = mutableListOf<CalendarEvent>()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(nowUtcMillis.toString())
            .appendPath(endMillis.toString())
            .build()

        contentResolver.query(
            uri,
            projection,
            selection,
            selectionArgs,
            CalendarContract.Instances.BEGIN + " ASC"
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
            val titleIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
            val beginIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
            val endIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
            val calendarIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
            val allDayIndex = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)

            while (cursor.moveToNext()) {
                events.add(
                    CalendarEvent(
                        id = cursor.getLong(idIndex),
                        title = cursor.getString(titleIndex).orEmpty(),
                        startUtcMillis = cursor.getLong(beginIndex),
                        endUtcMillis = cursor.getLong(endIndex),
                        calendarName = cursor.getString(calendarIndex).orEmpty(),
                        allDay = cursor.getInt(allDayIndex) == 1
                    )
                )
            }
        }

        return events
    }
}
