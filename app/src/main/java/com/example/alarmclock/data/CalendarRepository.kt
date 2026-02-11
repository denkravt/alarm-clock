package com.example.alarmclock.data

import android.content.ContentResolver
import android.content.SharedPreferences
import android.provider.CalendarContract
import java.util.concurrent.TimeUnit

class CalendarRepository(
    private val contentResolver: ContentResolver,
    private val preferences: SharedPreferences,
) {

    fun getSelectedCalendarId(): Long? {
        return if (preferences.contains(KEY_SELECTED_CALENDAR_ID)) {
            preferences.getLong(KEY_SELECTED_CALENDAR_ID, 0L)
        } else {
            null
        }
    }

    fun setSelectedCalendarId(calendarId: Long?) {
        val editor = preferences.edit()
        if (calendarId == null) {
            editor.remove(KEY_SELECTED_CALENDAR_ID)
        } else {
            editor.putLong(KEY_SELECTED_CALENDAR_ID, calendarId)
        }
        editor.apply()
    }

    fun getCalendars(): List<CalendarInfo> {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME
        )
        val calendars = mutableListOf<CalendarInfo>()
        contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME + " ASC"
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val nameIndex = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex).orEmpty().ifBlank { "Unnamed calendar" }
                calendars.add(CalendarInfo(id = cursor.getLong(idIndex), name = name))
            }
        }
        return calendars
    }

    fun getUpcomingEvents(
        nowUtcMillis: Long,
        horizonDays: Int = 30,
        calendarId: Long? = null,
    ): List<CalendarEvent> {
        val endMillis = nowUtcMillis + TimeUnit.DAYS.toMillis(horizonDays.toLong())
        val selectionParts = mutableListOf(
            "${CalendarContract.Instances.BEGIN} >= ?",
            "${CalendarContract.Instances.BEGIN} <= ?"
        )
        val selectionArgs = mutableListOf(nowUtcMillis.toString(), endMillis.toString())
        if (calendarId != null) {
            selectionParts.add("${CalendarContract.Instances.CALENDAR_ID} = ?")
            selectionArgs.add(calendarId.toString())
        }
        val selection = selectionParts.joinToString(" AND ")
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
            selectionArgs.toTypedArray(),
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

    private companion object {
        const val KEY_SELECTED_CALENDAR_ID = "selected_calendar_id"
    }
}
