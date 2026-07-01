package com.example.reminder.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.reminder.MainActivity
import com.example.reminder.R
import com.example.reminder.ui.alarm.AlarmAlertActivity
import com.example.reminder.data.DefaultReminderRepository
import com.example.reminder.data.ReminderAlarmScheduler
import com.example.reminder.data.ReminderDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val CHANNEL_ID = "reminder_alarm_channel_v3"
        const val ACTION_ALARM_DISMISS = "com.example.reminder.action.ALARM_DISMISS"
        const val ACTION_ALARM_TRIGGER = "com.example.reminder.action.ALARM_TRIGGER"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val reminderId = intent.getLongExtra("reminder_id", -1L)
        val title = intent.getStringExtra("reminder_title") ?: "Reminder"
        val desc = intent.getStringExtra("reminder_desc") ?: ""

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (action == ACTION_ALARM_DISMISS) {
            notificationManager.cancel(reminderId.toInt())
            return
        }

        if (action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            val repository = DefaultReminderRepository(
                ReminderDatabase.getInstance(context).reminderDao(),
                context.applicationContext
            )
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    repository.getReminders().first().forEach { reminder ->
                        if (!reminder.isCompleted && reminder.isAlarmEnabled && reminder.dueDateTime != null) {
                            ReminderAlarmScheduler(context).schedule(reminder)
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        if (action == ACTION_ALARM_TRIGGER && reminderId != -1L) {
            createNotificationChannel(context, notificationManager)

            // Intent to launch AlarmAlertActivity when clicking the notification
            val clickIntent = Intent(context, AlarmAlertActivity::class.java).apply {
                putExtra("reminder_id", reminderId)
                putExtra("reminder_title", title)
                putExtra("reminder_desc", desc)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val clickPendingIntent = PendingIntent.getActivity(
                context,
                reminderId.toInt(),
                clickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Intent to dismiss the alarm
            val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
                this.action = ACTION_ALARM_DISMISS
                putExtra("reminder_id", reminderId)
            }
            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                reminderId.toInt(),
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle("Alarm: $title")
                .setContentText(desc.ifBlank { "Task due time reached!" })
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setOngoing(true)
                .setContentIntent(clickPendingIntent)
                .setFullScreenIntent(clickPendingIntent, true)
                .setSound(alarmSound)
                .addAction(
                    android.R.drawable.ic_menu_close_clear_cancel,
                    "Dismiss",
                    dismissPendingIntent
                )

            val notification = builder.build()
            notification.flags = notification.flags or android.app.Notification.FLAG_INSISTENT

            notificationManager.notify(reminderId.toInt(), notification)
        }
    }

    private fun createNotificationChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existingChannel = manager.getNotificationChannel(CHANNEL_ID)
            if (existingChannel == null) {
                val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Task Alarms",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Channel for ringing reminder task alarms"
                    enableLights(true)
                    enableVibration(true)
                    setSound(
                        alarmSound,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
