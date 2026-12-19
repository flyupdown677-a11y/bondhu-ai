package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DashboardStats
import com.example.data.MilestoneBadge
import com.example.data.MilestoneBadgeId
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.MarigoldContainer
import com.example.ui.theme.OnMarigoldContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun WhyIStartedCard(
    visionText: String,
    isLowMood: Boolean,
    lowEnergyWinDoneToday: Boolean,
    onEditVision: () -> Unit,
    onStartLowEnergyWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasVision = visionText.isNotBlank()
    val containerColor = if (isLowMood) {
        MarigoldContainer.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    }
    val contentColor = if (isLowMood) OnMarigoldContainer else MaterialTheme.colorScheme.onTertiaryContainer

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("why_i_started_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isLowMood) "Gentle reminder for a tough day" else "Why I Started",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                }
                IconButton(
                    onClick = onEditVision,
                    modifier = Modifier.testTag("edit_vision_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit Why I Started note",
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (hasVision) {
                Text(
                    text = "\"$visionText\"",
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    color = contentColor
                )
            } else {
                Text(
                    text = "Save your personal goal or dream for Class 9. Bondhu AI will gently remind you here whenever you feel tired, stressed, or stuck.",
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.88f)
                )
            }

            if (isLowMood || !hasVision) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!hasVision) {
                        FilledTonalButton(
                            onClick = onEditVision,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_vision_cta_button")
                        ) {
                            Text("Add My Why")
                        }
                    }
                    if (isLowMood && !lowEnergyWinDoneToday) {
                        Button(
                            onClick = onStartLowEnergyWin,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("low_mood_quick_win_button")
                        ) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Do 5-Min Win")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditVisionDialog(
    currentText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(currentText) }
    val ideas = listOf(
        "Make my parents proud in SSC",
        "Build my own apps someday",
        "Prove to myself I can stay consistent",
        "Keep learning a tiny bit every day"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Why I Started") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Write a short promise to yourself. We'll show it gently whenever your motivation dips.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(220) },
                    label = { Text("Your dream or reason") },
                    placeholder = { Text("e.g., Become a confident learner & make my family proud") },
                    supportingText = { Text("${text.length}/220") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vision_text_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ideas.forEach { idea ->
                        FilterChip(
                            selected = text == idea,
                            onClick = { text = idea },
                            label = { Text(idea, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                modifier = Modifier.testTag("save_vision_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun StreakProtectionCard(
    stats: DashboardStats,
    onUseFreeze: () -> Unit,
    onStartLowEnergyWin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeToday = stats.loggedToday || stats.lowEnergyWinToday || stats.frozenToday
    val statusText = when {
        stats.loggedToday && stats.lowEnergyWinToday -> "5-min win done & streak safe today!"
        stats.loggedToday -> "You showed up today — streak protected!"
        stats.lowEnergyWinToday -> "Low-energy 5-min win done — streak safe!"
        stats.frozenToday -> "Streak frozen today — rest guilt-free."
        stats.canFreezeYesterday -> "Missed yesterday? Freeze it to rescue your streak!"
        else -> "Rough day? Do a 5-min win or use a freeze."
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("streak_protection_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(InfoBlue.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (safeToday) Icons.Rounded.Shield else Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = if (safeToday) SuccessGreen else InfoBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Streak Shield & Low-Energy Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = InfoBlue.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AcUnit,
                            contentDescription = null,
                            tint = InfoBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${stats.freezesRemaining}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InfoBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onStartLowEnergyWin,
                    enabled = !stats.lowEnergyWinToday,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("streak_low_energy_win_button")
                ) {
                    Icon(
                        imageVector = if (stats.lowEnergyWinToday) Icons.Rounded.CheckCircle else Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (stats.lowEnergyWinToday) "Win Done" else "5-Min Win",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onUseFreeze,
                    enabled = (!safeToday || stats.canFreezeYesterday) && stats.freezesRemaining > 0,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("streak_use_freeze_button")
                ) {
                    Icon(Icons.Rounded.AcUnit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            stats.canFreezeYesterday -> "Freeze Yest."
                            stats.frozenToday -> "Frozen"
                            stats.freezesRemaining == 0 -> "0 Left"
                            else -> "Freeze Day"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LowEnergyWinDialog(
    suggestedSubject: String,
    onDismiss: () -> Unit,
    onCompleteWin: (taskTitle: String, subject: String) -> Unit
) {
    val tasks = listOf(
        "Read 1 page or 1 key formula",
        "Watch 5 min of a concept video",
        "Write 3 vocab words or definitions",
        "Solve 1 easy practice question"
    )
    var selectedTask by remember { mutableStateOf(tasks.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("5-Minute Minimum Win") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Showing up tired still counts. Pick one tiny task to keep your streak alive guilt-free (+10 XP).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tasks.forEach { task ->
                        FilterChip(
                            selected = selectedTask == task,
                            onClick = { selectedTask = task },
                            label = { Text(task) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCompleteWin(selectedTask, suggestedSubject) },
                modifier = Modifier.testTag("confirm_low_energy_win_button")
            ) {
                Text("I Did It (+10 XP)")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Not Now") }
        }
    )
}

@Composable
fun MilestoneBadgesCard(
    badges: List<MilestoneBadge>,
    modifier: Modifier = Modifier
) {
    val unlockedCount = badges.count { it.unlocked }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("milestone_badges_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = "Micro-Milestone Badges",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Celebrate every small step along Class 9",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "$unlockedCount / ${badges.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { badge ->
                            MilestoneBadgeTile(
                                badge = badge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneBadgeTile(
    badge: MilestoneBadge,
    modifier: Modifier = Modifier
) {
    val icon = when (badge.id) {
        MilestoneBadgeId.FIRST_SPARK -> Icons.Rounded.Bolt
        MilestoneBadgeId.FIRST_CHAPTER_REVISED -> Icons.Rounded.MenuBook
        MilestoneBadgeId.FIVE_QUIZZES -> Icons.Rounded.Quiz
        MilestoneBadgeId.CURIOUS_MIND -> Icons.Rounded.AutoAwesome
        MilestoneBadgeId.COMEBACK_KID -> Icons.Rounded.Replay
        MilestoneBadgeId.THREE_DAY_RHYTHM -> Icons.Rounded.LocalFireDepartment
        MilestoneBadgeId.SELF_AWARE -> Icons.Rounded.Psychology
        MilestoneBadgeId.DREAM_KEEPER -> Icons.Rounded.Star
    }
    val bg = if (badge.unlocked) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val fg = if (badge.unlocked) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val fraction = (badge.current.toFloat() / badge.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = modifier.alpha(if (badge.unlocked) 1f else 0.78f),
        shape = RoundedCornerShape(16.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (badge.unlocked) SuccessGreen.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (badge.unlocked) SuccessGreen else fg,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = if (badge.unlocked) "Unlocked" else "${badge.current}/${badge.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (badge.unlocked) SuccessGreen else fg,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = badge.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!badge.unlocked) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}
