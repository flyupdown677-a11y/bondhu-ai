package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChapterStatus
import com.example.data.NctbSyllabus
import com.example.data.SyllabusChapter
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MarigoldBright
import com.example.ui.theme.MarigoldContainer
import com.example.ui.theme.OnMarigoldContainer
import com.example.ui.theme.SuccessGreen

@Composable
fun SyllabusScreen(
    studyGroup: String,
    statusMap: Map<String, ChapterStatus>,
    onCycleStatus: (SyllabusChapter) -> Unit,
    onAskMentor: (SyllabusChapter) -> Unit,
    onStartQuiz: (SyllabusChapter) -> Unit
) {
    val orderedSubjects = remember(studyGroup) { NctbSyllabus.subjectsForGroup(studyGroup) }
    val groupChapters = remember(studyGroup) { NctbSyllabus.chaptersForGroup(studyGroup) }

    var selectedSubject by remember { mutableStateOf<String?>(null) }
    var selectedStatus by remember { mutableStateOf<ChapterStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val totalGroup = groupChapters.size.coerceAtLeast(1)
    val revisedGroup = groupChapters.count { statusMap[it.chapterKey] == ChapterStatus.REVISED }
    val learningGroup = groupChapters.count { statusMap[it.chapterKey] == ChapterStatus.LEARNING }
    val notStartedGroup = (groupChapters.size - revisedGroup - learningGroup).coerceAtLeast(0)
    val revisedPct = ((revisedGroup.toFloat() / totalGroup.toFloat()) * 100f).toInt()

    val nextUpChapter = remember(groupChapters, statusMap) {
        groupChapters.firstOrNull { statusMap[it.chapterKey] == ChapterStatus.LEARNING }
            ?: groupChapters.firstOrNull {
                (statusMap[it.chapterKey] ?: ChapterStatus.NOT_STARTED) == ChapterStatus.NOT_STARTED
            }
    }

    val filteredChapters by remember(orderedSubjects, selectedSubject, selectedStatus, searchQuery, statusMap) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val subjectRank = orderedSubjects.withIndex().associate { it.value to it.index }
            NctbSyllabus.ALL_CHAPTERS
                .filter { ch ->
                    val status = statusMap[ch.chapterKey] ?: ChapterStatus.NOT_STARTED
                    val matchesSubj = selectedSubject == null || ch.subject == selectedSubject
                    val matchesStatus = selectedStatus == null || status == selectedStatus
                    val matchesQuery = q.isEmpty() ||
                        ch.title.lowercase().contains(q) ||
                        ch.subject.lowercase().contains(q) ||
                        ch.quickTip.lowercase().contains(q)
                    matchesSubj && matchesStatus && matchesQuery
                }
                .sortedWith(compareBy<SyllabusChapter> { subjectRank[it.subject] ?: 99 }.thenBy { it.chapterNumber })
        }
    }

    val groupedChapters = remember(filteredChapters) {
        filteredChapters.groupBy { it.subject }
    }

    val groupLabel = when (studyGroup) {
        "Science" -> "Science"
        "Business Studies" -> "Business"
        "Humanities" -> "Humanities"
        else -> "Core & Explorer"
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Emerald Hero Summary Card
            item {
                SyllabusHeroCard(
                    groupLabel = groupLabel,
                    revisedCount = revisedGroup,
                    learningCount = learningGroup,
                    notStartedCount = notStartedGroup,
                    totalCount = groupChapters.size,
                    revisedPercent = revisedPct
                )
            }

            // Smart Next Up Card
            if (nextUpChapter != null) {
                item {
                    val nextStatus = statusMap[nextUpChapter.chapterKey] ?: ChapterStatus.NOT_STARTED
                    NextUpChapterCard(
                        chapter = nextUpChapter,
                        status = nextStatus,
                        onAdvanceStatus = { onCycleStatus(nextUpChapter) },
                        onAskMentor = { onAskMentor(nextUpChapter) },
                        onStartQuiz = { onStartQuiz(nextUpChapter) }
                    )
                }
            }

            // Search Input
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.syllabus_search_placeholder)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("syllabus_search_input")
                )
            }

            // Subject Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = selectedSubject == null,
                            onClick = { selectedSubject = null },
                            label = { Text("All (${NctbSyllabus.ALL_CHAPTERS.size})") },
                            modifier = Modifier.testTag("syllabus_subject_all")
                        )
                    }
                    items(orderedSubjects) { subject ->
                        val subjChapters = remember(subject) {
                            NctbSyllabus.ALL_CHAPTERS.filter { it.subject == subject }
                        }
                        val doneCount = subjChapters.count { statusMap[it.chapterKey] == ChapterStatus.REVISED }
                        FilterChip(
                            selected = selectedSubject == subject,
                            onClick = {
                                selectedSubject = if (selectedSubject == subject) null else subject
                            },
                            label = { Text("$subject $doneCount/${subjChapters.size}") },
                            modifier = Modifier.testTag("syllabus_subject_${subject.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            // Status Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedStatus == null,
                            onClick = { selectedStatus = null },
                            label = { Text("All Status") }
                        )
                    }
                    items(ChapterStatus.entries) { status ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = {
                                selectedStatus = if (selectedStatus == status) null else status
                            },
                            label = { Text(status.label) },
                            modifier = Modifier.testTag("syllabus_status_filter_${status.id}")
                        )
                    }
                }
            }

            if (filteredChapters.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Checklist,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text("No chapters match your filters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Try clearing your search or picking another subject.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedSubject = null
                                    selectedStatus = null
                                }
                            ) {
                                Text("Clear filters")
                            }
                        }
                    }
                }
            } else {
                groupedChapters.forEach { (subject, chapters) ->
                    val allSubj = NctbSyllabus.ALL_CHAPTERS.filter { it.subject == subject }
                    val revSubj = allSubj.count { statusMap[it.chapterKey] == ChapterStatus.REVISED }
                    val frac = if (allSubj.isEmpty()) 0f else revSubj.toFloat() / allSubj.size.toFloat()

                    item(key = "header_$subject") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = subject,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$revSubj / ${allSubj.size} revised",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }

                    items(chapters, key = { it.chapterKey }) { chapter ->
                        val status = statusMap[chapter.chapterKey] ?: ChapterStatus.NOT_STARTED
                        ChapterChecklistCard(
                            chapter = chapter,
                            status = status,
                            onCycleStatus = { onCycleStatus(chapter) },
                            onAskMentor = { onAskMentor(chapter) },
                            onStartQuiz = { onStartQuiz(chapter) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SyllabusHeroCard(
    groupLabel: String,
    revisedCount: Int,
    learningCount: Int,
    notStartedCount: Int,
    totalCount: Int,
    revisedPercent: Int
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
        color = EmeraldPrimary
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldBright)))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$groupLabel Track Progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = MarigoldBright,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "$revisedPercent% Revised",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$revisedCount of $totalCount core chapters done · Tap any status pill to update",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = MarigoldBright,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            val totalSafe = totalCount.coerceAtLeast(1).toFloat()
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            ) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.22f),
                    size = size,
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                )
                val revisedWidth = (revisedCount / totalSafe) * size.width
                val learningWidth = (learningCount / totalSafe) * size.width
                if (learningWidth > 0f) {
                    drawRect(
                        color = MarigoldBright,
                        topLeft = Offset(revisedWidth, 0f),
                        size = Size(learningWidth, size.height)
                    )
                }
                if (revisedWidth > 0f) {
                    drawRoundRect(
                        color = Color(0xFF7AD8BF),
                        size = Size(revisedWidth, size.height),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroCountChip("Revised: $revisedCount", Color(0xFF7AD8BF).copy(alpha = 0.24f))
                HeroCountChip("Learning: $learningCount", MarigoldBright.copy(alpha = 0.26f))
                HeroCountChip("Left: $notStartedCount", Color.White.copy(alpha = 0.14f))
            }
        }
    }
}

@Composable
private fun HeroCountChip(label: String, bg: Color) {
    Surface(shape = RoundedCornerShape(10.dp), color = bg) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun NextUpChapterCard(
    chapter: SyllabusChapter,
    status: ChapterStatus,
    onAdvanceStatus: () -> Unit,
    onAskMentor: () -> Unit,
    onStartQuiz: () -> Unit
) {
    val isLearning = status == ChapterStatus.LEARNING
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("syllabus_next_up_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLearning) "Continue Learning" else "Recommended Next Up",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${chapter.subject} · Ch ${chapter.chapterNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            Text(
                text = chapter.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = chapter.quickTip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAdvanceStatus,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("syllabus_next_up_advance")
                ) {
                    Icon(
                        imageVector = if (isLearning) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isLearning) "Done" else "Start", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                FilledTonalButton(
                    onClick = onAskMentor,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mentor", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onStartQuiz,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Quiz", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ChapterChecklistCard(
    chapter: SyllabusChapter,
    status: ChapterStatus,
    onCycleStatus: () -> Unit,
    onAskMentor: () -> Unit,
    onStartQuiz: () -> Unit
) {
    val badgeBg by animateColorAsState(
        targetValue = when (status) {
            ChapterStatus.REVISED -> SuccessGreen.copy(alpha = 0.16f)
            ChapterStatus.LEARNING -> MarigoldContainer
            ChapterStatus.NOT_STARTED -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "status_bg"
    )
    val badgeFg by animateColorAsState(
        targetValue = when (status) {
            ChapterStatus.REVISED -> SuccessGreen
            ChapterStatus.LEARNING -> OnMarigoldContainer
            ChapterStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "status_fg"
    )
    val statusIcon = when (status) {
        ChapterStatus.REVISED -> Icons.Rounded.CheckCircle
        ChapterStatus.LEARNING -> Icons.Rounded.Schedule
        ChapterStatus.NOT_STARTED -> Icons.Rounded.RadioButtonUnchecked
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.8.dp)
    ) {
        Column(
            modifier = Modifier.padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = chapter.chapterNumber.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = chapter.quickTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // One-tap cycle status pill with >=48dp touch target
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .clickable(onClick = onCycleStatus)
                        .testTag("chapter_status_${chapter.chapterKey}")
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = "Cycle status: ${status.label}",
                            tint = badgeFg,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onAskMentor,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chapter_ask_${chapter.chapterKey}")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ask Mentor", style = MaterialTheme.typography.labelMedium)
                }
                TextButton(
                    onClick = onStartQuiz,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("chapter_quiz_${chapter.chapterKey}")
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("5-Q Quiz", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
