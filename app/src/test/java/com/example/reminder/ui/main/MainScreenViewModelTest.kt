package com.example.reminder.ui.main

import com.example.reminder.data.Reminder
import com.example.reminder.data.ReminderPriority
import com.example.reminder.data.ReminderRepository
import junit.framework.TestCase.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
    @Test
    fun uiState_initiallyLoading() = runTest {
        val fakeRepo = FakeReminderRepository()
        val viewModel = ReminderViewModel(fakeRepo)
        assertEquals(ReminderUiState.Loading, viewModel.uiState.first())
    }

    @Test
    fun addReminder_withAlarmEnabled_savesCorrectly() = runTest {
        val fakeRepo = FakeReminderRepository()
        val viewModel = ReminderViewModel(fakeRepo)
        viewModel.addReminder(
            title = "Test task",
            description = "With alarm",
            dueDateTime = 123456789L,
            priority = ReminderPriority.HIGH,
            isAlarmEnabled = true
        )
        val savedList = fakeRepo.getReminders().first()
        assertEquals(1, savedList.size)
        assertEquals(true, savedList[0].isAlarmEnabled)
        assertEquals("Test task", savedList[0].title)
        assertEquals(123456789L, savedList[0].dueDateTime)
        assertEquals(ReminderPriority.HIGH, savedList[0].priority)
    }
}

private class FakeReminderRepository : ReminderRepository {
    private val reminders = mutableListOf<Reminder>()
    
    override fun getReminders(): Flow<List<Reminder>> = flow { emit(reminders) }
    
    override suspend fun addReminder(reminder: Reminder): Long {
        reminders.add(reminder)
        return reminder.id
    }
    
    override suspend fun updateReminder(reminder: Reminder) {
        val index = reminders.indexOfFirst { it.id == reminder.id }
        if (index != -1) {
            reminders[index] = reminder
        }
    }
    
    override suspend fun deleteReminder(reminder: Reminder) {
        reminders.remove(reminder)
    }
    
    override suspend fun deleteReminderById(id: Long) {
        reminders.removeAll { it.id == id }
    }
    
    override suspend fun toggleComplete(reminder: Reminder) {
        val index = reminders.indexOfFirst { it.id == reminder.id }
        if (index != -1) {
            reminders[index] = reminder.copy(isCompleted = !reminder.isCompleted)
        }
    }
    
    override fun clearData() {
        reminders.clear()
    }
}
