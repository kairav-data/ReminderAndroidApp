package com.example.reminder.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReminderPriority { LOW, MEDIUM, HIGH }

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val dueDateTime: Long? = null,
    val priority: ReminderPriority = ReminderPriority.MEDIUM,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    
    // New fields for retention / auto-cleanup period
    val deleteAfterDuration: Long? = null, // Milliseconds duration to keep after completion. null = Keep forever
    val completedAt: Long? = null          // Epoch millis timestamp when marked completed
)
