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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.JournalEntry
import com.example.model.JournalMood
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.DatePickerField
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils

@Composable
fun JournalScreen(
    entries: List<JournalEntry>,
    onSaveEntry: (JournalEntry) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<JournalEntry?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<JournalEntry?>(null) }

    val filtered = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries
        else entries.filter { e ->
            e.reflection.contains(searchQuery, true) ||
                e.lessonsLearned.contains(searchQuery, true) ||
                e.achievements.contains(searchQuery, true) ||
                e.tomorrowIntentions.contains(searchQuery, true)
        }
    }

    Scaffold(
        containerColor = NavyBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingEntry = null
                    showEditor = true
                },
                containerColor = SapphireSecondary,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_journal_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Write journal entry")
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
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search reflections, lessons, achievements...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search journal") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Book,
                        title = "No journal entries yet",
                        subtitle = "Capture daily reflections, lessons learned, challenges, achievements, and tomorrow's intentions.",
                        accent = SapphireSecondary,
                        actionLabel = "Write Today's Journal",
                        onAction = {
                            editingEntry = null
                            showEditor = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    val mood = JournalMood.fromRaw(entry.mood)
                    val moodColor = when (mood) {
                        JournalMood.FOCUSED -> SapphireSecondary
                        JournalMood.ENERGIZED -> EmeraldPrimary
                        JournalMood.CALM -> TextSecondary
                        JournalMood.CHALLENGED -> AmberMilestone
                    }
                    CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(DateUtils.formatDisplayDate(entry.dateKey), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                StatusPill(text = mood.label, tint = moodColor)
                            }
                            Row {
                                IconButton(onClick = {
                                    editingEntry = entry
                                    showEditor = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit journal", tint = SapphireSecondary)
                                }
                                IconButton(onClick = { deleteCandidate = entry }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete journal", tint = CoralAlert)
                                }
                            }
                        }

                        if (entry.reflection.isNotBlank()) {
                            JournalBlock("Daily Reflection", entry.reflection, TextPrimary)
                        }
                        if (entry.lessonsLearned.isNotBlank()) {
                            JournalBlock("Lessons Learned", entry.lessonsLearned, EmeraldPrimary)
                        }
                        if (entry.challenges.isNotBlank()) {
                            JournalBlock("Challenges", entry.challenges, AmberMilestone)
                        }
                        if (entry.achievements.isNotBlank()) {
                            JournalBlock("Achievements", entry.achievements, EmeraldPrimary)
                        }
                        if (entry.tomorrowIntentions.isNotBlank()) {
                            JournalBlock("Intentions for Tomorrow", entry.tomorrowIntentions, SapphireSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        JournalEditorSheet(
            existing = editingEntry,
            onDismiss = { showEditor = false },
            onSave = { entry ->
                onSaveEntry(entry)
                showEditor = false
            }
        )
    }

    if (deleteCandidate != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = CharcoalCard,
            title = { Text("Delete Journal Entry?", color = TextPrimary) },
            text = { Text("Remove the entry for ${deleteCandidate?.dateKey}?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    deleteCandidate?.id?.let(onDeleteEntry)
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

@Composable
private fun JournalBlock(label: String, body: String, labelColor: Color) {
    Spacer(Modifier.height(10.dp))
    Text(label, style = MaterialTheme.typography.labelLarge, color = labelColor)
    Spacer(Modifier.height(2.dp))
    Text(body, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JournalEditorSheet(
    existing: JournalEntry?,
    onDismiss: () -> Unit,
    onSave: (JournalEntry) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var dateKey by remember { mutableStateOf(existing?.dateKey?.ifBlank { DateUtils.todayKey() } ?: DateUtils.todayKey()) }
    var reflection by remember { mutableStateOf(existing?.reflection ?: "") }
    var lessons by remember { mutableStateOf(existing?.lessonsLearned ?: "") }
    var challenges by remember { mutableStateOf(existing?.challenges ?: "") }
    var achievements by remember { mutableStateOf(existing?.achievements ?: "") }
    var intentions by remember { mutableStateOf(existing?.tomorrowIntentions ?: "") }
    var mood by remember { mutableStateOf(JournalMood.fromRaw(existing?.mood ?: JournalMood.FOCUSED.name)) }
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
                text = if (existing == null) "New Journal Entry" else "Edit Journal Entry",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            DatePickerField(label = "Entry Date", dateKey = dateKey, context = context, onDateSelected = { dateKey = it })
            Text("Mindset / Mood", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                JournalMood.entries.forEach { m ->
                    FilterChip(
                        selected = mood == m,
                        onClick = { mood = m },
                        label = { Text(m.label) }
                    )
                }
            }
            OutlinedTextField(
                value = reflection,
                onValueChange = { reflection = it; validationError = null },
                label = { Text("Daily Reflections") },
                modifier = Modifier.fillMaxWidth().testTag("journal_reflection_input"),
                minLines = 2
            )
            OutlinedTextField(
                value = lessons,
                onValueChange = { lessons = it; validationError = null },
                label = { Text("Lessons Learned") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            OutlinedTextField(
                value = challenges,
                onValueChange = { challenges = it; validationError = null },
                label = { Text("Challenges Documented") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            OutlinedTextField(
                value = achievements,
                onValueChange = { achievements = it; validationError = null },
                label = { Text("Achievements Today") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            OutlinedTextField(
                value = intentions,
                onValueChange = { intentions = it; validationError = null },
                label = { Text("Intentions for Tomorrow") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = CoralAlert)
            }
            Button(
                onClick = {
                    if (reflection.isBlank() && lessons.isBlank() && challenges.isBlank() && achievements.isBlank() && intentions.isBlank()) {
                        validationError = "Please write at least one section before saving."
                    } else {
                        onSave(
                            JournalEntry(
                                id = existing?.id ?: "",
                                userId = existing?.userId ?: "",
                                dateKey = dateKey,
                                reflection = reflection.trim(),
                                lessonsLearned = lessons.trim(),
                                challenges = challenges.trim(),
                                achievements = achievements.trim(),
                                tomorrowIntentions = intentions.trim(),
                                mood = mood.name
                            )
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_journal_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SapphireSecondary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Journal Entry")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
