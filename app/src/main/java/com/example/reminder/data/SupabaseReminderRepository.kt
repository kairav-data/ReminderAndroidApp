package com.example.reminder.data

import android.content.Context
import android.widget.Toast
import com.example.reminder.widget.ReminderWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject

class SupabaseReminderRepository(
    private val context: Context
) : ReminderRepository {

    private val SUPABASE_URL = "https://vlvywfzychackpamaasq.supabase.co"
    private val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZsdnl3Znp5Y2hhY2twYW1hYXNxIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODI2OTAwNzYsImV4cCI6MjA5ODI2NjA3Nn0.rtLJGQN6c6roIupZKjg4aDf5G5NpfNi6EZVZVPRx82Q"

    private val client = OkHttpClient()
    private val JSON = "application/json; charset=utf-8".toMediaType()
    private val remindersFlow = MutableStateFlow<List<Reminder>>(emptyList())
    private val coroutineScope = CoroutineScope(Dispatchers.IO)

    private fun getCredentials(): Pair<String, String> {
        val sharedPrefs = context.getSharedPreferences("user_profile", Context.MODE_PRIVATE)
        val userId = sharedPrefs.getString("user_id", "") ?: ""
        val accessToken = sharedPrefs.getString("access_token", "") ?: ""
        return Pair(userId, accessToken)
    }

    private fun executeRequestWithRetry(requestBuilder: (String) -> Request): okhttp3.Response? {
        val (userId, accessToken) = getCredentials()
        if (accessToken.isBlank()) return null

        var request = requestBuilder(accessToken)
        var response = client.newCall(request).execute()

        val responseBodyString = response.body?.string() ?: ""
        var peekedResponse = response.newBuilder()
            .body(responseBodyString.toResponseBody(response.body?.contentType()))
            .build()

        val isExpired = response.code == 401 || 
                       responseBodyString.contains("JWT expired") || 
                       responseBodyString.contains("PGRST303")

        if (isExpired) {
            val refreshed = kotlinx.coroutines.runBlocking {
                SupabaseAuthService.refreshToken(context)
            }
            if (refreshed) {
                val (_, newAccessToken) = getCredentials()
                if (newAccessToken.isNotBlank()) {
                    response.close()
                    request = requestBuilder(newAccessToken)
                    response = client.newCall(request).execute()
                    return response
                }
            } else {
                context.getSharedPreferences("user_profile", Context.MODE_PRIVATE).edit()
                    .remove("user_id")
                    .remove("access_token")
                    .remove("refresh_token")
                    .putBoolean("is_verified", false)
                    .apply()
                
                coroutineScope.launch(Dispatchers.Main) {
                    Toast.makeText(context, "Session expired. Please log in again.", Toast.LENGTH_LONG).show()
                }
            }
        }
        return peekedResponse
    }

    private fun fetchReminders() {
        val (userId, accessToken) = getCredentials()
        if (userId.isBlank() || accessToken.isBlank()) return

        coroutineScope.launch(Dispatchers.IO) {
            val requestBuilder: (String) -> Request = { token ->
                val url = "$SUPABASE_URL/rest/v1/reminders?user_id=eq.$userId&order=is_completed.asc,created_at.desc"
                Request.Builder()
                    .url(url)
                    .header("apikey", ANON_KEY)
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
            }

            try {
                val response = executeRequestWithRetry(requestBuilder)
                if (response != null) {
                    response.use { resp ->
                        val body = resp.body?.string() ?: ""
                        if (resp.isSuccessful) {
                            val jsonArray = JSONArray(body)
                            val list = mutableListOf<Reminder>()
                            val expiredIds = mutableListOf<Long>()
                            val currentTime = System.currentTimeMillis()

                            for (i in 0 until jsonArray.length()) {
                                val obj = jsonArray.getJSONObject(i)
                                val isCompleted = obj.optBoolean("is_completed")
                                val completedAt = if (obj.isNull("completed_at")) null else obj.optLong("completed_at")
                                val deleteAfterDuration = if (obj.isNull("delete_after_duration")) null else obj.optLong("delete_after_duration")
                                val id = obj.optLong("id")

                                if (isCompleted && completedAt != null && deleteAfterDuration != null && completedAt + deleteAfterDuration < currentTime) {
                                    expiredIds.add(id)
                                } else {
                                    val isAlarmEnabled = LocalAlarmPrefs(context).isAlarmEnabled(id)
                                    val isStarred = LocalAlarmPrefs(context).isStarred(id)
                                    val category = LocalAlarmPrefs(context).getCategory(id)
                                    val r = Reminder(
                                        id = id,
                                        title = obj.optString("title"),
                                        description = obj.optString("description"),
                                        dueDateTime = if (obj.isNull("due_date_time")) null else obj.optLong("due_date_time"),
                                        priority = ReminderPriority.valueOf(obj.optString("priority", "MEDIUM")),
                                        isCompleted = isCompleted,
                                        createdAt = obj.optLong("created_at"),
                                        deleteAfterDuration = deleteAfterDuration,
                                        completedAt = completedAt,
                                        isAlarmEnabled = isAlarmEnabled,
                                        isStarred = isStarred,
                                        category = category
                                    )
                                    list.add(r)
                                    if (!r.isCompleted && r.isAlarmEnabled && r.dueDateTime != null) {
                                        ReminderAlarmScheduler(context).schedule(r)
                                    }
                                }
                            }
                            remindersFlow.value = list
                            ReminderWidgetProvider.triggerUpdate(context)

                            if (expiredIds.isNotEmpty()) {
                                coroutineScope.launch {
                                    expiredIds.forEach { id ->
                                        deleteReminderById(id)
                                    }
                                }
                            }
                        } else {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Fetch tasks failed: $body", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Fetch network error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun getReminders(): Flow<List<Reminder>> {
        fetchReminders()
        return remindersFlow
    }

    override suspend fun addReminder(reminder: Reminder): Long = withContext(Dispatchers.IO) {
        val (userId, accessToken) = getCredentials()
        if (userId.isBlank() || accessToken.isBlank()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Error: Missing credentials", Toast.LENGTH_LONG).show()
            }
            return@withContext 0L
        }

        val json = JSONObject().apply {
            put("user_id", userId)
            put("title", reminder.title)
            put("description", reminder.description)
            if (reminder.dueDateTime != null) put("due_date_time", reminder.dueDateTime)
            put("priority", reminder.priority.name)
            put("is_completed", reminder.isCompleted)
            put("created_at", reminder.createdAt)
            if (reminder.deleteAfterDuration != null) put("delete_after_duration", reminder.deleteAfterDuration)
            if (reminder.completedAt != null) put("completed_at", reminder.completedAt)
        }.toString()

        val requestBuilder: (String) -> Request = { token ->
            val url = "$SUPABASE_URL/rest/v1/reminders"
            Request.Builder()
                .url(url)
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .post(json.toRequestBody(JSON))
                .build()
        }

        var returnedId = 0L
        try {
            val response = executeRequestWithRetry(requestBuilder)
            if (response != null) {
                response.use { resp ->
                    val body = resp.body?.string() ?: ""
                    if (resp.isSuccessful) {
                        val respArray = JSONArray(body)
                        if (respArray.length() > 0) {
                            val newId = respArray.getJSONObject(0).optLong("id")
                            if (newId != 0L) {
                                returnedId = newId
                                LocalAlarmPrefs(context).setAlarmEnabled(newId, reminder.isAlarmEnabled)
                                LocalAlarmPrefs(context).setStarred(newId, reminder.isStarred)
                                LocalAlarmPrefs(context).setCategory(newId, reminder.category)
                                if (reminder.isAlarmEnabled && reminder.dueDateTime != null) {
                                    ReminderAlarmScheduler(context).schedule(reminder.copy(id = newId))
                                }
                            }
                        }
                        fetchReminders()
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Add task failed: $body", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Add task network error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        returnedId
    }

    override suspend fun updateReminder(reminder: Reminder): Unit = withContext(Dispatchers.IO) {
        val (userId, accessToken) = getCredentials()
        if (userId.isBlank() || accessToken.isBlank()) return@withContext

        val json = JSONObject().apply {
            put("title", reminder.title)
            put("description", reminder.description)
            if (reminder.dueDateTime != null) put("due_date_time", reminder.dueDateTime) else put("due_date_time", JSONObject.NULL)
            put("priority", reminder.priority.name)
            put("is_completed", reminder.isCompleted)
            if (reminder.deleteAfterDuration != null) put("delete_after_duration", reminder.deleteAfterDuration) else put("delete_after_duration", JSONObject.NULL)
            if (reminder.completedAt != null) put("completed_at", reminder.completedAt) else put("completed_at", JSONObject.NULL)
        }.toString()

        val requestBuilder: (String) -> Request = { token ->
            val url = "$SUPABASE_URL/rest/v1/reminders?id=eq.${reminder.id}"
            Request.Builder()
                .url(url)
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .patch(json.toRequestBody(JSON))
                .build()
        }

        try {
            val response = executeRequestWithRetry(requestBuilder)
            if (response != null) {
                response.use { resp ->
                    val body = resp.body?.string() ?: ""
                    if (resp.isSuccessful) {
                        LocalAlarmPrefs(context).setAlarmEnabled(reminder.id, reminder.isAlarmEnabled)
                        LocalAlarmPrefs(context).setStarred(reminder.id, reminder.isStarred)
                        LocalAlarmPrefs(context).setCategory(reminder.id, reminder.category)
                        ReminderAlarmScheduler(context).schedule(reminder)
                        fetchReminders()
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Update task failed: $body", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Update task network error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override suspend fun deleteReminder(reminder: Reminder) {
        deleteReminderById(reminder.id)
    }

    override suspend fun deleteReminderById(id: Long): Unit = withContext(Dispatchers.IO) {
        val (userId, accessToken) = getCredentials()
        if (userId.isBlank() || accessToken.isBlank()) return@withContext

        val requestBuilder: (String) -> Request = { token ->
            val url = "$SUPABASE_URL/rest/v1/reminders?id=eq.$id"
            Request.Builder()
                .url(url)
                .header("apikey", ANON_KEY)
                .header("Authorization", "Bearer $token")
                .delete()
                .build()
        }

        try {
            val response = executeRequestWithRetry(requestBuilder)
            if (response != null) {
                response.use { resp ->
                    val body = resp.body?.string() ?: ""
                    if (resp.isSuccessful) {
                        LocalAlarmPrefs(context).removeAlarm(id)
                        ReminderAlarmScheduler(context).cancel(id)
                        fetchReminders()
                    } else {
                        withContext(Dispatchers.Main) {
                            Toast.makeText(context, "Delete task failed: $body", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Delete task network error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override suspend fun toggleComplete(reminder: Reminder) {
        val nextCompletedState = !reminder.isCompleted
        val completedTimestamp = if (nextCompletedState) System.currentTimeMillis() else null
        val updatedReminder = reminder.copy(
            isCompleted = nextCompletedState,
            completedAt = completedTimestamp
        )
        updateReminder(updatedReminder)
        if (nextCompletedState) {
            ReminderAlarmScheduler(context).cancel(reminder.id)
        } else {
            ReminderAlarmScheduler(context).schedule(updatedReminder)
        }
    }

    override fun clearData() {
        remindersFlow.value = emptyList()
    }
}

class LocalAlarmPrefs(private val context: Context) {
    private val prefs = context.getSharedPreferences("local_alarms", Context.MODE_PRIVATE)

    fun isAlarmEnabled(reminderId: Long): Boolean {
        return prefs.getBoolean("alarm_$reminderId", false) || prefs.getBoolean(reminderId.toString(), false)
    }

    fun setAlarmEnabled(reminderId: Long, enabled: Boolean) {
        prefs.edit().putBoolean("alarm_$reminderId", enabled).apply()
    }

    fun isStarred(reminderId: Long): Boolean {
        return prefs.getBoolean("star_$reminderId", false)
    }

    fun setStarred(reminderId: Long, starred: Boolean) {
        prefs.edit().putBoolean("star_$reminderId", starred).apply()
    }

    fun getCategory(reminderId: Long): String {
        return prefs.getString("cat_$reminderId", "") ?: ""
    }

    fun setCategory(reminderId: Long, category: String) {
        prefs.edit().putString("cat_$reminderId", category).apply()
    }

    fun removeAlarm(reminderId: Long) {
        prefs.edit()
            .remove("alarm_$reminderId")
            .remove("star_$reminderId")
            .remove("cat_$reminderId")
            .remove(reminderId.toString())
            .apply()
    }
}
