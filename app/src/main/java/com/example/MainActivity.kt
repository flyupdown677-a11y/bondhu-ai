package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.BondhuAiService
import com.example.data.AppTab
import com.example.data.StudyRepository
import com.example.data.UiState
import com.example.data.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MentorScreen
import androidx.compose.ui.res.stringResource
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SyllabusScreen
import com.example.ui.screens.TeachersScreen
import com.example.ui.theme.BondhuTheme
import com.example.ui.viewmodel.BondhuViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            BondhuTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    BondhuAppRoot()
                }
            }
        }
    }
}

@Composable
private fun BondhuAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            BondhuAuthenticatedShell(
                currentUserId = user.uid,
                initialDisplayName = user.displayName.orEmpty().ifBlank { "Friend" }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BondhuAuthenticatedShell(
    currentUserId: String,
    initialDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BondhuViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BondhuViewModel(
                    repository = StudyRepository(db),
                    aiService = BondhuAiService(),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isTeacherSelectorOpen by viewModel.isTeacherSelectorOpen.collectAsStateWithLifecycle()
    val isSyllabusOpen by viewModel.isSyllabusOpen.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val studyLogsState by viewModel.studyLogsState.collectAsStateWithLifecycle()
    val quizResultsState by viewModel.quizResultsState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val animationsState by viewModel.animationsState.collectAsStateWithLifecycle()
    val activeTeacherMessagesState by viewModel.activeTeacherMessagesState.collectAsStateWithLifecycle()
    val chatCountsByTeacher by viewModel.chatCountsByTeacher.collectAsStateWithLifecycle()
    val checkInsState by viewModel.checkInsState.collectAsStateWithLifecycle()
    val syllabusStatusMap by viewModel.syllabusStatusMap.collectAsStateWithLifecycle()
    val motivationState by viewModel.motivationState.collectAsStateWithLifecycle()
    val milestoneBadges by viewModel.milestoneBadges.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val insights by viewModel.learnerInsights.collectAsStateWithLifecycle()
    val weeklyPlanState by viewModel.weeklyPlanState.collectAsStateWithLifecycle()
    val progressReportState by viewModel.progressReportState.collectAsStateWithLifecycle()

    val selectedTeacher by viewModel.selectedTeacher.collectAsStateWithLifecycle()
    val activeSkill by viewModel.activeSkill.collectAsStateWithLifecycle()
    val chatStreamingState by viewModel.chatStreamingState.collectAsStateWithLifecycle()

    val quizGenState by viewModel.quizGenerationState.collectAsStateWithLifecycle()
    val lastQuizMeta by viewModel.lastQuizMeta.collectAsStateWithLifecycle()
    val cqGenState by viewModel.cqGenerationState.collectAsStateWithLifecycle()
    val cqFeedbackState by viewModel.cqFeedbackState.collectAsStateWithLifecycle()

    val pdfList by viewModel.pdfList.collectAsStateWithLifecycle()
    val pdfAnalysisState by viewModel.pdfAnalysisState.collectAsStateWithLifecycle()
    val animGenState by viewModel.animationGenState.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val studyLogs = (studyLogsState as? UiState.Success)?.data ?: emptyList()
    val quizResults = (quizResultsState as? UiState.Success)?.data ?: emptyList()
    val reminders = (remindersState as? UiState.Success)?.data ?: emptyList()
    val checkIns = (checkInsState as? UiState.Success)?.data ?: emptyList()
    val visionText = (motivationState as? UiState.Success)?.data?.visionText.orEmpty()

    if (profile != null && !profile.onboardingDone) {
        OnboardingScreen(
            initialName = profile.displayName.ifBlank { initialDisplayName },
            initialGroup = profile.studyGroup,
            initialLanguage = profile.preferredLanguage,
            initialGoalMinutes = profile.dailyGoalMinutes,
            onComplete = { name, group, language, goal ->
                viewModel.saveProfile(name, group, language, goal)
            }
        )
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        if (!toastMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(toastMsg!!)
            viewModel.clearToast()
        }
    }

    if (isSyllabusOpen) {
        BackHandler { viewModel.closeSyllabus() }
    } else if (isTeacherSelectorOpen) {
        BackHandler { viewModel.closeTeacherSelector() }
    } else if (activeTab != AppTab.HOME) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

    val tabIcon = { tab: AppTab, selected: Boolean ->
        when (tab) {
            AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
            AppTab.MENTOR -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
            AppTab.LIBRARY -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
            AppTab.QUIZ -> if (selected) Icons.Filled.Quiz else Icons.Outlined.Quiz
            AppTab.PLAN -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = when {
                                isSyllabusOpen -> stringResource(R.string.syllabus_screen_title)
                                isTeacherSelectorOpen -> stringResource(R.string.teachers_screen_title)
                                else -> when (activeTab) {
                                    AppTab.HOME -> "Bondhu AI"
                                    AppTab.MENTOR -> "AI Mentor"
                                    AppTab.LIBRARY -> "Study Library"
                                    AppTab.QUIZ -> "Quiz & CQ"
                                    AppTab.PLAN -> "Progress & Plan"
                                }
                            },
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        when {
                            isSyllabusOpen -> {
                                IconButton(
                                    onClick = viewModel::closeSyllabus,
                                    modifier = Modifier.testTag("syllabus_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                            isTeacherSelectorOpen -> {
                                IconButton(
                                    onClick = viewModel::closeTeacherSelector,
                                    modifier = Modifier.testTag("teacher_selector_back")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail && !isTeacherSelectorOpen && !isSyllabusOpen) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        AppTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    if (isSyllabusOpen) {
                        SyllabusScreen(
                            studyGroup = profile?.studyGroup ?: "undecided",
                            statusMap = syllabusStatusMap,
                            onCycleStatus = viewModel::cycleChapterStatus,
                            onAskMentor = viewModel::askMentorAboutChapter,
                            onStartQuiz = viewModel::startChapterQuiz
                        )
                    } else if (isTeacherSelectorOpen) {
                        TeachersScreen(
                            selectedTeacher = selectedTeacher,
                            preferredLanguage = profile?.preferredLanguage ?: "Banglish",
                            messageCounts = chatCountsByTeacher,
                            onStartChatWithTeacher = { teacher, prompt ->
                                viewModel.chooseTeacherAndStart(teacher, prompt)
                            }
                        )
                    } else when (activeTab) {
                        AppTab.HOME -> HomeScreen(
                            profile = profile,
                            stats = stats,
                            reminders = reminders,
                            latestCheckIn = checkIns.firstOrNull(),
                            syllabusStatusMap = syllabusStatusMap,
                            visionText = visionText,
                            badges = milestoneBadges,
                            onSaveVision = viewModel::saveVisionText,
                            onUseStreakFreeze = viewModel::useStreakFreeze,
                            onCompleteLowEnergyWin = viewModel::completeLowEnergyWin,
                            onSubmitCheckIn = viewModel::submitCheckIn,
                            onNavigateTab = viewModel::selectTab,
                            onLaunchSkill = { skill -> viewModel.openMentorWithSkill(skill, autoSend = true) },
                            onQuickAnimate = { topic, subj ->
                                viewModel.selectTab(AppTab.LIBRARY)
                                viewModel.generateAndSaveAnimation(topic, subj)
                            },
                            onOpenTeacher = { teacher, prompt ->
                                viewModel.openMentorWithPrompt(teacher, prompt)
                            },
                            onOpenTeacherSelector = viewModel::openTeacherSelector,
                            onOpenSyllabus = viewModel::openSyllabus
                        )

                        AppTab.MENTOR -> MentorScreen(
                            messagesState = activeTeacherMessagesState,
                            selectedTeacher = selectedTeacher,
                            activeSkill = activeSkill,
                            streamingState = chatStreamingState,
                            onSelectTeacher = viewModel::selectTeacher,
                            onOpenTeacherSelector = viewModel::openTeacherSelector,
                            onSelectSkill = viewModel::selectSkill,
                            onSendMessage = viewModel::sendChatMessage,
                            onClearChat = viewModel::clearChat,
                            onDismissError = viewModel::dismissChatError,
                            onAnimateConcept = { topic, subj ->
                                viewModel.selectTab(AppTab.LIBRARY)
                                viewModel.generateAndSaveAnimation(topic, subj)
                            }
                        )

                        AppTab.LIBRARY -> LibraryScreen(
                            pdfList = pdfList,
                            pdfAnalysisState = pdfAnalysisState,
                            animationsState = animationsState,
                            animationGenState = animGenState,
                            onPdfListUpdated = viewModel::setPdfList,
                            onAnalyzePdfPage = viewModel::analyzePdfPage,
                            onClearPdfAnalysis = viewModel::clearPdfAnalysis,
                            onGenerateAnimation = viewModel::generateAndSaveAnimation,
                            onClearAnimGen = viewModel::clearAnimationGenState,
                            onDeleteAnimation = viewModel::deleteAnimation
                        )

                        AppTab.QUIZ -> QuizScreen(
                            quizState = quizGenState,
                            lastQuizMeta = lastQuizMeta,
                            cqState = cqGenState,
                            cqFeedbackState = cqFeedbackState,
                            onGenerateQuiz = viewModel::generateQuiz,
                            onResetQuiz = viewModel::resetQuiz,
                            onSaveQuizScore = viewModel::saveQuizScore,
                            onAskTeacherWrongAnswer = viewModel::askTeacherAboutWrongAnswer,
                            onGenerateCq = viewModel::generateCq,
                            onGradeCq = viewModel::gradeCq
                        )

                        AppTab.PLAN -> PlanScreen(
                            profile = profile,
                            stats = stats,
                            insights = insights,
                            checkIns = checkIns,
                            progressReportState = progressReportState,
                            studyLogs = studyLogs,
                            quizResults = quizResults,
                            reminders = reminders,
                            weeklyPlanState = weeklyPlanState,
                            onGenerateWeeklyPlan = viewModel::generateWeeklyPlan,
                            onGenerateProgressReport = viewModel::generateProgressReport,
                            onSubmitCheckIn = viewModel::submitCheckIn,
                            onDeleteCheckIn = viewModel::deleteCheckIn,
                            onAskTeacherFromPlan = viewModel::openMentorWithPrompt,
                            onLogSession = viewModel::logStudySession,
                            onDeleteLog = viewModel::deleteStudyLog,
                            onAddReminder = viewModel::addReminder,
                            onToggleReminder = viewModel::toggleReminder,
                            onDeleteReminder = viewModel::deleteReminder,
                            onSaveProfile = viewModel::saveProfile,
                            onOpenSyllabus = viewModel::openSyllabus,
                            visionText = visionText,
                            badges = milestoneBadges,
                            onUseStreakFreeze = viewModel::useStreakFreeze,
                            onCompleteLowEnergyWin = viewModel::completeLowEnergyWin,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}
