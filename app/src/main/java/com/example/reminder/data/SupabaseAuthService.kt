package com.example.reminder.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

object SupabaseAuthService {
    private const val SUPABASE_URL = "https://vlvywfzychackpamaasq.supabase.co"
    private const val ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InZsdnl3Znp5Y2hhY2twYW1hYXNxIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODI2OTAwNzYsImV4cCI6MjA5ODI2NjA3Nn0.rtLJGQN6c6roIupZKjg4aDf5G5NpfNi6EZVZVPRx82Q"

    private val client = OkHttpClient()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    sealed class AuthResult {
        data class Success(
            val userId: String,
            val accessToken: String,
            val refreshToken: String,
            val firstName: String = "",
            val lastName: String = "",
            val dob: String = "",
            val email: String = ""
        ) : AuthResult()
        data class Error(val message: String) : AuthResult()
    }

    suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        dob: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val url = "$SUPABASE_URL/auth/v1/signup"
        
        val metadata = JSONObject().apply {
            put("first_name", firstName)
            put("last_name", lastName)
            put("dob", dob)
        }
        
        val json = JSONObject().apply {
            put("email", email)
            put("password", password)
            put("data", metadata)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("apikey", ANON_KEY)
            .header("Content-Type", "application/json")
            .post(json.toRequestBody(JSON))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val jsonObj = JSONObject(body)
                    val accessToken = jsonObj.optString("access_token")
                    val refreshToken = jsonObj.optString("refresh_token")
                    val userObj = jsonObj.optJSONObject("user")
                    val userId = userObj?.optString("id") ?: ""
                    AuthResult.Success(userId, accessToken, refreshToken)
                } else {
                    val errorMsg = parseErrorMessage(body)
                    AuthResult.Error(errorMsg)
                }
            }
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Network error occurred")
        }
    }

    suspend fun createProfile(
        context: Context,
        userId: String,
        accessToken: String,
        firstName: String,
        lastName: String,
        dob: String,
        email: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val url = "$SUPABASE_URL/rest/v1/profiles"
        val json = JSONObject().apply {
            put("id", userId)
            put("first_name", firstName)
            put("last_name", lastName)
            put("dob", dob)
            put("email", email)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("apikey", ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Content-Type", "application/json")
            .post(json.toRequestBody(JSON))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    Pair(true, "")
                } else {
                    android.util.Log.e("SupabaseAuth", "Profile creation failed. Code: ${response.code}, Body: $body")
                    Pair(false, parseErrorMessage(body))
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SupabaseAuth", "Profile creation exception", e)
            Pair(false, e.message ?: "Network error occurred")
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        val url = "$SUPABASE_URL/auth/v1/token?grant_type=password"
        val json = JSONObject().apply {
            put("email", email)
            put("password", password)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("apikey", ANON_KEY)
            .header("Content-Type", "application/json")
            .post(json.toRequestBody(JSON))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val jsonObj = JSONObject(body)
                    val accessToken = jsonObj.optString("access_token")
                    val refreshToken = jsonObj.optString("refresh_token")
                    val userObj = jsonObj.optJSONObject("user")
                    val userId = userObj?.optString("id") ?: ""

                    // Query profiles to check if profile exists
                    val profileUrl = "$SUPABASE_URL/rest/v1/profiles?id=eq.$userId"
                    val profileRequest = Request.Builder()
                        .url(profileUrl)
                        .header("apikey", ANON_KEY)
                        .header("Authorization", "Bearer $accessToken")
                        .get()
                        .build()

                    client.newCall(profileRequest).execute().use { profResponse ->
                        val profBody = profResponse.body?.string() ?: ""
                        if (profResponse.isSuccessful) {
                            val array = org.json.JSONArray(profBody)
                            if (array.length() == 0) {
                                AuthResult.Error("No profile found. Please register a new account.")
                            } else {
                                val profObj = array.getJSONObject(0)
                                val firstName = profObj.optString("first_name", "")
                                val lastName = profObj.optString("last_name", "")
                                val dob = profObj.optString("dob", "")
                                val emailVal = profObj.optString("email", "")
                                AuthResult.Success(userId, accessToken, refreshToken, firstName, lastName, dob, emailVal)
                            }
                        } else {
                            val errorMsg = parseErrorMessage(profBody)
                            AuthResult.Error("Profile check failed: $errorMsg")
                        }
                    }
                } else {
                    val errorMsg = parseErrorMessage(body)
                    AuthResult.Error(errorMsg)
                }
            }
        } catch (e: Exception) {
            AuthResult.Error(e.message ?: "Network error occurred")
        }
    }

    suspend fun refreshToken(context: Context): Boolean = withContext(Dispatchers.IO) {
        val sharedPrefs = context.getSharedPreferences("user_profile", Context.MODE_PRIVATE)
        val refreshToken = sharedPrefs.getString("refresh_token", "") ?: ""
        if (refreshToken.isBlank()) return@withContext false

        val url = "$SUPABASE_URL/auth/v1/token?grant_type=refresh_token"
        val json = JSONObject().apply {
            put("refresh_token", refreshToken)
        }.toString()

        val request = Request.Builder()
            .url(url)
            .header("apikey", ANON_KEY)
            .header("Content-Type", "application/json")
            .post(json.toRequestBody(JSON))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    val jsonObj = JSONObject(body)
                    val newAccessToken = jsonObj.optString("access_token")
                    val newRefreshToken = jsonObj.optString("refresh_token")
                    val userObj = jsonObj.optJSONObject("user")
                    val userId = userObj?.optString("id") ?: ""

                    sharedPrefs.edit()
                        .putString("user_id", userId)
                        .putString("access_token", newAccessToken)
                        .putString("refresh_token", newRefreshToken)
                        .apply()
                    true
                } else {
                    android.util.Log.e("SupabaseAuth", "Refresh token failed. Code: ${response.code}, Body: $body")
                    false
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SupabaseAuth", "Refresh token exception", e)
            false
        }
    }

    private fun parseErrorMessage(jsonBody: String): String {
        if (jsonBody.isBlank()) return "Empty response from server"
        return try {
            val json = JSONObject(jsonBody)
            when {
                json.has("message") -> json.optString("message")
                json.has("error_description") -> json.optString("error_description")
                json.has("error") -> json.optString("error")
                else -> jsonBody
            }
        } catch (e: Exception) {
            jsonBody
        }
    }
}
