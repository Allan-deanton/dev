package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.export.ReportExportPayload
import com.example.export.ReportExporter
import com.example.model.ActivityStatus
import com.example.model.GoalStatus
import com.example.ui.components.CategoryBreakdownChart
import com.example.ui.components.CharcoalSectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.WeeklyTrendChart
import com.example.ui.theme.AmberMilestone
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SapphireSecondary
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.viewmodel.AnalyticsPeriod
import com.example.viewmodel.TrackRecordState

@Composable
fun AnalyticsScreen(
    state: TrackRecordState,
    buildExportPayload: (AnalyticsPeriod) -> ReportExportPayload?,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedPeriod by remember { mutableStateOf(AnalyticsPeriod.WEEKLY) }
    val today = remember { DateUtils.todayKey() }

    val periodDays = remember(selectedPeriod, today) {
        when (selectedPeriod) {
            AnalyticsPeriod.DAILY -> setOf(today)
            AnalyticsPeriod.WEEKLY -> DateUtils.lastNDaysKeys(7, today).toSet()
            AnalyticsPeriod.MONTHLY -> DateUtils.lastNDaysKeys(30, today).toSet()
            AnalyticsPeriod.ANNUAL -> DateUtils.lastNDaysKeys(365, today).toSet()
        }
    }

    val periodActivities = remember(state.activities, periodDays) {
        state.activities.filter { it.dateKey in periodDays }
    }
    val completedCount = periodActivities.count { it.status == ActivityStatus.COMPLETED.name }
    val missedCount = periodActivities.count { it.status == ActivityStatus.MISSED.name }
    val totalMinutes = periodActivities.filter { it.status == ActivityStatus.COMPLETED.name }
        .sumOf { it.durationMinutes.toInt() }
    val completionRate = if (periodActivities.isEmpty()) 0 else (completedCount * 100 / periodActivities.size)
    val periodCatTotals = periodActivities.groupBy { it.category }.mapValues { it.value.size }
    val goalCompletionRate = if (state.goals.isEmpty()) 0 else {
        (state.goals.count { it.status == GoalStatus.COMPLETED.name } * 100) / state.goals.size
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val payload = buildExportPayload(selectedPeriod)
            if (payload != null) {
                ReportExporter.writePdfReportToUri(context, uri, payload)
                    .onSuccess { onFeedback("PDF report saved successfully") }
                    .onFailure { onFeedback(it.localizedMessage ?: "PDF export failed") }
            }
        }
    }

    val saveExcelCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val payload = buildExportPayload(selectedPeriod)
            if (payload != null) {
                ReportExporter.writeCsvReportToUri(context, uri, payload)
                    .onSuccess { onFeedback("Excel-ready CSV saved successfully") }
                    .onFailure { onFeedback(it.localizedMessage ?: "Excel export failed") }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period.label) },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.22f),
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }
        }

        // Report Summary Metrics
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${selectedPeriod.label} Performance Report", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    StatusPill(text = "$completionRate% DONE", tint = EmeraldPrimary)
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MiniStat(Modifier.weight(1f), "Activities", "${periodActivities.size}", SapphireSecondary)
                    MiniStat(Modifier.weight(1f), "Completed", "$completedCount", EmeraldPrimary)
                    MiniStat(Modifier.weight(1f), "Missed", "$missedCount", AmberMilestone)
                    MiniStat(Modifier.weight(1f), "Focus Time", "${totalMinutes}m", TextPrimary)
                }
            }
        }

        // Export to PDF & Excel Controls
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = SapphireSecondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Export ${selectedPeriod.label} Report", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Save directly to device storage or share a formatted PDF / Excel-compatible CSV workbook.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            savePdfLauncher.launch("TrackRecord_${selectedPeriod.label}_$today.pdf")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_pdf_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldPrimary,
                            contentColor = Color(0xFF042117)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save PDF")
                    }
                    Button(
                        onClick = {
                            saveExcelCsvLauncher.launch("TrackRecord_${selectedPeriod.label}_$today.csv")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_excel_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SapphireSecondary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Excel")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val payload = buildExportPayload(selectedPeriod) ?: return@OutlinedButton
                            ReportExporter.writePdfReportToShareFile(context, payload)
                                .onSuccess { uri ->
                                    ReportExporter.shareFileIntent(
                                        context,
                                        uri,
                                        "application/pdf",
                                        "Track Record ${selectedPeriod.label} PDF"
                                    )
                                }
                                .onFailure { onFeedback(it.localizedMessage ?: "Share failed") }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            val payload = buildExportPayload(selectedPeriod) ?: return@OutlinedButton
                            ReportExporter.writeCsvReportToShareFile(context, payload)
                                .onSuccess { uri ->
                                    ReportExporter.shareFileIntent(
                                        context,
                                        uri,
                                        "text/csv",
                                        "Track Record ${selectedPeriod.label} Excel CSV"
                                    )
                                }
                                .onFailure { onFeedback(it.localizedMessage ?: "Share failed") }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Excel")
                    }
                }
            }
        }

        // Productivity Trend Chart
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Text("Productivity Momentum", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                WeeklyTrendChart(points = state.weeklyPoints)
            }
        }

        // Activity Category Comparison
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Text("${selectedPeriod.label} Category Comparison", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Spacer(Modifier.height(12.dp))
                CategoryBreakdownChart(categoryTotals = periodCatTotals)
            }
        }

        // Goal Completion Statistics
        item {
            CharcoalSectionCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Goal Completion Statistics", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    StatusPill(text = "$goalCompletionRate%", tint = SapphireSecondary)
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { goalCompletionRate / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = SapphireSecondary,
                    trackColor = CharcoalElevated
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${state.completedGoalsCount} achieved out of ${state.goals.size} total goals (${state.journalEntries.size} journal entries logged).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MiniStat(
    modifier: Modifier,
    label: String,
    value: String,
    color: Color
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CharcoalElevated)
            .padding(10.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
