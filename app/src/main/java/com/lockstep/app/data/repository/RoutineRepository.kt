package com.lockstep.app.data.repository

import com.lockstep.app.data.local.dao.RoutineDao
import com.lockstep.app.data.local.entity.RoutineEntity
import com.lockstep.app.data.local.entity.RoutineStepEntity
import com.lockstep.app.data.local.entity.RoutineWithSteps
import kotlinx.coroutines.flow.Flow

class RoutineRepository(
    private val routineDao: RoutineDao
) {
    val routinesWithSteps: Flow<List<RoutineWithSteps>> = routineDao.observeAllWithSteps()

    suspend fun getRoutineWithSteps(id: Long): RoutineWithSteps? = routineDao.getWithSteps(id)

    suspend fun saveRoutine(
        routine: RoutineEntity,
        steps: List<RoutineStepEntity>
    ): Long = routineDao.upsertRoutineWithSteps(routine, steps)

    suspend fun toggleRoutine(routineId: Long, enabled: Boolean) {
        routineDao.setEnabled(routineId, enabled)
    }

    suspend fun deleteRoutine(routine: RoutineEntity) {
        routineDao.deleteRoutine(routine)
    }
}
