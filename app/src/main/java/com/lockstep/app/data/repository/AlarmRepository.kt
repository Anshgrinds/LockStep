package com.lockstep.app.data.repository

import com.lockstep.app.data.local.dao.AlarmDao
import com.lockstep.app.data.local.entity.AlarmEntity
import com.lockstep.app.engine.alarm.ExactAlarmScheduler
import kotlinx.coroutines.flow.Flow

class AlarmRepository(
    private val alarmDao: AlarmDao,
    private val scheduler: ExactAlarmScheduler
) {
    val alarms: Flow<List<AlarmEntity>> = alarmDao.observeAll()

    suspend fun getAlarm(id: Long): AlarmEntity? = alarmDao.getById(id)

    suspend fun saveAlarm(alarm: AlarmEntity): Long {
        val id = alarmDao.upsert(alarm)
        val saved = alarm.copy(id = id)
        if (saved.isEnabled) {
            scheduler.scheduleAlarm(saved)
        } else {
            scheduler.cancelAlarm(id)
        }
        return id
    }

    suspend fun toggleAlarm(alarm: AlarmEntity, enabled: Boolean) {
        alarmDao.setEnabled(alarm.id, enabled)
        val updated = alarm.copy(isEnabled = enabled)
        if (enabled) {
            scheduler.scheduleAlarm(updated)
        } else {
            scheduler.cancelAlarm(alarm.id)
        }
    }

    suspend fun deleteAlarm(alarm: AlarmEntity) {
        scheduler.cancelAlarm(alarm.id)
        alarmDao.delete(alarm)
    }

    suspend fun rescheduleAllEnabled() {
        alarmDao.getAllEnabled().forEach { scheduler.scheduleAlarm(it) }
    }
}
