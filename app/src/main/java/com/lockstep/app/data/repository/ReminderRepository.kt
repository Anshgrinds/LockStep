package com.lockstep.app.data.repository

import com.lockstep.app.data.local.dao.ReminderDao
import com.lockstep.app.data.local.entity.ReminderEntity
import com.lockstep.app.data.model.RepeatFrequency
import com.lockstep.app.engine.alarm.ExactAlarmScheduler
import kotlinx.coroutines.flow.Flow

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val scheduler: ExactAlarmScheduler
) {
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeAll()

    suspend fun getReminder(id: Long): ReminderEntity? = reminderDao.getById(id)

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        val id = reminderDao.upsert(reminder)
        val saved = reminder.copy(id = id)
        if (!saved.isCompleted) {
            scheduler.scheduleReminder(saved)
        } else {
            scheduler.cancelReminder(id)
        }
        return id
    }

    suspend fun completeReminder(reminder: ReminderEntity) {
        scheduler.cancelReminder(reminder.id)
        if (reminder.repeatFrequency == RepeatFrequency.ONCE) {
            reminderDao.setCompleted(reminder.id, true)
        } else {
            val nextTrigger = nextOccurrence(reminder.triggerAtEpochMillis, reminder.repeatFrequency)
            val updated = reminder.copy(
                triggerAtEpochMillis = nextTrigger,
                nudgeCount = 0,
                isCompleted = false
            )
            reminderDao.update(updated)
            scheduler.scheduleReminder(updated)
        }
    }

    suspend fun deleteReminder(reminder: ReminderEntity) {
        scheduler.cancelReminder(reminder.id)
        reminderDao.delete(reminder)
    }

    suspend fun rescheduleAllActive() {
        reminderDao.getActive().forEach { scheduler.scheduleReminder(it) }
    }

    private fun nextOccurrence(currentMillis: Long, freq: RepeatFrequency): Long {
        val now = System.currentTimeMillis()
        val interval = when (freq) {
            RepeatFrequency.ONCE -> 0L
            RepeatFrequency.DAILY -> 24 * 60 * 60 * 1000L
            RepeatFrequency.WEEKLY -> 7 * 24 * 60 * 60 * 1000L
        }
        var next = currentMillis + interval
        while (next <= now && interval > 0L) {
            next += interval
        }
        return next
    }
}
