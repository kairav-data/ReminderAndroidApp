package com.example.reminder.ui.main

import android.content.Context
import android.os.Build
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reminder.data.Reminder
import com.example.reminder.data.ReminderPriority
import com.example.reminder.theme.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

// Helper to save image to internal files directory
private fun saveImageToInternalStorage(context: Context, uri: Uri): String? {
    return try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val file = File(context.filesDir, "profile_pic.jpg")
        val outputStream = FileOutputStream(file)
        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

// Helper to decode saved profile image to bitmap
private fun loadProfileBitmap(path: String): ImageBitmap? {
    return try {
        val bitmap = BitmapFactory.decodeFile(path)
        bitmap?.asImageBitmap()
    } catch (e: Exception) {
        null
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Main Screen
// ─────────────────────────────────────────────────────────────────────────────

// Helper Composable for Category header matching Snapshot 3
@Composable
private fun CategoryHeader(categoryName: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Text(
            text = "•",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = Color.Black
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = categoryName.ifBlank { "Uncategorized" }.uppercase(),
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            ),
            color = Color.Black
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = Color(0xFFF1F3F5),
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.Gray
                )
            }
        }
    }
}

// Helper Composable for Theme Preview Card matching Snapshot 2
@Composable
private fun ThemePreviewCard(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(width = 62.dp, height = 62.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when (name) {
                        "Midnight" -> Color(0xFF0F0B1E)
                        "Forest" -> Color(0xFFF4F6F4)
                        "Rose" -> Color(0xFFFFF5F5)
                        "Ocean" -> Color(0xFFF0F4F8)
                        else -> Color.White // Mono
                    }
                )
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) Color.Black else Color.LightGray.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .background(Color.Black, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
                
                // Color accent bar preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            when (name) {
                                "Midnight" -> Color(0xFF8B5CF6)
                                "Forest" -> Color(0xFF2E7D32)
                                "Rose" -> Color(0xFFD81B60)
                                "Ocean" -> Color(0xFF1976D2)
                                else -> Color.Black
                            }
                        )
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            ),
            color = if (isSelected) Color.Black else Color.Gray
        )
    }
}

// Bottom Navigation Bar matching Snapshot 1, 2, 3
@Composable
private fun BottomNavigationBar(
    currentTab: String,
    onTabSelected: (String) -> Unit
) {
    Surface(
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                Triple("Home", Icons.Outlined.Home, Icons.Filled.Home),
                Triple("Tasks", Icons.Outlined.PlaylistAddCheck, Icons.Filled.PlaylistAddCheck),
                Triple("Settings", Icons.Outlined.Settings, Icons.Filled.Settings)
            )
            tabs.forEach { (tabName, outlineIcon, filledIcon) ->
                val isSelected = currentTab == tabName
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable { onTabSelected(tabName) }
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = if (isSelected) filledIcon else outlineIcon,
                        contentDescription = tabName,
                        tint = if (isSelected) Color.Black else Color.Gray,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tabName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp
                        ),
                        color = if (isSelected) Color.Black else Color.Gray
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    viewModel: ReminderViewModel,
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    themeName: String,
    onThemeSelect: (String) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var reminderToEdit by remember { mutableStateOf<Reminder?>(null) }
    var activeFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var reminderToShowDetails by remember { mutableStateOf<Reminder?>(null) }

    val context = LocalContext.current

    // Request notification permission for Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val permissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = { }
        )
        LaunchedEffect(Unit) {
            val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!hasPermission) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val sharedPrefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }
    
    var userName by remember { mutableStateOf(sharedPrefs.getString("name", "") ?: "") }
    var userLastName by remember { mutableStateOf(sharedPrefs.getString("last_name", "") ?: "") }
    var profilePicPath by remember { mutableStateOf(sharedPrefs.getString("profile_pic_path", "") ?: "") }

    // Persistent settings
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    val currentTab = when (pagerState.currentPage) {
        0 -> "Home"
        1 -> "Tasks"
        2 -> "Settings"
        else -> "Home"
    }

    var sortBy by remember { mutableStateOf(sharedPrefs.getString("sort_by", "Date") ?: "Date") }
    var pushNotificationsEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("push_notifications", true)) }
    var dailyReminderEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("daily_reminder", true)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                when (page) {
                    0 -> {
                        // ── Home Tab Screen ──────────────────────────────────
                        Column(modifier = Modifier.fillMaxSize()) {
                            AppHeader(
                                firstName = userName,
                                lastName = userLastName,
                                profilePicPath = profilePicPath,
                                onProfileClick = { showProfileSheet = true }
                            )

                            when (uiState) {
                                is ReminderUiState.Loading -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                is ReminderUiState.Error -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            "Something went wrong 😕",
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                                is ReminderUiState.Success -> {
                                    val reminders = (uiState as ReminderUiState.Success).reminders

                                    // Stats computations
                                    val activeCount = reminders.count { !it.isCompleted }
                                    val doneCount = reminders.count { it.isCompleted }
                                    val starredCount = reminders.count { !it.isCompleted && it.isStarred }

                                    val todayStart = Calendar.getInstance().apply {
                                        set(Calendar.HOUR_OF_DAY, 0)
                                        set(Calendar.MINUTE, 0)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }.timeInMillis
                                    val todayEnd = todayStart + 24 * 60 * 60 * 1000L
                                    val todayCount = reminders.count { !it.isCompleted && it.dueDateTime != null && it.dueDateTime in todayStart until todayEnd }

                                    Column(modifier = Modifier.fillMaxSize()) {
                                        // Stat Cards Grid/Row
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            StatCard(value = activeCount, label = "Active", modifier = Modifier.weight(1f), active = activeFilter == "All") {
                                                activeFilter = "All"
                                            }
                                            StatCard(value = todayCount, label = "Today", modifier = Modifier.weight(1f), active = activeFilter == "Today") {
                                                activeFilter = "Today"
                                            }
                                            StatCard(value = starredCount, label = "Starred", modifier = Modifier.weight(1f), active = activeFilter == "Starred") {
                                                activeFilter = "Starred"
                                            }
                                            StatCard(value = doneCount, label = "Done", modifier = Modifier.weight(1f), active = activeFilter == "Done") {
                                                activeFilter = "Done"
                                            }
                                        }

                                        // Search Bar
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("Search tasks...", style = MaterialTheme.typography.bodyMedium, color = Color.Gray) },
                                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 6.dp),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color(0xFFF1F3F5),
                                                unfocusedContainerColor = Color(0xFFF1F3F5),
                                                focusedBorderColor = Color.Transparent,
                                                unfocusedBorderColor = Color.Transparent,
                                                focusedTextColor = Color.Black,
                                                unfocusedTextColor = Color.Black
                                            ),
                                            shape = RoundedCornerShape(14.dp)
                                        )

                                        // Filter Chips Row (occupies full width evenly)
                                        val filters = listOf("All", "Today", "Upcoming", "Starred", "Done")
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            filters.forEach { filter ->
                                                val isSelected = activeFilter == filter
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(20.dp))
                                                        .background(if (isSelected) Color.Black else Color.Transparent)
                                                        .border(
                                                            1.dp, 
                                                            if (isSelected) Color.Black else Color.LightGray.copy(alpha = 0.5f), 
                                                            RoundedCornerShape(20.dp)
                                                        )
                                                        .clickable { activeFilter = filter }
                                                        .padding(vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = filter,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 11.sp
                                                        ),
                                                        color = if (isSelected) Color.White else Color.Gray,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Filtered Reminders List
                                        val filteredReminders = reminders.filter { reminder ->
                                            val matchesSearch = reminder.title.contains(searchQuery, ignoreCase = true) ||
                                                    reminder.description.contains(searchQuery, ignoreCase = true)
                                            val matchesFilter = when (activeFilter) {
                                                "All" -> true
                                                "Today" -> reminder.dueDateTime != null && reminder.dueDateTime in todayStart until todayEnd
                                                "Upcoming" -> reminder.dueDateTime != null && reminder.dueDateTime >= todayEnd
                                                "Starred" -> reminder.isStarred
                                                "Done" -> reminder.isCompleted
                                                else -> true
                                            }
                                            matchesSearch && matchesFilter
                                        }

                                        // Dynamic sorting
                                        val sortedReminders = remember(filteredReminders, sortBy) {
                                            when (sortBy) {
                                                "Priority" -> filteredReminders.sortedWith(
                                                    compareBy<Reminder> { it.isCompleted }
                                                        .thenByDescending { it.priority.ordinal }
                                                        .thenByDescending { it.createdAt }
                                                )
                                                "Name" -> filteredReminders.sortedWith(
                                                    compareBy<Reminder> { it.isCompleted }
                                                        .thenBy { it.title.lowercase() }
                                                )
                                                else -> filteredReminders.sortedWith( // "Date"
                                                    compareBy<Reminder> { it.isCompleted }
                                                        .thenBy { it.dueDateTime ?: Long.MAX_VALUE }
                                                        .thenByDescending { it.createdAt }
                                                )
                                            }
                                        }

                                        if (sortedReminders.isEmpty()) {
                                            EmptyState()
                                        } else {
                                            ReminderList(
                                                reminders = sortedReminders,
                                                onDelete = viewModel::deleteReminder,
                                                onToggle = viewModel::toggleComplete,
                                                onEdit = { reminder ->
                                                    reminderToEdit = reminder
                                                    showSheet = true
                                                },
                                                onStarredToggle = { reminder ->
                                                    viewModel.updateReminder(reminder.copy(isStarred = !reminder.isStarred))
                                                },
                                                onCardClick = { reminder ->
                                                    reminderToShowDetails = reminder
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        // ── Tasks By Category Tab Screen ─────────────────────
                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 56.dp, bottom = 12.dp)
                            ) {
                                Text(
                                    text = "ACTIVE TASKS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.Gray
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "By Category",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 32.sp
                                    ),
                                    color = Color.Black
                                )
                            }

                            when (uiState) {
                                is ReminderUiState.Loading -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                is ReminderUiState.Error -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            "Something went wrong 😕",
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                                is ReminderUiState.Success -> {
                                    val reminders = (uiState as ReminderUiState.Success).reminders
                                    val activeReminders = reminders.filter { !it.isCompleted }

                                    if (activeReminders.isEmpty()) {
                                        EmptyState()
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 100.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val grouped = activeReminders.groupBy { it.category.trim() }
                                            grouped.forEach { (category, tasks) ->
                                                val sortedTasks = when (sortBy) {
                                                    "Priority" -> tasks.sortedWith(
                                                        compareByDescending<Reminder> { it.priority.ordinal }
                                                            .thenByDescending { it.createdAt }
                                                    )
                                                    "Name" -> tasks.sortedBy { it.title.lowercase() }
                                                    else -> tasks.sortedWith(
                                                        compareBy<Reminder> { it.dueDateTime ?: Long.MAX_VALUE }
                                                            .thenByDescending { it.createdAt }
                                                    )
                                                }

                                                item {
                                                    CategoryHeader(categoryName = category, count = sortedTasks.size)
                                                }

                                                items(sortedTasks, key = { it.id }) { reminder ->
                                                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                                                        SwipeableReminderCard(
                                                            reminder = reminder,
                                                            onDelete = { viewModel.deleteReminder(reminder) },
                                                            onToggle = { viewModel.toggleComplete(reminder) },
                                                            onEdit = { reminderToEdit = reminder; showSheet = true },
                                                            onStarredToggle = { viewModel.updateReminder(reminder.copy(isStarred = !reminder.isStarred)) },
                                                            onCardClick = { reminderToShowDetails = reminder }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        // ── Settings Screen Tab Content ──────────────────────
                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(top = 56.dp, bottom = 12.dp)
                            ) {
                                Text(
                                    text = "PREFERENCES",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.Gray
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 32.sp
                                    ),
                                    color = Color.Black
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                // User Profile Card
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.Black,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 8.dp)
                                        .clickable { showProfileSheet = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Start
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF222222))
                                                .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val bitmap = remember(profilePicPath) {
                                                if (profilePicPath.isNotBlank()) loadProfileBitmap(profilePicPath) else null
                                            }
                                            if (bitmap != null) {
                                                Image(
                                                    bitmap = bitmap,
                                                    contentDescription = "Profile image",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                val initial = (userName.take(1) + userLastName.take(1)).uppercase()
                                                Text(
                                                    text = if (initial.isNotBlank()) initial else "?",
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(16.dp))
                                        Column {
                                            Text(
                                                text = if (userName.isNotBlank() || userLastName.isNotBlank()) "$userName $userLastName" else "Alex Johnson",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            val emailText = sharedPrefs.getString("email", "alex@example.com") ?: "alex@example.com"
                                            Text(
                                                text = emailText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = Color.Gray
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                // APP THEME Section
                                Text(
                                    text = "APP THEME",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.Gray,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("Mono", "Midnight", "Forest", "Rose", "Ocean").forEach { themeOption ->
                                        ThemePreviewCard(
                                            name = themeOption,
                                            isSelected = themeName == themeOption,
                                            onClick = {
                                                sharedPrefs.edit().putString("app_theme", themeOption).apply()
                                                onThemeSelect(themeOption)
                                            }
                                        )
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                // SORT BY Section
                                Text(
                                    text = "SORT BY",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.Gray,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        listOf("Date", "Priority", "Name").forEach { option ->
                                            val isSelected = sortBy == option
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (isSelected) Color.Black else Color(0xFFF1F3F5))
                                                    .clickable { 
                                                        sortBy = option
                                                        sharedPrefs.edit().putString("sort_by", option).apply()
                                                    }
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) Color.White else Color.Gray
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(16.dp))

                                // NOTIFICATIONS Section
                                Text(
                                    text = "NOTIFICATIONS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = Color.Gray,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 6.dp)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Push notifications",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = Color.Black
                                            )
                                            Switch(
                                                checked = pushNotificationsEnabled,
                                                onCheckedChange = { newValue ->
                                                    pushNotificationsEnabled = newValue
                                                    sharedPrefs.edit().putBoolean("push_notifications", newValue).apply()
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = Color.Black
                                                )
                                            )
                                        }

                                        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp)

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Daily reminder",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = Color.Black
                                            )
                                            Switch(
                                                checked = dailyReminderEnabled,
                                                onCheckedChange = { newValue ->
                                                    dailyReminderEnabled = newValue
                                                    sharedPrefs.edit().putBoolean("daily_reminder", newValue).apply()
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = Color.White,
                                                    checkedTrackColor = Color.Black
                                                )
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(32.dp))
                                Text(
                                    text = "Tasky · v1.0.0",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.LightGray,
                                    modifier = Modifier.align(Alignment.CenterHorizontally)
                                )
                                Spacer(Modifier.height(100.dp))
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Bar
            BottomNavigationBar(
                currentTab = currentTab,
                onTabSelected = { selectedTab ->
                    val targetPage = when (selectedTab) {
                        "Home" -> 0
                        "Tasks" -> 1
                        "Settings" -> 2
                        else -> 0
                    }
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(targetPage)
                    }
                }
            )
        }

        // Add Reminder FAB - only visible on Home and Tasks tabs
        if (currentTab == "Home" || currentTab == "Tasks") {
            FloatingActionButton(
                onClick = {
                    reminderToEdit = null
                    showSheet = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 110.dp, end = 24.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
                containerColor = Color.Black,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(4.dp, 6.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Reminder", modifier = Modifier.size(28.dp))
            }
        }

        // ── Add/Edit Reminder Bottom Sheet ───────────────────────────────────
        if (showSheet) {
            AddReminderSheet(
                reminder = reminderToEdit,
                onDismiss = {
                    showSheet = false
                    reminderToEdit = null
                },
                onSave = { title, desc, priority, dueDateTime, deleteAfterDuration, isAlarmEnabled, isStarred, category ->
                    if (reminderToEdit == null) {
                        viewModel.addReminder(title, desc, dueDateTime, priority, deleteAfterDuration, isAlarmEnabled, isStarred, category)
                    } else {
                        viewModel.updateReminder(
                            reminderToEdit!!.copy(
                                title = title,
                                description = desc,
                                priority = priority,
                                dueDateTime = dueDateTime,
                                deleteAfterDuration = deleteAfterDuration,
                                isAlarmEnabled = isAlarmEnabled,
                                isStarred = isStarred,
                                category = category
                            )
                        )
                    }
                    showSheet = false
                    reminderToEdit = null
                }
            )
        }

        // User Profile Sheet Dialog
        if (showProfileSheet) {
            UserProfileSheet(
                isDarkTheme = isDarkTheme,
                onThemeToggle = onThemeToggle,
                onDismiss = { showProfileSheet = false },
                onSave = { name, lastName, picPath ->
                    userName = name
                    userLastName = lastName
                    profilePicPath = picPath
                    showProfileSheet = false
                },
                onLogout = {
                    showProfileSheet = false
                    onLogout()
                }
            )
        }

        // ── Full Screen Task Details Dialog ──────────────────────────────────
        reminderToShowDetails?.let { reminder ->
            FullScreenTaskDetailsDialog(
                reminder = reminder,
                onDismiss = { reminderToShowDetails = null }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Header (Redesigned with Profile Photo in top right)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AppHeader(
    firstName: String,
    lastName: String,
    profilePicPath: String,
    onProfileClick: () -> Unit
) {
    val today = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()).uppercase()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 56.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = today,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.5.sp
                ),
                color = Color.Gray
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "My Tasks",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 32.sp
                ),
                color = Color.Black
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Notifications Bell Button
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f)),
                modifier = Modifier
                    .size(42.dp)
                    .clickable { }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifications",
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // User Profile Photo
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF1F3F5))
                    .border(1.dp, Color.LightGray.copy(alpha = 0.4f), CircleShape)
                    .clickable { onProfileClick() },
                contentAlignment = Alignment.Center
            ) {
                val bitmap = remember(profilePicPath) {
                    if (profilePicPath.isNotBlank()) loadProfileBitmap(profilePicPath) else null
                }

                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Profile image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val initial = (firstName.take(1) + lastName.take(1)).uppercase()
                    Text(
                        text = if (initial.isNotBlank()) initial else "?",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun StatCard(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) Color(0xFFF8F9FA) else Color.White,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (active) Color.Black else Color.LightGray.copy(alpha = 0.25f)
        ),
        modifier = modifier
            .height(72.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, fontSize = 22.sp),
                color = Color.Black
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = Color.LightGray.copy(alpha = 0.5f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "All clear!",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.Black
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Tap the add button to add a new task",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ReminderList(
    reminders: List<Reminder>,
    onDelete: (Reminder) -> Unit,
    onToggle: (Reminder) -> Unit,
    onEdit: (Reminder) -> Unit,
    onStarredToggle: (Reminder) -> Unit,
    onCardClick: (Reminder) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(reminders, key = { it.id }) { reminder ->
            SwipeableReminderCard(
                reminder = reminder,
                onDelete = { onDelete(reminder) },
                onToggle = { onToggle(reminder) },
                onEdit = { onEdit(reminder) },
                onStarredToggle = { onStarredToggle(reminder) },
                onCardClick = { onCardClick(reminder) }
            )
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun SectionLabel(title: String, count: Int) {
    Row(
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            letterSpacing = 1.5.sp
        )
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                "$count",
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Swipeable Reminder Card
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun SwipeableReminderCard(
    reminder: Reminder,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onStarredToggle: () -> Unit,
    onCardClick: () -> Unit
) {
    val density = LocalDensity.current
    val swipeThreshold = with(density) { 130.dp.toPx() }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var dismissed by remember { mutableStateOf(false) }

    val animatedOffset by animateDpAsState(
        targetValue = with(density) { offsetX.toDp() },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "swipe"
    )

    val bgColor by animateColorAsState(
        targetValue = when {
            offsetX > swipeThreshold * 0.4f -> GreenAccent
            offsetX < -swipeThreshold * 0.4f -> RedAccent
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(150),
        label = "bg"
    )

    AnimatedVisibility(
        visible = !dismissed,
        exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(bgColor)
                .border(1.dp, Color.LightGray.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                .height(IntrinsicSize.Min)
        ) {
            val iconSize = 24.dp

            if (offsetX > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(with(density) { offsetX.toDp() }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (reminder.isCompleted) Icons.Default.Refresh else Icons.Default.CheckCircle,
                        contentDescription = "Complete",
                        tint = Color.Black,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            if (offsetX < 0) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .align(Alignment.CenterEnd)
                        .width(with(density) { (-offsetX).toDp() }),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color.Black,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            offsetX = (offsetX + delta).coerceIn(-swipeThreshold * 1.1f, swipeThreshold * 1.1f)
                        },
                        onDragStopped = {
                            when {
                                offsetX > swipeThreshold -> {
                                    dismissed = true
                                    onToggle()
                                }
                                offsetX < -swipeThreshold -> {
                                    dismissed = true
                                    onDelete()
                                }
                                else -> offsetX = 0f
                            }
                        }
                    )
            ) {
                ReminderCard(
                    reminder = reminder,
                    onCardClick = onCardClick,
                    onToggle = onToggle,
                    onStarredToggle = onStarredToggle,
                    onDelete = onDelete,
                    onEdit = onEdit
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reminder Card (redesigned matching the screenshot)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ReminderCard(
    reminder: Reminder,
    onCardClick: () -> Unit,
    onToggle: () -> Unit,
    onStarredToggle: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left Checkbox Circle
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (reminder.isCompleted) Color.Black else Color.Transparent)
                    .border(
                        1.5.dp, 
                        if (reminder.isCompleted) Color.Black else Color.LightGray.copy(alpha = 0.8f), 
                        CircleShape
                    )
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                if (reminder.isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Middle Column with text and chips/tags
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (reminder.isCompleted) Color.Gray else Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                // Chips / Tags row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Category Tag
                    if (reminder.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFF1F3F5),
                            modifier = Modifier.padding(end = 4.dp)
                        ) {
                            Text(
                                text = reminder.category,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.DarkGray
                            )
                        }
                    }

                    // Priority Flag Tag
                    val priorityColor = when (reminder.priority) {
                        ReminderPriority.LOW    -> PriorityLow
                        ReminderPriority.MEDIUM -> PriorityMedium
                        ReminderPriority.HIGH   -> PriorityHigh
                    }
                    val priorityLabel = when (reminder.priority) {
                        ReminderPriority.LOW    -> "Low"
                        ReminderPriority.MEDIUM -> "Med"
                        ReminderPriority.HIGH   -> "High"
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = priorityColor.copy(alpha = 0.08f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, priorityColor.copy(alpha = 0.3f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = null,
                                tint = priorityColor,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = priorityLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = priorityColor
                            )
                        }
                    }

                    // Due Date Tag
                    if (reminder.dueDateTime != null) {
                        val isOverdue = reminder.dueDateTime < System.currentTimeMillis() && !reminder.isCompleted
                        val dueText = when {
                            isToday(reminder.dueDateTime) -> "Today"
                            isTomorrow(reminder.dueDateTime) -> "Tomorrow"
                            else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(reminder.dueDateTime))
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOverdue) Color(0xFFFCE8E6) else Color(0xFFF1F3F5),
                            border = if (isOverdue) androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEA4335).copy(alpha = 0.3f)) else null
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = if (isOverdue) Color(0xFFEA4335) else Color.Gray,
                                    modifier = Modifier.size(10.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = dueText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOverdue) Color(0xFFEA4335) else Color.Gray
                                )
                            }
                        }
                    }
                }
            }

            // Right side Action Icons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Star Button
                IconButton(
                    onClick = onStarredToggle,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (reminder.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Star",
                        tint = if (reminder.isStarred) Color(0xFFF4B400) else Color.LightGray,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Alarm Icon status
                Icon(
                    imageVector = if (reminder.isAlarmEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                    contentDescription = "Alarm",
                    tint = if (reminder.isAlarmEnabled) MaterialTheme.colorScheme.primary else Color.LightGray,
                    modifier = Modifier.size(18.dp)
                )

                // Three dot menu button
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Menu",
                            tint = Color.Gray,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            onClick = {
                                showMenu = false
                                onEdit()
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = Color.Red) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = Color.Red) }
                        )
                    }
                }
            }
        }
    }
}

private fun isToday(time: Long?): Boolean {
    if (time == null) return false
    val cal1 = Calendar.getInstance()
    val cal2 = Calendar.getInstance().apply { timeInMillis = time }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

private fun isTomorrow(time: Long?): Boolean {
    if (time == null) return false
    val cal1 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    val cal2 = Calendar.getInstance().apply { timeInMillis = time }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

// ─────────────────────────────────────────────────────────────────────────────
// Add / Edit Reminder Bottom Sheet
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderSheet(
    reminder: Reminder? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, priority: ReminderPriority, dueDateTime: Long?, deleteAfterDuration: Long?, isAlarmEnabled: Boolean, isStarred: Boolean, category: String) -> Unit
) {
    var title       by remember { mutableStateOf(reminder?.title ?: "") }
    var description by remember { mutableStateOf(reminder?.description ?: "") }
    var priority    by remember { mutableStateOf(reminder?.priority ?: ReminderPriority.MEDIUM) }
    var dueDateTime by remember { mutableStateOf(reminder?.dueDateTime) }
    var deleteAfterDuration by remember { mutableStateOf(reminder?.deleteAfterDuration) }
    var isAlarmEnabled by remember { mutableStateOf(reminder?.isAlarmEnabled ?: false) }
    var isStarred by remember { mutableStateOf(reminder?.isStarred ?: false) }
    var categoryText by remember { mutableStateOf(reminder?.category ?: "") }
    if (dueDateTime == null) {
        isAlarmEnabled = false
    }

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val calendar = Calendar.getInstance().apply {
        dueDateTime?.let { timeInMillis = it }
    }

    fun showDateTimePicker() {
        val datePickerDialog = android.app.DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

                val timePickerDialog = android.app.TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)
                        dueDateTime = calendar.timeInMillis
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    false
                )
                timePickerDialog.show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                if (reminder == null) "New Reminder" else "Edit Reminder",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(20.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What do you need to do?") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor    = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor  = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor    = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor  = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = categoryText,
                onValueChange = { categoryText = it },
                label = { Text("Category/Tag (optional, e.g. Health, Personal)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (title.isNotBlank()) onSave(title, description, priority, dueDateTime, deleteAfterDuration, isAlarmEnabled, isStarred, categoryText)
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedLabelColor    = MaterialTheme.colorScheme.primary,
                    unfocusedLabelColor  = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(20.dp))

            Text(
                "Due Date & Time",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (dueDateTime == null) {
                    OutlinedButton(
                        onClick = { showDateTimePicker() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Outlined.Event, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Date & Time", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    val dateFormatted = SimpleDateFormat("EEE, dd MMM - hh:mm a", Locale.getDefault())
                        .format(Date(dueDateTime!!))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { showDateTimePicker() }
                            ) {
                                Icon(Icons.Default.Event, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    dateFormatted,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear date",
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { dueDateTime = null },
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (dueDateTime != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isAlarmEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = if (isAlarmEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Ringing Alarm",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Switch(
                            checked = isAlarmEnabled,
                            onCheckedChange = { isAlarmEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Auto-Delete after completion",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val periods = listOf(
                    null to "Never",
                    3600000L to "1 Hour",
                    86400000L to "1 Day",
                    604800000L to "1 Week"
                )
                periods.forEach { (duration, label) ->
                    val selected = deleteAfterDuration == duration
                    FilterChip(
                        selected = selected,
                        onClick  = { deleteAfterDuration = duration },
                        label    = { Text(label) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, null, Modifier.size(14.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor     = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor         = Color.Transparent,
                            labelColor             = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled          = true,
                            selected         = selected,
                            selectedBorderColor   = MaterialTheme.colorScheme.primary,
                            selectedBorderWidth   = 1.5.dp,
                            borderColor      = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "Priority",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReminderPriority.entries.forEach { p ->
                    val selected = priority == p
                    val pColor = when (p) {
                        ReminderPriority.LOW    -> PriorityLow
                        ReminderPriority.MEDIUM -> PriorityMedium
                        ReminderPriority.HIGH   -> PriorityHigh
                    }
                    FilterChip(
                        selected = selected,
                        onClick  = { priority = p },
                        label    = { Text(p.name) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (p == ReminderPriority.HIGH) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            selectedLabelColor     = if (p == ReminderPriority.HIGH) MaterialTheme.colorScheme.onPrimary else pColor,
                            selectedLeadingIconColor = if (p == ReminderPriority.HIGH) MaterialTheme.colorScheme.onPrimary else pColor,
                            containerColor         = Color.Transparent,
                            labelColor             = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled          = true,
                            selected         = selected,
                            selectedBorderColor   = if (p == ReminderPriority.HIGH) MaterialTheme.colorScheme.primary else pColor,
                            selectedBorderWidth   = 1.5.dp,
                            borderColor      = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = { if (title.isNotBlank()) onSave(title, description, priority, dueDateTime, deleteAfterDuration, isAlarmEnabled, isStarred, categoryText) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(if (reminder == null) Icons.Default.Add else Icons.Default.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (reminder == null) "Add Task" else "Save Changes",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// User Profile Bottom Sheet (redesigned with photo picker and theme switcher)
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileSheet(
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: (name: String, lastName: String, picPath: String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }

    var name by remember { mutableStateOf(sharedPrefs.getString("name", "") ?: "") }
    var lastName by remember { mutableStateOf(sharedPrefs.getString("last_name", "") ?: "") }
    var email by remember { mutableStateOf(sharedPrefs.getString("email", "") ?: "") }
    var dob by remember { mutableStateOf(sharedPrefs.getString("dob", "") ?: "") }
    var profilePicPath by remember { mutableStateOf(sharedPrefs.getString("profile_pic_path", "") ?: "") }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Image Picker Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                val localPath = saveImageToInternalStorage(context, uri)
                if (localPath != null) {
                    sharedPrefs.edit().putString("profile_pic_path", localPath).apply()
                    profilePicPath = localPath
                }
            }
        }
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.outline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Profile Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = onLogout) {
                    Icon(Icons.Default.ExitToApp, contentDescription = "Log Out", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(20.dp))

            // Profile Photo Picker Avatar (Clickable to select photo)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .clickable {
                            photoPickerLauncher.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = remember(profilePicPath) {
                        if (profilePicPath.isNotBlank()) loadProfileBitmap(profilePicPath) else null
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Profile picture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.CameraAlt, null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap to edit photo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(24.dp))

            // First & Last Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("First Name") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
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
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    shape = RoundedCornerShape(10.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Email (ReadOnly)
            OutlinedTextField(
                value = email,
                onValueChange = { },
                label = { Text("Email Address") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                colors = OutlinedTextFieldDefaults.colors(
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(12.dp))

            // Date of birth (ReadOnly)
            OutlinedTextField(
                value = dob,
                onValueChange = { },
                label = { Text("Date of Birth") },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                colors = OutlinedTextFieldDefaults.colors(
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(10.dp)
            )

            Spacer(Modifier.height(16.dp))

            // Action Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        sharedPrefs.edit()
                            .putString("name", name.trim())
                            .putString("last_name", lastName.trim())
                            .apply()
                        onSave(name.trim(), lastName.trim(), profilePicPath)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Details", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FullScreenTaskDetailsDialog(
    reminder: Reminder,
    onDismiss: () -> Unit
) {
    var offsetY by remember { mutableFloatStateOf(0f) }
    val animatedOffsetY by animateFloatAsState(
        targetValue = offsetY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "drag"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onDismiss() }
        ) {
            // Description block that slides down from top
            val descHeight = 320.dp
            val descHeightPx = with(LocalDensity.current) { descHeight.toPx() }

            Surface(
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(descHeight)
                    .offset { 
                        IntOffset(0, (-descHeightPx + animatedOffsetY.coerceIn(0f, descHeightPx * 1.2f)).roundToInt())
                    }
                    .clickable(enabled = false) {} // Prevent click-through
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                        .padding(top = 40.dp) // Leave space for status bar
                ) {
                    Text(
                        text = "Task Details",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.Gray
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = reminder.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black, fontSize = 24.sp),
                        color = Color.Black
                    )
                    
                    if (reminder.category.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFF1F3F5)
                        ) {
                            Text(
                                text = reminder.category,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.DarkGray
                            )
                        }
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp)
                    Spacer(Modifier.height(16.dp))
                    
                    Text(
                        text = if (reminder.description.isNotBlank()) reminder.description else "No description provided.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.DarkGray
                    )
                }
            }

            // Task strip (placed below description slide-down path, center or top)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 360.dp)
                    .padding(horizontal = 24.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                offsetY = (offsetY + dragAmount.y).coerceAtLeast(0f)
                            },
                            onDragEnd = {
                                offsetY = 0f
                            },
                            onDragCancel = {
                                offsetY = 0f
                            }
                        )
                    }
            ) {
                // Task Card (looks like the list item)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (reminder.isCompleted) Color.Black else Color.Transparent)
                                .border(1.5.dp, Color.LightGray, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (reminder.isCompleted) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }

                        Text(
                            text = reminder.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.Black,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Drag instruction helper text
                Text(
                    text = "Pull down this task strip to see description",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(Modifier.height(8.dp))

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(24.dp)
                )
            }
        }
    }
}
