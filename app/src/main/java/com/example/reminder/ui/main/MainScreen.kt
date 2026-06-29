package com.example.reminder.ui.main

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    viewModel: ReminderViewModel,
    isDarkTheme: Boolean,
    onThemeToggle: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var reminderToEdit by remember { mutableStateOf<Reminder?>(null) }

    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("user_profile", Context.MODE_PRIVATE) }
    
    var userName by remember { mutableStateOf(sharedPrefs.getString("name", "") ?: "") }
    var userLastName by remember { mutableStateOf(sharedPrefs.getString("last_name", "") ?: "") }
    var profilePicPath by remember { mutableStateOf(sharedPrefs.getString("profile_pic_path", "") ?: "") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // ── Header ──────────────────────────────────────────────────────
            AppHeader(
                uiState = uiState,
                firstName = userName,
                lastName = userLastName,
                profilePicPath = profilePicPath,
                onProfileClick = { showProfileSheet = true }
            )

            // ── Content ─────────────────────────────────────────────────────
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
                    if (reminders.isEmpty()) {
                        EmptyState()
                    } else {
                        ReminderList(
                            reminders = reminders,
                            onDelete = viewModel::deleteReminder,
                            onToggle = viewModel::toggleComplete,
                            onEdit = { reminder ->
                                reminderToEdit = reminder
                                showSheet = true
                            }
                        )
                    }
                }
            }
        }

        // ── Actions FAB ──────────────────────────────────────────────────────
        FloatingActionButton(
            onClick = {
                reminderToEdit = null
                showSheet = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(4.dp, 6.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Reminder", modifier = Modifier.size(28.dp))
        }
    }

    // ── Add/Edit Reminder Bottom Sheet ───────────────────────────────────────
    if (showSheet) {
        AddReminderSheet(
            reminder = reminderToEdit,
            onDismiss = {
                showSheet = false
                reminderToEdit = null
            },
            onSave = { title, desc, priority, dueDateTime, deleteAfterDuration ->
                if (reminderToEdit == null) {
                    viewModel.addReminder(title, desc, dueDateTime, priority, deleteAfterDuration)
                } else {
                    viewModel.updateReminder(
                        reminderToEdit!!.copy(
                            title = title,
                            description = desc,
                            priority = priority,
                            dueDateTime = dueDateTime,
                            deleteAfterDuration = deleteAfterDuration
                        )
                    )
                }
                showSheet = false
                reminderToEdit = null
            }
        )
    }

    // ── User Profile Bottom Sheet ────────────────────────────────────────────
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
}

// ─────────────────────────────────────────────────────────────────────────────
// Header (Redesigned with Profile Photo in top right)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun AppHeader(
    uiState: ReminderUiState,
    firstName: String,
    lastName: String,
    profilePicPath: String,
    onProfileClick: () -> Unit
) {
    val count = if (uiState is ReminderUiState.Success)
        uiState.reminders.count { !it.isCompleted } else 0
    val today = SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date())

    val greetingText = if (firstName.isNotBlank()) "Hello, $firstName" else "Reminders"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(top = 56.dp, bottom = 8.dp)
    ) {
        Text(
            text = today.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            letterSpacing = 1.5.sp
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = greetingText,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1).sp
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Pending badge
                if (count > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = "$count pending",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // Profile Avatar Clickable
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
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
                        // Display initials fallback
                        val initial = (firstName.take(1) + lastName.take(1)).uppercase()
                        Text(
                            text = if (initial.isNotBlank()) initial else "?",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Empty State
// ─────────────────────────────────────────────────────────────────────────────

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
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "All clear!",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Tap the add button to add a new task",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reminder List
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun ReminderList(
    reminders: List<Reminder>,
    onDelete: (Reminder) -> Unit,
    onToggle: (Reminder) -> Unit,
    onEdit: (Reminder) -> Unit
) {
    val active    = reminders.filter { !it.isCompleted }
    val completed = reminders.filter { it.isCompleted }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (active.isNotEmpty()) {
            item {
                SectionLabel("Active", active.size)
            }
            items(active, key = { it.id }) { reminder ->
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + expandVertically(),
                    exit  = fadeOut() + shrinkVertically()
                ) {
                    SwipeableReminderCard(
                        reminder = reminder,
                        onDelete = { onDelete(reminder) },
                        onToggle = { onToggle(reminder) },
                        onEdit = { onEdit(reminder) }
                    )
                }
            }
        }

        if (completed.isNotEmpty()) {
            item { Spacer(Modifier.height(8.dp)) }
            item {
                SectionLabel("Completed", completed.size)
            }
            items(completed, key = { it.id }) { reminder ->
                SwipeableReminderCard(
                    reminder = reminder,
                    onDelete = { onDelete(reminder) },
                    onToggle = { onToggle(reminder) },
                    onEdit = { onEdit(reminder) }
                )
            }
        }

        // Space for FAB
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
    onEdit: () -> Unit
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
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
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
                    onClick = onEdit
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Reminder Card (iOS card design)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun ReminderCard(
    reminder: Reminder,
    onClick: () -> Unit
) {
    val priorityColor = when (reminder.priority) {
        ReminderPriority.LOW    -> PriorityLow
        ReminderPriority.MEDIUM -> PriorityMedium
        ReminderPriority.HIGH   -> PriorityHigh
    }
    val priorityLabel = when (reminder.priority) {
        ReminderPriority.LOW    -> "Low"
        ReminderPriority.MEDIUM -> "Medium"
        ReminderPriority.HIGH   -> "High"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Text content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (reminder.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (reminder.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = reminder.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                if (reminder.dueDateTime != null || reminder.deleteAfterDuration != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (reminder.dueDateTime != null) {
                            val isOverdue = reminder.dueDateTime < System.currentTimeMillis() && !reminder.isCompleted
                            val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                                .format(Date(reminder.dueDateTime))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = if (isOverdue) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    dateStr,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOverdue) Color(0xFFC62828) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (reminder.deleteAfterDuration != null) {
                            val durationLabel = when (reminder.deleteAfterDuration) {
                                3600000L -> "1 hr"
                                86400000L -> "1 day"
                                604800000L -> "1 wk"
                                else -> ""
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Auto-delete: $durationLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Priority Indicator badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (reminder.priority == ReminderPriority.HIGH) MaterialTheme.colorScheme.primary else Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, priorityColor),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    priorityLabel.uppercase(),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = if (reminder.priority == ReminderPriority.HIGH) MaterialTheme.colorScheme.onPrimary else priorityColor
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Add / Edit Reminder Bottom Sheet
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderSheet(
    reminder: Reminder? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, priority: ReminderPriority, dueDateTime: Long?, deleteAfterDuration: Long?) -> Unit
) {
    var title       by remember { mutableStateOf(reminder?.title ?: "") }
    var description by remember { mutableStateOf(reminder?.description ?: "") }
    var priority    by remember { mutableStateOf(reminder?.priority ?: ReminderPriority.MEDIUM) }
    var dueDateTime by remember { mutableStateOf(reminder?.dueDateTime) }
    var deleteAfterDuration by remember { mutableStateOf(reminder?.deleteAfterDuration) }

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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (title.isNotBlank()) onSave(title, description, priority, dueDateTime, deleteAfterDuration)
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
                    onClick = { if (title.isNotBlank()) onSave(title, description, priority, dueDateTime, deleteAfterDuration) },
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

            Spacer(Modifier.height(24.dp))

            // Theme Switcher Row (iOS Style)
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
                            imageVector = if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Dark Mode theme",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { newValue ->
                            sharedPrefs.edit().putBoolean("dark_theme", newValue).apply()
                            onThemeToggle(newValue)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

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
