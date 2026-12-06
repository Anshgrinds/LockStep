package com.lockstep.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lockstep.app.data.model.ReminderPriority
import com.lockstep.app.data.model.RepeatFrequency

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val triggerAtEpochMillis: Long,
    val repeatFrequency: RepeatFrequency = RepeatFrequency.ONCE,
    val priority: ReminderPriority = ReminderPriority.STANDARD,
    val isCompleted: Boolean = false,
    val nudgeCount: Int = 0,
    val maxNudges: Int = 5,
    val nudgeIntervalMinutes: Int = 3
)
