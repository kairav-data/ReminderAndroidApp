package com.example.reminder.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.reminder.data.Reminder
import com.example.reminder.data.ReminderPriority
import com.example.reminder.data.ReminderRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ReminderUiState {
    object Loading : ReminderUiState
    data class Error(val throwable: Throwable) : ReminderUiState
    data class Success(val reminders: List<Reminder>) : ReminderUiState
}

class ReminderViewModel(private val repository: ReminderRepository) : ViewModel() {

    val uiState: StateFlow<ReminderUiState> =
        repository.getReminders()
            .map<List<Reminder>, ReminderUiState> { ReminderUiState.Success(it) }
            .catch { emit(ReminderUiState.Error(it)) }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                ReminderUiState.Loading
            )

    fun addReminder(
        title: String,
        description: String = "",
        dueDateTime: Long? = null,
        priority: ReminderPriority = ReminderPriority.MEDIUM,
        deleteAfterDuration: Long? = null,
        isAlarmEnabled: Boolean = false,
        isStarred: Boolean = false,
        category: String = ""
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addReminder(
                Reminder(
                    title = title.trim(),
                    description = description.trim(),
                    dueDateTime = dueDateTime,
                    priority = priority,
                    deleteAfterDuration = deleteAfterDuration,
                    isAlarmEnabled = isAlarmEnabled,
                    isStarred = isStarred,
                    category = category.trim()
                )
            )
        }
    }

    fun deleteReminder(reminder: Reminder) {
        viewModelScope.launch { repository.deleteReminder(reminder) }
    }

    fun toggleComplete(reminder: Reminder) {
        viewModelScope.launch { repository.toggleComplete(reminder) }
    }

    fun clearData() {
        viewModelScope.launch { repository.clearData() }
    }

    fun refresh() {
        repository.getReminders()
    }

    fun updateReminder(reminder: Reminder) {
        viewModelScope.launch { repository.updateReminder(reminder) }
    }

    class Factory(private val repository: ReminderRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReminderViewModel(repository) as T
    }
}
