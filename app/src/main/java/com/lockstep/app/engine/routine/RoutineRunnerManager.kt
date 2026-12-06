package com.lockstep.app.engine.routine

import com.lockstep.app.data.local.entity.RoutineStepEntity
import com.lockstep.app.data.local.entity.RoutineWithSteps
import com.lockstep.app.data.model.TaskConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveRoutineState(
    val routine: RoutineWithSteps? = null,
    val currentStepIndex: Int = 0,
    val stepElapsedSeconds: Int = 0,
    val isPaused: Boolean = false,
    val awaitingGateTask: TaskConfig? = null,
    val isCompleted: Boolean = false
) {
    val orderedSteps: List<RoutineStepEntity>
        get() = routine?.orderedSteps.orEmpty()

    val currentStep: RoutineStepEntity?
        get() = orderedSteps.getOrNull(currentStepIndex)

    val nextStep: RoutineStepEntity?
        get() = orderedSteps.getOrNull(currentStepIndex + 1)

    val stepRemainingSeconds: Int
        get() = ((currentStep?.durationSeconds ?: 0) - stepElapsedSeconds).coerceAtLeast(0)

    val stepProgress: Float
        get() {
            val total = currentStep?.durationSeconds ?: 0
            return if (total <= 0) 0f else (stepElapsedSeconds.toFloat() / total).coerceIn(0f, 1f)
        }

    val overallProgress: Float
        get() {
            val steps = orderedSteps
            if (steps.isEmpty()) return 0f
            if (isCompleted) return 1f
            val completedFraction = currentStepIndex.toFloat() / steps.size
            val currentFraction = stepProgress / steps.size
            return (completedFraction + currentFraction).coerceIn(0f, 1f)
        }
}

class RoutineRunnerManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(ActiveRoutineState())
    val state: StateFlow<ActiveRoutineState> = _state.asStateFlow()

    fun startRoutine(routine: RoutineWithSteps) {
        if (routine.orderedSteps.isEmpty()) return
        tickerJob?.cancel()
        _state.value = ActiveRoutineState(
            routine = routine,
            currentStepIndex = 0,
            stepElapsedSeconds = 0,
            isPaused = false,
            awaitingGateTask = null,
            isCompleted = false
        )
        startTicker()
    }

    fun togglePause() {
        val current = _state.value
        if (current.routine == null || current.isCompleted || current.awaitingGateTask != null) return
        val nextPaused = !current.isPaused
        _state.update { it.copy(isPaused = nextPaused) }
        if (nextPaused) {
            tickerJob?.cancel()
        } else {
            startTicker()
        }
    }

    fun requestAdvanceStep() {
        val current = _state.value
        val step = current.currentStep ?: return
        val gate = step.toTaskConfig()
        if (gate != null && current.awaitingGateTask == null) {
            tickerJob?.cancel()
            _state.update { it.copy(awaitingGateTask = gate) }
        } else {
            advancePastCurrentStep()
        }
    }

    fun onGateTaskCompleted() {
        _state.update { it.copy(awaitingGateTask = null) }
        advancePastCurrentStep()
    }

    fun stopRoutine() {
        tickerJob?.cancel()
        _state.value = ActiveRoutineState()
    }

    private fun advancePastCurrentStep() {
        val current = _state.value
        val steps = current.orderedSteps
        val nextIndex = current.currentStepIndex + 1
        if (nextIndex >= steps.size) {
            tickerJob?.cancel()
            _state.update { it.copy(isCompleted = true, awaitingGateTask = null) }
        } else {
            _state.update {
                it.copy(
                    currentStepIndex = nextIndex,
                    stepElapsedSeconds = 0,
                    isPaused = false,
                    awaitingGateTask = null
                )
            }
            startTicker()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1_000L)
                val current = _state.value
                val step = current.currentStep
                if (current.routine == null || current.isPaused || current.awaitingGateTask != null || current.isCompleted || step == null) {
                    break
                }
                val nextElapsed = current.stepElapsedSeconds + 1
                if (nextElapsed >= step.durationSeconds) {
                    _state.update { it.copy(stepElapsedSeconds = step.durationSeconds) }
                    requestAdvanceStep()
                    break
                } else {
                    _state.update { it.copy(stepElapsedSeconds = nextElapsed) }
                }
            }
        }
    }
}
