package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppReminder
import com.example.model.ReminderType
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TimePickerField
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.viewmodel.SmartAlertItem

@Composable
fun NotificationsScreen(
    alerts: List<SmartAlertItem>,
    onSaveReminder: (AppReminder) -> Unit,
    onToggleRead: (String, Boolean) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(ReminderNotificationHelper.hasNotificationPermission(context))
    }
    var showCreateSheet by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        onFeedback(if (granted) "Notifications enabled" else "Notification permission denied")
    }

    Scaffold(
        containerColor = NavyBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF042117),
                modifier = Modifier.testTag("add_reminder_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add custom reminder")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("System Notification Alerts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = if (hasPermission) "Ready to deliver reminders to your status bar." else "Grant notification permission for device alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                colors = ButtonDefaults.buttonColors(containerColor = SapphireSecondary)
                            ) {
                                Text("Enable")
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val firstAlert = alerts.firstOrNull()
                                    val sent = ReminderNotificationHelper.sendLocalNotification(
                                        context = context,
                                        notificationId = (System.currentTimeMillis() % 10000).toInt(),
                                        title = firstAlert?.title ?: "Track Record Reminder",
                                        message = firstAlert?.message ?: "Stay consistent with your daily goals and habits!"
                                    )
                                    onFeedback(if (sent) "Notification dispatched" else "Notification permission required")
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send Alert")
                            }
                        }
                    }
                }
            }

            if (alerts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "All caught up!",
                        subtitle = "No pending activities, urgent deadlines, or missed habits right now.",
                        accent = EmeraldPrimary,
                        actionLabel = "Create Custom Reminder",
                        onAction = { showCreateSheet = true }
                    )
                }
            } else {
                items(alerts, key = { it.id }) { alert ->
                    val typeColor = when (alert.type) {
                        ReminderType.ACTIVITY -> AmberMilestone
                        ReminderType.DEADLINE -> CoralAlert
                        ReminderType.HABIT -> EmeraldPrimary
                        ReminderType.MILESTONE -> SapphireSecondary
                    }
                    CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = if (alert.isAutoGenerated) "AUTO • ${alert.type.label}" else alert.type.label,
                                tint = typeColor
                            )
                            Text(
                                text = "${alert.dueDate} • ${alert.dueTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(alert.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(alert.message, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        val sent = ReminderNotificationHelper.sendLocalNotification(
                                            context,
                                            alert.id.hashCode(),
                                            alert.title,
                                            alert.message
                                        )
                                        onFeedback(if (sent) "Sent to notification tray" else "Enable notifications first")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Push Now", style = MaterialTheme.typography.labelLarge)
                            }
                            if (!alert.isAutoGenerated) {
                                Spacer(Modifier.width(6.dp))
                                IconButton(onClick = { onToggleRead(alert.id, !alert.read) }) {
                                    Icon(
                                        Icons.Rounded.Done,
                                        contentDescription = "Mark read",
                                        tint = if (alert.read) EmeraldPrimary else TextSecondary
                                    )
                                }
                                IconButton(onClick = { onDeleteReminder(alert.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = CoralAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        ReminderEditorSheet(
            onDismiss = { showCreateSheet = false },
            onSave = { rem ->
                onSaveReminder(rem)
                showCreateSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderEditorSheet(
    onDismiss: () -> Unit,
    onSave: (AppReminder) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(ReminderType.ACTIVITY) }
    var dueDate by remember { mutableStateOf(DateUtils.todayKey()) }
    var dueTime by remember { mutableStateOf(DateUtils.nowTimeLabel()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Schedule Reminder", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Reminder Title *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Details") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("Date", dueDate, context, Modifier.weight(1.3f)) { dueDate = it }
                TimePickerField("Time", dueTime, context, Modifier.weight(0.9f)) { dueTime = it }
            }
            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
            }
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.length < 2) {
                        validationError = "Please enter a reminder title (at least 2 characters)."
                    } else {
                        onSave(
                            AppReminder(
                                title = trimmed,
                                message = message.trim().ifBlank { "Scheduled Track Record reminder" },
                                reminderType = type.name,
                                dueDate = dueDate,
                                dueTime = dueTime,
                                read = false,
                                enabled = true
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color(0xFF042117)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Reminder")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
