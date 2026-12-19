package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AiProgressReport
import com.example.data.CheckInMood
import com.example.data.DashboardStats
import com.example.data.LearnerCheckIn
import com.example.data.LearnerInsights
import com.example.data.LearningStyleOption
import com.example.data.MilestoneBadge
import com.example.data.QuizResult
import com.example.data.StudyConstants
import com.example.data.StudyLog
import com.example.data.StudyReminder
import com.example.data.SubjectMastery
import com.example.data.TeacherPersona
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WeeklyStudyPlan
import com.example.reminders.cancelStudyReminder
import com.example.reminders.scheduleDailyStudyReminder
import com.example.reminders.showReminderNotification
import com.example.ui.components.CheckInHistoryCard
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LearnerFingerprintCard
import com.example.ui.components.LoadingCard
import com.example.ui.components.LowEnergyWinDialog
import com.example.ui.components.MilestoneBadgesCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StreakProtectionCard
import com.example.ui.components.WeeklyActivityChartCard
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PlanScreen(
    profile: UserProfile?,
    stats: DashboardStats,
    insights: LearnerInsights,
    checkIns: List<LearnerCheckIn>,
    progressReportState: UiState<AiProgressReport>?,
    studyLogs: List<StudyLog>,
    quizResults: List<QuizResult>,
    reminders: List<StudyReminder>,
    weeklyPlanState: UiState<WeeklyStudyPlan>?,
    onGenerateWeeklyPlan: (String) -> Unit,
    onGenerateProgressReport: () -> Unit,
    onSubmitCheckIn: (CheckInMood, Int, LearningStyleOption, String, String) -> Unit,
    onDeleteCheckIn: (String) -> Unit,
    onAskTeacherFromPlan: (TeacherPersona, String) -> Unit,
    onLogSession: (String, String, Int, Int, String) -> Unit,
    onDeleteLog: (String) -> Unit,
    onAddReminder: (String, String, String, (String, String, String, String) -> Unit) -> Unit,
    onToggleReminder: (StudyReminder) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onSaveProfile: (String, String, String, Long) -> Unit,
    onOpenSyllabus: () -> Unit,
    visionText: String,
    badges: List<MilestoneBadge>,
    onUseStreakFreeze: () -> Unit,
    onCompleteLowEnergyWin: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var showLogDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showLowEnergyDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showReminderNotification(context, "Notifications enabled!", "Bondhu AI")
        }
    }

    fun ensureNotificationPermission(onReady: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        onReady()
    }

    if (showLogDialog) {
        LogStudyDialog(
            onDismiss = { showLogDialog = false },
            onSave = { subject, chapter, minutes, confidence, notes ->
                showLogDialog = false
                onLogSession(subject, chapter, minutes, confidence, notes)
            }
        )
    }

    if (showReminderDialog) {
        AddReminderDialog(
            onDismiss = { showReminderDialog = false },
            onSave = { title, subject, dueTime ->
                showReminderDialog = false
                ensureNotificationPermission {
                    onAddReminder(title, subject, dueTime) { id, safeTitle, safeSubject, safeTime ->
                        scheduleDailyStudyReminder(context, id, safeTitle, safeSubject, safeTime)
                    }
                }
            }
        )
    }

    if (showProfileDialog) {
        EditProfileDialog(
            current = profile,
            onDismiss = { showProfileDialog = false },
            onSave = { name, group, lang, goal ->
                showProfileDialog = false
                onSaveProfile(name, group, lang, goal)
            }
        )
    }

    if (showCheckInDialog) {
        DailyCheckInDialog(
            initialCheckIn = checkIns.firstOrNull(),
            visionText = visionText,
            onDismiss = { showCheckInDialog = false },
            onSubmit = { mood, energy, style, challenge, win ->
                showCheckInDialog = false
                onSubmitCheckIn(mood, energy, style, challenge, win)
            }
        )
    }

    if (showLowEnergyDialog) {
        LowEnergyWinDialog(
            suggestedSubject = stats.weakestSubject?.subject ?: "Quick Win",
            onDismiss = { showLowEnergyDialog = false },
            onCompleteWin = { task, subj ->
                showLowEnergyDialog = false
                onCompleteLowEnergyWin(task, subj)
            }
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Action buttons row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showLogDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("log_study_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Log Study")
                    }
                    FilledTonalButton(
                        onClick = { showReminderDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_reminder_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Reminder")
                    }
                }
            }

            // Learner Fingerprint & AI Progress Insight
            item {
                LearnerFingerprintCard(
                    insights = insights,
                    reportState = progressReportState,
                    onGenerateReport = onGenerateProgressReport,
                    onOpenCheckIn = { showCheckInDialog = true }
                )
            }

            // 7-Day Activity Bar Chart
            item {
                WeeklyActivityChartCard(
                    days = insights.last7Days,
                    dailyGoalMinutes = profile?.dailyGoalMinutes ?: 60L,
                    consistencyPercent = insights.consistencyPercent
                )
            }

            // Streak Freeze & Low-Energy Day Mode
            item {
                StreakProtectionCard(
                    stats = stats,
                    onUseFreeze = onUseStreakFreeze,
                    onStartLowEnergyWin = { showLowEnergyDialog = true }
                )
            }

            // Micro-Milestone Badges Gallery
            if (badges.isNotEmpty()) {
                item {
                    MilestoneBadgesCard(badges = badges)
                }
            }

            // Full Class 9 Syllabus Checklist Shortcut
            item {
                Card(
                    onClick = onOpenSyllabus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_open_syllabus_card"),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Open Full Syllabus Checklist",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Track every Class 9 NCTB chapter: Not started → Learning → Revised",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open syllabus checklist",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Smart AI Weekly Study Planner
            item {
                WeeklyPlannerCard(
                    planState = weeklyPlanState,
                    onGeneratePlan = onGenerateWeeklyPlan,
                    onSetDayReminder = { title, subject, time ->
                        ensureNotificationPermission {
                            onAddReminder(title, subject, time) { id, safeTitle, safeSubject, safeTime ->
                                scheduleDailyStudyReminder(context, id, safeTitle, safeSubject, safeTime)
                            }
                        }
                    },
                    onAskTeacher = onAskTeacherFromPlan
                )
            }

            // Subject Mastery Chart
            item {
                SubjectMasteryChartCard(mastery = stats.subjectMastery)
            }

            // Reminders Section
            item {
                SectionHeader(
                    title = "Daily Study Reminders",
                    subtitle = "Scheduled locally on your phone even when closed",
                    trailing = {
                        TextButton(
                            onClick = {
                                ensureNotificationPermission {
                                    showReminderNotification(context, "Keep your Class 9 streak alive!", "Study Check-in")
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test Alert")
                        }
                    }
                )
            }
            if (reminders.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Text(
                            text = "No reminders yet. Add a daily alert like \"Revise Math at 19:00\"!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(reminders, key = { it.id }) { rem ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = rem.done,
                                onCheckedChange = {
                                    onToggleReminder(rem)
                                    if (!rem.done) cancelStudyReminder(context, rem.id)
                                    else scheduleDailyStudyReminder(context, rem.id, rem.title, rem.subject, rem.dueTime)
                                }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rem.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (rem.done) TextDecoration.LineThrough else null,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rem.subject} · ${rem.dueTime}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    cancelStudyReminder(context, rem.id)
                                    onDeleteReminder(rem.id)
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder")
                            }
                        }
                    }
                }
            }

            // Quiz History
            item {
                SectionHeader(title = "Recent Quiz Scores", subtitle = "${quizResults.size} recorded")
            }
            if (quizResults.isNotEmpty()) {
                items(quizResults.take(5), key = { it.id }) { q ->
                    val pct = ((q.score.toFloat() / q.total.coerceAtLeast(1L)) * 100).roundToInt()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${q.subject} · ${q.chapter}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(q.quizDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${q.score}/${q.total} ($pct%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Study Logs
            item {
                SectionHeader(title = "Recent Study Logs", subtitle = "${studyLogs.size} sessions")
            }
            items(studyLogs.take(6), key = { it.id }) { log ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${log.subject} · ${log.chapter}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${log.minutes} min · Confidence ${log.confidence}/5 · ${log.studyDate}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onDeleteLog(log.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete study log")
                        }
                    }
                }
            }

            // Recent Learner Check-Ins (privacy control: delete anytime)
            if (checkIns.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Your Recent Check-Ins",
                        subtitle = "${checkIns.size} saved · Delete anytime"
                    )
                }
                items(checkIns.take(4), key = { it.id }) { ci ->
                    CheckInHistoryCard(
                        checkIn = ci,
                        onDelete = { onDeleteCheckIn(ci.id) }
                    )
                }
            }

            // Profile & Sign Out
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Student Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Name: ${profile?.displayName ?: "Student"}\nGroup: ${profile?.studyGroup ?: "undecided"}\nLanguage: ${profile?.preferredLanguage ?: "Banglish"}\nDaily Goal: ${profile?.dailyGoalMinutes ?: 60} min",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { showProfileDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("edit_profile_button")
                            ) {
                                Text("Edit Profile")
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun SubjectMasteryChartCard(mastery: List<SubjectMastery>) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Subject Confidence", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (mastery.isEmpty()) {
                Text(
                    text = "Log your first study session to see your subject mastery bars here!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                mastery.take(6).forEach { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.subject, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${String.format("%.1f", item.avgConfidence)}/5 · ${item.totalMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val fraction = (item.avgConfidence / 5f).coerceIn(0f, 1f)
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            drawRoundRect(
                                color = trackColor,
                                size = size,
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                            drawRoundRect(
                                color = barColor,
                                size = Size(size.width * fraction, size.height),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogStudyDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, String) -> Unit
) {
    var subject by remember { mutableStateOf("General Math") }
    var chapter by remember { mutableStateOf("") }
    var minutes by remember { mutableFloatStateOf(30f) }
    var confidence by remember { mutableFloatStateOf(3f) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Study Session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyConstants.SUBJECTS) { s ->
                        FilterChip(selected = s == subject, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { chapter = it },
                    label = { Text("Chapter / Topic") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Duration: ${minutes.roundToInt()} min", style = MaterialTheme.typography.labelMedium)
                Slider(value = minutes, onValueChange = { minutes = it }, valueRange = 10f..180f)
                Text("Confidence: ${confidence.roundToInt()} / 5", style = MaterialTheme.typography.labelMedium)
                Slider(value = confidence, onValueChange = { confidence = it }, valueRange = 1f..5f, steps = 3)
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Quick note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(subject, chapter.ifBlank { "General Practice" }, minutes.roundToInt(), confidence.roundToInt(), notes)
                }
            ) {
                Text("Save (+${minutes.roundToInt() * 2} XP)")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WeeklyPlannerCard(
    planState: UiState<WeeklyStudyPlan>?,
    onGeneratePlan: (String) -> Unit,
    onSetDayReminder: (title: String, subject: String, dueTime: String) -> Unit,
    onAskTeacher: (TeacherPersona, String) -> Unit
) {
    var focusMode by remember { mutableStateOf(StudyConstants.WEEKLY_PLAN_MODES.first()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Weekly Study Planner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Saturday–Friday Class 9 plan built around your goal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(StudyConstants.WEEKLY_PLAN_MODES) { mode ->
                    FilterChip(
                        selected = focusMode == mode,
                        onClick = { focusMode = mode },
                        label = { Text(mode) },
                        modifier = Modifier.testTag("plan_mode_${mode.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Button(
                onClick = { onGeneratePlan(focusMode) },
                enabled = planState !is UiState.Loading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("generate_weekly_plan_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (planState) {
                        is UiState.Loading -> "Building your 7-day plan..."
                        is UiState.Success -> "Regenerate 7-Day Plan"
                        else -> "Generate 7-Day Plan"
                    }
                )
            }

            when (planState) {
                null -> Unit
                is UiState.Loading -> LoadingCard("Gemini AI is balancing your Saturday–Friday week...")
                is UiState.Error -> ErrorBanner(planState.message)
                is UiState.Success -> {
                    val plan = planState.data
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = plan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    plan.days.forEachIndexed { idx, day ->
                        val teacher = TeacherPersona.fromId(day.teacherId)
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                        Column(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${day.dayName} · ${day.subject}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "${day.durationMinutes}m · ${day.suggestedTime}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = day.topic,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = day.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        onSetDayReminder("${day.dayName}: ${day.topic}", day.subject, day.suggestedTime)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.AlarmAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Set Alert", style = MaterialTheme.typography.labelSmall)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        onAskTeacher(
                                            teacher,
                                            "Help me start my ${day.dayName} study goal (${day.durationMinutes} min): ${day.subject} — ${day.topic}."
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Ask ${teacher.shortName}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("Physics") }
    var selectedHour by remember { mutableIntStateOf(19) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var showTimePicker by remember { mutableStateOf(false) }

    val formattedTime24 = String.format(Locale.US, "%02d:%02d", selectedHour, selectedMinute)
    val displayTime12 = run {
        val amPm = if (selectedHour >= 12) "PM" else "AM"
        val hour12 = when {
            selectedHour == 0 -> 12
            selectedHour > 12 -> selectedHour - 12
            else -> selectedHour
        }
        String.format(Locale.US, "%d:%02d %s", hour12, selectedMinute, amPm)
    }

    if (showTimePicker) {
        val pickerState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Pick Reminder Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedHour = pickerState.hour
                        selectedMinute = pickerState.minute
                        showTimePicker = false
                    },
                    modifier = Modifier.testTag("time_picker_confirm_button")
                ) {
                    Text("Set Time")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Daily Study Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Reminder title") },
                    placeholder = { Text("Finish Algebra Exercise 3.1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyConstants.SUBJECTS) { s ->
                        FilterChip(selected = s == subject, onClick = { subject = s }, label = { Text(s) })
                    }
                }
                Surface(
                    onClick = { showTimePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_time_picker_trigger")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column {
                                Text(
                                    text = "Reminder Time",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = displayTime12,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.ifBlank { "Study $subject" }, subject, formattedTime24) },
                modifier = Modifier.testTag("save_reminder_button")
            ) {
                Text("Save Reminder")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EditProfileDialog(
    current: UserProfile?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Long) -> Unit
) {
    var name by remember { mutableStateOf(current?.displayName ?: "") }
    var group by remember { mutableStateOf(current?.studyGroup ?: "undecided") }
    var language by remember { mutableStateOf(current?.preferredLanguage ?: "Banglish") }
    var goal by remember { mutableFloatStateOf((current?.dailyGoalMinutes ?: 60L).toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Student Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Class 9 Group", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StudyConstants.STUDY_GROUPS) { g ->
                        FilterChip(selected = g == group, onClick = { group = g }, label = { Text(g) })
                    }
                }
                Text("Preferred AI Language", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudyConstants.LANGUAGES.forEach { l ->
                        FilterChip(selected = l == language, onClick = { language = l }, label = { Text(l) })
                    }
                }
                Text("Daily goal: ${goal.roundToInt()} min", style = MaterialTheme.typography.labelMedium)
                Slider(value = goal, onValueChange = { goal = it }, valueRange = 15f..240f)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name.ifBlank { "Student" }, group, language, goal.roundToInt().toLong()) }) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
