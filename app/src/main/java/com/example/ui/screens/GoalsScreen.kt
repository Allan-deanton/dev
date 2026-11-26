package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GoalItem
import com.example.model.GoalStatus
import com.example.model.GoalTimeframe
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
    goals: List<GoalItem>,
    onSaveGoal: (GoalItem) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    var selectedTimeframe by remember { mutableStateOf<GoalTimeframe?>(null) }
    var showHistoryOnly by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<GoalItem?>(null) }

    val filtered = remember(goals, selectedTimeframe, showHistoryOnly) {
        goals.filter { g ->
            val matchesTimeframe = selectedTimeframe == null || g.timeframe == selectedTimeframe?.name
            val matchesHistory = if (showHistoryOnly) g.status == GoalStatus.COMPLETED.name else true
            matchesTimeframe && matchesHistory
        }
    }

    Scaffold(
        containerColor = NavyBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingGoal = null
                    showEditor = true
                },
                containerColor = SapphireSecondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_goal_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add goal")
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTimeframe == null && !showHistoryOnly,
                        onClick = {
                            selectedTimeframe = null
                            showHistoryOnly = false
                        },
                        label = { Text("All Goals") }
                    )
                    GoalTimeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = selectedTimeframe == tf && !showHistoryOnly,
                            onClick = {
                                showHistoryOnly = false
                                selectedTimeframe = if (selectedTimeframe == tf) null else tf
                            },
                            label = { Text(tf.label) }
                        )
                    }
                    FilterChip(
                        selected = showHistoryOnly,
                        onClick = { showHistoryOnly = !showHistoryOnly },
                        label = { Text("Completion History") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Flag,
                        title = if (showHistoryOnly) "No completed goals yet" else "No goals set yet",
                        subtitle = "Define daily, weekly, monthly, or long-term goals with deadlines.",
                        accent = SapphireSecondary,
                        actionLabel = "Create Goal",
                        onAction = {
                            editingGoal = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { goal ->
                    val isDone = goal.status == GoalStatus.COMPLETED.name
                    val tf = GoalTimeframe.fromRaw(goal.timeframe)
                    val accent = if (isDone) EmeraldPrimary else SapphireSecondary
                    CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(text = tf.label, tint = SapphireSecondary)
                                StatusPill(
                                    text = if (isDone) "Achieved" else "${goal.progressPercent}%",
                                    tint = accent
                                )
                            }
                            Text(
                                text = if (isDone && goal.completedDate != null) {
                                    "Completed ${goal.completedDate}"
                                } else {
                                    "Due ${goal.deadlineDate}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(goal.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        if (goal.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(goal.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { (goal.progressPercent.coerceIn(0L, 100L)) / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = accent,
                            trackColor = CharcoalElevated
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!isDone) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val next = (goal.progressPercent + 25L).coerceAtMost(100L)
                                            onSaveGoal(
                                                goal.copy(
                                                    progressPercent = next,
                                                    status = if (next >= 100L) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name,
                                                    completedDate = if (next >= 100L) DateUtils.todayKey() else null
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("+25%", style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSaveGoal(
                                                goal.copy(
                                                    progressPercent = 100L,
                                                    status = GoalStatus.COMPLETED.name,
                                                    completedDate = DateUtils.todayKey()
                                                )
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Achieve", color = EmeraldPrimary, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            } else {
                                Text("Milestone achieved", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                            }
                            Row {
                                IconButton(onClick = {
                                    editingGoal = goal
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit goal", tint = SapphireSecondary)
                                }
                                IconButton(onClick = { deleteCandidate = goal }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete goal", tint = CoralAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        GoalEditorSheet(
            existing = editingGoal,
            onDismiss = { showEditor = false },
            onSave = { goal ->
                onSaveGoal(goal)
                showEditor = false
            }
        )
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CharcoalCard,
            title = { Text("Delete Goal?", color = TextPrimary) },
            text = { Text("Delete \"${deleteCandidate?.title}\" permanently?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.id?.let(onDeleteGoal)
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
private fun GoalEditorSheet(
    existing: GoalItem?,
    onDismiss: () -> Unit,
    onSave: (GoalItem) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var timeframe by remember { mutableStateOf(GoalTimeframe.fromRaw(existing?.timeframe ?: GoalTimeframe.WEEKLY.name)) }
    var deadlineDate by remember {
        mutableStateOf(
            existing?.deadlineDate?.ifBlank { DateUtils.addDays(DateUtils.todayKey(), 7) }
                ?: DateUtils.addDays(DateUtils.todayKey(), 7)
        )
    }
    var progress by remember { mutableFloatStateOf((existing?.progressPercent ?: 0L).toFloat()) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
                text = if (existing == null) "Create Goal" else "Edit Goal",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null },
                label = { Text("Goal Title *") },
                modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
                singleLine = true
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Success Criteria") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )
            Text("Timeframe", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalTimeframe.entries.forEach { tf ->
                    FilterChip(
                        selected = timeframe == tf,
                        onClick = { timeframe = tf },
                        label = { Text(tf.label) }
                    )
                }
            }
            DatePickerField(
                label = "Deadline",
                dateKey = deadlineDate,
                context = context,
                onDateSelected = { deadlineDate = it }
            )
            Text(
                text = "Progress: ${progress.roundToInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldPrimary
            )
            Slider(
                value = progress,
                onValueChange = { progress = it },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = EmeraldPrimary,
                    activeTrackColor = EmeraldPrimary
                )
            )
            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
            }
            Button(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.length < 2) {
                        validationError = "Please enter a goal title (at least 2 characters)."
                    } else {
                        val pct = progress.roundToInt().toLong().coerceIn(0L, 100L)
                        val isDone = pct >= 100L
                        onSave(
                            GoalItem(
                                id = existing?.id ?: "",
                                userId = existing?.userId ?: "",
                                title = trimmed,
                                description = description.trim(),
                                timeframe = timeframe.name,
                                deadlineDate = deadlineDate,
                                progressPercent = pct,
                                status = if (isDone) GoalStatus.COMPLETED.name else GoalStatus.ACTIVE.name,
                                completedDate = if (isDone) DateUtils.todayKey() else null
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_goal_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SapphireSecondary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (existing == null) "Save Goal" else "Update Goal")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
