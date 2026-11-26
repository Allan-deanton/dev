package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.viewmodel.TrackRecordState
import kotlinx.coroutines.launch

@Composable
fun SecurityAccountScreen(
    state: TrackRecordState,
    userEmail: String,
    onUpdatePreferences: (String, Int, Boolean) -> Unit,
    onBuildBackupJson: suspend () -> String?,
    onRestoreBackupJson: (String) -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var displayName by remember(state.profile?.displayName) {
        mutableStateOf(state.profile?.displayName ?: "")
    }
    var targetMinutesStr by remember(state.profile?.dailyTargetMinutes) {
        mutableStateOf((state.profile?.dailyTargetMinutes ?: 120L).toString())
    }
    var remindersEnabled by remember(state.profile?.remindersEnabled) {
        mutableStateOf(state.profile?.remindersEnabled ?: true)
    }
    var confirmDeleteDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = onBuildBackupJson()
                if (json == null) {
                    onFeedback("Unable to build backup right now.")
                } else {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot write backup file")
                    }.onSuccess {
                        onFeedback("Full JSON backup exported successfully")
                    }.onFailure {
                        onFeedback(it.localizedMessage ?: "Backup export failed")
                    }
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Cannot read backup file")
            }.onSuccess { json ->
                onRestoreBackupJson(json)
            }.onFailure {
                onFeedback(it.localizedMessage ?: "Could not read backup file")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Account & Isolation", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(userEmail.ifBlank { "Google Authenticated User" }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    StatusPill(text = "VERIFIED", tint = EmeraldPrimary)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = targetMinutesStr,
                    onValueChange = { targetMinutesStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Daily Focus Target (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Reminder Alerts", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = remindersEnabled, onCheckedChange = { remindersEnabled = it })
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val mins = targetMinutesStr.toIntOrNull() ?: 120
                        if (displayName.trim().isEmpty()) {
                            onFeedback("Display name cannot be empty.")
                        } else if (mins !in 10..1440) {
                            onFeedback("Daily target must be between 10 and 1440 minutes.")
                        } else {
                            onUpdatePreferences(displayName.trim(), mins, remindersEnabled)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SapphireSecondary)
                ) {
                    Text("Save Account Preferences")
                }
            }
        }

        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = EmeraldPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("Data Backup & User Control", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Export a complete JSON snapshot of your Track Record database, restore from a previous backup, or permanently erase your cloud records.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        exportBackupLauncher.launch("TrackRecord_Backup_${DateUtils.todayKey()}.json")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_backup_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color(0xFF042117)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Full JSON Backup")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("restore_backup_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Restore from JSON Backup")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { confirmDeleteDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_all_data_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Delete All Personal Records", color = CoralAlert)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = TextPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = TextPrimary)
            }
        }
    }

    if (confirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { confirmDeleteDialog = false },
            containerColor = CharcoalCard,
            title = { Text("Erase All Track Record Data?", color = CoralAlert) },
            text = {
                Text(
                    "This permanently deletes all your activities, goals, habits, journal entries, notifications, and achievements from Firestore. Consider exporting a JSON backup first.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteDialog = false
                    onDeleteAllData()
                }) {
                    Text("Erase Everything", color = CoralAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
