package com.lockstep.app.ui.screens.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lockstep.app.AppContainer
import com.lockstep.app.data.local.entity.ReminderEntity
import com.lockstep.app.data.model.ReminderPriority
import com.lockstep.app.data.model.RepeatFrequency
import com.lockstep.app.data.repository.ReminderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RemindersViewModel(
    private val reminderRepository: ReminderRepository
) : ViewModel() {

    val reminders: StateFlow<List<ReminderEntity>> = reminderRepository.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addReminder(
        title: String,
        notes: String,
        delayMinutes: Int,
        priority: ReminderPriority,
        repeatFrequency: RepeatFrequency
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val triggerAt = System.currentTimeMillis() + delayMinutes.coerceAtLeast(1) * 60_000L
            reminderRepository.saveReminder(
                ReminderEntity(
                    title = title.trim(),
                    notes = notes.trim(),
                    triggerAtEpochMillis = triggerAt,
                    repeatFrequency = repeatFrequency,
                    priority = priority
                )
            )
        }
    }

    fun completeReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            reminderRepository.completeReminder(reminder)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            reminderRepository.deleteReminder(reminder)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RemindersViewModel(container.reminderRepository) as T
        }
    }
}
