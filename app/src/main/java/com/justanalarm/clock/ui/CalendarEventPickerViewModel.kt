package com.justanalarm.clock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.justanalarm.clock.AppContainer
import com.justanalarm.clock.alarm.AlarmScheduler
import com.justanalarm.clock.data.AlarmEntity
import com.justanalarm.clock.data.AlarmRepository
import com.justanalarm.clock.data.CalendarEvent
import com.justanalarm.clock.data.CalendarInfo
import com.justanalarm.clock.data.CalendarRepository
import com.justanalarm.clock.data.RepeatIntervalUnit
import com.justanalarm.clock.data.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class CalendarEventPickerViewModel(
    private val repository: AlarmRepository,
    private val calendarRepository: CalendarRepository,
    private val scheduler: AlarmScheduler,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val _events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    private val _calendars = MutableStateFlow<List<CalendarInfo>>(emptyList())
    val calendars: StateFlow<List<CalendarInfo>> = _calendars.asStateFlow()

    private val _selectedCalendarId = MutableStateFlow<Long?>(null)
    val selectedCalendarId: StateFlow<Long?> = _selectedCalendarId.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    fun refreshEvents() {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.value = true
            val now = timeProvider.now().toInstant().toEpochMilli()
            if (_calendars.value.isEmpty()) {
                _calendars.value = calendarRepository.getCalendars()
            }
            val storedId = calendarRepository.getSelectedCalendarId()
            if (_selectedCalendarId.value == null && storedId != null) {
                _selectedCalendarId.value = storedId
            }
            val selectedId = _selectedCalendarId.value
            val effectiveId = selectedId?.takeIf { id ->
                _calendars.value.any { it.id == id }
            }
            if (effectiveId != selectedId) {
                _selectedCalendarId.value = effectiveId
                calendarRepository.setSelectedCalendarId(effectiveId)
            }
            _events.value = calendarRepository.getUpcomingEvents(now, calendarId = effectiveId)
            _loading.value = false
        }
    }

    fun selectCalendar(calendarId: Long?) {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.value = true
            _selectedCalendarId.value = calendarId
            calendarRepository.setSelectedCalendarId(calendarId)
            val now = timeProvider.now().toInstant().toEpochMilli()
            _events.value = calendarRepository.getUpcomingEvents(now, calendarId = calendarId)
            _loading.value = false
        }
    }

    fun createAlarmForEvent(event: CalendarEvent, onCreated: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = timeProvider.now()
            val zoneId = ZoneId.systemDefault()
            val localDateTime = if (event.allDay) {
                val eventDate = Instant.ofEpochMilli(event.startUtcMillis)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate()
                eventDate.atStartOfDay(zoneId)
            } else {
                Instant.ofEpochMilli(event.startUtcMillis).atZone(zoneId)
            }
            if (localDateTime.toInstant().toEpochMilli() <= now.toInstant().toEpochMilli()) return@launch
            val alarm = AlarmEntity(
                hour = localDateTime.hour,
                minute = localDateTime.minute,
                enabled = true,
                label = event.title.ifBlank { "Calendar event" },
                daysOfWeekMask = 0,
                repeatIntervalWeeks = 1,
                repeatIntervalUnit = RepeatIntervalUnit.NONE,
                startDateEpochDay = localDateTime.toLocalDate().toEpochDay(),
                calendarEventId = event.id,
                calendarEventStartUtcMillis = event.startUtcMillis,
                toneUri = null,
                snoozeMinutes = 10,
                createdAtUtcMillis = now.toInstant().toEpochMilli()
            )
            val alarmId = repository.upsert(alarm)
            val saved = alarm.copy(id = alarmId)
            scheduler.schedule(saved)
            kotlinx.coroutines.withContext(Dispatchers.Main) {
                onCreated()
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarEventPickerViewModel(
                repository = container.alarmRepository,
                calendarRepository = container.calendarRepository,
                scheduler = container.alarmScheduler,
                timeProvider = container.timeProvider
            ) as T
        }
    }
}
