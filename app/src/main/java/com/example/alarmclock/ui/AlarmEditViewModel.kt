package com.example.alarmclock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarmclock.AppContainer
import com.example.alarmclock.alarm.AlarmScheduler
import com.example.alarmclock.data.AlarmEntity
import com.example.alarmclock.data.AlarmRepository
import com.example.alarmclock.data.DayOfWeekMask
import com.example.alarmclock.data.RepeatIntervalUnit
import com.example.alarmclock.data.TimeProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.DayOfWeek

data class AlarmEditorState(
    val id: Long = 0,
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "",
    val selectedDays: Set<DayOfWeek> = emptySet(),
    val repeatIntervalValue: Int = 1,
    val repeatIntervalUnit: String = RepeatIntervalUnit.NONE,
    val enabled: Boolean = true,
    val createdAtUtcMillis: Long = 0,
    val startDateEpochDay: Long? = null,
    val calendarEventId: Long? = null,
    val calendarEventStartUtcMillis: Long? = null,
    val toneUri: String? = null,
)

class AlarmEditViewModel(
    private val alarmId: Long,
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val timeProvider: TimeProvider,
    private val calendarEventId: Long?,
    private val calendarEventStartUtcMillis: Long?,
    private val calendarEventTitle: String,
) : ViewModel() {
    private val _state = MutableStateFlow(AlarmEditorState())
    val state: StateFlow<AlarmEditorState> = _state.asStateFlow()

    init {
        if (alarmId != 0L) {
            viewModelScope.launch {
                repository.getAlarm(alarmId)?.let { alarm ->
                    _state.value = AlarmEditorState(
                        id = alarm.id,
                        hour = alarm.hour,
                        minute = alarm.minute,
                        label = alarm.label,
                        selectedDays = DayOfWeekMask.toSet(alarm.daysOfWeekMask),
                        repeatIntervalValue = alarm.repeatIntervalWeeks.coerceAtLeast(1),
                        repeatIntervalUnit = if (alarm.daysOfWeekMask == 0) {
                            if (alarm.repeatIntervalUnit.isBlank()) RepeatIntervalUnit.NONE else alarm.repeatIntervalUnit
                        } else {
                            RepeatIntervalUnit.WEEKS
                        },
                        enabled = alarm.enabled,
                        createdAtUtcMillis = alarm.createdAtUtcMillis,
                        startDateEpochDay = alarm.startDateEpochDay,
                        calendarEventId = alarm.calendarEventId,
                        calendarEventStartUtcMillis = alarm.calendarEventStartUtcMillis,
                        toneUri = alarm.toneUri
                    )
                }
            }
        } else if (calendarEventStartUtcMillis != null) {
            val localDateTime = java.time.Instant.ofEpochMilli(calendarEventStartUtcMillis)
                .atZone(java.time.ZoneId.systemDefault())
            _state.value = _state.value.copy(
                hour = localDateTime.hour,
                minute = localDateTime.minute,
                label = calendarEventTitle.ifBlank { "Calendar event" },
                startDateEpochDay = localDateTime.toLocalDate().toEpochDay(),
                calendarEventId = calendarEventId,
                calendarEventStartUtcMillis = calendarEventStartUtcMillis,
                toneUri = null,
                repeatIntervalUnit = RepeatIntervalUnit.NONE,
                repeatIntervalValue = 1
            )
        }
    }

    fun updateTime(hour: Int, minute: Int) {
        _state.value = _state.value.copy(hour = hour, minute = minute)
    }

    fun updateLabel(label: String) {
        _state.value = _state.value.copy(label = label)
    }

    fun toggleDay(day: DayOfWeek) {
        val current = _state.value.selectedDays.toMutableSet()
        if (current.contains(day)) {
            current.remove(day)
        } else {
            current.add(day)
        }
        _state.value = _state.value.copy(selectedDays = current)
    }

    fun setRepeatIntervalUnit(unit: String) {
        _state.value = _state.value.copy(repeatIntervalUnit = unit)
    }

    fun incrementRepeatIntervalValue() {
        val current = _state.value.repeatIntervalValue
        _state.value = _state.value.copy(repeatIntervalValue = current + 1)
    }

    fun decrementRepeatIntervalValue() {
        val current = _state.value.repeatIntervalValue
        if (current > 1) {
            _state.value = _state.value.copy(repeatIntervalValue = current - 1)
        }
    }

    fun updateStartDate(epochDay: Long?) {
        _state.value = _state.value.copy(startDateEpochDay = epochDay)
    }

    fun updateTone(toneUri: String?) {
        _state.value = _state.value.copy(toneUri = toneUri)
    }

    fun save(onSaved: () -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val current = _state.value
            val now = timeProvider.now()
            val daysMask = DayOfWeekMask.toMask(current.selectedDays)
            val repeatIntervalUnit = if (daysMask == 0) current.repeatIntervalUnit else RepeatIntervalUnit.WEEKS
            val repeatInterval = current.repeatIntervalValue.coerceAtLeast(1)
            val startDateEpochDay = if (daysMask == 0) {
                current.startDateEpochDay
            } else if (current.startDateEpochDay != null) {
                current.startDateEpochDay
            } else if (repeatInterval > 1) {
                now.toLocalDate().toEpochDay()
            } else {
                null
            }

            val createdAt = if (current.createdAtUtcMillis == 0L) {
                now.toInstant().toEpochMilli()
            } else {
                current.createdAtUtcMillis
            }

            val alarm = AlarmEntity(
                id = current.id,
                hour = current.hour,
                minute = current.minute,
                enabled = current.enabled,
                label = current.label,
                daysOfWeekMask = daysMask,
                repeatIntervalWeeks = repeatInterval,
                repeatIntervalUnit = repeatIntervalUnit,
                startDateEpochDay = startDateEpochDay,
                calendarEventId = current.calendarEventId,
                calendarEventStartUtcMillis = current.calendarEventStartUtcMillis,
                toneUri = current.toneUri,
                createdAtUtcMillis = createdAt
            )

            val savedId = repository.upsert(alarm)
            val savedAlarm = alarm.copy(id = savedId)
            if (savedAlarm.enabled) {
                scheduler.schedule(savedAlarm)
            } else {
                scheduler.cancel(savedAlarm.id)
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onSaved()
            }
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (alarmId == 0L) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.getAlarm(alarmId)?.let { alarm ->
                repository.delete(alarm)
                scheduler.cancel(alarmId)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onDeleted()
                }
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val alarmId: Long,
        private val calendarEventId: Long? = null,
        private val calendarEventStartUtcMillis: Long? = null,
        private val calendarEventTitle: String = "",
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlarmEditViewModel(
                alarmId = alarmId,
                repository = container.alarmRepository,
                scheduler = container.alarmScheduler,
                timeProvider = container.timeProvider,
                calendarEventId = calendarEventId,
                calendarEventStartUtcMillis = calendarEventStartUtcMillis,
                calendarEventTitle = calendarEventTitle
            ) as T
        }
    }
}
