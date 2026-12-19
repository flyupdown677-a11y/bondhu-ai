package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.StudySkill
import com.example.data.TeacherPersona
import com.example.data.UiState
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingCard
import com.example.ui.components.TeacherAvatarBadge
import com.example.ui.components.rememberTeacherAccent

@Composable
fun MentorScreen(
    messagesState: UiState<List<ChatMessage>>,
    selectedTeacher: TeacherPersona,
    activeSkill: StudySkill?,
    streamingState: UiState<String>?,
    onSelectTeacher: (TeacherPersona) -> Unit,
    onOpenTeacherSelector: () -> Unit,
    onSelectSkill: (StudySkill?) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onAnimateConcept: (String, String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(messages.size, streamingState) {
        val total = messages.size + (if (streamingState != null) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Teacher header & selector
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeacherAvatarBadge(
                        teacher = selectedTeacher,
                        size = 42.dp,
                        isSelected = true
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedTeacher.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (messages.isEmpty()) {
                                "${selectedTeacher.roleBadge} · New thread"
                            } else {
                                "${selectedTeacher.roleBadge} · ${messages.size} msg${if (messages.size == 1) "" else "s"}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenTeacherSelector,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("open_teacher_selector_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.teachers_all_button),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear ${selectedTeacher.displayName} thread"
                        )
                    }
                }

                // Teacher Subagent Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TeacherPersona.entries) { teacher ->
                        FilterChip(
                            selected = teacher == selectedTeacher,
                            onClick = { onSelectTeacher(teacher) },
                            label = { Text(teacher.shortName) },
                            modifier = Modifier.testTag("teacher_chip_${teacher.id}")
                        )
                    }
                }

                // Skill Mode Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeSkill != null) {
                        item {
                            InputChip(
                                selected = true,
                                onClick = { onSelectSkill(null) },
                                label = { Text("Skill: ${activeSkill.title}") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear skill",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    } else {
                        items(StudySkill.entries) { skill ->
                            InputChip(
                                selected = false,
                                onClick = { onSelectSkill(skill) },
                                label = { Text(skill.title) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Chat Feed
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            when (messagesState) {
                is UiState.Loading -> Box(Modifier.padding(16.dp)) {
                    LoadingCard("Loading your study conversation...")
                }

                is UiState.Error -> Box(Modifier.padding(16.dp)) {
                    ErrorBanner(messagesState.message)
                }

                is UiState.Success -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (messages.isEmpty() && streamingState == null) {
                            item {
                                EmptyChatCard(
                                    teacher = selectedTeacher,
                                    onQuickPrompt = onSendMessage
                                )
                            }
                        }

                        items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                            ChatBubble(
                                role = msg.role,
                                teacher = TeacherPersona.fromId(msg.teacherId),
                                text = msg.text,
                                onAnimate = {
                                    val topic = msg.text.lineSequence().firstOrNull()?.take(48) ?: "Concept Demo"
                                    onAnimateConcept(topic, if (msg.teacherId == "math") "General Math" else "Physics")
                                }
                            )
                        }

                        when (streamingState) {
                            is UiState.Loading -> item {
                                LoadingCard("${selectedTeacher.displayName} is thinking...")
                            }
                            is UiState.Success -> item {
                                ChatBubble(
                                    role = "model",
                                    teacher = selectedTeacher,
                                    text = streamingState.data,
                                    onAnimate = null
                                )
                            }
                            is UiState.Error -> item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ErrorBanner(streamingState.message)
                                    TextButton(onClick = onDismissError) { Text("Dismiss") }
                                }
                            }
                            null -> Unit
                        }
                    }
                }
            }
        }

        // Input Composer
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            if (activeSkill != null) "Ask using ${activeSkill.title}..."
                            else "Ask ${selectedTeacher.shortName} anything..."
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mentor_chat_input"),
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = if (input.isNotBlank() && streamingState !is UiState.Loading) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = CircleShape
                ) {
                    IconButton(
                        onClick = {
                            if (input.isNotBlank() && streamingState !is UiState.Loading) {
                                val text = input
                                input = ""
                                onSendMessage(text)
                            }
                        },
                        enabled = input.isNotBlank() && streamingState !is UiState.Loading,
                        modifier = Modifier.testTag("mentor_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (input.isNotBlank() && streamingState !is UiState.Loading) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    role: String,
    teacher: TeacherPersona,
    text: String,
    onAnimate: (() -> Unit)?
) {
    val isUser = role == "user"
    val teacherAccent = rememberTeacherAccent(teacher)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            TeacherAvatarBadge(
                teacher = teacher,
                size = 30.dp,
                isSelected = false,
                modifier = Modifier.padding(top = 4.dp, end = 8.dp)
            )
        }
        Surface(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = if (isUser) 0.dp else 1.dp
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (!isUser) {
                    Text(
                        text = "${teacher.displayName} · ${teacher.roleBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = teacherAccent.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                if (!isUser && onAnimate != null && text.length > 60) {
                    TextButton(
                        onClick = onAnimate,
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Animate this", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatCard(
    teacher: TeacherPersona,
    onQuickPrompt: (String) -> Unit
) {
    val starters = teacher.starterPrompts
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Say hi to ${teacher.displayName}!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Ask in English, Bangla, or Banglish — switch teachers or skills anytime above.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            starters.forEach { prompt ->
                Surface(
                    onClick = { onQuickPrompt(prompt) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
