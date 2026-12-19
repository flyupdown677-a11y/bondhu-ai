package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "Please sign in with Google before accessing cloud data." }
        return uid
    }

    private fun usersDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: (error as? Exception)
        if (rootError != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(rootError, operationType, path)
        }
        throw error
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            usersDoc(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun ensureProfile(
        userId: String,
        defaultName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val ref = usersDoc(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val cleanName = defaultName.trim().ifBlank { "Student" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "studyGroup" to "undecided",
                    "preferredLanguage" to "Banglish",
                    "dailyGoalMinutes" to 60L,
                    "onboardingDone" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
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

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        studyGroup: String,
        preferredLanguage: String,
        dailyGoalMinutes: Long,
        onboardingDone: Boolean = true
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeName = displayName.trim().ifBlank { "Student" }.take(60)
            val safeGroup = if (studyGroup in StudyConstants.STUDY_GROUPS) studyGroup else "undecided"
            val safeLang = if (preferredLanguage in StudyConstants.LANGUAGES) preferredLanguage else "Banglish"
            val safeGoal = dailyGoalMinutes.coerceIn(10L, 600L)

            val ref = usersDoc(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "studyGroup" to safeGroup,
                        "preferredLanguage" to safeLang,
                        "dailyGoalMinutes" to safeGoal,
                        "onboardingDone" to onboardingDone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "studyGroup" to safeGroup,
                        "preferredLanguage" to safeLang,
                        "dailyGoalMinutes" to safeGoal,
                        "onboardingDone" to onboardingDone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Study Logs ---

    fun observeStudyLogs(userId: String): Flow<List<StudyLog>> = flow {
        val path = "users/$userId/studyLogs"
        emitAll(
            usersDoc(userId).collection("studyLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(120)
                .snapshots()
                .map { snap -> snap.toObjects(StudyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addStudyLog(
        userId: String,
        subject: String,
        chapter: String,
        minutes: Long,
        confidence: Long,
        studyDate: String,
        notes: String
    ): Result<Unit> {
        val path = "users/$userId/studyLogs"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeSubject = subject.trim().ifBlank { "General Math" }.take(60)
            val safeChapter = chapter.trim().ifBlank { "General Practice" }.take(100)
            val safeMinutes = minutes.coerceIn(1L, 600L)
            val safeConfidence = confidence.coerceIn(1L, 5L)
            val safeNotes = notes.trim().take(500)

            val docRef = usersDoc(userId).collection("studyLogs").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subject" to safeSubject,
                    "chapter" to safeChapter,
                    "minutes" to safeMinutes,
                    "confidence" to safeConfidence,
                    "studyDate" to studyDate,
                    "notes" to safeNotes,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStudyLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/studyLogs/$logId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            require(logId.isNotBlank())
            usersDoc(userId).collection("studyLogs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Quiz Results ---

    fun observeQuizResults(userId: String): Flow<List<QuizResult>> = flow {
        val path = "users/$userId/quizResults"
        emitAll(
            usersDoc(userId).collection("quizResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(QuizResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addQuizResult(
        userId: String,
        subject: String,
        chapter: String,
        score: Long,
        total: Long,
        quizDate: String
    ): Result<Unit> {
        val path = "users/$userId/quizResults"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeTotal = total.coerceIn(1L, 100L)
            val safeScore = score.coerceIn(0L, safeTotal)
            val docRef = usersDoc(userId).collection("quizResults").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "subject" to subject.trim().ifBlank { "General Math" }.take(60),
                    "chapter" to chapter.trim().ifBlank { "Quick Quiz" }.take(100),
                    "score" to safeScore,
                    "total" to safeTotal,
                    "quizDate" to quizDate,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Reminders ---

    fun observeReminders(userId: String): Flow<List<StudyReminder>> = flow {
        val path = "users/$userId/reminders"
        emitAll(
            usersDoc(userId).collection("reminders")
                .orderBy("dueTime", Query.Direction.ASCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(StudyReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addReminder(
        userId: String,
        title: String,
        subject: String,
        dueTime: String
    ): Result<String> {
        val path = "users/$userId/reminders"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeTime = if (Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(dueTime.trim())) {
                dueTime.trim()
            } else {
                "19:00"
            }
            val docRef = usersDoc(userId).collection("reminders").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Study session" }.take(100),
                    "subject" to subject.trim().ifBlank { "General Math" }.take(60),
                    "dueTime" to safeTime,
                    "done" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminderDone(userId: String, reminderId: String, done: Boolean): Result<Unit> {
        val path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            require(reminderId.isNotBlank())
            usersDoc(userId).collection("reminders").document(reminderId)
                .update(
                    mapOf(
                        "done" to done,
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

    suspend fun deleteReminder(userId: String, reminderId: String): Result<Unit> {
        val path = "users/$userId/reminders/$reminderId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            require(reminderId.isNotBlank())
            usersDoc(userId).collection("reminders").document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Animations ---

    fun observeAnimations(userId: String): Flow<List<AnimationLesson>> = flow {
        val path = "users/$userId/animations"
        emitAll(
            usersDoc(userId).collection("animations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap -> snap.toObjects(AnimationLesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun saveAnimation(
        userId: String,
        title: String,
        subject: String,
        summary: String,
        htmlContent: String
    ): Result<String> {
        val path = "users/$userId/animations"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            require(htmlContent.length in 10..100000) { "Animation HTML size out of valid bounds." }
            val docRef = usersDoc(userId).collection("animations").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Interactive Lesson" }.take(100),
                    "subject" to subject.trim().ifBlank { "Physics" }.take(60),
                    "summary" to summary.trim().take(300),
                    "htmlContent" to htmlContent,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnimation(userId: String, animId: String): Result<Unit> {
        val path = "users/$userId/animations/$animId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            usersDoc(userId).collection("animations").document(animId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Chat Messages ---

    fun observeChatMessages(userId: String): Flow<List<ChatMessage>> = flow {
        val path = "users/$userId/chatMessages"
        emitAll(
            usersDoc(userId).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(100)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addChatMessage(
        userId: String,
        role: String,
        teacherId: String,
        text: String
    ): Result<Unit> {
        val path = "users/$userId/chatMessages"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeRole = if (role == "model") "model" else "user"
            val safeTeacher = TeacherPersona.fromId(teacherId).id
            val safeText = text.trim().take(20000)
            require(safeText.isNotEmpty()) { "Message cannot be empty." }

            val docRef = usersDoc(userId).collection("chatMessages").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to safeRole,
                    "teacherId" to safeTeacher,
                    "text" to safeText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearChatHistory(userId: String): Result<Unit> {
        val path = "users/$userId/chatMessages"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val snap = usersDoc(userId).collection("chatMessages").limit(100).get().await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearTeacherChatHistory(userId: String, teacherId: String): Result<Unit> {
        val path = "users/$userId/chatMessages"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeTeacher = TeacherPersona.fromId(teacherId).id
            val snap = usersDoc(userId).collection("chatMessages")
                .whereEqualTo("teacherId", safeTeacher)
                .limit(100)
                .get()
                .await()
            if (!snap.isEmpty) {
                val batch = db.batch()
                snap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Learner Check-Ins ---

    fun observeCheckIns(userId: String): Flow<List<LearnerCheckIn>> = flow {
        val path = "users/$userId/checkIns"
        emitAll(
            usersDoc(userId).collection("checkIns")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LearnerCheckIn::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun addCheckIn(
        userId: String,
        checkInDate: String,
        mood: CheckInMood,
        energy: Long,
        learningStyle: LearningStyleOption,
        biggestChallenge: String,
        winNote: String
    ): Result<Unit> {
        val path = "users/$userId/checkIns"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeEnergy = energy.coerceIn(1L, 5L)
            val safeChallenge = biggestChallenge.trim().take(160)
            val safeWin = winNote.trim().take(200)
            val docRef = usersDoc(userId).collection("checkIns").document()
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "checkInDate" to checkInDate,
                    "mood" to mood.id,
                    "energy" to safeEnergy,
                    "learningStyle" to learningStyle.id,
                    "biggestChallenge" to safeChallenge,
                    "winNote" to safeWin,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCheckIn(userId: String, checkInId: String): Result<Unit> {
        val path = "users/$userId/checkIns/$checkInId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            require(checkInId.isNotBlank())
            usersDoc(userId).collection("checkIns").document(checkInId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Syllabus Chapter Progress ---

    fun observeSyllabusProgress(userId: String): Flow<List<ChapterProgress>> = flow {
        val path = "users/$userId/syllabusProgress"
        emitAll(
            usersDoc(userId).collection("syllabusProgress")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChapterProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, OperationType.LIST, path)
        )
    }

    suspend fun setChapterStatus(
        userId: String,
        chapter: SyllabusChapter,
        status: ChapterStatus
    ): Result<Unit> {
        val path = "users/$userId/syllabusProgress/${chapter.chapterKey}"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val ref = usersDoc(userId).collection("syllabusProgress").document(chapter.chapterKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "chapterKey" to chapter.chapterKey,
                        "subject" to chapter.subject.take(60),
                        "chapterNumber" to chapter.chapterNumber.toLong().coerceIn(1L, 50L),
                        "title" to chapter.title.take(120),
                        "status" to status.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "status" to status.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Motivation State (Why I Started, Streak Freezes, 5-Min Wins) ---

    private fun motivationDoc(userId: String) =
        usersDoc(userId).collection("motivation").document("state")

    fun observeMotivationState(userId: String): Flow<MotivationState?> = flow {
        val path = "users/$userId/motivation/state"
        emitAll(
            motivationDoc(userId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(MotivationState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(userId, OperationType.GET, path)
        )
    }

    suspend fun saveVisionText(userId: String, visionText: String): Result<Unit> {
        val path = "users/$userId/motivation/state"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val safeText = visionText.trim().take(220)
            val ref = motivationDoc(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "visionText" to safeText,
                        "freezeDates" to emptyList<String>(),
                        "lowEnergyWinDates" to emptyList<String>(),
                        "freezesRemaining" to 2L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "visionText" to safeText,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun useStreakFreeze(userId: String, targetIsoDate: String): Result<Unit> {
        val path = "users/$userId/motivation/state"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val ref = motivationDoc(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "visionText" to "",
                        "freezeDates" to listOf(targetIsoDate),
                        "lowEnergyWinDates" to emptyList<String>(),
                        "freezesRemaining" to 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existing = snap.toObject(MotivationState::class.java)
                val currentFreezes = (existing?.freezesRemaining ?: 2L).coerceIn(0L, 5L)
                val currentDates = existing?.freezeDates ?: emptyList()
                if (targetIsoDate in currentDates) {
                    return Result.success(Unit)
                }
                check(currentFreezes > 0L) { "No streak freezes left right now — try a 5-min win instead!" }
                val updatedDates = (currentDates + targetIsoDate).distinct().takeLast(120)
                ref.update(
                    mapOf(
                        "freezeDates" to updatedDates,
                        "freezesRemaining" to (currentFreezes - 1L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordLowEnergyWin(userId: String, isoDate: String): Result<Unit> {
        val path = "users/$userId/motivation/state"
        return try {
            val uid = requireUid()
            check(uid == userId) { "Signed-in account changed." }
            val ref = motivationDoc(userId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "visionText" to "",
                        "freezeDates" to emptyList<String>(),
                        "lowEnergyWinDates" to listOf(isoDate),
                        "freezesRemaining" to 2L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val existing = snap.toObject(MotivationState::class.java)
                val currentDates = existing?.lowEnergyWinDates ?: emptyList()
                val updatedDates = (currentDates + isoDate).distinct().takeLast(120)
                ref.update(
                    mapOf(
                        "lowEnergyWinDates" to updatedDates,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
