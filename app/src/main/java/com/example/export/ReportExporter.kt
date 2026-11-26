package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.AchievementBadge
import com.example.model.ActivityRecord
import com.example.model.GoalItem
import com.example.model.HabitItem
import com.example.model.JournalEntry
import com.example.util.DateUtils
import java.io.File
import java.io.FileOutputStream

data class ReportExportPayload(
    val periodLabel: String,
    val userName: String,
    val totalActivities: Int,
    val completedActivities: Int,
    val productivityScore: Int,
    val completedGoals: Int,
    val activeGoals: Int,
    val habitConsistencyPercent: Int,
    val bestStreakDays: Int,
    val activities: List<ActivityRecord>,
    val goals: List<GoalItem>,
    val habits: List<HabitItem>,
    val journalEntries: List<JournalEntry>,
    val achievements: List<AchievementBadge>
)

object ReportExporter {

    fun writePdfReportToUri(context: Context, uri: Uri, payload: ReportExportPayload): Result<Unit> {
        return runCatching {
            val document = buildPdfDocument(payload)
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    document.writeTo(out)
                } ?: error("Unable to open output stream for PDF.")
            } finally {
                document.close()
            }
        }
    }

    fun writePdfReportToShareFile(context: Context, payload: ReportExportPayload): Result<Uri> {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "TrackRecord_${payload.periodLabel.replace(" ", "_")}_${DateUtils.todayKey()}.pdf")
            val document = buildPdfDocument(payload)
            try {
                FileOutputStream(file).use { out ->
                    document.writeTo(out)
                }
            } finally {
                document.close()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun writeCsvReportToUri(context: Context, uri: Uri, payload: ReportExportPayload): Result<Unit> {
        return runCatching {
            val csv = buildExcelCsv(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                // UTF-8 BOM for seamless Microsoft Excel opening on Windows/macOS
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream for Excel CSV.")
        }
    }

    fun writeCsvReportToShareFile(context: Context, payload: ReportExportPayload): Result<Uri> {
        return runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "TrackRecord_${payload.periodLabel.replace(" ", "_")}_${DateUtils.todayKey()}.csv")
            val csv = buildExcelCsv(payload)
            FileOutputStream(file).use { out ->
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                out.write(csv.toByteArray(Charsets.UTF_8))
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    fun shareFileIntent(context: Context, uri: Uri, mimeType: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    private fun buildPdfDocument(payload: ReportExportPayload): PdfDocument {
        val pdf = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        var pageNum = 1
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
        var page = pdf.startPage(pageInfo)
        var canvas = page.canvas

        val headerBgPaint = Paint().apply { color = Color.parseColor("#080E1A") }
        val accentPaint = Paint().apply { color = Color.parseColor("#10B981") }
        val bluePaint = Paint().apply { color = Color.parseColor("#3B82F6") }
        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            textSize = 11f
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.parseColor("#64748B")
            textSize = 9.5f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        // Top Navy Header Banner
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBgPaint)
        canvas.drawRect(0f, 92f, pageWidth.toFloat(), 96f, accentPaint)
        canvas.drawText("TRACK RECORD — ${payload.periodLabel.uppercase()} REPORT", 36f, 44f, titlePaint)
        canvas.drawText(
            "Owner: ${payload.userName}   |   Generated: ${DateUtils.todayKey()}",
            36f,
            68f,
            subtitlePaint
        )

        var y = 128f

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 40f) {
                pdf.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdf.startPage(pageInfo)
                canvas = page.canvas
                y = 48f
            }
        }

        // KPI Summary Block
        canvas.drawText("Executive Summary", 36f, y, sectionPaint)
        y += 18f
        val kpis = listOf(
            "Productivity Score: ${payload.productivityScore}%   |   Activities: ${payload.completedActivities}/${payload.totalActivities} completed",
            "Goals: ${payload.completedGoals} completed, ${payload.activeGoals} active   |   Habit Consistency: ${payload.habitConsistencyPercent}%",
            "Best Habit Streak: ${payload.bestStreakDays} days   |   Achievements Unlocked: ${payload.achievements.size}"
        )
        kpis.forEach { line ->
            canvas.drawText(line, 36f, y, bodyPaint)
            y += 16f
        }
        y += 6f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 22f

        // Activities Section
        ensureSpace(40f)
        canvas.drawText("Recorded Activities (${payload.activities.size})", 36f, y, sectionPaint)
        y += 18f
        if (payload.activities.isEmpty()) {
            canvas.drawText("No activities recorded in this period.", 36f, y, mutedPaint)
            y += 18f
        } else {
            payload.activities.take(30).forEach { act ->
                ensureSpace(26f)
                val line = "[${act.status}] ${act.dateKey} ${act.timeLabel} • ${act.title.take(45)} (${act.category}, ${act.durationMinutes}m)"
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 15f
            }
        }
        y += 12f

        // Goals Section
        ensureSpace(40f)
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f
        canvas.drawText("Goals Overview (${payload.goals.size})", 36f, y, sectionPaint)
        y += 18f
        if (payload.goals.isEmpty()) {
            canvas.drawText("No goals recorded.", 36f, y, mutedPaint)
            y += 18f
        } else {
            payload.goals.take(20).forEach { g ->
                ensureSpace(24f)
                val line = "[${g.timeframe}] ${g.title.take(44)} — ${g.progressPercent}% (${g.status}, due ${g.deadlineDate})"
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 15f
            }
        }
        y += 12f

        // Habits Section
        ensureSpace(40f)
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 20f
        canvas.drawText("Habit Streaks (${payload.habits.size})", 36f, y, sectionPaint)
        y += 18f
        if (payload.habits.isEmpty()) {
            canvas.drawText("No habits tracked.", 36f, y, mutedPaint)
            y += 18f
        } else {
            payload.habits.forEach { h ->
                ensureSpace(24f)
                val line = "${h.name} (${h.category}) — Current Streak: ${h.currentStreak}d | Best: ${h.bestStreak}d | Total: ${h.totalCheckIns}"
                canvas.drawText(line, 36f, y, bodyPaint)
                y += 15f
            }
        }

        // Footer bar on last page
        canvas.drawRect(36f, pageHeight - 30f, pageWidth - 36f, pageHeight - 28f, bluePaint)
        canvas.drawText("Track Record Personal Development Ledger • Page $pageNum", 36f, pageHeight - 14f, mutedPaint)

        pdf.finishPage(page)
        return pdf
    }

    private fun buildExcelCsv(payload: ReportExportPayload): String {
        val sb = StringBuilder()
        fun esc(value: String): String {
            val cleaned = value.replace("\r\n", " ").replace("\n", " ")
            return "\"${cleaned.replace("\"", "\"\"")}\""
        }

        sb.appendLine("TRACK RECORD REPORT,${esc(payload.periodLabel)},Generated,${esc(DateUtils.todayKey())}")
        sb.appendLine("Owner,${esc(payload.userName)},Productivity Score,${payload.productivityScore}%")
        sb.appendLine("Activities Completed,${payload.completedActivities}/${payload.totalActivities},Goals Completed,${payload.completedGoals}")
        sb.appendLine()

        sb.appendLine("=== ACTIVITIES ===")
        sb.appendLine("Date,Time,Title,Category,Duration (min),Status,Description,Notes")
        payload.activities.forEach { a ->
            sb.appendLine(
                listOf(
                    esc(a.dateKey),
                    esc(a.timeLabel),
                    esc(a.title),
                    esc(a.category),
                    a.durationMinutes.toString(),
                    esc(a.status),
                    esc(a.description),
                    esc(a.notes)
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("=== GOALS ===")
        sb.appendLine("Title,Timeframe,Deadline,Progress %,Status,Completed Date,Description")
        payload.goals.forEach { g ->
            sb.appendLine(
                listOf(
                    esc(g.title),
                    esc(g.timeframe),
                    esc(g.deadlineDate),
                    g.progressPercent.toString(),
                    esc(g.status),
                    esc(g.completedDate ?: ""),
                    esc(g.description)
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("=== HABITS ===")
        sb.appendLine("Habit Name,Category,Target/Week,Current Streak,Best Streak,Total Check-Ins,Last Checked")
        payload.habits.forEach { h ->
            sb.appendLine(
                listOf(
                    esc(h.name),
                    esc(h.category),
                    h.targetPerWeek.toString(),
                    h.currentStreak.toString(),
                    h.bestStreak.toString(),
                    h.totalCheckIns.toString(),
                    esc(h.lastCheckedDate ?: "")
                ).joinToString(",")
            )
        }
        sb.appendLine()

        sb.appendLine("=== JOURNAL ENTRIES ===")
        sb.appendLine("Date,Mood,Reflection,Lessons Learned,Challenges,Achievements,Tomorrow Intentions")
        payload.journalEntries.forEach { j ->
            sb.appendLine(
                listOf(
                    esc(j.dateKey),
                    esc(j.mood),
                    esc(j.reflection),
                    esc(j.lessonsLearned),
                    esc(j.challenges),
                    esc(j.achievements),
                    esc(j.tomorrowIntentions)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }
}
