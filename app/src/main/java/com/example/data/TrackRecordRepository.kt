package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AchievementBadge
import com.example.model.ActivityRecord
import com.example.model.ActivityStatus
import com.example.model.AppReminder
import com.example.model.GoalItem
import com.example.model.GoalStatus
import com.example.model.GoalTimeframe
import com.example.model.HabitItem
import com.example.model.HabitRecord
import com.example.model.JournalEntry
import com.example.model.JournalMood
import com.example.model.ReminderType
import com.example.model.TrackRecordCategories
import com.example.model.UserProfile
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.cancellation.CancellationException

class TrackRecordRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeSubcollection(
        userId: String,
        subcollection: String
    ): Flow<List<T>> = flow {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/$subcollection"
        emitAll(
            userDoc(userId).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val currentUid = auth.currentUser?.uid
        if (currentUid.isNullOrBlank() || currentUid != userId) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeActivities(userId: String): Flow<List<ActivityRecord>> =
        observeSubcollection(userId, "activities")

    fun observeGoals(userId: String): Flow<List<GoalItem>> =
        observeSubcollection(userId, "goals")

    fun observeHabits(userId: String): Flow<List<HabitItem>> =
        observeSubcollection(userId, "habits")

    fun observeHabitRecords(userId: String): Flow<List<HabitRecord>> =
        observeSubcollection(userId, "habit_records")

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> =
        observeSubcollection(userId, "journal_entries")

    fun observeNotifications(userId: String): Flow<List<AppReminder>> =
        observeSubcollection(userId, "notifications")

    fun observeAchievements(userId: String): Flow<List<AchievementBadge>> =
        observeSubcollection(userId, "achievements")

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().ifBlank { "Track Record User" }.take(80)
                val safeEmail = email.trim().take(150)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to photoUrl?.take(500),
                    "dailyTargetMinutes" to 120L,
                    "remindersEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        displayName: String,
        dailyTargetMinutes: Int,
        remindersEnabled: Boolean
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeName = displayName.trim().also {
                require(it.length in 1..80) { "Display name must be 1–80 characters." }
            }
            require(dailyTargetMinutes in 10..1440) { "Daily target must be 10–1440 minutes." }
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to safeName,
                    "dailyTargetMinutes" to dailyTargetMinutes.toLong(),
                    "remindersEnabled" to remindersEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ACTIVITIES ---

    suspend fun saveActivity(record: ActivityRecord): Result<String> {
        var path = "users/unknown/activities"
        return try {
            val uid = requireUserId()
            val cleanTitle = record.title.trim()
            require(cleanTitle.length in 2..120) { "Title must be 2–120 characters." }
            val cleanDesc = record.description.trim().take(1000)
            val cleanNotes = record.notes.trim().take(2000)
            val category = if (record.category in TrackRecordCategories.activityCategories) record.category else "Other"
            val dateKey = if (DateUtils.isValidDateKey(record.dateKey)) record.dateKey else DateUtils.todayKey()
            val timeLabel = if (DateUtils.isValidTimeLabel(record.timeLabel)) record.timeLabel else DateUtils.nowTimeLabel()
            val duration = record.durationMinutes.coerceIn(0L, 1440L)
            val status = ActivityStatus.fromRaw(record.status).name

            val col = userDoc(uid).collection("activities")
            val isNew = record.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(record.id)
            path = docRef.path

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to category,
                    "dateKey" to dateKey,
                    "timeLabel" to timeLabel,
                    "durationMinutes" to duration,
                    "status" to status,
                    "notes" to cleanNotes,
                    "attachmentUri" to record.attachmentUri?.take(1000),
                    "attachmentName" to record.attachmentName?.take(200),
                    "attachmentType" to record.attachmentType?.takeIf { it == "IMAGE" || it == "DOCUMENT" },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "category" to category,
                    "dateKey" to dateKey,
                    "timeLabel" to timeLabel,
                    "durationMinutes" to duration,
                    "status" to status,
                    "notes" to cleanNotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                record.attachmentUri?.take(1000)?.let { payload["attachmentUri"] = it }
                record.attachmentName?.take(200)?.let { payload["attachmentName"] = it }
                record.attachmentType?.takeIf { it == "IMAGE" || it == "DOCUMENT" }?.let {
                    payload["attachmentType"] = it
                }
                if (record.attachmentUri == null) {
                    payload["attachmentUri"] = FieldValue.delete()
                    payload["attachmentName"] = FieldValue.delete()
                    payload["attachmentType"] = FieldValue.delete()
                }
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (record.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActivityStatus(activityId: String, status: ActivityStatus): Result<Unit> {
        var path = "users/unknown/activities/$activityId"
        return try {
            val uid = requireUserId()
            require(activityId.isNotBlank()) { "Activity ID is required." }
            val ref = userDoc(uid).collection("activities").document(activityId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteActivity(activityId: String): Result<Unit> {
        var path = "users/unknown/activities/$activityId"
        return try {
            val uid = requireUserId()
            require(activityId.isNotBlank()) { "Activity ID is required." }
            val ref = userDoc(uid).collection("activities").document(activityId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- GOALS ---

    suspend fun saveGoal(goal: GoalItem): Result<String> {
        var path = "users/unknown/goals"
        return try {
            val uid = requireUserId()
            val cleanTitle = goal.title.trim()
            require(cleanTitle.length in 2..120) { "Goal title must be 2–120 characters." }
            val cleanDesc = goal.description.trim().take(1000)
            val timeframe = GoalTimeframe.fromRaw(goal.timeframe).name
            val deadline = if (DateUtils.isValidDateKey(goal.deadlineDate)) goal.deadlineDate else DateUtils.addDays(DateUtils.todayKey(), 7)
            val progress = goal.progressPercent.coerceIn(0L, 100L)
            val status = if (progress >= 100L || goal.status == GoalStatus.COMPLETED.name) {
                GoalStatus.COMPLETED.name
            } else {
                GoalStatus.ACTIVE.name
            }
            val finalProgress = if (status == GoalStatus.COMPLETED.name) 100L else progress
            val completedDate = if (status == GoalStatus.COMPLETED.name) {
                goal.completedDate?.takeIf { DateUtils.isValidDateKey(it) } ?: DateUtils.todayKey()
            } else null

            val col = userDoc(uid).collection("goals")
            val isNew = goal.id.isBlank()
            val ref = if (isNew) col.document() else col.document(goal.id)
            path = ref.path

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "timeframe" to timeframe,
                    "deadlineDate" to deadline,
                    "progressPercent" to finalProgress,
                    "status" to status,
                    "completedDate" to completedDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "timeframe" to timeframe,
                    "deadlineDate" to deadline,
                    "progressPercent" to finalProgress,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (completedDate != null) {
                    payload["completedDate"] = completedDate
                } else {
                    payload["completedDate"] = FieldValue.delete()
                }
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (goal.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        var path = "users/unknown/goals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank()) { "Goal ID is required." }
            val ref = userDoc(uid).collection("goals").document(goalId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- HABITS & HABIT RECORDS ---

    suspend fun saveHabit(habit: HabitItem): Result<String> {
        var path = "users/unknown/habits"
        return try {
            val uid = requireUserId()
            val cleanName = habit.name.trim()
            require(cleanName.length in 2..80) { "Habit name must be 2–80 characters." }
            val category = if (habit.category in TrackRecordCategories.habitCategories) habit.category else "Custom"
            val target = habit.targetPerWeek.coerceIn(1L, 7L)

            val col = userDoc(uid).collection("habits")
            val isNew = habit.id.isBlank()
            val ref = if (isNew) col.document() else col.document(habit.id)
            path = ref.path

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "category" to category,
                    "targetPerWeek" to target,
                    "currentStreak" to 0L,
                    "bestStreak" to 0L,
                    "totalCheckIns" to 0L,
                    "reminderTime" to habit.reminderTime?.takeIf { DateUtils.isValidTimeLabel(it) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "category" to category,
                    "targetPerWeek" to target,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                habit.reminderTime?.takeIf { DateUtils.isValidTimeLabel(it) }?.let {
                    payload["reminderTime"] = it
                }
                ref.update(payload).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (habit.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitCheckIn(
        habit: HabitItem,
        dateKey: String,
        existingRecordsForHabit: List<HabitRecord>,
        currentlyChecked: Boolean
    ): Result<Unit> {
        var path = "users/unknown/habit_records"
        return try {
            val uid = requireUserId()
            require(habit.id.isNotBlank()) { "Habit ID is required." }
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid date key." }

            val recordId = "${habit.id}_${dateKey}"
            val recordRef = userDoc(uid).collection("habit_records").document(recordId)
            path = recordRef.path
            val habitRef = userDoc(uid).collection("habits").document(habit.id)

            val existingSnap = recordRef.get().await()
            val newCompleted = !currentlyChecked
            if (!existingSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "habitId" to habit.id,
                    "dateKey" to dateKey,
                    "completed" to newCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                recordRef.set(payload).await()
            } else {
                recordRef.update(
                    mapOf(
                        "completed" to newCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Recompute streak accurately from completed dates
            val completedDates = existingRecordsForHabit
                .filter { it.dateKey != dateKey && it.completed }
                .map { it.dateKey }
                .toMutableSet()
            if (newCompleted) completedDates.add(dateKey) else completedDates.remove(dateKey)

            val today = DateUtils.todayKey()
            var streak = 0
            var cursor = if (completedDates.contains(today)) today else DateUtils.addDays(today, -1)
            while (completedDates.contains(cursor)) {
                streak++
                cursor = DateUtils.addDays(cursor, -1)
            }
            val best = maxOf(habit.bestStreak.toInt(), streak)
            val lastChecked = completedDates.maxOrNull()

            val habitUpdate = mutableMapOf<String, Any>(
                "currentStreak" to streak.toLong(),
                "bestStreak" to best.toLong(),
                "totalCheckIns" to completedDates.size.toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lastChecked != null) {
                habitUpdate["lastCheckedDate"] = lastChecked
            } else {
                habitUpdate["lastCheckedDate"] = FieldValue.delete()
            }
            habitRef.update(habitUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(habitId: String, relatedRecordIds: List<String>): Result<Unit> {
        var path = "users/unknown/habits/$habitId"
        return try {
            val uid = requireUserId()
            require(habitId.isNotBlank()) { "Habit ID is required." }
            val batch = db.batch()
            val habitRef = userDoc(uid).collection("habits").document(habitId)
            path = habitRef.path
            batch.delete(habitRef)
            relatedRecordIds.take(400).forEach { recId ->
                batch.delete(userDoc(uid).collection("habit_records").document(recId))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- JOURNAL ENTRIES ---

    suspend fun saveJournalEntry(entry: JournalEntry): Result<String> {
        var path = "users/unknown/journal_entries"
        return try {
            val uid = requireUserId()
            val dateKey = if (DateUtils.isValidDateKey(entry.dateKey)) entry.dateKey else DateUtils.todayKey()
            val reflection = entry.reflection.trim().take(3000)
            val lessons = entry.lessonsLearned.trim().take(2000)
            val challenges = entry.challenges.trim().take(2000)
            val achievements = entry.achievements.trim().take(2000)
            val intentions = entry.tomorrowIntentions.trim().take(2000)
            require(
                reflection.isNotEmpty() || lessons.isNotEmpty() ||
                    challenges.isNotEmpty() || achievements.isNotEmpty() || intentions.isNotEmpty()
            ) { "Please fill in at least one journal section." }
            val mood = JournalMood.fromRaw(entry.mood).name

            val col = userDoc(uid).collection("journal_entries")
            val isNew = entry.id.isBlank()
            val ref = if (isNew) col.document() else col.document(entry.id)
            path = ref.path

            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "reflection" to reflection,
                    "lessonsLearned" to lessons,
                    "challenges" to challenges,
                    "achievements" to achievements,
                    "tomorrowIntentions" to intentions,
                    "mood" to mood,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "dateKey" to dateKey,
                        "reflection" to reflection,
                        "lessonsLearned" to lessons,
                        "challenges" to challenges,
                        "achievements" to achievements,
                        "tomorrowIntentions" to intentions,
                        "mood" to mood,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (entry.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJournalEntry(entryId: String): Result<Unit> {
        var path = "users/unknown/journal_entries/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Journal ID is required." }
            val ref = userDoc(uid).collection("journal_entries").document(entryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS / REMINDERS ---

    suspend fun saveReminder(reminder: AppReminder): Result<String> {
        var path = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            val title = reminder.title.trim()
            require(title.length in 2..120) { "Reminder title must be 2–120 characters." }
            val message = reminder.message.trim().take(500)
            val type = ReminderType.fromRaw(reminder.reminderType).name
            val dueDate = if (DateUtils.isValidDateKey(reminder.dueDate)) reminder.dueDate else DateUtils.todayKey()
            val dueTime = if (DateUtils.isValidTimeLabel(reminder.dueTime)) reminder.dueTime else DateUtils.nowTimeLabel()

            val col = userDoc(uid).collection("notifications")
            val isNew = reminder.id.isBlank()
            val ref = if (isNew) col.document() else col.document(reminder.id)
            path = ref.path

            if (isNew) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title,
                        "message" to message,
                        "reminderType" to type,
                        "dueDate" to dueDate,
                        "dueTime" to dueTime,
                        "read" to reminder.read,
                        "enabled" to reminder.enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to title,
                        "message" to message,
                        "reminderType" to type,
                        "dueDate" to dueDate,
                        "dueTime" to dueTime,
                        "read" to reminder.read,
                        "enabled" to reminder.enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderRead(reminderId: String, read: Boolean): Result<Unit> {
        var path = "users/unknown/notifications/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notifications").document(reminderId)
            path = ref.path
            ref.update(mapOf("read" to read, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var path = "users/unknown/notifications/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("notifications").document(reminderId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ACHIEVEMENTS ---

    suspend fun unlockAchievementIfAbsent(
        code: String,
        title: String,
        description: String,
        category: String
    ): Result<Unit> {
        var path = "users/unknown/achievements/$code"
        return try {
            val uid = requireUserId()
            val safeId = code.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(60)
            val ref = userDoc(uid).collection("achievements").document(safeId)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "code" to safeId,
                        "title" to title.take(100),
                        "description" to description.take(300),
                        "category" to category.take(50),
                        "unlockedAtDate" to DateUtils.todayKey(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- BACKUP, RESTORE, AND USER-CONTROLLED DELETION ---

    suspend fun exportFullBackupJson(
        profile: UserProfile?,
        activities: List<ActivityRecord>,
        goals: List<GoalItem>,
        habits: List<HabitItem>,
        habitRecords: List<HabitRecord>,
        journalEntries: List<JournalEntry>,
        reminders: List<AppReminder>,
        achievements: List<AchievementBadge>
    ): String {
        val root = JSONObject().apply {
            put("app", "Track Record")
            put("exportedAt", DateUtils.todayKey())
            put("profile", JSONObject().apply {
                put("displayName", profile?.displayName ?: "")
                put("dailyTargetMinutes", profile?.dailyTargetMinutes ?: 120L)
                put("remindersEnabled", profile?.remindersEnabled ?: true)
            })
            put("activities", JSONArray().apply {
                activities.forEach { a ->
                    put(JSONObject().apply {
                        put("title", a.title)
                        put("description", a.description)
                        put("category", a.category)
                        put("dateKey", a.dateKey)
                        put("timeLabel", a.timeLabel)
                        put("durationMinutes", a.durationMinutes)
                        put("status", a.status)
                        put("notes", a.notes)
                    })
                }
            })
            put("goals", JSONArray().apply {
                goals.forEach { g ->
                    put(JSONObject().apply {
                        put("title", g.title)
                        put("description", g.description)
                        put("timeframe", g.timeframe)
                        put("deadlineDate", g.deadlineDate)
                        put("progressPercent", g.progressPercent)
                        put("status", g.status)
                        g.completedDate?.let { put("completedDate", it) }
                    })
                }
            })
            put("habits", JSONArray().apply {
                habits.forEach { h ->
                    put(JSONObject().apply {
                        put("name", h.name)
                        put("category", h.category)
                        put("targetPerWeek", h.targetPerWeek)
                    })
                }
            })
            put("habitRecords", JSONArray().apply {
                habitRecords.forEach { r ->
                    put(JSONObject().apply {
                        put("habitId", r.habitId)
                        put("dateKey", r.dateKey)
                        put("completed", r.completed)
                    })
                }
            })
            put("journalEntries", JSONArray().apply {
                journalEntries.forEach { j ->
                    put(JSONObject().apply {
                        put("dateKey", j.dateKey)
                        put("reflection", j.reflection)
                        put("lessonsLearned", j.lessonsLearned)
                        put("challenges", j.challenges)
                        put("achievements", j.achievements)
                        put("tomorrowIntentions", j.tomorrowIntentions)
                        put("mood", j.mood)
                    })
                }
            })
            put("reminders", JSONArray().apply {
                reminders.forEach { r ->
                    put(JSONObject().apply {
                        put("title", r.title)
                        put("message", r.message)
                        put("reminderType", r.reminderType)
                        put("dueDate", r.dueDate)
                        put("dueTime", r.dueTime)
                        put("read", r.read)
                        put("enabled", r.enabled)
                    })
                }
            })
            put("achievements", JSONArray().apply {
                achievements.forEach { a ->
                    put(JSONObject().apply {
                        put("code", a.code)
                        put("title", a.title)
                        put("description", a.description)
                        put("category", a.category)
                        put("unlockedAtDate", a.unlockedAtDate)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return try {
            requireUserId()
            val root = JSONObject(rawJson)
            var count = 0

            val activitiesArr = root.optJSONArray("activities") ?: JSONArray()
            for (i in 0 until activitiesArr.length()) {
                val obj = activitiesArr.getJSONObject(i)
                val res = saveActivity(
                    ActivityRecord(
                        title = obj.optString("title", "Imported Activity"),
                        description = obj.optString("description", ""),
                        category = obj.optString("category", "Personal"),
                        dateKey = obj.optString("dateKey", DateUtils.todayKey()),
                        timeLabel = obj.optString("timeLabel", "09:00"),
                        durationMinutes = obj.optLong("durationMinutes", 30L),
                        status = obj.optString("status", ActivityStatus.PENDING.name),
                        notes = obj.optString("notes", "")
                    )
                )
                if (res.isSuccess) count++
            }

            val goalsArr = root.optJSONArray("goals") ?: JSONArray()
            for (i in 0 until goalsArr.length()) {
                val obj = goalsArr.getJSONObject(i)
                val res = saveGoal(
                    GoalItem(
                        title = obj.optString("title", "Imported Goal"),
                        description = obj.optString("description", ""),
                        timeframe = obj.optString("timeframe", GoalTimeframe.WEEKLY.name),
                        deadlineDate = obj.optString("deadlineDate", DateUtils.addDays(DateUtils.todayKey(), 7)),
                        progressPercent = obj.optLong("progressPercent", 0L),
                        status = obj.optString("status", GoalStatus.ACTIVE.name),
                        completedDate = obj.optString("completedDate", "").takeIf { it.isNotBlank() }
                    )
                )
                if (res.isSuccess) count++
            }

            val habitsArr = root.optJSONArray("habits") ?: JSONArray()
            for (i in 0 until habitsArr.length()) {
                val obj = habitsArr.getJSONObject(i)
                val res = saveHabit(
                    HabitItem(
                        name = obj.optString("name", "Imported Habit"),
                        category = obj.optString("category", "Personal Development"),
                        targetPerWeek = obj.optLong("targetPerWeek", 5L)
                    )
                )
                if (res.isSuccess) count++
            }

            val journalArr = root.optJSONArray("journalEntries") ?: JSONArray()
            for (i in 0 until journalArr.length()) {
                val obj = journalArr.getJSONObject(i)
                val res = saveJournalEntry(
                    JournalEntry(
                        dateKey = obj.optString("dateKey", DateUtils.todayKey()),
                        reflection = obj.optString("reflection", ""),
                        lessonsLearned = obj.optString("lessonsLearned", ""),
                        challenges = obj.optString("challenges", ""),
                        achievements = obj.optString("achievements", ""),
                        tomorrowIntentions = obj.optString("tomorrowIntentions", ""),
                        mood = obj.optString("mood", JournalMood.FOCUSED.name)
                    )
                )
                if (res.isSuccess) count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/import")
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val collections = listOf(
                "activities",
                "goals",
                "habits",
                "habit_records",
                "journal_entries",
                "notifications",
                "achievements"
            )
            for (colName in collections) {
                val docs = userDoc(uid).collection(colName).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
