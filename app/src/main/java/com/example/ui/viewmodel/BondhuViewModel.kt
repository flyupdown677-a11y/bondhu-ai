package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.BondhuAiService
import com.example.data.AiProgressReport
import com.example.data.AnimationLesson
import com.example.data.AppTab
import com.example.data.ChatMessage
import com.example.data.ChapterProgress
import com.example.data.ChapterStatus
import com.example.data.CheckInMood
import com.example.data.CqChallenge
import com.example.data.DailyStudyBar
import com.example.data.DashboardStats
import com.example.data.LearnerCheckIn
import com.example.data.LearnerInsights
import com.example.data.LearningStyleOption
import com.example.data.MilestoneBadge
import com.example.data.MilestoneBadgeId
import com.example.data.MotivationState
import com.example.data.NctbSyllabus
import com.example.data.PdfDocItem
import com.example.data.QuizDifficulty
import com.example.data.QuizQuestion
import com.example.data.QuizResult
import com.example.data.StudyConstants
import com.example.data.StudyLog
import com.example.data.StudyReminder
import com.example.data.StudyRepository
import com.example.data.StudySkill
import com.example.data.SubjectMastery
import com.example.data.SyllabusChapter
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

    private val _isSyllabusOpen = MutableStateFlow(false)
    val isSyllabusOpen: StateFlow<Boolean> = _isSyllabusOpen.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun selectTab(tab: AppTab) {
        _isTeacherSelectorOpen.value = false
        _isSyllabusOpen.value = false
        _activeTab.value = tab
    }

    fun openTeacherSelector() {
        _isSyllabusOpen.value = false
        _isTeacherSelectorOpen.value = true
    }

    fun closeTeacherSelector() {
        _isTeacherSelectorOpen.value = false
    }

    fun openSyllabus() {
        _isTeacherSelectorOpen.value = false
        _isSyllabusOpen.value = true
    }

    fun closeSyllabus() {
        _isSyllabusOpen.value = false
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

    val checkInsState: StateFlow<UiState<List<LearnerCheckIn>>> = repository.observeCheckIns(currentUserId)
        .map<List<LearnerCheckIn>, UiState<List<LearnerCheckIn>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "check-ins")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val syllabusProgressState: StateFlow<UiState<List<ChapterProgress>>> = repository.observeSyllabusProgress(currentUserId)
        .map<List<ChapterProgress>, UiState<List<ChapterProgress>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "syllabus progress")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val syllabusStatusMap: StateFlow<Map<String, ChapterStatus>> = syllabusProgressState
        .map { state ->
            val items = (state as? UiState.Success)?.data ?: emptyList()
            items.associate { it.chapterKey to ChapterStatus.fromId(it.status) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val motivationState: StateFlow<UiState<MotivationState?>> = repository.observeMotivationState(currentUserId)
        .map<MotivationState?, UiState<MotivationState?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "motivation state")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dashboardStats: StateFlow<DashboardStats> = combine(
        studyLogsState,
        motivationState
    ) { logsState, motState ->
        val logs = (logsState as? UiState.Success)?.data ?: emptyList()
        val mot = (motState as? UiState.Success)?.data
        computeDashboardStats(logs, mot)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardStats())

    private val _activityBadgeInputs = combine(
        studyLogsState,
        quizResultsState,
        animationsState,
        chatMessagesState
    ) { logsS, quizS, animS, chatS ->
        Quad(
            (logsS as? UiState.Success)?.data ?: emptyList(),
            (quizS as? UiState.Success)?.data ?: emptyList(),
            (animS as? UiState.Success)?.data ?: emptyList(),
            (chatS as? UiState.Success)?.data ?: emptyList()
        )
    }

    val milestoneBadges: StateFlow<List<MilestoneBadge>> = combine(
        _activityBadgeInputs,
        checkInsState,
        syllabusStatusMap,
        motivationState,
        dashboardStats
    ) { quad, checkInsS, syllabusMap, motS, stats ->
        val (logs, quizzes, animations, chats) = quad
        val checkIns = (checkInsS as? UiState.Success)?.data ?: emptyList()
        val mot = (motS as? UiState.Success)?.data
        computeMilestoneBadges(logs, quizzes, animations, chats, checkIns, syllabusMap, mot, stats)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val learnerInsights: StateFlow<LearnerInsights> = combine(
        studyLogsState,
        quizResultsState,
        chatMessagesState,
        checkInsState
    ) { logsState, quizzesState, chatsState, ciState ->
        val logs = (logsState as? UiState.Success)?.data ?: emptyList()
        val quizzes = (quizzesState as? UiState.Success)?.data ?: emptyList()
        val chats = (chatsState as? UiState.Success)?.data ?: emptyList()
        val checkIns = (ciState as? UiState.Success)?.data ?: emptyList()
        computeLearnerInsights(logs, quizzes, chats, checkIns)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), LearnerInsights())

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
        _isSyllabusOpen.value = false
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
        _isSyllabusOpen.value = false
        _activeTab.value = AppTab.MENTOR
        if (autoSend) {
            sendChatMessage(skill.starterPrompt)
        }
    }

    fun openMentorWithPrompt(teacher: TeacherPersona, prompt: String) {
        _selectedTeacher.value = teacher
        _isTeacherSelectorOpen.value = false
        _isSyllabusOpen.value = false
        _activeTab.value = AppTab.MENTOR
        sendChatMessage(prompt)
    }

    fun cycleChapterStatus(chapter: SyllabusChapter) {
        val current = syllabusStatusMap.value[chapter.chapterKey] ?: ChapterStatus.NOT_STARTED
        setChapterStatus(chapter, current.next())
    }

    fun setChapterStatus(chapter: SyllabusChapter, status: ChapterStatus) {
        viewModelScope.launch {
            repository.setChapterStatus(currentUserId, chapter, status)
                .onSuccess {
                    if (status == ChapterStatus.REVISED) {
                        postToast("Revised: ${chapter.title}!")
                    } else if (status == ChapterStatus.LEARNING) {
                        postToast("Started learning: ${chapter.title}")
                    }
                }
                .onFailure {
                    postToast(it.localizedMessage ?: "Could not save chapter progress.")
                }
        }
    }

    fun askMentorAboutChapter(chapter: SyllabusChapter) {
        val teacher = StudyConstants.recommendedTeacherForSubject(chapter.subject)
        val prompt = "Teach me Class 9 ${chapter.subject} — Chapter ${chapter.chapterNumber}: ${chapter.title} from the basics with an easy Bangladesh example!"
        chooseTeacherAndStart(teacher, prompt)
    }

    fun startChapterQuiz(chapter: SyllabusChapter) {
        _isSyllabusOpen.value = false
        _isTeacherSelectorOpen.value = false
        _activeTab.value = AppTab.QUIZ
        generateQuiz(
            subject = chapter.subject,
            topic = "Ch ${chapter.chapterNumber}: ${chapter.title}",
            questionCount = 5,
            difficulty = QuizDifficulty.FOUNDATIONS
        )
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _chatStreamingState.value is UiState.Loading) return

        val teacher = _selectedTeacher.value
        val skill = _activeSkill.value
        val profile = (profileState.value as? UiState.Success)?.data
        val allHistory = (chatMessagesState.value as? UiState.Success)?.data ?: emptyList()
        val teacherHistory = allHistory.filter { it.teacherId == teacher.id }
        val statsSummary = buildRichLearnerSummary()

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
        val styleHint = learnerInsights.value.preferredLearningStyle?.aiHint.orEmpty()
        _lastQuizMeta.value = Pair(subject, cleanTopic)
        viewModelScope.launch {
            _quizGenerationState.value = UiState.Loading
            try {
                val questions = aiService.generateQuiz(
                    subject = subject,
                    topic = cleanTopic,
                    language = lang,
                    questionCount = questionCount,
                    difficulty = difficulty,
                    learningStyleHint = styleHint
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
        val statsSummary = buildRichLearnerSummary()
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

    // --- Learner Check-Ins & AI Progress Report ---

    private val _progressReportState = MutableStateFlow<UiState<AiProgressReport>?>(null)
    val progressReportState: StateFlow<UiState<AiProgressReport>?> = _progressReportState.asStateFlow()

    fun submitCheckIn(
        mood: CheckInMood,
        energy: Int,
        learningStyle: LearningStyleOption,
        biggestChallenge: String,
        winNote: String
    ) {
        viewModelScope.launch {
            repository.addCheckIn(
                userId = currentUserId,
                checkInDate = todayIsoDate(),
                mood = mood,
                energy = energy.toLong(),
                learningStyle = learningStyle,
                biggestChallenge = biggestChallenge,
                winNote = winNote
            ).onSuccess {
                postToast("Saved check-in! Bondhu AI will adapt to you.")
            }.onFailure {
                postToast(it.localizedMessage ?: "Could not save check-in.")
            }
        }
    }

    fun deleteCheckIn(checkInId: String) {
        viewModelScope.launch {
            repository.deleteCheckIn(currentUserId, checkInId)
        }
    }

    fun generateProgressReport() {
        val profile = (profileState.value as? UiState.Success)?.data
        val summary = buildRichLearnerSummary()
        viewModelScope.launch {
            _progressReportState.value = UiState.Loading
            try {
                val report = aiService.generateProgressInsight(profile, summary)
                _progressReportState.value = UiState.Success(report)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Progress report timed out", e)
                _progressReportState.value = UiState.Error("Report generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Progress report failed", e)
                _progressReportState.value = UiState.Error(e.localizedMessage ?: "Failed to analyze your progress.")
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

    fun saveVisionText(visionText: String) {
        viewModelScope.launch {
            repository.saveVisionText(currentUserId, visionText)
                .onSuccess { postToast("Saved your \"Why I Started\" reminder!") }
                .onFailure { postToast(it.localizedMessage ?: "Could not save your vision note.") }
        }
    }

    fun useStreakFreeze() {
        val stats = dashboardStats.value
        if (stats.freezesRemaining <= 0) {
            postToast("No streak freezes left — a 5-min win will still protect today!")
            return
        }
        val targetDate = if (stats.canFreezeYesterday) yesterdayIsoDate() else todayIsoDate()
        viewModelScope.launch {
            repository.useStreakFreeze(currentUserId, targetDate)
                .onSuccess {
                    val label = if (stats.canFreezeYesterday) "Yesterday protected! Your streak is safe." else "Streak frozen for today. Rest easy!"
                    postToast(label)
                }
                .onFailure { postToast(it.localizedMessage ?: "Could not apply streak freeze.") }
        }
    }

    fun completeLowEnergyWin(winLabel: String, subject: String = "Quick Win") {
        val today = todayIsoDate()
        viewModelScope.launch {
            val winRes = repository.recordLowEnergyWin(currentUserId, today)
            val logRes = repository.addStudyLog(
                userId = currentUserId,
                subject = subject,
                chapter = winLabel.take(100),
                minutes = 5L,
                confidence = 3L,
                studyDate = today,
                notes = "Low-energy 5-min minimum win"
            )
            if (winRes.isSuccess && logRes.isSuccess) {
                postToast("5-min win complete! Streak protected (+10 XP).")
            } else {
                postToast("Saved your quick win!")
            }
        }
    }

    private fun currentLanguage(): String =
        (profileState.value as? UiState.Success)?.data?.preferredLanguage ?: "Banglish"

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayIsoDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun computeDashboardStats(logs: List<StudyLog>, motivation: MotivationState?): DashboardStats {
        val today = todayIsoDate()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val twoDaysAgo = fmt.format(cal.time)

        val logDays = logs.map { it.studyDate }.filter { it.isNotBlank() }.toSet()
        val freezeDays = (motivation?.freezeDates ?: emptyList()).toSet()
        val winDays = (motivation?.lowEnergyWinDates ?: emptyList()).toSet()
        val aliveDays = logDays + freezeDays + winDays

        val streak = if (aliveDays.isEmpty()) 0 else {
            val sCal = Calendar.getInstance()
            if (fmt.format(sCal.time) !in aliveDays) {
                sCal.add(Calendar.DAY_OF_YEAR, -1)
            }
            var count = 0
            while (fmt.format(sCal.time) in aliveDays && count < 3650) {
                count++
                sCal.add(Calendar.DAY_OF_YEAR, -1)
            }
            count
        }

        val totalMin = logs.sumOf { it.minutes }
        val todayMin = logs.filter { it.studyDate == today }.sumOf { it.minutes }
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

        val freezesLeft = (motivation?.freezesRemaining ?: 2L).toInt().coerceIn(0, 5)
        val canFreezeYesterday = (today !in aliveDays) && (yesterday !in aliveDays) && (twoDaysAgo in aliveDays)

        return DashboardStats(
            totalMinutes = totalMin,
            todayMinutes = todayMin,
            streakDays = streak,
            xp = xp,
            level = level,
            xpProgressInLevel = progress,
            subjectMastery = mastery,
            weakestSubject = mastery.firstOrNull(),
            freezesRemaining = freezesLeft,
            frozenToday = today in freezeDays,
            lowEnergyWinToday = today in winDays,
            loggedToday = today in logDays,
            canFreezeYesterday = canFreezeYesterday
        )
    }

    private fun computeMilestoneBadges(
        logs: List<StudyLog>,
        quizzes: List<QuizResult>,
        animations: List<AnimationLesson>,
        chats: List<ChatMessage>,
        checkIns: List<LearnerCheckIn>,
        syllabusMap: Map<String, ChapterStatus>,
        motivation: MotivationState?,
        stats: DashboardStats
    ): List<MilestoneBadge> {
        val revisedCount = syllabusMap.values.count { it == ChapterStatus.REVISED }
        val userQuestions = chats.count { it.role == "user" }
        val curiosityProgress = (animations.size + userQuestions).coerceAtMost(3)
        val visionDone = if (!motivation?.visionText.isNullOrBlank()) 1 else 0
        val hasComeback = hasComebackGap(logs) || !motivation?.lowEnergyWinDates.isNullOrEmpty()

        return listOf(
            MilestoneBadge(
                id = MilestoneBadgeId.FIRST_SPARK,
                title = "First Spark",
                subtitle = "Log your 1st study session",
                current = logs.size.coerceAtMost(1),
                target = 1,
                unlocked = logs.isNotEmpty()
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.FIRST_CHAPTER_REVISED,
                title = "Chapter Done",
                subtitle = "Mark 1 chapter Revised",
                current = revisedCount.coerceAtMost(1),
                target = 1,
                unlocked = revisedCount >= 1
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.FIVE_QUIZZES,
                title = "Quiz Explorer",
                subtitle = "Finish 5 practice quizzes",
                current = quizzes.size.coerceAtMost(5),
                target = 5,
                unlocked = quizzes.size >= 5
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.CURIOUS_MIND,
                title = "Curious Mind",
                subtitle = "Ask 3 questions or animate",
                current = curiosityProgress,
                target = 3,
                unlocked = animations.isNotEmpty() || userQuestions >= 3
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.COMEBACK_KID,
                title = "Comeback Kid",
                subtitle = "Do a 5-min win or return after a break",
                current = if (hasComeback) 1 else 0,
                target = 1,
                unlocked = hasComeback
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.THREE_DAY_RHYTHM,
                title = "3-Day Rhythm",
                subtitle = "Keep a 3-day streak alive",
                current = stats.streakDays.coerceAtMost(3),
                target = 3,
                unlocked = stats.streakDays >= 3
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.SELF_AWARE,
                title = "Self-Aware",
                subtitle = "Complete 3 daily check-ins",
                current = checkIns.size.coerceAtMost(3),
                target = 3,
                unlocked = checkIns.size >= 3
            ),
            MilestoneBadge(
                id = MilestoneBadgeId.DREAM_KEEPER,
                title = "Dream Keeper",
                subtitle = "Write your \"Why I Started\"",
                current = visionDone,
                target = 1,
                unlocked = visionDone >= 1
            )
        )
    }

    private fun hasComebackGap(logs: List<StudyLog>): Boolean {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dates = logs.mapNotNull { runCatching { fmt.parse(it.studyDate)?.time }.getOrNull() }
            .distinct()
            .sorted()
        if (dates.size < 2) return false
        val dayMs = 86_400_000L
        return dates.zipWithNext().any { (prev, next) -> (next - prev) >= dayMs * 2L }
    }

    private fun computeLearnerInsights(
        logs: List<StudyLog>,
        quizzes: List<QuizResult>,
        chats: List<ChatMessage>,
        checkIns: List<LearnerCheckIn>
    ): LearnerInsights {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val minsByDate = logs.groupBy { it.studyDate }.mapValues { (_, items) -> items.sumOf { it.minutes } }

        val bars = (6 downTo 0).map { daysAgo ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val iso = isoFmt.format(cal.time)
            DailyStudyBar(
                isoDate = iso,
                shortLabel = dayFmt.format(cal.time),
                minutes = minsByDate[iso] ?: 0L
            )
        }
        val activeDays = bars.count { it.minutes > 0L }
        val consistency = ((activeDays / 7f) * 100f).toInt()
        val avgSession = if (logs.isEmpty()) 0 else (logs.sumOf { it.minutes }.toFloat() / logs.size).toInt()

        val quizPcts = quizzes.map { q ->
            ((q.score.toFloat() / q.total.coerceAtLeast(1L)) * 100f).toInt()
        }
        val avgQuiz = if (quizPcts.isEmpty()) 0 else quizPcts.average().toInt()
        // quizzes are DESC by createdAt: first half is newer, second half is older
        val trendDelta = if (quizPcts.size >= 4) {
            val mid = quizPcts.size / 2
            val recent = quizPcts.take(mid).average()
            val older = quizPcts.drop(mid).average()
            (recent - older).toInt()
        } else 0

        // Blend confidence (1..5 -> 20..100) and quiz accuracy % per subject
        val subjects = (logs.map { it.subject } + quizzes.map { it.subject }).distinct()
        val subjectScores = subjects.map { subj ->
            val sLogs = logs.filter { it.subject == subj }
            val sQuizzes = quizzes.filter { it.subject == subj }
            val confScore = if (sLogs.isNotEmpty()) sLogs.map { it.confidence * 20.0 }.average() else null
            val qScore = if (sQuizzes.isNotEmpty()) {
                sQuizzes.map { (it.score.toDouble() / it.total.coerceAtLeast(1L)) * 100.0 }.average()
            } else null
            val combined = when {
                confScore != null && qScore != null -> (confScore * 0.45) + (qScore * 0.55)
                qScore != null -> qScore
                confScore != null -> confScore
                else -> 50.0
            }
            Pair(subj, combined)
        }.sortedBy { it.second }

        val favoriteTeacher = chats
            .filter { it.role == "user" }
            .groupingBy { it.teacherId }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val latestCi = checkIns.firstOrNull()
        val dominantMood = checkIns
            .groupingBy { it.mood }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.let { CheckInMood.fromId(it) }
        val avgEnergy = if (checkIns.isEmpty()) 0f else checkIns.map { it.energy.toFloat() }.average().toFloat()
        val preferredStyle = checkIns
            .groupingBy { it.learningStyle }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.let { LearningStyleOption.fromId(it) }
        val recentChallenge = checkIns.firstOrNull { it.biggestChallenge.isNotBlank() }?.biggestChallenge

        return LearnerInsights(
            last7Days = bars,
            consistencyPercent = consistency,
            avgSessionMinutes = avgSession,
            quizCount = quizzes.size,
            avgQuizPercent = avgQuiz,
            quizTrendDelta = trendDelta,
            strongestSubject = subjectScores.lastOrNull()?.first,
            focusSubject = subjectScores.firstOrNull()?.first,
            favoriteTeacherId = favoriteTeacher,
            latestCheckIn = latestCi,
            dominantMood = dominantMood,
            avgEnergy = avgEnergy,
            preferredLearningStyle = preferredStyle,
            recentChallenge = recentChallenge,
            checkInCount = checkIns.size
        )
    }

    private fun buildRichLearnerSummary(): String {
        val stats = dashboardStats.value
        val insights = learnerInsights.value
        val latestCi = insights.latestCheckIn
        val group = (profileState.value as? UiState.Success)?.data?.studyGroup ?: "undecided"
        val groupChapters = NctbSyllabus.chaptersForGroup(group)
        val statusMap = syllabusStatusMap.value
        val revisedCount = groupChapters.count { statusMap[it.chapterKey] == ChapterStatus.REVISED }
        val learningChapters = groupChapters.filter { statusMap[it.chapterKey] == ChapterStatus.LEARNING }
        val mot = (motivationState.value as? UiState.Success)?.data
        return buildString {
            append("Total=${stats.totalMinutes} min, Today=${stats.todayMinutes} min, Streak=${stats.streakDays}d, Level=${stats.level} (${stats.xp} XP), ")
            append("7dConsistency=${insights.consistencyPercent}%, AvgSession=${insights.avgSessionMinutes}m, ")
            append("Quizzes=${insights.quizCount} (Avg=${insights.avgQuizPercent}%, Trend=${if (insights.quizTrendDelta >= 0) "+" else ""}${insights.quizTrendDelta}%), ")
            append("SyllabusRevised=$revisedCount/${groupChapters.size}, SyllabusLearning=${learningChapters.size}")
            if (learningChapters.isNotEmpty()) {
                val activeList = learningChapters.take(3).joinToString("; ") { "${it.subject} Ch${it.chapterNumber}: ${it.title}" }
                append(" ($activeList)")
            }
            append(", Strongest=${insights.strongestSubject ?: "none yet"}, FocusNeeded=${insights.focusSubject ?: stats.weakestSubject?.subject ?: "none yet"}")
            if (insights.favoriteTeacherId != null) {
                append(", FavoriteMentor=${TeacherPersona.fromId(insights.favoriteTeacherId).displayName}")
            }
            if (latestCi != null) {
                append(", LatestMood=${CheckInMood.fromId(latestCi.mood).label}, Energy=${latestCi.energy}/5")
            }
            if (insights.preferredLearningStyle != null) {
                append(", LearningStyle=${insights.preferredLearningStyle.label} (${insights.preferredLearningStyle.aiHint})")
            }
            if (!insights.recentChallenge.isNullOrBlank()) {
                append(", ReportedChallenge=\"${insights.recentChallenge}\"")
            }
            if (!mot?.visionText.isNullOrBlank()) {
                append(", WhyIStarted=\"${mot?.visionText}\"")
            }
        }
    }
}
