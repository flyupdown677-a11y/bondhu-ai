package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BondhuAiService
import com.example.data.AnimationLesson
import com.example.data.AppTab
import com.example.data.ChatMessage
import com.example.data.CqChallenge
import com.example.data.DashboardStats
import com.example.data.PdfDocItem
import com.example.data.QuizDifficulty
import com.example.data.QuizQuestion
import com.example.data.QuizResult
import com.example.data.StudyLog
import com.example.data.StudyReminder
import com.example.data.StudyRepository
import com.example.data.StudySkill
import com.example.data.SubjectMastery
import com.example.data.TeacherPersona
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WeeklyStudyPlan
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "BondhuVM"
private const val STOP_TIMEOUT_MS = 5000L

class BondhuViewModel(
    private val repository: StudyRepository,
    private val aiService: BondhuAiService,
    private val currentUserId: String,
    private val initialDisplayName: String
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.ensureProfile(currentUserId, initialDisplayName)
        }
    }

    // Navigation & transient UI state
    private val _activeTab = MutableStateFlow(AppTab.HOME)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _isTeacherSelectorOpen = MutableStateFlow(false)
    val isTeacherSelectorOpen: StateFlow<Boolean> = _isTeacherSelectorOpen.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun selectTab(tab: AppTab) {
        _isTeacherSelectorOpen.value = false
        _activeTab.value = tab
    }

    fun openTeacherSelector() {
        _isTeacherSelectorOpen.value = true
    }

    fun closeTeacherSelector() {
        _isTeacherSelectorOpen.value = false
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- Firestore Realtime Streams with Two-Tier Cancellation Unwrapping ---

    private fun unwrapFirestoreError(error: Throwable, label: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Error observing $label", root)
        return UiState.Error(root.message ?: "Failed to load $label")
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val studyLogsState: StateFlow<UiState<List<StudyLog>>> = repository.observeStudyLogs(currentUserId)
        .map<List<StudyLog>, UiState<List<StudyLog>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "study logs")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val quizResultsState: StateFlow<UiState<List<QuizResult>>> = repository.observeQuizResults(currentUserId)
        .map<List<QuizResult>, UiState<List<QuizResult>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "quiz results")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val remindersState: StateFlow<UiState<List<StudyReminder>>> = repository.observeReminders(currentUserId)
        .map<List<StudyReminder>, UiState<List<StudyReminder>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "reminders")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val animationsState: StateFlow<UiState<List<AnimationLesson>>> = repository.observeAnimations(currentUserId)
        .map<List<AnimationLesson>, UiState<List<AnimationLesson>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "animations")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val chatMessagesState: StateFlow<UiState<List<ChatMessage>>> = repository.observeChatMessages(currentUserId)
        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "chat history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dashboardStats: StateFlow<DashboardStats> = studyLogsState
        .map { state ->
            val logs = (state as? UiState.Success)?.data ?: emptyList()
            computeDashboardStats(logs)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardStats())

    // --- Mentor Chat State ---

    private val _selectedTeacher = MutableStateFlow(TeacherPersona.MENTOR)
    val selectedTeacher: StateFlow<TeacherPersona> = _selectedTeacher.asStateFlow()

    private val _activeSkill = MutableStateFlow<StudySkill?>(null)
    val activeSkill: StateFlow<StudySkill?> = _activeSkill.asStateFlow()

    private val _chatStreamingState = MutableStateFlow<UiState<String>?>(null)
    val chatStreamingState: StateFlow<UiState<String>?> = _chatStreamingState.asStateFlow()

    val chatCountsByTeacher: StateFlow<Map<String, Int>> = chatMessagesState
        .map { state ->
            val messages = (state as? UiState.Success)?.data ?: emptyList()
            messages.groupingBy { it.teacherId }.eachCount()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val activeTeacherMessagesState: StateFlow<UiState<List<ChatMessage>>> = combine(
        chatMessagesState,
        _selectedTeacher
    ) { state, teacher ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> UiState.Success(state.data.filter { it.teacherId == teacher.id })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun selectTeacher(teacher: TeacherPersona) {
        if (_selectedTeacher.value != teacher) {
            _selectedTeacher.value = teacher
            if (_chatStreamingState.value !is UiState.Loading) {
                _chatStreamingState.value = null
            }
        }
    }

    fun chooseTeacherAndStart(teacher: TeacherPersona, starterPrompt: String? = null) {
        _selectedTeacher.value = teacher
        _isTeacherSelectorOpen.value = false
        _activeTab.value = AppTab.MENTOR
        if (!starterPrompt.isNullOrBlank()) {
            sendChatMessage(starterPrompt)
        }
    }

    fun selectSkill(skill: StudySkill?) {
        _activeSkill.value = skill
        if (skill != null) {
            _selectedTeacher.value = skill.recommendedTeacher
        }
    }

    fun openMentorWithSkill(skill: StudySkill, autoSend: Boolean = false) {
        selectSkill(skill)
        _isTeacherSelectorOpen.value = false
        _activeTab.value = AppTab.MENTOR
        if (autoSend) {
            sendChatMessage(skill.starterPrompt)
        }
    }

    fun openMentorWithPrompt(teacher: TeacherPersona, prompt: String) {
        _selectedTeacher.value = teacher
        _isTeacherSelectorOpen.value = false
        _activeTab.value = AppTab.MENTOR
        sendChatMessage(prompt)
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _chatStreamingState.value is UiState.Loading) return

        val teacher = _selectedTeacher.value
        val skill = _activeSkill.value
        val profile = (profileState.value as? UiState.Success)?.data
        val stats = dashboardStats.value
        val allHistory = (chatMessagesState.value as? UiState.Success)?.data ?: emptyList()
        val teacherHistory = allHistory.filter { it.teacherId == teacher.id }
        val statsSummary = "Total=${stats.totalMinutes} min, Today=${stats.todayMinutes} min, Streak=${stats.streakDays}d, Level=${stats.level} (${stats.xp} XP), Weakest=${stats.weakestSubject?.subject ?: "none yet"}"

        viewModelScope.launch {
            _chatStreamingState.value = UiState.Loading
            repository.addChatMessage(currentUserId, "user", teacher.id, text)
            try {
                val reply = aiService.streamTeacherChat(
                    teacher = teacher,
                    activeSkill = skill,
                    profile = profile,
                    statsSummary = statsSummary,
                    history = teacherHistory,
                    userMessage = text,
                    onChunk = { accumulated ->
                        _chatStreamingState.value = UiState.Success(accumulated)
                    }
                )
                if (reply.isNotBlank()) {
                    repository.addChatMessage(currentUserId, "model", teacher.id, reply)
                    _chatStreamingState.value = null
                } else {
                    _chatStreamingState.value = UiState.Error("Bondhu AI returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatStreamingState.value = UiState.Error("Response timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatStreamingState.value = UiState.Error(e.localizedMessage ?: "AI chat failed.")
            }
        }
    }

    fun dismissChatError() {
        _chatStreamingState.value = null
    }

    fun clearChat() {
        val teacher = _selectedTeacher.value
        viewModelScope.launch {
            repository.clearTeacherChatHistory(currentUserId, teacher.id)
                .onSuccess { postToast("Cleared ${teacher.displayName}'s chat thread.") }
                .onFailure { postToast(it.localizedMessage ?: "Failed to clear chat.") }
        }
    }

    // --- Quiz & NCTB CQ State ---

    private val _quizGenerationState = MutableStateFlow<UiState<List<QuizQuestion>>?>(null)
    val quizGenerationState: StateFlow<UiState<List<QuizQuestion>>?> = _quizGenerationState.asStateFlow()

    private val _cqGenerationState = MutableStateFlow<UiState<CqChallenge>?>(null)
    val cqGenerationState: StateFlow<UiState<CqChallenge>?> = _cqGenerationState.asStateFlow()

    private val _cqFeedbackState = MutableStateFlow<UiState<String>?>(null)
    val cqFeedbackState: StateFlow<UiState<String>?> = _cqFeedbackState.asStateFlow()

    private val _lastQuizMeta = MutableStateFlow(Pair("General Math", "Algebra Basics"))
    val lastQuizMeta: StateFlow<Pair<String, String>> = _lastQuizMeta.asStateFlow()

    fun generateQuiz(
        subject: String,
        topic: String,
        questionCount: Int = 5,
        difficulty: QuizDifficulty = QuizDifficulty.STANDARD
    ) {
        val cleanTopic = topic.trim().ifBlank { "Chapter 1 Basics" }
        val lang = currentLanguage()
        _lastQuizMeta.value = Pair(subject, cleanTopic)
        viewModelScope.launch {
            _quizGenerationState.value = UiState.Loading
            try {
                val questions = aiService.generateQuiz(
                    subject = subject,
                    topic = cleanTopic,
                    language = lang,
                    questionCount = questionCount,
                    difficulty = difficulty
                )
                if (questions.isEmpty()) {
                    _quizGenerationState.value = UiState.Error("No quiz questions returned. Try another topic.")
                } else {
                    _quizGenerationState.value = UiState.Success(questions)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz timed out", e)
                _quizGenerationState.value = UiState.Error("Quiz generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizGenerationState.value = UiState.Error(e.localizedMessage ?: "Failed to generate quiz.")
            }
        }
    }

    fun askTeacherAboutWrongAnswer(
        teacher: TeacherPersona,
        subject: String,
        question: String,
        pickedAnswer: String,
        correctAnswer: String
    ) {
        val prompt = """
            I got this Class 9 $subject quiz question wrong. Can you explain it step-by-step with a simple example?
            Question: $question
            My answer: $pickedAnswer
            Correct answer: $correctAnswer
        """.trimIndent()
        chooseTeacherAndStart(teacher, prompt)
    }

    // --- Weekly AI Study Planner ---

    private val _weeklyPlanState = MutableStateFlow<UiState<WeeklyStudyPlan>?>(null)
    val weeklyPlanState: StateFlow<UiState<WeeklyStudyPlan>?> = _weeklyPlanState.asStateFlow()

    fun generateWeeklyPlan(focusGoal: String) {
        val profile = (profileState.value as? UiState.Success)?.data
        val stats = dashboardStats.value
        val statsSummary = "Total=${stats.totalMinutes} min, Today=${stats.todayMinutes} min, Streak=${stats.streakDays}d, Weakest=${stats.weakestSubject?.subject ?: "none yet"}, Subjects=${stats.subjectMastery.take(4).joinToString { "${it.subject}(${String.format("%.1f", it.avgConfidence)}/5)" }}"
        viewModelScope.launch {
            _weeklyPlanState.value = UiState.Loading
            try {
                val plan = aiService.generateWeeklyPlan(profile, statsSummary, focusGoal)
                if (plan.days.isEmpty()) {
                    _weeklyPlanState.value = UiState.Error("Could not build a 7-day plan. Please try again.")
                } else {
                    _weeklyPlanState.value = UiState.Success(plan)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Weekly plan timed out", e)
                _weeklyPlanState.value = UiState.Error("Plan generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Weekly plan failed", e)
                _weeklyPlanState.value = UiState.Error(e.localizedMessage ?: "Failed to generate weekly plan.")
            }
        }
    }

    fun resetQuiz() {
        _quizGenerationState.value = null
    }

    fun saveQuizScore(subject: String, chapter: String, score: Int, total: Int) {
        viewModelScope.launch {
            repository.addQuizResult(
                userId = currentUserId,
                subject = subject,
                chapter = chapter,
                score = score.toLong(),
                total = total.toLong(),
                quizDate = todayIsoDate()
            ).onSuccess {
                postToast("Saved quiz score: $score/$total!")
            }.onFailure {
                postToast(it.localizedMessage ?: "Could not save quiz score.")
            }
        }
    }

    fun generateCq(subject: String, chapter: String) {
        val cleanChapter = chapter.trim().ifBlank { "Chapter 1" }
        val lang = currentLanguage()
        viewModelScope.launch {
            _cqFeedbackState.value = null
            _cqGenerationState.value = UiState.Loading
            try {
                val cq = aiService.generateCq(subject, cleanChapter, lang)
                _cqGenerationState.value = UiState.Success(cq)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "CQ generation timed out", e)
                _cqGenerationState.value = UiState.Error("CQ generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "CQ generation failed", e)
                _cqGenerationState.value = UiState.Error(e.localizedMessage ?: "Failed to generate CQ.")
            }
        }
    }

    fun gradeCq(cq: CqChallenge, studentAnswer: String) {
        if (studentAnswer.isBlank()) {
            postToast("Write your answer first before grading.")
            return
        }
        val lang = currentLanguage()
        viewModelScope.launch {
            _cqFeedbackState.value = UiState.Loading
            try {
                val feedback = aiService.gradeCqAnswer(cq, studentAnswer, lang) { partial ->
                    _cqFeedbackState.value = UiState.Success(partial)
                }
                if (feedback.isBlank()) {
                    _cqFeedbackState.value = UiState.Error("Empty grading response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "CQ grading timed out", e)
                _cqFeedbackState.value = UiState.Error("Grading timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "CQ grading failed", e)
                _cqFeedbackState.value = UiState.Error(e.localizedMessage ?: "Failed to grade CQ.")
            }
        }
    }

    // --- Animations ---

    private val _animationGenState = MutableStateFlow<UiState<AnimationLesson>?>(null)
    val animationGenState: StateFlow<UiState<AnimationLesson>?> = _animationGenState.asStateFlow()

    fun generateAndSaveAnimation(topic: String, subject: String) {
        val cleanTopic = topic.trim().ifBlank { "Velocity vs Acceleration" }
        val lang = currentLanguage()
        viewModelScope.launch {
            _animationGenState.value = UiState.Loading
            try {
                val anim = aiService.generateAnimation(cleanTopic, subject, lang)
                val saveResult = repository.saveAnimation(
                    userId = currentUserId,
                    title = anim.title,
                    subject = anim.subject,
                    summary = anim.summary,
                    htmlContent = anim.htmlContent
                )
                saveResult.onSuccess { id ->
                    val lesson = AnimationLesson(
                        id = id,
                        userId = currentUserId,
                        title = anim.title,
                        subject = anim.subject,
                        summary = anim.summary,
                        htmlContent = anim.htmlContent
                    )
                    _animationGenState.value = UiState.Success(lesson)
                    postToast("Animation saved: ${anim.title}")
                }.onFailure { err ->
                    _animationGenState.value = UiState.Error(err.localizedMessage ?: "Generated animation, but saving failed.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Animation generation timed out", e)
                _animationGenState.value = UiState.Error("Animation generation timed out. Try a simpler topic.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Animation generation failed", e)
                _animationGenState.value = UiState.Error(e.localizedMessage ?: "Failed to create animation.")
            }
        }
    }

    fun clearAnimationGenState() {
        _animationGenState.value = null
    }

    fun deleteAnimation(animId: String) {
        viewModelScope.launch {
            repository.deleteAnimation(currentUserId, animId)
        }
    }

    // --- PDF Vision Analysis ---

    private val _pdfList = MutableStateFlow<List<PdfDocItem>>(emptyList())
    val pdfList: StateFlow<List<PdfDocItem>> = _pdfList.asStateFlow()

    private val _pdfAnalysisState = MutableStateFlow<UiState<String>?>(null)
    val pdfAnalysisState: StateFlow<UiState<String>?> = _pdfAnalysisState.asStateFlow()

    fun setPdfList(list: List<PdfDocItem>) {
        _pdfList.value = list
    }

    fun analyzePdfPage(bitmap: Bitmap, question: String) {
        val lang = currentLanguage()
        viewModelScope.launch {
            _pdfAnalysisState.value = UiState.Loading
            try {
                val result = aiService.analyzePdfPage(bitmap, question, lang) { partial ->
                    _pdfAnalysisState.value = UiState.Success(partial)
                }
                if (result.isBlank()) {
                    _pdfAnalysisState.value = UiState.Error("No analysis text returned.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "PDF analysis timed out", e)
                _pdfAnalysisState.value = UiState.Error("PDF analysis timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF analysis failed", e)
                _pdfAnalysisState.value = UiState.Error(e.localizedMessage ?: "Failed to analyze PDF page.")
            }
        }
    }

    fun clearPdfAnalysis() {
        _pdfAnalysisState.value = null
    }

    // --- Study Logs, Reminders & Profile ---

    fun logStudySession(
        subject: String,
        chapter: String,
        minutes: Int,
        confidence: Int,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addStudyLog(
                userId = currentUserId,
                subject = subject,
                chapter = chapter,
                minutes = minutes.toLong(),
                confidence = confidence.toLong(),
                studyDate = todayIsoDate(),
                notes = notes
            ).onSuccess {
                postToast("Logged $minutes min of $subject (+${minutes * 2} XP)!")
            }.onFailure {
                postToast(it.localizedMessage ?: "Could not save study log.")
            }
        }
    }

    fun deleteStudyLog(logId: String) {
        viewModelScope.launch {
            repository.deleteStudyLog(currentUserId, logId)
        }
    }

    fun addReminder(
        title: String,
        subject: String,
        dueTime: String,
        onScheduled: (reminderId: String, safeTitle: String, safeSubject: String, safeTime: String) -> Unit
    ) {
        val safeTitle = title.trim().ifBlank { "Study session" }.take(100)
        val safeTime = if (Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(dueTime.trim())) dueTime.trim() else "19:00"
        viewModelScope.launch {
            repository.addReminder(currentUserId, safeTitle, subject, safeTime)
                .onSuccess { id ->
                    onScheduled(id, safeTitle, subject, safeTime)
                    postToast("Reminder set for $safeTime!")
                }
                .onFailure {
                    postToast(it.localizedMessage ?: "Could not save reminder.")
                }
        }
    }

    fun toggleReminder(reminder: StudyReminder) {
        viewModelScope.launch {
            repository.toggleReminderDone(currentUserId, reminder.id, !reminder.done)
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            repository.deleteReminder(currentUserId, reminderId)
        }
    }

    fun saveProfile(
        displayName: String,
        studyGroup: String,
        preferredLanguage: String,
        dailyGoalMinutes: Long
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                userId = currentUserId,
                displayName = displayName,
                studyGroup = studyGroup,
                preferredLanguage = preferredLanguage,
                dailyGoalMinutes = dailyGoalMinutes,
                onboardingDone = true
            ).onSuccess {
                postToast("Profile updated!")
            }.onFailure {
                postToast(it.localizedMessage ?: "Could not update profile.")
            }
        }
    }

    private fun currentLanguage(): String =
        (profileState.value as? UiState.Success)?.data?.preferredLanguage ?: "Banglish"

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun computeDashboardStats(logs: List<StudyLog>): DashboardStats {
        if (logs.isEmpty()) return DashboardStats()
        val totalMin = logs.sumOf { it.minutes }
        val today = todayIsoDate()
        val todayMin = logs.filter { it.studyDate == today }.sumOf { it.minutes }
        val uniqueDays = logs.map { it.studyDate }.filter { it.isNotBlank() }.toSet()

        val streak = run {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            if (fmt.format(cal.time) !in uniqueDays) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            var count = 0
            while (fmt.format(cal.time) in uniqueDays && count < 3650) {
                count++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            count
        }

        val xp = totalMin * 2L
        val level = (xp / 200L).toInt() + 1
        val progress = ((xp % 200L).toFloat() / 200f).coerceIn(0f, 1f)

        val mastery = logs.groupBy { it.subject }
            .map { (subject, items) ->
                SubjectMastery(
                    subject = subject,
                    totalMinutes = items.sumOf { it.minutes },
                    avgConfidence = items.map { it.confidence.toFloat() }.average().toFloat(),
                    sessions = items.size
                )
            }
            .sortedWith(compareBy<SubjectMastery> { it.avgConfidence }.thenBy { it.totalMinutes })

        return DashboardStats(
            totalMinutes = totalMin,
            todayMinutes = todayMin,
            streakDays = streak,
            xp = xp,
            level = level,
            xpProgressInLevel = progress,
            subjectMastery = mastery,
            weakestSubject = mastery.firstOrNull()
        )
    }
}
