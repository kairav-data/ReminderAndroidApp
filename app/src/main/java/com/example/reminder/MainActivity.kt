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
import com.example.reminder.data.DefaultReminderRepository
import com.example.reminder.data.ReminderDatabase
import com.example.reminder.theme.ReminderTheme
import com.example.reminder.ui.auth.AuthScreen
import com.example.reminder.ui.main.ReminderScreen
import com.example.reminder.ui.main.ReminderViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ReminderViewModel by viewModels {
        val db = ReminderDatabase.getInstance(applicationContext)
        ReminderViewModel.Factory(DefaultReminderRepository(db.reminderDao(), applicationContext))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val sharedPrefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }

            var isVerified by remember { 
                mutableStateOf(sharedPrefs.getBoolean("is_verified", false) && sharedPrefs.getString("email", null) != null) 
            }
            var isDarkTheme by remember { 
                mutableStateOf(sharedPrefs.getBoolean("dark_theme", false)) 
            }

            ReminderTheme(darkTheme = isDarkTheme) {
                if (!isVerified) {
                    AuthScreen(
                        onAuthSuccess = { 
                            isVerified = true 
                            // Ensure the UI recomposes with the saved theme state
                            isDarkTheme = sharedPrefs.getBoolean("dark_theme", false)
                        }
                    )
                } else {
                    ReminderScreen(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onThemeToggle = { isDarkTheme = it },
                        onLogout = {
                            sharedPrefs.edit().clear().apply()
                            isVerified = false
                        }
                    )
                }
            }
        }
    }
}
