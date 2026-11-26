package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.HabitItem
import com.example.model.HabitRecord
import com.example.model.TrackRecordCategories
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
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
fun HabitsScreen(
    habits: List<HabitItem>,
    habitRecords: List<HabitRecord>,
    onSaveHabit: (HabitItem) -> Unit,
    onToggleCheckIn: (HabitItem, String, Boolean) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    val today = remember { DateUtils.todayKey() }
    val last14Days = remember(today) { DateUtils.lastNDaysKeys(14, today) }
    var editingHabit by remember { mutableStateOf<HabitItem?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<HabitItem?>(null) }

    Scaffold(
        containerColor = NavyBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingHabit = null
                    showEditor = true
                },
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF042117),
                modifier = Modifier.testTag("add_habit_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add habit")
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
            // Quick-Add Preset Habit Templates
            item {
                CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Quick-Start Habits", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val presets = listOf(
                            "Reading" to "Reading",
                            "Studying" to "Studying",
                            "Exercise" to "Exercise",
                            "Coding Practice" to "Learning Programming",
                            "Personal Growth" to "Personal Development",
                            "Budget Check" to "Financial Discipline"
                        )
                        presets.forEach { (presetName, cat) ->
                            val exists = habits.any { it.name.equals(presetName, ignoreCase = true) }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (exists) EmeraldPrimary.copy(alpha = 0.14f) else CharcoalElevated,
                                border = BorderStroke(1.dp, if (exists) EmeraldPrimary else CharcoalBorder),
                                modifier = Modifier.clickable(enabled = !exists) {
                                    onSaveHabit(
                                        HabitItem(
                                            name = presetName,
                                            category = cat,
                                            targetPerWeek = 5L
                                        )
                                    )
                                }
                            ) {
                                Text(
                                    text = if (exists) "✓ $presetName" else "+ $presetName",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (exists) EmeraldPrimary else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (habits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Loop,
                        title = "No habits tracked yet",
                        subtitle = "Tap a quick-start habit above or + to build daily streaks.",
                        accent = EmeraldPrimary,
                        actionLabel = "Create Custom Habit",
                        onAction = {
                            editingHabit = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    val checkedDates = habitRecords
                        .filter { it.habitId == habit.id && it.completed }
                        .map { it.dateKey }
                        .toSet()
                    val checkedToday = today in checkedDates

                    CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(text = habit.category, tint = SapphireSecondary)
                                Spacer(Modifier.height(6.dp))
                                Text(habit.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalFireDepartment,
                                        contentDescription = "Streak",
                                        tint = AmberMilestone,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${habit.currentStreak}d streak • Best ${habit.bestStreak}d • ${habit.totalCheckIns} check-ins",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (checkedToday) EmeraldPrimary else CharcoalElevated,
                                border = BorderStroke(1.dp, if (checkedToday) EmeraldPrimary else CharcoalBorder),
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable {
                                        onToggleCheckIn(habit, today, checkedToday)
                                    }
                                    .testTag("habit_checkin_${habit.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = if (checkedToday) "Checked in today" else "Check in today",
                                        tint = if (checkedToday) Color(0xFF042117) else TextSecondary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Last 14 Days Consistency (tap any day to toggle)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            last14Days.forEach { dayKey ->
                                val done = dayKey in checkedDates
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            if (done) EmeraldPrimary else CharcoalElevated
                                        )
                                        .clickable { onToggleCheckIn(habit, dayKey, done) }
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Weekly target: ${habit.targetPerWeek} days/wk",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row {
                                IconButton(onClick = {
                                    editingHabit = habit
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit habit", tint = SapphireSecondary)
                                }
                                IconButton(onClick = { deleteCandidate = habit }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete habit", tint = CoralAlert)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        HabitEditorSheet(
            existing = editingHabit,
            onDismiss = { showEditor = false },
            onSave = { habit ->
                onSaveHabit(habit)
                showEditor = false
            }
        )
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CharcoalCard,
            title = { Text("Delete Habit?", color = TextPrimary) },
            text = { Text("Remove \"${deleteCandidate?.name}\" and its check-in history?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.id?.let(onDeleteHabit)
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
private fun HabitEditorSheet(
    existing: HabitItem?,
    onDismiss: () -> Unit,
    onSave: (HabitItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Personal Development") }
    var targetPerWeek by remember { mutableIntStateOf((existing?.targetPerWeek ?: 5L).toInt()) }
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
                text = if (existing == null) "New Habit" else "Edit Habit",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; validationError = null },
                label = { Text("Habit Name *") },
                modifier = Modifier.fillMaxWidth().testTag("habit_name_input"),
                singleLine = true
            )
            Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrackRecordCategories.habitCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) }
                    )
                }
            }
            Text("Weekly Target (days/week)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..7).forEach { count ->
                    FilterChip(
                        selected = targetPerWeek == count,
                        onClick = { targetPerWeek = count },
                        label = { Text("$count") }
                    )
                }
            }
            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
            }
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.length < 2) {
                        validationError = "Please enter a habit name (at least 2 characters)."
                    } else {
                        onSave(
                            HabitItem(
                                id = existing?.id ?: "",
                                userId = existing?.userId ?: "",
                                name = trimmed,
                                category = category,
                                targetPerWeek = targetPerWeek.toLong(),
                                currentStreak = existing?.currentStreak ?: 0L,
                                bestStreak = existing?.bestStreak ?: 0L,
                                totalCheckIns = existing?.totalCheckIns ?: 0L,
                                lastCheckedDate = existing?.lastCheckedDate
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_habit_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF042117)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (existing == null) "Save Habit" else "Update Habit")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
