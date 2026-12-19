package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiProgressReport
import com.example.data.CheckInMood
import com.example.data.DailyStudyBar
import com.example.data.LearnerCheckIn
import com.example.data.LearnerInsights
import com.example.data.LearningStyleOption
import com.example.data.TeacherPersona
import com.example.data.UiState
import com.example.ui.theme.SuccessGreen
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun DailyCheckInBannerCard(
    latestCheckIn: LearnerCheckIn?,
    onOpenCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mood = latestCheckIn?.let { CheckInMood.fromId(it.mood) }
    val style = latestCheckIn?.let { LearningStyleOption.fromId(it.learningStyle) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mood,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (latestCheckIn == null) "How are you feeling today?" else "Mood: ${mood?.label} · Energy ${latestCheckIn.energy}/5",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = if (latestCheckIn == null) {
                        "Quick 5-sec check-in so every AI teacher adapts to you."
                    } else {
                        "Style: ${style?.label} · Bondhu AI adapts to this."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onOpenCheckIn,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("daily_checkin_button")
            ) {
                Text(if (latestCheckIn == null) "Check In" else "Update")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyCheckInDialog(
    initialCheckIn: LearnerCheckIn?,
    visionText: String = "",
    onDismiss: () -> Unit,
    onSubmit: (CheckInMood, Int, LearningStyleOption, String, String) -> Unit
) {
    var mood by remember {
        mutableStateOf(initialCheckIn?.let { CheckInMood.fromId(it.mood) } ?: CheckInMood.MOTIVATED)
    }
    var energy by remember {
        mutableFloatStateOf((initialCheckIn?.energy ?: 4L).toFloat().coerceIn(1f, 5f))
    }
    var style by remember {
        mutableStateOf(initialCheckIn?.let { LearningStyleOption.fromId(it.learningStyle) } ?: LearningStyleOption.EXAMPLES)
    }
    var challenge by remember { mutableStateOf("") }
    var winNote by remember { mutableStateOf("") }
    val isLowMood = mood in setOf(CheckInMood.TIRED, CheckInMood.STRESSED, CheckInMood.CONFUSED) || energy <= 2f

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Learner Check-In") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Share how you learn best today so Bondhu AI adapts your mentors, quizzes, and study plan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("How are you feeling?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CheckInMood.entries.forEach { option ->
                        FilterChip(
                            selected = mood == option,
                            onClick = { mood = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("checkin_mood_${option.id}")
                        )
                    }
                }

                Text("Energy level: ${energy.roundToInt()} / 5", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Slider(
                    value = energy,
                    onValueChange = { energy = it },
                    valueRange = 1f..5f,
                    steps = 3,
                    modifier = Modifier.testTag("checkin_energy_slider")
                )

                if (isLowMood) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkin_low_mood_vision_nudge")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "It's okay to take it slow today.",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = if (visionText.isNotBlank()) {
                                    "Remember why you started: \"$visionText\" — even a guilt-free 5-min win protects your streak."
                                } else {
                                    "A guilt-free 5-minute win or Streak Freeze on Home still keeps your progress safe."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Text("How should teachers explain things?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LearningStyleOption.entries.forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = { style = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("checkin_style_${option.id}")
                        )
                    }
                }

                OutlinedTextField(
                    value = challenge,
                    onValueChange = { challenge = it.take(160) },
                    label = { Text("What feels hardest right now? (optional)") },
                    placeholder = { Text("e.g., Trigonometry formulas, English verbs") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkin_challenge_input")
                )

                OutlinedTextField(
                    value = winNote,
                    onValueChange = { winNote = it.take(200) },
                    label = { Text("Today's small win (optional)") },
                    placeholder = { Text("e.g., Finished 2 pages of Physics!") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkin_win_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(mood, energy.roundToInt(), style, challenge, winNote)
                },
                modifier = Modifier.testTag("checkin_submit_button")
            ) {
                Text("Save Check-In")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun WeeklyActivityChartCard(
    days: List<DailyStudyBar>,
    dailyGoalMinutes: Long,
    consistencyPercent: Int
) {
    val barColor = MaterialTheme.colorScheme.primary
    val todayColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val goalLineColor = MaterialTheme.colorScheme.outline

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Last 7 Days Activity",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Daily goal: $dailyGoalMinutes min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$consistencyPercent% consistent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (days.isEmpty()) {
                Text(
                    text = "Log a study session to watch your weekly rhythm take shape!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val maxMinutes = max(dailyGoalMinutes, days.maxOfOrNull { it.minutes } ?: 0L).coerceAtLeast(30L)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                ) {
                    val goalY = size.height * (1f - (dailyGoalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f))
                    drawLine(
                        color = goalLineColor.copy(alpha = 0.55f),
                        start = Offset(0f, goalY),
                        end = Offset(size.width, goalY),
                        strokeWidth = 2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    val slotWidth = size.width / days.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
                    days.forEachIndexed { idx, day ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        val fillRatio = (day.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                        if (fillRatio > 0f) {
                            val barHeight = (size.height * fillRatio).coerceAtLeast(6.dp.toPx())
                            drawRoundRect(
                                color = if (idx == days.lastIndex) todayColor else barColor,
                                topLeft = Offset(left, size.height - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    days.forEachIndexed { idx, day ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = day.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (idx == days.lastIndex) FontWeight.Bold else FontWeight.Normal,
                                color = if (idx == days.lastIndex) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (day.minutes > 0L) "${day.minutes}m" else "–",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnerFingerprintCard(
    insights: LearnerInsights,
    reportState: UiState<AiProgressReport>?,
    onGenerateReport: () -> Unit,
    onOpenCheckIn: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "What Bondhu Knows About You",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Live signals used to personalize your AI mentors & quizzes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Key Signal Metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniSignalTile(
                    label = "Quiz Avg",
                    value = if (insights.quizCount == 0) "–" else "${insights.avgQuizPercent}%",
                    badge = when {
                        insights.quizTrendDelta > 0 -> "+${insights.quizTrendDelta}%"
                        insights.quizTrendDelta < 0 -> "${insights.quizTrendDelta}%"
                        else -> null
                    },
                    positive = insights.quizTrendDelta >= 0,
                    icon = if (insights.quizTrendDelta >= 0) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown,
                    modifier = Modifier.weight(1f)
                )
                MiniSignalTile(
                    label = "Avg Session",
                    value = if (insights.avgSessionMinutes == 0) "–" else "${insights.avgSessionMinutes}m",
                    badge = null,
                    positive = true,
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.weight(1f)
                )
                MiniSignalTile(
                    label = "Avg Energy",
                    value = if (insights.checkInCount == 0) "–" else String.format("%.1f/5", insights.avgEnergy),
                    badge = null,
                    positive = true,
                    icon = Icons.Rounded.Bolt,
                    modifier = Modifier.weight(1f)
                )
            }

            // Learning Fingerprint Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                insights.strongestSubject?.let { subj ->
                    InsightPill("Strongest: $subj", Icons.Rounded.CheckCircle)
                }
                insights.focusSubject?.let { subj ->
                    if (subj != insights.strongestSubject) {
                        InsightPill("Needs focus: $subj", Icons.Rounded.Insights)
                    }
                }
                insights.preferredLearningStyle?.let { style ->
                    InsightPill("Style: ${style.label}", Icons.Rounded.Psychology)
                }
                insights.dominantMood?.let { mood ->
                    InsightPill("Usual mood: ${mood.label}", Icons.Rounded.Mood)
                }
                insights.favoriteTeacherId?.let { id ->
                    InsightPill("Go-to: ${TeacherPersona.fromId(id).shortName}", Icons.Rounded.School)
                }
            }

            if (!insights.recentChallenge.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Current challenge: \"${insights.recentChallenge}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGenerateReport,
                    enabled = reportState !is UiState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("generate_progress_report_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (reportState is UiState.Loading) "Analyzing..." else "AI Progress Insight")
                }
                FilledTonalButton(
                    onClick = onOpenCheckIn,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Check In")
                }
            }

            when (reportState) {
                null -> Unit
                is UiState.Loading -> LoadingCard("Reading your logs, quizzes & check-ins...")
                is UiState.Error -> ErrorBanner(reportState.message)
                is UiState.Success -> {
                    val report = reportState.data
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = report.headline,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (report.strengths.isNotEmpty()) {
                                Text(
                                    text = "Strengths",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                report.strengths.forEach { line ->
                                    Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            if (report.focusAreas.isNotEmpty()) {
                                Text(
                                    text = "Focus Areas",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                report.focusAreas.forEach { line ->
                                    Text("• $line", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f))
                            Text(
                                text = "Next 15-min step: ${report.nextAction}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSignalTile(
    label: String,
    value: String,
    badge: String?,
    positive: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (positive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (badge != null) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (positive) SuccessGreen else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InsightPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun CheckInHistoryCard(
    checkIn: LearnerCheckIn,
    onDelete: () -> Unit
) {
    val mood = CheckInMood.fromId(checkIn.mood)
    val style = LearningStyleOption.fromId(checkIn.learningStyle)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${mood.label} · Energy ${checkIn.energy}/5 · ${style.label}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(checkIn.checkInDate)
                        if (checkIn.biggestChallenge.isNotBlank()) append(" · Hard: ${checkIn.biggestChallenge}")
                        if (checkIn.winNote.isNotBlank()) append(" · Win: ${checkIn.winNote}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete check-in"
                )
            }
        }
    }
}
