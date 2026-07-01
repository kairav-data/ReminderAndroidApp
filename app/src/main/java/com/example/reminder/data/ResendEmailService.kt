package com.example.reminder.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

object ResendEmailService {
    private const val RESEND_API_URL = "https://api.resend.com/emails"
    private const val API_KEY = "re_XwEDHuFE_BijwwhLpUuan3Miu1myHkiSk"

    private val client = OkHttpClient()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    suspend fun sendOtpEmail(toEmail: String, otp: String): Result<Unit> = withContext(Dispatchers.IO) {
        val jsonPayload = JSONObject().apply {
            put("from", "noreply@onboarding.cleanflow.one")
            put("to", toEmail)
            put("subject", "Verify your Reminder App Account")
            put("html", """
                <div style="font-family: Arial, sans-serif; padding: 30px; max-width: 600px; margin: auto; border: 1px solid #e5e5e5; border-radius: 16px; background-color: #ffffff;">
                    <h2 style="color: #111111; font-size: 24px; font-weight: bold; margin-bottom: 24px;">Welcome to Reminder App!</h2>
                    <p style="color: #666666; font-size: 16px; line-height: 1.5; margin-bottom: 24px;">
                        To complete your sign-up, please enter the following 6-digit verification code in the app:
                    </p>
                    <div style="background-color: #f5f5f5; border-radius: 12px; padding: 20px; text-align: center; margin-bottom: 24px;">
                        <span style="font-size: 36px; font-weight: bold; letter-spacing: 6px; color: #000000; font-family: monospace;">$otp</span>
                    </div>
                    <p style="color: #a0a0a0; font-size: 14px; margin-top: 32px;">
                        If you didn't request this code, you can safely ignore this email.
                    </p>
                </div>
            """.trimIndent())
        }.toString()

        val request = Request.Builder()
            .url(RESEND_API_URL)
            .header("Authorization", "Bearer $API_KEY")
            .header("Content-Type", "application/json")
            .post(jsonPayload.toRequestBody(JSON))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    val errorObj = try { JSONObject(body) } catch (e: Exception) { null }
                    val errorMsg = errorObj?.optString("message", "Failed to send email. Code: ${response.code}")
                        ?: "Failed to send email. Code: ${response.code}"
                    Result.failure(Exception(errorMsg))
                }
            }
        } catch (e: IOException) {
            Result.failure(Exception(e.message ?: "Network error occurred"))
        }
    }
}
