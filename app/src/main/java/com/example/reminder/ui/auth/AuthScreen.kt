package com.example.reminder.ui.auth

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.reminder.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import com.example.reminder.data.ResendEmailService
import com.example.reminder.data.SupabaseAuthService
import kotlinx.coroutines.launch

enum class AuthState { LOGIN, SIGNUP, VERIFY }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }

    var authState by remember {
        mutableStateOf(
            if (sharedPrefs.getString("email", null) == null) AuthState.SIGNUP 
            else if (!sharedPrefs.getBoolean("is_verified", false)) AuthState.VERIFY 
            else AuthState.LOGIN
        )
    }

    // Input States
    var firstName by remember { mutableStateOf("") }
    var lastName  by remember { mutableStateOf("") }
    var dob       by remember { mutableStateOf("") }
    var email     by remember { mutableStateOf("") }
    var password  by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var verificationCode by remember { mutableStateOf("") }

    val calendar = Calendar.getInstance()

    // Date of Birth picker helper
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            dob = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(calendar.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val quote = remember {
        val quotes = listOf(
            "Plan your day, rule your life.",
            "Focus on being productive instead of busy.",
            "Your future is created by what you do today.",
            "The secret of getting ahead is getting started.",
            "Organizing is what you do before you do something."
        )
        quotes.random()
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
                // Render custom app logo
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = "App Logo",
                    modifier = Modifier
                        .size(140.dp)
                )

                Spacer(Modifier.height(8.dp))

            Text(
                text = "Raven",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 0.5.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = when (authState) {
                    AuthState.LOGIN -> "Welcome Back"
                    AuthState.SIGNUP -> "Create Account"
                    AuthState.VERIFY -> "Verify Email"
                },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = when (authState) {
                    AuthState.LOGIN -> "Sign in to access your reminders"
                    AuthState.SIGNUP -> "Enter your details to get started"
                    AuthState.VERIFY -> "Confirm your subscription to launch"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(24.dp))

            if (errorMessage.isNotBlank()) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 12.dp),
                    textAlign = TextAlign.Center
                )
            }

            // ── Form Inputs ──────────────────────────────────────────────────
            if (authState == AuthState.SIGNUP) {
                // First & Last Name row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = { Text("First Name") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )

                    OutlinedTextField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = { Text("Last Name") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                Spacer(Modifier.height(12.dp))

                // DOB Picker field
                OutlinedTextField(
                    value = dob,
                    onValueChange = { },
                    label = { Text("Date of Birth") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { datePickerDialog.show() },
                    enabled = false,
                    readOnly = true,
                    trailingIcon = { Icon(Icons.Default.CalendarToday, null) },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTextColor = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(Modifier.height(12.dp))
            }

            if (authState != AuthState.VERIFY) {
                // Email field
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(Modifier.height(12.dp))

                // Password field
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            } else {
                // Email Verification flow
                val savedEmail = sharedPrefs.getString("email", email) ?: email
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.MailOutline,
                            null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Verification code sent to:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            savedEmail,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = verificationCode,
                            onValueChange = { if (it.length <= 6) verificationCode = it },
                            label = { Text("6-Digit Code") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(10.dp),
                            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Please enter the 6-digit confirmation code sent to your email address.",
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            // ── Primary Action button ────────────────────────────────────────
            Button(
                onClick = {
                    if (isLoading) return@Button
                    errorMessage = ""
                    when (authState) {
                        AuthState.SIGNUP -> {
                            if (firstName.isBlank() || lastName.isBlank() || dob.isBlank() || email.isBlank() || password.isBlank()) {
                                errorMessage = "Please fill in all details."
                                return@Button
                            }
                            
                            isLoading = true
                            coroutineScope.launch {
                                val otp = (100000..999999).random().toString()
                                val result = ResendEmailService.sendOtpEmail(email.trim().lowercase(), otp)
                                isLoading = false
                                result.onSuccess {
                                    // Save temporary details in shared preferences
                                    sharedPrefs.edit()
                                        .putString("temp_first_name", firstName.trim())
                                        .putString("temp_last_name", lastName.trim())
                                        .putString("temp_dob", dob.trim())
                                        .putString("temp_email", email.trim().lowercase())
                                        .putString("temp_password", password)
                                        .putString("pending_otp", otp)
                                        .apply()
                                    authState = AuthState.VERIFY
                                }.onFailure { error ->
                                    errorMessage = error.message ?: "Failed to send verification email."
                                }
                            }
                        }
                        AuthState.LOGIN -> {
                            if (email.isBlank() || password.isBlank()) {
                                errorMessage = "Please enter email and password."
                                return@Button
                            }
                            
                            isLoading = true
                            coroutineScope.launch {
                                val result = SupabaseAuthService.signIn(email.trim().lowercase(), password)
                                isLoading = false
                                when (result) {
                                    is SupabaseAuthService.AuthResult.Success -> {
                                        sharedPrefs.edit()
                                            .putString("user_id", result.userId)
                                            .putString("access_token", result.accessToken)
                                            .putString("refresh_token", result.refreshToken)
                                            .putString("name", result.firstName)
                                            .putString("last_name", result.lastName)
                                            .putString("dob", result.dob)
                                            .putString("email", result.email.ifBlank { email.trim().lowercase() })
                                            .putString("password", password)
                                            .putBoolean("is_verified", true)
                                            .apply()
                                        onAuthSuccess()
                                    }
                                    is SupabaseAuthService.AuthResult.Error -> {
                                        errorMessage = result.message
                                    }
                                }
                            }
                        }
                        AuthState.VERIFY -> {
                            if (verificationCode.isBlank()) {
                                errorMessage = "Please enter the 6-digit verification code."
                                return@Button
                            }
                            val savedOtp = sharedPrefs.getString("pending_otp", "") ?: ""
                            if (verificationCode.trim() == savedOtp) {
                                val tempEmail = sharedPrefs.getString("temp_email", "") ?: ""
                                val tempPassword = sharedPrefs.getString("temp_password", "") ?: ""
                                val tempFirstName = sharedPrefs.getString("temp_first_name", "") ?: ""
                                val tempLastName = sharedPrefs.getString("temp_last_name", "") ?: ""
                                val tempDob = sharedPrefs.getString("temp_dob", "") ?: ""

                                isLoading = true
                                coroutineScope.launch {
                                    val signUpResult = SupabaseAuthService.signUp(
                                        email = tempEmail,
                                        password = tempPassword,
                                        firstName = tempFirstName,
                                        lastName = tempLastName,
                                        dob = tempDob
                                    )
                                    isLoading = false
                                    if (signUpResult is SupabaseAuthService.AuthResult.Success) {
                                        if (signUpResult.accessToken.isBlank()) {
                                            errorMessage = "Account created. Please confirm your email settings: Turn OFF 'Confirm email' in your Supabase Auth dashboard to enable instant launch."
                                            return@launch
                                        }
                                        sharedPrefs.edit()
                                            .putString("user_id", signUpResult.userId)
                                            .putString("access_token", signUpResult.accessToken)
                                            .putString("refresh_token", signUpResult.refreshToken)
                                            .putString("name", tempFirstName)
                                            .putString("last_name", tempLastName)
                                            .putString("dob", tempDob)
                                            .putString("email", tempEmail)
                                            .putString("password", tempPassword)
                                            .putBoolean("is_verified", true)
                                            .remove("pending_otp")
                                            .remove("temp_first_name")
                                            .remove("temp_last_name")
                                            .remove("temp_dob")
                                            .remove("temp_email")
                                            .remove("temp_password")
                                            .apply()
                                        onAuthSuccess()
                                    } else if (signUpResult is SupabaseAuthService.AuthResult.Error) {
                                        errorMessage = signUpResult.message
                                    }
                                }
                            } else {
                                errorMessage = "Invalid verification code. Please try again."
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = when (authState) {
                            AuthState.LOGIN -> "Log In"
                            AuthState.SIGNUP -> "Sign Up"
                            AuthState.VERIFY -> "Verify & Launch"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Dynamic productivity quote box
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Quote",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = quote,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // ── Auth switcher footer ─────────────────────────────────────────
            if (authState != AuthState.VERIFY) {
                TextButton(
                    onClick = {
                        errorMessage = ""
                        authState = if (authState == AuthState.LOGIN) AuthState.SIGNUP else AuthState.LOGIN
                    }
                ) {
                    Text(
                        text = if (authState == AuthState.LOGIN) 
                            "Don't have an account? Sign Up" 
                            else "Already have an account? Log In",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                TextButton(
                    onClick = {
                        // Let user sign up with another email if they want
                        sharedPrefs.edit().clear().apply()
                        authState = AuthState.SIGNUP
                    }
                ) {
                    Text(
                        "Sign Up with a different email",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Custom Path-Based Feather Composable
// ─────────────────────────────────────────────────────────────────────────────
@Composable
fun Feather(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier) {
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(size.width * 0.1f, size.height * 0.9f)
            cubicTo(
                size.width * 0.05f, size.height * 0.6f,
                size.width * 0.3f, size.height * 0.2f,
                size.width * 0.9f, size.height * 0.1f
            )
            cubicTo(
                size.width * 0.8f, size.height * 0.4f,
                size.width * 0.6f, size.height * 0.7f,
                size.width * 0.1f, size.height * 0.9f
            )
        }
        drawPath(path = path, color = color)
        
        drawLine(
            color = color.copy(alpha = 0.8f),
            start = androidx.compose.ui.geometry.Offset(size.width * 0.15f, size.height * 0.85f),
            end = androidx.compose.ui.geometry.Offset(size.width * 0.85f, size.height * 0.15f),
            strokeWidth = 3f
        )
    }
}
