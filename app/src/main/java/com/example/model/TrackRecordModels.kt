package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ActivityStatus(val label: String) {
    COMPLETED("Completed"),
    PENDING("Pending"),
    MISSED("Missed");

    companion object {
        fun fromRaw(raw: String): ActivityStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class GoalTimeframe(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    LONG_TERM("Long-Term");

    companion object {
        fun fromRaw(raw: String): GoalTimeframe =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

enum class GoalStatus(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): GoalStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class JournalMood(val label: String) {
    FOCUSED("Focused"),
    ENERGIZED("Energized"),
    CALM("Calm"),
    CHALLENGED("Challenged");

    companion object {
        fun fromRaw(raw: String): JournalMood =
            entries.firstOrNull { it.name == raw } ?: FOCUSED
    }
}

enum class ReminderType(val label: String) {
    ACTIVITY("Pending Activity"),
    DEADLINE("Upcoming Deadline"),
    HABIT("Daily Habit"),
    MILESTONE("Goal Milestone");

    companion object {
        fun fromRaw(raw: String): ReminderType =
            entries.firstOrNull { it.name == raw } ?: ACTIVITY
    }
}

object TrackRecordCategories {
    val activityCategories = listOf(
        "Work",
        "Study",
        "Exercise",
        "Programming",
        "Finance",
        "Personal",
        "Other"
    )

    val habitCategories = listOf(
        "Reading",
        "Studying",
        "Exercise",
        "Learning Programming",
        "Personal Development",
        "Financial Discipline",
        "Custom"
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val dailyTargetMinutes: Long = 120L,
    val remindersEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Personal",
    val dateKey: String = "",
    val timeLabel: String = "09:00",
    val durationMinutes: Long = 30L,
    val status: String = ActivityStatus.PENDING.name,
    val notes: String = "",
    val attachmentUri: String? = null,
    val attachmentName: String? = null,
    val attachmentType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GoalItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val timeframe: String = GoalTimeframe.WEEKLY.name,
    val deadlineDate: String = "",
    val progressPercent: Long = 0L,
    val status: String = GoalStatus.ACTIVE.name,
    val completedDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "Personal Development",
    val targetPerWeek: Long = 5L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val totalCheckIns: Long = 0L,
    val lastCheckedDate: String? = null,
    val reminderTime: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dateKey: String = "",
    val completed: Boolean = true,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JournalEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val reflection: String = "",
    val lessonsLearned: String = "",
    val challenges: String = "",
    val achievements: String = "",
    val tomorrowIntentions: String = "",
    val mood: String = JournalMood.FOCUSED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val reminderType: String = ReminderType.ACTIVITY.name,
    val dueDate: String = "",
    val dueTime: String = "09:00",
    val read: Boolean = false,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AchievementBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val unlockedAtDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
