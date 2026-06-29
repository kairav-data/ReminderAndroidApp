package com.example.reminder.data

import android.content.Context
import com.example.reminder.widget.ReminderWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

interface DataRepository {
    val data: Flow<List<String>>
}

class DefaultDataRepository : DataRepository {
    override val data: Flow<List<String>> = kotlinx.coroutines.flow.flow { emit(listOf("Android")) }
}

interface ReminderRepository {
    fun getReminders(): Flow<List<Reminder>>
    suspend fun addReminder(reminder: Reminder): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun deleteReminder(reminder: Reminder)
    suspend fun deleteReminderById(id: Long)
    suspend fun toggleComplete(reminder: Reminder)
}

class DefaultReminderRepository(
    private val dao: ReminderDao,
    private val context: Context
) : ReminderRepository {

    override fun getReminders(): Flow<List<Reminder>> {
        // Asynchronously clean up expired reminders on database access
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val allReminders = dao.getAllReminders().first()
                val currentTime = System.currentTimeMillis()
                allReminders.forEach { reminder ->
                    if (reminder.isCompleted && reminder.completedAt != null && reminder.deleteAfterDuration != null) {
                        if (reminder.completedAt + reminder.deleteAfterDuration < currentTime) {
                            dao.deleteReminder(reminder)
                        }
                    }
                }
                // Trigger widget update after cleanup if items were deleted
                ReminderWidgetProvider.triggerUpdate(context)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        return dao.getAllReminders()
    }

    override suspend fun addReminder(reminder: Reminder): Long {
        val id = dao.insertReminder(reminder)
        ReminderWidgetProvider.triggerUpdate(context)
        return id
    }

    override suspend fun updateReminder(reminder: Reminder) {
        dao.updateReminder(reminder)
        ReminderWidgetProvider.triggerUpdate(context)
    }

    override suspend fun deleteReminder(reminder: Reminder) {
        dao.deleteReminder(reminder)
        ReminderWidgetProvider.triggerUpdate(context)
    }

    override suspend fun deleteReminderById(id: Long) {
        dao.deleteReminderById(id)
        ReminderWidgetProvider.triggerUpdate(context)
    }

    override suspend fun toggleComplete(reminder: Reminder) {
        val nextCompletedState = !reminder.isCompleted
        val completedTimestamp = if (nextCompletedState) System.currentTimeMillis() else null
        dao.updateReminder(
            reminder.copy(
                isCompleted = nextCompletedState,
                completedAt = completedTimestamp
            )
        )
        ReminderWidgetProvider.triggerUpdate(context)
    }
}
