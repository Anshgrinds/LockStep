package com.lockstep.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.lockstep.app.data.model.MathDifficulty
import com.lockstep.app.data.model.TaskConfig
import com.lockstep.app.data.model.TaskType

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val isEnabled: Boolean = true,
    val scheduledHour: Int? = null,
    val scheduledMinute: Int? = null
)

@Entity(
    tableName = "routine_steps",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class RoutineStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val orderIndex: Int,
    val title: String,
    val durationSeconds: Int,
    val gateTaskType: TaskType? = null,
    val gateMathDifficulty: MathDifficulty = MathDifficulty.EASY,
    val gateTargetCount: Int = 10,
    val gatePhrase: String = "Step complete",
    val gateQrValue: String = "LOCKSTEP_STEP"
) {
    fun toTaskConfig(): TaskConfig? = gateTaskType?.let {
        TaskConfig(
            taskType = it,
            mathDifficulty = gateMathDifficulty,
            targetCount = gateTargetCount,
            customPhrase = gatePhrase,
            expectedQrValue = gateQrValue
        )
    }
}

data class RoutineWithSteps(
    @Embedded val routine: RoutineEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "routineId"
    )
    val steps: List<RoutineStepEntity>
) {
    val orderedSteps: List<RoutineStepEntity>
        get() = steps.sortedBy { it.orderIndex }

    val totalDurationSeconds: Int
        get() = steps.sumOf { it.durationSeconds }
}
