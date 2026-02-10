package com.example.alarmclock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarmclock.AppContainer
import com.example.alarmclock.alarm.AlarmScheduler
import com.example.alarmclock.data.AlarmEntity
import com.example.alarmclock.data.AlarmRepository
import com.example.alarmclock.data.DayOfWeekMask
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
    val everyOtherWeek: Boolean = false,
    val enabled: Boolean = true,
    val createdAtUtcMillis: Long = 0,
    val startDateEpochDay: Long? = null,
)

class AlarmEditViewModel(
    private val alarmId: Long,
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
    private val timeProvider: TimeProvider,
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
                        everyOtherWeek = alarm.repeatIntervalWeeks == 2,
                        enabled = alarm.enabled,
                        createdAtUtcMillis = alarm.createdAtUtcMillis,
                        startDateEpochDay = alarm.startDateEpochDay
                    )
                }
            }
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

    fun setEveryOtherWeek(enabled: Boolean) {
        _state.value = _state.value.copy(everyOtherWeek = enabled)
    }

    fun updateStartDate(epochDay: Long?) {
        _state.value = _state.value.copy(startDateEpochDay = epochDay)
    }

    fun save(onSaved: () -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val current = _state.value
            val now = timeProvider.now()
            val daysMask = DayOfWeekMask.toMask(current.selectedDays)
            val repeatInterval = if (daysMask == 0) 1 else if (current.everyOtherWeek) 2 else 1
            val startDateEpochDay = if (daysMask == 0) {
                null
            } else if (current.startDateEpochDay != null) {
                current.startDateEpochDay
            } else if (current.everyOtherWeek) {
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
                startDateEpochDay = startDateEpochDay,
                calendarEventId = null,
                calendarEventStartUtcMillis = null,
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
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlarmEditViewModel(
                alarmId = alarmId,
                repository = container.alarmRepository,
                scheduler = container.alarmScheduler,
                timeProvider = container.timeProvider
            ) as T
        }
    }
}
