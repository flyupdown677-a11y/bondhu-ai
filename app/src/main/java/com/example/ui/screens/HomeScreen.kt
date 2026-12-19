package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppTab
import com.example.data.ChapterStatus
import com.example.data.CheckInMood
import com.example.data.DashboardStats
import com.example.data.LearnerCheckIn
import com.example.data.LearningStyleOption
import com.example.data.MilestoneBadge
import com.example.data.NctbSyllabus
import com.example.data.StudyConstants
import com.example.data.StudyReminder
import com.example.data.StudySkill
import com.example.data.TeacherPersona
import com.example.data.UserProfile
import com.example.ui.components.DailyCheckInBannerCard
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.EditVisionDialog
import com.example.ui.components.LowEnergyWinDialog
import com.example.ui.components.MilestoneBadgesCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatBadgeCard
import com.example.ui.components.StreakProtectionCard
import com.example.ui.components.TeacherAvatarBadge
import com.example.ui.components.WhyIStartedCard
import com.example.ui.components.openYouTubeSearch
import com.example.ui.components.rememberTeacherAccent
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MarigoldBright

@Composable
fun HomeScreen(
    profile: UserProfile?,
    stats: DashboardStats,
    reminders: List<StudyReminder>,
    latestCheckIn: LearnerCheckIn?,
    syllabusStatusMap: Map<String, ChapterStatus>,
    visionText: String,
    badges: List<MilestoneBadge>,
    onSaveVision: (String) -> Unit,
    onUseStreakFreeze: () -> Unit,
    onCompleteLowEnergyWin: (String, String) -> Unit,
    onSubmitCheckIn: (CheckInMood, Int, LearningStyleOption, String, String) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onLaunchSkill: (StudySkill) -> Unit,
    onQuickAnimate: (String, String) -> Unit,
    onOpenTeacher: (TeacherPersona, String) -> Unit,
    onOpenTeacherSelector: () -> Unit,
    onOpenSyllabus: () -> Unit
) {
    val context = LocalContext.current
    var showCheckInDialog by remember { mutableStateOf(false) }
    var showVisionDialog by remember { mutableStateOf(false) }
    var showLowEnergyDialog by remember { mutableStateOf(false) }
    val name = profile?.displayName?.ifBlank { "Friend" } ?: "Friend"
    val group = profile?.studyGroup?.replaceFirstChar { it.uppercase() } ?: "Undecided"
    val dailyGoal = (profile?.dailyGoalMinutes ?: 60L).coerceAtLeast(10L)
    val goalProgress = (stats.todayMinutes.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    val upcomingReminders = reminders.filter { !it.done }.take(3)
    val isLowMood = latestCheckIn != null && (
        CheckInMood.fromId(latestCheckIn.mood) in setOf(CheckInMood.TIRED, CheckInMood.STRESSED, CheckInMood.CONFUSED) ||
            latestCheckIn.energy <= 2L
        )

    if (showCheckInDialog) {
        DailyCheckInDialog(
            initialCheckIn = latestCheckIn,
            visionText = visionText,
            onDismiss = { showCheckInDialog = false },
            onSubmit = { mood, energy, style, challenge, win ->
                showCheckInDialog = false
                onSubmitCheckIn(mood, energy, style, challenge, win)
            }
        )
    }

    if (showVisionDialog) {
        EditVisionDialog(
            currentText = visionText,
            onDismiss = { showVisionDialog = false },
            onSave = { text ->
                showVisionDialog = false
                onSaveVision(text)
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
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(26.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_study_hero_1797696440009),
                        contentDescription = "Bondhu AI Class 9 study banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = 0.94f),
                                        EmeraldPrimary.copy(alpha = 0.62f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_mentor_avatar_1797696440411),
                                contentDescription = "Bondhu AI mentor",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Assalamu Alaikum, $name!",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Class 9 Track: $group · Level ${stats.level}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MarigoldBright
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Today's goal: ${stats.todayMinutes} / $dailyGoal min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                                Text(
                                    text = "${(goalProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MarigoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { goalProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MarigoldBright,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }

            // Stats 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBadgeCard(
                            label = "Study Streak",
                            value = "${stats.streakDays} day${if (stats.streakDays == 1) "" else "s"}",
                            icon = Icons.Rounded.LocalFireDepartment,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            label = "Total XP",
                            value = "${stats.xp} XP",
                            icon = Icons.Rounded.Bolt,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBadgeCard(
                            label = "Hours Studied",
                            value = String.format("%.1f h", stats.totalMinutes / 60f),
                            icon = Icons.Rounded.Schedule,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeCard(
                            label = "Scholar Level",
                            value = "Level ${stats.level}",
                            icon = Icons.Rounded.Star,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Daily Check-In Card
            item {
                DailyCheckInBannerCard(
                    latestCheckIn = latestCheckIn,
                    onOpenCheckIn = { showCheckInDialog = true }
                )
            }

            // "Why I Started" Personal Vision Card (highlights gently on low-mood check-ins)
            item {
                WhyIStartedCard(
                    visionText = visionText,
                    isLowMood = isLowMood,
                    lowEnergyWinDoneToday = stats.lowEnergyWinToday,
                    onEditVision = { showVisionDialog = true },
                    onStartLowEnergyWin = { showLowEnergyDialog = true }
                )
            }

            // Streak Freeze & Low-Energy 5-Min Win Card
            item {
                StreakProtectionCard(
                    stats = stats,
                    onUseFreeze = onUseStreakFreeze,
                    onStartLowEnergyWin = { showLowEnergyDialog = true }
                )
            }

            // Class 9 Syllabus Checklist Summary Card
            item {
                val trackChapters = remember(profile?.studyGroup) {
                    NctbSyllabus.chaptersForGroup(profile?.studyGroup ?: "undecided")
                }
                val revisedCount = trackChapters.count { syllabusStatusMap[it.chapterKey] == ChapterStatus.REVISED }
                val learningCount = trackChapters.count { syllabusStatusMap[it.chapterKey] == ChapterStatus.LEARNING }
                val totalTrack = trackChapters.size.coerceAtLeast(1)
                val progress = (revisedCount.toFloat() / totalTrack.toFloat()).coerceIn(0f, 1f)
                val nextChapter = remember(trackChapters, syllabusStatusMap) {
                    trackChapters.firstOrNull { syllabusStatusMap[it.chapterKey] == ChapterStatus.LEARNING }
                        ?: trackChapters.firstOrNull {
                            (syllabusStatusMap[it.chapterKey] ?: ChapterStatus.NOT_STARTED) == ChapterStatus.NOT_STARTED
                        }
                }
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Checklist,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(7.dp)
                                            .size(18.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.home_syllabus_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$revisedCount / ${trackChapters.size} revised",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Text(
                            text = if (nextChapter != null) {
                                "Next up: ${nextChapter.subject} — Ch ${nextChapter.chapterNumber}: ${nextChapter.title}" +
                                    if (learningCount > 0) " ($learningCount learning)" else ""
                            } else {
                                "Amazing work! Every core chapter in your track is marked Revised."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        FilledTonalButton(
                            onClick = onOpenSyllabus,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("home_open_syllabus_button")
                        ) {
                            Text(stringResource(R.string.home_syllabus_open))
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Micro-Milestone Badges Card
            if (badges.isNotEmpty()) {
                item {
                    MilestoneBadgesCard(badges = badges)
                }
            }

            // Smart Focus Nudge Card
            item {
                val weak = stats.weakestSubject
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (weak == null) Icons.Rounded.Explore else Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (weak == null) "Ready for your first Class 9 win?" else "Focus suggestion: ${weak.subject}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (weak == null) {
                                "Not sure about Science vs Business Studies vs Humanities? Let Bondhu Mentor interview you with 4 fun questions!"
                            } else {
                                "Your average confidence in ${weak.subject} is ${String.format("%.1f", weak.avgConfidence)}/5. A quick 10-minute session or animation will boost it!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (weak == null) {
                                        onLaunchSkill(StudySkill.GROUP_ADVISOR)
                                    } else {
                                        onOpenTeacher(
                                            TeacherPersona.SCIENCE,
                                            "Help me strengthen Class 9 ${weak.subject} with one easy analogy and 1 quick practice question!"
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("home_primary_cta"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (weak == null) "Pick My Group" else "Practice Now")
                            }
                            FilledTonalButton(
                                onClick = {
                                    onQuickAnimate("Velocity vs Acceleration", "Physics")
                                },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Animate")
                            }
                        }
                    }
                }
            }

            // Specialist Teachers Preview Carousel
            item {
                SectionHeader(
                    title = stringResource(R.string.home_teachers_title),
                    subtitle = stringResource(R.string.home_teachers_subtitle),
                    trailing = {
                        FilledTonalButton(
                            onClick = onOpenTeacherSelector,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("home_browse_teachers_button")
                        ) {
                            Text(
                                text = stringResource(R.string.home_teachers_view_all),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(TeacherPersona.entries.take(4)) { teacher ->
                        val accent = rememberTeacherAccent(teacher)
                        Card(
                            onClick = { onOpenTeacherSelector() },
                            modifier = Modifier
                                .width(156.dp)
                                .testTag("home_teacher_card_${teacher.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TeacherAvatarBadge(
                                    teacher = teacher,
                                    size = 44.dp
                                )
                                Text(
                                    text = teacher.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accent.container
                                ) {
                                    Text(
                                        text = teacher.roleBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent.onContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Skills Carousel
            item {
                SectionHeader(
                    title = "AI Study Skills",
                    subtitle = "Tap any mode to bring in the right skill instantly"
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    items(StudySkill.entries) { skill ->
                        Card(
                            modifier = Modifier
                                .width(176.dp)
                                .clickable { onLaunchSkill(skill) }
                                .testTag("skill_card_${skill.id}"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Psychology,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(7.dp)
                                            .size(18.dp)
                                    )
                                }
                                Text(
                                    text = skill.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = skill.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Reminders
            item {
                SectionHeader(
                    title = "Upcoming Reminders",
                    subtitle = if (upcomingReminders.isEmpty()) "No pending alerts yet" else "${upcomingReminders.size} active",
                    trailing = {
                        FilledTonalButton(
                            onClick = { onNavigateTab(AppTab.PLAN) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Manage", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                )
            }
            if (upcomingReminders.isNotEmpty()) {
                items(upcomingReminders, key = { it.id }) { rem ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rem.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(rem.subject, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = rem.dueTime,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Curated Bangladesh YouTube Channels
            item {
                SectionHeader(
                    title = "Helpful Video Channels",
                    subtitle = "Trusted NCTB Class 9 & international tutorials"
                )
            }
            items(StudyConstants.VIDEO_CHANNELS) { channel ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val targetTopic = stats.weakestSubject?.subject ?: "Physics Chapter 1"
                            openYouTubeSearch(context, "${channel.queryPrefix} $targetTopic")
                        }
                        .testTag("video_channel_${channel.name.lowercase().replace(" ", "_")}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(channel.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(channel.focus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open video search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
