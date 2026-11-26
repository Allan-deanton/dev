package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ActivityStatus
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.viewmodel.TrackRecordState

@Composable
fun CalendarScreen(
    state: TrackRecordState,
    onQuickAddActivity: () -> Unit
) {
    val initialYm = remember { DateUtils.currentYearMonth() }
    var year by remember { mutableIntStateOf(initialYm.first) }
    var monthZeroBased by remember { mutableIntStateOf(initialYm.second) }
    var selectedDateKey by remember { mutableStateOf(DateUtils.todayKey()) }

    val daysInMonth = remember(year, monthZeroBased) { DateUtils.daysInMonth(year, monthZeroBased) }
    val firstOffset = remember(year, monthZeroBased) { DateUtils.firstDayOfWeekInMonth(year, monthZeroBased) }

    val dayActivities = remember(state.activities, selectedDateKey) {
        state.activities.filter { it.dateKey == selectedDateKey }
    }
    val dayGoals = remember(state.goals, selectedDateKey) {
        state.goals.filter { it.deadlineDate == selectedDateKey || it.completedDate == selectedDateKey }
    }
    val dayHabitsChecked = remember(state.habitRecords, selectedDateKey) {
        val ids = state.habitRecords.filter { it.dateKey == selectedDateKey && it.completed }.map { it.habitId }.toSet()
        state.habits.filter { it.id in ids }
    }
    val dayAchievements = remember(state.achievements, selectedDateKey) {
        state.achievements.filter { it.unlockedAtDate == selectedDateKey }
    }
    val dayJournals = remember(state.journalEntries, selectedDateKey) {
        state.journalEntries.filter { it.dateKey == selectedDateKey }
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
                    IconButton(onClick = {
                        if (monthZeroBased == 0) {
                            monthZeroBased = 11
                            year--
                        } else {
                            monthZeroBased--
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month", tint = TextPrimary)
                    }
                    Text(
                        text = DateUtils.formatMonthYear(year, monthZeroBased),
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    IconButton(onClick = {
                        if (monthZeroBased == 11) {
                            monthZeroBased = 0
                            year++
                        } else {
                            monthZeroBased++
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month", tint = TextPrimary)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                val totalCells = firstOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - firstOffset + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Box(modifier = Modifier.weight(1f).height(46.dp))
                                } else {
                                    val dateKey = DateUtils.dateKeyFor(year, monthZeroBased, dayNum)
                                    val isSelected = dateKey == selectedDateKey
                                    val hasCompleted = state.activities.any { it.dateKey == dateKey && it.status == ActivityStatus.COMPLETED.name } ||
                                        state.habitRecords.any { it.dateKey == dateKey && it.completed }
                                    val hasMissed = state.activities.any { it.dateKey == dateKey && it.status == ActivityStatus.MISSED.name }
                                    val hasGoal = state.goals.any { it.deadlineDate == dateKey }
                                    val hasAchievement = state.achievements.any { it.unlockedAtDate == dateKey }

                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(46.dp)
                                            .clickable { selectedDateKey = dateKey },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) SapphireSecondary.copy(alpha = 0.28f) else CharcoalElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isSelected) SapphireSecondary else CharcoalBorder.copy(alpha = 0.5f)
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) TextPrimary else TextSecondary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Spacer(Modifier.height(3.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (hasCompleted) CalendarDot(EmeraldPrimary)
                                                if (hasMissed) CalendarDot(CoralAlert)
                                                if (hasGoal) CalendarDot(SapphireSecondary)
                                                if (hasAchievement) CalendarDot(AmberMilestone)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot("Completed", EmeraldPrimary)
                    LegendDot("Missed", CoralAlert)
                    LegendDot("Goal Due", SapphireSecondary)
                    LegendDot("Achieved", AmberMilestone)
                }
            }
        }

        // Selected Day Records Summary
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(DateUtils.formatDisplayDate(selectedDateKey), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${dayActivities.size} activities • ${dayHabitsChecked.size} habits • ${dayGoals.size} goals",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    OutlinedButton(onClick = onQuickAddActivity) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Log")
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (dayActivities.isEmpty() && dayGoals.isEmpty() && dayHabitsChecked.isEmpty() && dayJournals.isEmpty() && dayAchievements.isEmpty()) {
                    Text(
                        text = "No records logged on this date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    dayActivities.forEach { act ->
                        val st = ActivityStatus.fromRaw(act.status)
                        val color = when (st) {
                            ActivityStatus.COMPLETED -> EmeraldPrimary
                            ActivityStatus.PENDING -> AmberMilestone
                            ActivityStatus.MISSED -> CoralAlert
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (st == ActivityStatus.MISSED) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                                contentDescription = st.label,
                                tint = color,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${act.timeLabel} • ${act.title}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(text = st.label, tint = color)
                        }
                    }

                    dayGoals.forEach { goal ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Goal", tint = SapphireSecondary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Goal: ${goal.title} (${goal.progressPercent}%)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }

                    dayAchievements.forEach { badge ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = "Achievement", tint = AmberMilestone, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Unlocked: ${badge.title}", style = MaterialTheme.typography.bodyMedium, color = AmberMilestone)
                        }
                    }

                    if (dayHabitsChecked.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Habits checked in: ${dayHabitsChecked.joinToString { it.name }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldPrimary
                        )
                    }

                    dayJournals.forEach { entry ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Journal (${entry.mood}): ${entry.reflection.ifBlank { entry.achievements }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDot(color: Color) {
    Box(
        modifier = Modifier
            .size(5.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
