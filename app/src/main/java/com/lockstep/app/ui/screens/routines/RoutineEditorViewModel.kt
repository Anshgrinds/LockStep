package com.lockstep.app.ui.screens.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lockstep.app.AppContainer
import com.lockstep.app.data.local.entity.RoutineEntity
import com.lockstep.app.data.local.entity.RoutineStepEntity
import com.lockstep.app.data.model.TaskType
import com.lockstep.app.data.repository.RoutineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditableStep(
    val key: Long = System.nanoTime(),
    val title: String = "",
    val durationMinutes: Int = 5,
    val gateTaskType: TaskType? = null,
    val gateTargetCount: Int = 15,
    val gatePhrase: String = "Step complete"
)

data class RoutineEditorState(
    val routineId: Long = 0L,
    val name: String = "",
    val description: String = "",
    val steps: List<EditableStep> = listOf(
        EditableStep(title = "Hydrate & Stretch", durationMinutes = 3),
        EditableStep(title = "15 Push-Ups", durationMinutes = 3, gateTaskType = TaskType.PUSHUPS, gateTargetCount = 15)
    ),
    val isSaving: Boolean = false
)

class RoutineEditorViewModel(
    private val routineRepository: RoutineRepository
) : ViewModel() {

    private val _state = MutableStateFlow(RoutineEditorState())
    val state: StateFlow<RoutineEditorState> = _state.asStateFlow()

    fun loadRoutine(routineId: Long) {
        if (routineId <= 0L) {
            _state.value = RoutineEditorState()
            return
        }
        viewModelScope.launch {
            val loaded = routineRepository.getRoutineWithSteps(routineId) ?: return@launch
            _state.value = RoutineEditorState(
                routineId = loaded.routine.id,
                name = loaded.routine.name,
                description = loaded.routine.description,
                steps = loaded.orderedSteps.map { step ->
                    EditableStep(
                        key = step.id,
                        title = step.title,
                        durationMinutes = (step.durationSeconds / 60).coerceAtLeast(1),
                        gateTaskType = step.gateTaskType,
                        gateTargetCount = step.gateTargetCount,
                        gatePhrase = step.gatePhrase
                    )
                }
            )
        }
    }

    fun updateName(name: String) {
        _state.update { it.copy(name = name) }
    }

    fun updateDescription(desc: String) {
        _state.update { it.copy(description = desc) }
    }

    fun addStep() {
        _state.update {
            it.copy(steps = it.steps + EditableStep(title = "New Step", durationMinutes = 5))
        }
    }

    fun updateStep(index: Int, transform: (EditableStep) -> EditableStep) {
        _state.update { current ->
            val updated = current.steps.toMutableList()
            if (index in updated.indices) {
                updated[index] = transform(updated[index])
            }
            current.copy(steps = updated)
        }
    }

    fun moveStep(index: Int, delta: Int) {
        _state.update { current ->
            val target = index + delta
            if (index !in current.steps.indices || target !in current.steps.indices) return@update current
            val mutable = current.steps.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            current.copy(steps = mutable)
        }
    }

    fun removeStep(index: Int) {
        _state.update { current ->
            if (current.steps.size <= 1) return@update current
            val mutable = current.steps.toMutableList()
            if (index in mutable.indices) mutable.removeAt(index)
            current.copy(steps = mutable)
        }
    }

    fun saveRoutine(onSaved: () -> Unit) {
        val current = _state.value
        if (current.name.isBlank() || current.steps.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val entity = RoutineEntity(
                id = current.routineId,
                name = current.name.trim(),
                description = current.description.trim(),
                isEnabled = true
            )
            val stepEntities = current.steps.mapIndexed { idx, step ->
                RoutineStepEntity(
                    routineId = current.routineId,
                    orderIndex = idx,
                    title = step.title.ifBlank { "Step ${idx + 1}" },
                    durationSeconds = (step.durationMinutes.coerceAtLeast(1)) * 60,
                    gateTaskType = step.gateTaskType,
                    gateTargetCount = step.gateTargetCount,
                    gatePhrase = step.gatePhrase
                )
            }
            routineRepository.saveRoutine(entity, stepEntities)
            _state.update { it.copy(isSaving = false) }
            onSaved()
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RoutineEditorViewModel(container.routineRepository) as T
        }
    }
}
