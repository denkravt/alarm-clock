package com.example.alarmclock.data

import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val dao: AlarmDao) {
    fun observeAlarms(): Flow<List<AlarmEntity>> = dao.observeAll()

    suspend fun getAlarm(id: Long): AlarmEntity? = dao.getById(id)

    suspend fun upsert(alarm: AlarmEntity): Long {
        return if (alarm.id == 0L) {
            dao.insert(alarm)
        } else {
            dao.update(alarm)
            alarm.id
        }
    }

    suspend fun delete(alarm: AlarmEntity) = dao.delete(alarm)

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun getEnabled(): List<AlarmEntity> = dao.getEnabled()
}
