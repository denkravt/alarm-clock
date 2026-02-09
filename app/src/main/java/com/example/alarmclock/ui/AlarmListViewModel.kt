package com.example.alarmclock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarmclock.AppContainer
import com.example.alarmclock.alarm.AlarmScheduler
import com.example.alarmclock.data.AlarmEntity
import com.example.alarmclock.data.AlarmRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlarmListViewModel(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
) : ViewModel() {

    val alarms: StateFlow<List<AlarmEntity>> = repository.observeAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.setEnabled(alarm.id, enabled)
            val updated = alarm.copy(enabled = enabled)
            if (enabled) {
                scheduler.schedule(updated)
            } else {
                scheduler.cancel(alarm.id)
            }
        }
    }

    fun deleteAlarm(alarm: AlarmEntity) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            repository.delete(alarm)
            scheduler.cancel(alarm.id)
        }
    }

    fun createAlarmFromTemplate(alarm: AlarmEntity) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val alarmId = repository.upsert(alarm)
            val savedAlarm = alarm.copy(id = alarmId)
            if (savedAlarm.enabled) {
                scheduler.schedule(savedAlarm)
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AlarmListViewModel(
                repository = container.alarmRepository,
                scheduler = container.alarmScheduler
            ) as T
        }
    }
}
