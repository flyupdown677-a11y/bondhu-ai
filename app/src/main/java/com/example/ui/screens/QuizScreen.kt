package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CqChallenge
import com.example.data.QuizDifficulty
import com.example.data.QuizQuestion
import com.example.data.StudyConstants
import com.example.data.TeacherPersona
import com.example.data.UiState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingCard
import com.example.ui.theme.SuccessGreen

@Composable
fun QuizScreen(
    quizState: UiState<List<QuizQuestion>>?,
    lastQuizMeta: Pair<String, String>,
    cqState: UiState<CqChallenge>?,
    cqFeedbackState: UiState<String>?,
    onGenerateQuiz: (String, String, Int, QuizDifficulty) -> Unit,
    onResetQuiz: () -> Unit,
    onSaveQuizScore: (String, String, Int, Int) -> Unit,
    onAskTeacherWrongAnswer: (TeacherPersona, String, String, String, String) -> Unit,
    onGenerateCq: (String, String) -> Unit,
    onGradeCq: (CqChallenge, String) -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = MCQ, 1 = NCTB CQ
    var subject by remember { mutableStateOf("General Math") }
    var topic by remember { mutableStateOf("Algebra Basics") }
    var questionCount by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableStateOf(QuizDifficulty.STANDARD) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("quiz_tab_mcq")
                    ) {
                        Text("Socratic Quiz")
                    }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("quiz_tab_cq")
                    ) {
                        Text("NCTB CQ (ক-ঘ)")
                    }
                }
            }

            // Shared Subject + Topic Selector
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
                        Text("Choose Subject & Chapter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(StudyConstants.SUBJECTS) { s ->
                                FilterChip(
                                    selected = s == subject,
                                    onClick = { subject = s },
                                    label = { Text(s) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Chapter or topic") },
                            placeholder = { Text("e.g., Motion, Equations, Tense") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_topic_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        if (mode == 0) {
                            Text("Difficulty", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QuizDifficulty.entries) { level ->
                                    FilterChip(
                                        selected = difficulty == level,
                                        onClick = { difficulty = level },
                                        label = { Text(level.label) },
                                        modifier = Modifier.testTag("quiz_difficulty_${level.name.lowercase()}")
                                    )
                                }
                            }
                            Text("Length", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(5, 10).forEach { count ->
                                    FilterChip(
                                        selected = questionCount == count,
                                        onClick = { questionCount = count },
                                        label = { Text("$count Questions") },
                                        modifier = Modifier.testTag("quiz_count_$count")
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                if (mode == 0) onGenerateQuiz(subject, topic, questionCount, difficulty)
                                else onGenerateCq(subject, topic)
                            },
                            enabled = (mode == 0 && quizState !is UiState.Loading) ||
                                (mode == 1 && cqState !is UiState.Loading),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_generate_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (mode == 0) "Start $questionCount-Question Quiz" else "Generate NCTB CQ")
                        }
                    }
                }
            }

            if (mode == 0) {
                when (quizState) {
                    null -> Unit
                    is UiState.Loading -> item { LoadingCard("Creating $questionCount ${difficulty.label} Class 9 questions...") }
                    is UiState.Error -> item { ErrorBanner(quizState.message) }
                    is UiState.Success -> item {
                        InteractiveQuizCard(
                            questions = quizState.data,
                            subject = lastQuizMeta.first,
                            chapter = lastQuizMeta.second,
                            onSaveScore = onSaveQuizScore,
                            onAskTeacherWrongAnswer = onAskTeacherWrongAnswer,
                            onRetry = onResetQuiz
                        )
                    }
                }
            } else {
                when (cqState) {
                    null -> Unit
                    is UiState.Loading -> item { LoadingCard("Building an SSC-style Creative Question...") }
                    is UiState.Error -> item { ErrorBanner(cqState.message) }
                    is UiState.Success -> item {
                        CqPracticeCard(
                            cq = cqState.data,
                            feedbackState = cqFeedbackState,
                            onGrade = { ans -> onGradeCq(cqState.data, ans) }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun InteractiveQuizCard(
    questions: List<QuizQuestion>,
    subject: String,
    chapter: String,
    onSaveScore: (String, String, Int, Int) -> Unit,
    onAskTeacherWrongAnswer: (TeacherPersona, String, String, String, String) -> Unit,
    onRetry: () -> Unit
) {
    var qIndex by remember(questions) { mutableIntStateOf(0) }
    var selectedOpt by remember(questions, qIndex) { mutableStateOf<Int?>(null) }
    var showHint by remember(questions, qIndex) { mutableStateOf(false) }
    var score by remember(questions) { mutableIntStateOf(0) }
    var finished by remember(questions) { mutableStateOf(false) }
    var scoreSaved by remember(questions) { mutableStateOf(false) }

    if (finished) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Quiz Complete: $score / ${questions.size}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                val pct = ((score.toFloat() / questions.size.coerceAtLeast(1)) * 100).toInt()
                Text(
                    text = when {
                        pct >= 80 -> "Shabash! You are mastering $chapter!"
                        pct >= 50 -> "Solid effort! Review the hints and try once more."
                        else -> "Great warm-up! Every mistake builds real SSC understanding."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            if (!scoreSaved) {
                                onSaveScore(subject, chapter, score, questions.size)
                                scoreSaved = true
                            }
                        },
                        enabled = !scoreSaved,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (scoreSaved) "Saved!" else "Save Score")
                    }
                    OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Quiz")
                    }
                }
            }
        }
        return
    }

    val current = questions[qIndex]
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
                Text(
                    text = "Question ${qIndex + 1} of ${questions.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Score: $score",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { (qIndex + 1).toFloat() / questions.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Text(
                text = current.question,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (showHint) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(current.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            } else if (selectedOpt == null) {
                TextButton(onClick = { showHint = true }) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Need a hint?")
                }
            }

            current.options.forEachIndexed { idx, opt ->
                val isSelected = selectedOpt == idx
                val isCorrect = idx == current.correctIndex
                val bgColor = when {
                    selectedOpt == null -> MaterialTheme.colorScheme.surfaceContainerLow
                    isCorrect -> SuccessGreen.copy(alpha = 0.16f)
                    isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                }
                Surface(
                    onClick = {
                        if (selectedOpt == null) {
                            selectedOpt = idx
                            if (idx == current.correctIndex) score++
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = bgColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${('A' + idx)}. $opt",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
            }

            if (selectedOpt != null) {
                val chosenIdx = selectedOpt!!
                val isWrong = chosenIdx != current.correctIndex
                if (current.explanation.isNotBlank()) {
                    Text(
                        text = current.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isWrong) {
                    val teacher = remember(subject) { StudyConstants.recommendedTeacherForSubject(subject) }
                    val pickedLabel = current.options.getOrNull(chosenIdx) ?: "Option ${'A' + chosenIdx}"
                    val correctLabel = current.options.getOrNull(current.correctIndex) ?: "Option ${'A' + current.correctIndex}"
                    FilledTonalButton(
                        onClick = {
                            onAskTeacherWrongAnswer(
                                teacher,
                                subject,
                                current.question,
                                pickedLabel,
                                correctLabel
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ask_teacher_wrong_answer")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Ask ${teacher.displayName} to Explain")
                    }
                }
                Button(
                    onClick = {
                        if (qIndex < questions.lastIndex) {
                            qIndex++
                        } else {
                            finished = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (qIndex < questions.lastIndex) "Next Question" else "See Final Score")
                }
            }
        }
    }
}

@Composable
private fun CqPracticeCard(
    cq: CqChallenge,
    feedbackState: UiState<String>?,
    onGrade: (String) -> Unit
) {
    var answer by remember(cq) { mutableStateOf("") }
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
            Text(
                text = "${cq.subject} · ${cq.chapter}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("উদ্দীপক (Stem)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(cq.stem, style = MaterialTheme.typography.bodyMedium)
                }
            }
            CqPartRow("ক (1)", cq.ka)
            CqPartRow("খ (2)", cq.kha)
            CqPartRow("গ (3)", cq.ga)
            CqPartRow("ঘ (4)", cq.gha)

            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Your answer (write ক, খ, গ, or ঘ)") },
                placeholder = { Text("ক) ...\nখ) ...") },
                minLines = 4,
                maxLines = 10,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            Button(
                onClick = { onGrade(answer) },
                enabled = answer.isNotBlank() && feedbackState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (feedbackState is UiState.Loading) "Grading..." else "Grade My Answer")
            }

            when (feedbackState) {
                is UiState.Loading -> LoadingCard("AI examiner is grading your CQ...")
                is UiState.Error -> ErrorBanner(feedbackState.message)
                is UiState.Success -> Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedbackState.data,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun CqPartRow(label: String, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
