package com.example.reminder.widget

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.example.reminder.R
import com.example.reminder.data.Reminder
import com.example.reminder.data.ReminderDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class ReminderWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return ReminderWidgetFactory(applicationContext)
    }
}

class ReminderWidgetFactory(private val context: Context) : RemoteViewsService.RemoteViewsFactory {

    private var reminders: List<Reminder> = emptyList()

    override fun onCreate() {
        // Initial setup
    }

    override fun onDataSetChanged() {
        // Fetch reminders from Room database synchronously since it runs on a background binder thread
        val db = ReminderDatabase.getInstance(context)
        runBlocking {
            try {
                // Fetch active reminders first, completed last
                reminders = db.reminderDao().getAllReminders().first()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onDestroy() {
        reminders = emptyList()
    }

    override fun getCount(): Int = reminders.size

    override fun getViewAt(position: Int): RemoteViews {
        if (position >= reminders.size) {
            return RemoteViews(context.packageName, R.layout.reminder_widget_item)
        }

        val reminder = reminders[position]
        val views = RemoteViews(context.packageName, R.layout.reminder_widget_item).apply {
            setTextViewText(R.id.widget_item_title, reminder.title)

            // Render priority badge
            setTextViewText(R.id.widget_item_priority, reminder.priority.name)

            if (reminder.description.isNotBlank()) {
                setViewVisibility(R.id.widget_item_desc, android.view.View.VISIBLE)
                setTextViewText(R.id.widget_item_desc, reminder.description)
            } else {
                setViewVisibility(R.id.widget_item_desc, android.view.View.GONE)
            }
        }
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return if (position < reminders.size) reminders[position].id else position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
