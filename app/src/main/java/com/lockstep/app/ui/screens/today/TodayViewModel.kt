package com.lockstep.app.ui.screens.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lockstep.app.AppContainer
import com.lockstep.app.data.local.entity.RoutineWithSteps
import com.lockstep.app.data.repository.RoutineRepository
import com.lockstep.app.data.repository.SettingsRepository
import com.lockstep.app.data.repository.UserSettings
import com.lockstep.app.engine.routine.ActiveRoutineState
import com.lockstep.app.engine.routine.RoutineRunnerManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodayViewModel(
    private val routineRepository: RoutineRepository,
    private val routineRunner: RoutineRunnerManager,
    settingsRepository: SettingsRepository
) : ViewModel() {

    val routines: StateFlow<List<RoutineWithSteps>> = routineRepository.routinesWithSteps
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeState: StateFlow<ActiveRoutineState> = routineRunner.state

    val userSettings: StateFlow<UserSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    fun startRoutine(routine: RoutineWithSteps) {
        routineRunner.startRoutine(routine)
    }

    fun togglePause() {
        routineRunner.togglePause()
    }

    fun advanceStep() {
        routineRunner.requestAdvanceStep()
    }

    fun completeStepGate() {
        routineRunner.onGateTaskCompleted()
    }

    fun stopRoutine() {
        routineRunner.stopRoutine()
    }

    fun toggleRoutineEnabled(routine: RoutineWithSteps, enabled: Boolean) {
        viewModelScope.launch {
            routineRepository.toggleRoutine(routine.routine.id, enabled)
        }
    }

    fun deleteRoutine(routine: RoutineWithSteps) {
        viewModelScope.launch {
            routineRepository.deleteRoutine(routine.routine)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TodayViewModel(
                routineRepository = container.routineRepository,
                routineRunner = container.routineRunner,
                settingsRepository = container.settingsRepository
            ) as T
        }
    }
}
