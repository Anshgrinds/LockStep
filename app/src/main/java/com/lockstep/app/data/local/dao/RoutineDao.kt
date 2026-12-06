package com.lockstep.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.lockstep.app.data.local.entity.RoutineEntity
import com.lockstep.app.data.local.entity.RoutineStepEntity
import com.lockstep.app.data.local.entity.RoutineWithSteps
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY id ASC")
    fun observeAllWithSteps(): Flow<List<RoutineWithSteps>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :routineId")
    suspend fun getWithSteps(routineId: Long): RoutineWithSteps?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: RoutineEntity): Long

    @Update
    suspend fun updateRoutine(routine: RoutineEntity)

    @Delete
    suspend fun deleteRoutine(routine: RoutineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<RoutineStepEntity>)

    @Query("DELETE FROM routine_steps WHERE routineId = :routineId")
    suspend fun deleteStepsForRoutine(routineId: Long)

    @Query("UPDATE routines SET isEnabled = :enabled WHERE id = :routineId")
    suspend fun setEnabled(routineId: Long, enabled: Boolean)

    @Transaction
    suspend fun upsertRoutineWithSteps(
        routine: RoutineEntity,
        steps: List<RoutineStepEntity>
    ): Long {
        val id = if (routine.id == 0L) {
            insertRoutine(routine)
        } else {
            updateRoutine(routine)
            deleteStepsForRoutine(routine.id)
            routine.id
        }
        val ordered = steps.mapIndexed { index, step ->
            step.copy(id = 0, routineId = id, orderIndex = index)
        }
        if (ordered.isNotEmpty()) {
            insertSteps(ordered)
        }
        return id
    }
}
