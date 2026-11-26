package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.ActivityRecord
import com.example.model.ActivityStatus
import com.example.model.TrackRecordCategories
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TimePickerField
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

@Composable
fun ActivitiesScreen(
    activities: List<ActivityRecord>,
    initialOpenSheet: Boolean = false,
    onConsumeInitialSheet: () -> Unit = {},
    onSaveActivity: (ActivityRecord) -> Unit,
    onUpdateStatus: (ActivityRecord, ActivityStatus) -> Unit,
    onDeleteActivity: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedStatus by remember { mutableStateOf<ActivityStatus?>(null) }
    var editingRecord by remember { mutableStateOf<ActivityRecord?>(null) }
    var showEditor by remember(initialOpenSheet) {
        mutableStateOf(initialOpenSheet).also {
            if (initialOpenSheet) onConsumeInitialSheet()
        }
    }
    var deleteCandidate by remember { mutableStateOf<ActivityRecord?>(null) }

    val filtered = remember(activities, searchQuery, selectedCategory, selectedStatus) {
        activities.filter { act ->
            val matchesQuery = searchQuery.isBlank() ||
                act.title.contains(searchQuery, ignoreCase = true) ||
                act.description.contains(searchQuery, ignoreCase = true) ||
                act.notes.contains(searchQuery, ignoreCase = true)
            val matchesCat = selectedCategory == "All" || act.category == selectedCategory
            val matchesStatus = selectedStatus == null || act.status == selectedStatus?.name
            matchesQuery && matchesCat && matchesStatus
        }
    }

    Scaffold(
        containerColor = NavyBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRecord = null
                    showEditor = true
                },
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF042117),
                modifier = Modifier.testTag("add_activity_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add activity")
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
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_search_input"),
                    placeholder = { Text("Search activities, notes, descriptions...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (listOf("All") + TrackRecordCategories.activityCategories).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SapphireSecondary.copy(alpha = 0.24f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("All Status") }
                    )
                    ActivityStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = if (selectedStatus == st) null else st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Bolt,
                        title = "No matching activities",
                        subtitle = "Tap + to record a new activity with category, notes, and attachments.",
                        accent = EmeraldPrimary,
                        actionLabel = "Add Activity",
                        onAction = {
                            editingRecord = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { act ->
                    val status = ActivityStatus.fromRaw(act.status)
                    val statusColor = when (status) {
                        ActivityStatus.COMPLETED -> EmeraldPrimary
                        ActivityStatus.PENDING -> AmberMilestone
                        ActivityStatus.MISSED -> CoralAlert
                    }
                    CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(text = act.category, tint = SapphireSecondary)
                                StatusPill(text = status.label, tint = statusColor)
                            }
                            Text(
                                text = "${act.dateKey} • ${act.timeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(act.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        if (act.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = act.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (act.notes.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CharcoalElevated,
                                border = BorderStroke(1.dp, CharcoalBorder)
                            ) {
                                Text(
                                    text = "Reflection: ${act.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (!act.attachmentUri.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            if (act.attachmentType == "IMAGE") {
                                AsyncImage(
                                    model = Uri.parse(act.attachmentUri),
                                    contentDescription = act.attachmentName ?: "Attached image",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SapphireSecondary.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = SapphireSecondary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = act.attachmentName ?: "Attached document",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ActivityStatus.entries.forEach { targetStatus ->
                                    val selected = status == targetStatus
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) EmeraldPrimary.copy(alpha = 0.2f) else CharcoalElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) EmeraldPrimary else CharcoalBorder
                                        ),
                                        modifier = Modifier.clickable { onUpdateStatus(act, targetStatus) }
                                    ) {
                                        Text(
                                            text = targetStatus.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) EmeraldPrimary else TextSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = {
                                    editingRecord = act
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit activity", tint = SapphireSecondary)
                                }
                                IconButton(onClick = { deleteCandidate = act }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete activity", tint = CoralAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        ActivityEditorSheet(
            existing = editingRecord,
            onDismiss = { showEditor = false },
            onSave = { record ->
                onSaveActivity(record)
                showEditor = false
            }
        )
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CharcoalCard,
            title = { Text("Delete Activity?", color = TextPrimary) },
            text = { Text("Remove \"${deleteCandidate?.title}\" permanently from your Track Record?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.id?.let(onDeleteActivity)
                    deleteCandidate = null
                }) {
                    Text("Delete", color = CoralAlert)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityEditorSheet(
    existing: ActivityRecord?,
    onDismiss: () -> Unit,
    onSave: (ActivityRecord) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Work") }
    var dateKey by remember { mutableStateOf(existing?.dateKey?.ifBlank { DateUtils.todayKey() } ?: DateUtils.todayKey()) }
    var timeLabel by remember { mutableStateOf(existing?.timeLabel?.ifBlank { DateUtils.nowTimeLabel() } ?: DateUtils.nowTimeLabel()) }
    var durationStr by remember { mutableStateOf((existing?.durationMinutes ?: 45L).toString()) }
    var status by remember { mutableStateOf(ActivityStatus.fromRaw(existing?.status ?: ActivityStatus.PENDING.name)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var attachmentUri by remember { mutableStateOf(existing?.attachmentUri) }
    var attachmentName by remember { mutableStateOf(existing?.attachmentName) }
    var attachmentType by remember { mutableStateOf(existing?.attachmentType) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            attachmentUri = uri.toString()
            attachmentName = queryDisplayName(context, uri) ?: "Attached Image"
            attachmentType = "IMAGE"
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            attachmentUri = uri.toString()
            attachmentName = queryDisplayName(context, uri) ?: "Supporting Document"
            attachmentType = "DOCUMENT"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CharcoalCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) "Record New Activity" else "Edit Activity",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Activity Title *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_title_input"),
                singleLine = true
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )

            Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrackRecordCategories.activityCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerField(
                    label = "Date",
                    dateKey = dateKey,
                    context = context,
                    modifier = Modifier.weight(1.3f),
                    onDateSelected = { dateKey = it }
                )
                TimePickerField(
                    label = "Time",
                    timeLabel = timeLabel,
                    context = context,
                    modifier = Modifier.weight(0.9f),
                    onTimeSelected = { timeLabel = it }
                )
            }

            OutlinedTextField(
                value = durationStr,
                onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                label = { Text("Duration (minutes)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text("Completion Status", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivityStatus.entries.forEach { st ->
                    FilterChip(
                        selected = status == st,
                        onClick = { status = st },
                        label = { Text(st.label) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes & Reflections") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )

            Text("Supporting Attachment", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Photo")
                }
                OutlinedButton(
                    onClick = {
                        documentPicker.launch(arrayOf("application/pdf", "text/*", "application/*"))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Document")
                }
            }

            if (!attachmentUri.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CharcoalBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${attachmentType ?: "FILE"}: ${attachmentName ?: "Attached"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = {
                            attachmentUri = null
                            attachmentName = null
                            attachmentType = null
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove attachment", tint = CoralAlert)
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
            }

            Button(
                onClick = {
                    val trimmed = title.trim()
                    val mins = durationStr.toLongOrNull() ?: -1L
                    if (trimmed.length < 2) {
                        validationError = "Please enter an activity title (at least 2 characters)."
                    } else if (mins !in 0..1440) {
                        validationError = "Duration must be between 0 and 1440 minutes."
                    } else {
                        onSave(
                            ActivityRecord(
                                id = existing?.id ?: "",
                                userId = existing?.userId ?: "",
                                title = trimmed,
                                description = description.trim(),
                                category = category,
                                dateKey = dateKey,
                                timeLabel = timeLabel,
                                durationMinutes = mins,
                                status = status.name,
                                notes = notes.trim(),
                                attachmentUri = attachmentUri,
                                attachmentName = attachmentName,
                                attachmentType = attachmentType
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_activity_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF042117)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (existing == null) "Save Activity" else "Update Activity")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()
}
