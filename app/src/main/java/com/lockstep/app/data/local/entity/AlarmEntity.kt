package com.lockstep.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lockstep.app.data.model.MathDifficulty
import com.lockstep.app.data.model.TaskConfig
import com.lockstep.app.data.model.TaskType
import java.time.DayOfWeek

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true,
    val repeatDays: Set<DayOfWeek> = emptySet(),
    val taskType: TaskType = TaskType.MATH,
    val mathDifficulty: MathDifficulty = MathDifficulty.MEDIUM,
    val targetCount: Int = 15,
    val customPhrase: String = "I am awake and locked in",
    val expectedQrValue: String = "LOCKSTEP_WAKE",
    val wakeCheckEnabled: Boolean = true,
    val wakeCheckDelayMinutes: Int = 5,
    val vibrate: Boolean = true
) {
    fun toTaskConfig(): TaskConfig = TaskConfig(
        taskType = taskType,
        mathDifficulty = mathDifficulty,
        targetCount = targetCount,
        customPhrase = customPhrase,
        expectedQrValue = expectedQrValue
    )
}
