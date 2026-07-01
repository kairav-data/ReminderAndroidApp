package com.example.reminder

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.reminder.data.SupabaseReminderRepository
import com.example.reminder.theme.ReminderTheme
import com.example.reminder.ui.auth.AuthScreen
import com.example.reminder.ui.main.ReminderScreen
import com.example.reminder.ui.main.ReminderViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ReminderViewModel by viewModels {
        ReminderViewModel.Factory(SupabaseReminderRepository(applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val sharedPrefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }

            var isVerified by remember { 
                mutableStateOf(
                    sharedPrefs.getBoolean("is_verified", false) && 
                    sharedPrefs.getString("email", null) != null &&
                    !sharedPrefs.getString("user_id", "").isNullOrBlank() &&
                    !sharedPrefs.getString("access_token", "").isNullOrBlank()
                ) 
            }
            var isDarkTheme by remember { 
                mutableStateOf(sharedPrefs.getBoolean("dark_theme", false)) 
            }
            var themeName by remember {
                mutableStateOf(sharedPrefs.getString("app_theme", "Mono") ?: "Mono")
            }

            ReminderTheme(darkTheme = isDarkTheme, themeName = themeName) {
                if (!isVerified) {
                    AuthScreen(
                        onAuthSuccess = { 
                            viewModel.refresh()
                            isVerified = true 
                            // Ensure the UI recomposes with the saved theme state
                            isDarkTheme = sharedPrefs.getBoolean("dark_theme", false)
                            themeName = sharedPrefs.getString("app_theme", "Mono") ?: "Mono"
                        }
                    )
                } else {
                    ReminderScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onThemeToggle = { isDarkTheme = it },
                        themeName = themeName,
                        onThemeSelect = { themeName = it },
                        onLogout = {
                            viewModel.clearData()
                            sharedPrefs.edit()
                                .remove("user_id")
                                .remove("access_token")
                                .remove("refresh_token")
                                .remove("pending_otp")
                                .remove("temp_first_name")
                                .remove("temp_last_name")
                                .remove("temp_dob")
                                .remove("temp_email")
                                .remove("temp_password")
                                .putBoolean("is_verified", false)
                                .apply()
                            isVerified = false
                        }
                    )
                }
            }
        }
    }

}
