package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ActivityRecord
import com.example.model.ActivityStatus
import com.example.ui.components.CategoryBreakdownChart
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductivityScoreRing
import com.example.ui.components.StatusPill
import com.example.ui.components.WeeklyTrendChart
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.SapphireSoft
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.TrackRecordState

@Composable
fun DashboardScreen(
    state: TrackRecordState,
    onQuickAddActivity: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenActivities: () -> Unit,
    onToggleActivityStatus: (ActivityRecord, ActivityStatus) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header Card with Productivity Score Ring
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, CharcoalBorder)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_hero_banner_1795670138852,
                        contentDescription = "Track Record hero background",
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        NavyBackground.copy(alpha = 0.92f),
                                        NavyBackground.copy(alpha = 0.72f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                text = "${state.currentStreakDays}-DAY STREAK",
                                tint = EmeraldPrimary
                            )
                            Text(
                                text = "Welcome back, ${state.profile?.displayName?.split(" ")?.firstOrNull() ?: "Achiever"}",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Weekly ${state.weeklyPerformancePercent}% • Monthly ${state.monthlyPerformancePercent}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onQuickAddActivity,
                                    modifier = Modifier.testTag("dashboard_add_activity_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPrimary,
                                        contentColor = Color(0xFF042117)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Log Activity", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        ProductivityScoreRing(scorePercent = state.todayScore)
                    }
                }
            }
        }

        // KPI Metric Grid (2 columns x 3 rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Total Activities",
                        value = state.activities.size.toString(),
                        subtitle = "${state.activities.count { it.status == ActivityStatus.COMPLETED.name }} completed",
                        icon = Icons.Rounded.Bolt,
                        accent = SapphireSecondary
                    )
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Daily Score",
                        value = "${state.todayScore}%",
                        subtitle = "Today's productivity",
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        accent = EmeraldPrimary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Completed Goals",
                        value = state.completedGoalsCount.toString(),
                        subtitle = "of ${state.goals.size} total goals",
                        icon = Icons.Rounded.Flag,
                        accent = EmeraldPrimary
                    )
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Pending Tasks",
                        value = state.pendingTasksCount.toString(),
                        subtitle = "Awaiting completion",
                        icon = Icons.Rounded.PendingActions,
                        accent = AmberMilestone
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Current Streak",
                        value = "${state.currentStreakDays}d",
                        subtitle = "Best habit: ${state.habits.maxOfOrNull { it.bestStreak } ?: 0}d",
                        icon = Icons.Rounded.LocalFireDepartment,
                        accent = AmberMilestone
                    )
                    KpiCard(
                        modifier = Modifier.weight(1f),
                        title = "Monthly Perf.",
                        value = "${state.monthlyPerformancePercent}%",
                        subtitle = "Weekly: ${state.weeklyPerformancePercent}%",
                        icon = Icons.Rounded.Analytics,
                        accent = SapphireSecondary
                    )
                }
            }
        }

        // Quick Module Shortcuts (Analytics & Calendar)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CharcoalSectionCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_open_analytics_card"),
                    onClick = onOpenAnalytics
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(10.dp), color = SapphireSoft) {
                            Icon(
                                Icons.Rounded.Analytics,
                                contentDescription = "Open Analytics",
                                tint = SapphireSecondary,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Reports", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("PDF & Excel", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
                CharcoalSectionCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dashboard_open_calendar_card"),
                    onClick = onOpenCalendar
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(10.dp), color = EmeraldSoft) {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = "Open Calendar",
                                tint = EmeraldPrimary,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Calendar", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("Daily timeline", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }
        }

        // Weekly Performance Chart
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("7-Day Productivity Trend", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Combined activities, habits & focus duration", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    StatusPill(text = "${state.weeklyPerformancePercent}% AVG", tint = EmeraldPrimary)
                }
                Spacer(Modifier.height(14.dp))
                WeeklyTrendChart(points = state.weeklyPoints)
            }
        }

        // Category Distribution Chart
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Text("Activity Focus Distribution", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Breakdown across tracked categories", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(14.dp))
                CategoryBreakdownChart(categoryTotals = state.categoryTotals)
            }
        }

        // Achievements Strip
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Achievements (${state.achievements.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = "Achievements", tint = AmberMilestone)
                }
                Spacer(Modifier.height(12.dp))
                if (state.achievements.isEmpty()) {
                    Text(
                        text = "Complete your first activity, goal, or 7-day habit streak to unlock badges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.achievements, key = { it.id }) { badge ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AmberSoft,
                                border = BorderStroke(1.dp, AmberMilestone.copy(alpha = 0.4f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(168.dp)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(badge.title, style = MaterialTheme.typography.titleSmall, color = AmberMilestone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(badge.description, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(badge.unlockedAtDate, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Activities
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Activities", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge,
                    color = SapphireSecondary,
                    modifier = Modifier
                        .clickable(onClick = onOpenActivities)
                        .padding(8.dp)
                )
            }
        }

        if (state.activities.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Bolt,
                    title = "No activities recorded yet",
                    subtitle = "Start logging your work, study, exercise, or personal wins.",
                    accent = EmeraldPrimary,
                    actionLabel = "Record First Activity",
                    onAction = onQuickAddActivity
                )
            }
        } else {
            items(state.activities.take(5), key = { it.id }) { activity ->
                val status = ActivityStatus.fromRaw(activity.status)
                val statusColor = when (status) {
                    ActivityStatus.COMPLETED -> EmeraldPrimary
                    ActivityStatus.PENDING -> AmberMilestone
                    ActivityStatus.MISSED -> CoralAlert
                }
                CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = statusColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(44.dp)
                                .clickable {
                                    val next = if (status == ActivityStatus.COMPLETED) {
                                        ActivityStatus.PENDING
                                    } else {
                                        ActivityStatus.COMPLETED
                                    }
                                    onToggleActivityStatus(activity, next)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Toggle activity status",
                                    tint = statusColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activity.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activity.category} • ${activity.dateKey} ${activity.timeLabel} • ${activity.durationMinutes}m",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        StatusPill(text = status.label, tint = statusColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color
) {
    CharcoalSectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.16f)) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.padding(6.dp).size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
