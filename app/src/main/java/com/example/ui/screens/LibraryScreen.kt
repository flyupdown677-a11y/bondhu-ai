package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AnimationLesson
import com.example.data.PdfDocItem
import com.example.data.StudyConstants
import com.example.data.UiState
import com.example.pdf.PdfToolkit
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LoadingCard
import com.example.ui.components.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(
    pdfList: List<PdfDocItem>,
    pdfAnalysisState: UiState<String>?,
    animationsState: UiState<List<AnimationLesson>>,
    animationGenState: UiState<AnimationLesson>?,
    onPdfListUpdated: (List<PdfDocItem>) -> Unit,
    onAnalyzePdfPage: (Bitmap, String) -> Unit,
    onClearPdfAnalysis: () -> Unit,
    onGenerateAnimation: (String, String) -> Unit,
    onClearAnimGen: () -> Unit,
    onDeleteAnimation: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(0) } // 0 = PDFs, 1 = Animations

    // PDF viewer state
    var openPdf by remember { mutableStateOf<PdfDocItem?>(null) }
    var currentPage by remember { mutableIntStateOf(0) }
    var renderedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfQuestion by remember { mutableStateOf("") }
    var pdfError by remember { mutableStateOf<String?>(null) }
    var showCreateNotesDialog by remember { mutableStateOf(false) }

    // Animation player state
    var playingAnim by remember { mutableStateOf<AnimationLesson?>(null) }
    var animTopic by remember { mutableStateOf("") }
    var animSubject by remember { mutableStateOf("Physics") }

    // Refresh PDFs on first render
    LaunchedEffect(Unit) {
        onPdfListUpdated(PdfToolkit.listSavedPdfs(context))
    }

    // Auto-open generated animation when ready
    LaunchedEffect(animationGenState) {
        if (animationGenState is UiState.Success) {
            playingAnim = animationGenState.data
            onClearAnimGen()
        }
    }

    // Re-render PDF page when changed
    LaunchedEffect(openPdf, currentPage) {
        val doc = openPdf ?: return@LaunchedEffect
        val result = PdfToolkit.renderPageBitmap(doc.absolutePath, currentPage)
        result.onSuccess { bmp ->
            renderedBitmap = bmp
            pdfError = null
        }.onFailure { err ->
            pdfError = err.localizedMessage ?: "Failed to render PDF page."
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = PdfToolkit.importPdfFromUri(context, uri)
                res.onSuccess { imported ->
                    onPdfListUpdated(PdfToolkit.listSavedPdfs(context))
                    openPdf = imported
                    currentPage = 0
                    onClearPdfAnalysis()
                }.onFailure { err ->
                    pdfError = err.localizedMessage ?: "Could not import PDF."
                }
            }
        }
    }

    // Full-screen Animation Player overlay
    if (playingAnim != null) {
        BackHandler { playingAnim = null }
        AnimationPlayerOverlay(
            lesson = playingAnim!!,
            onClose = { playingAnim = null }
        )
        return
    }

    // Full-screen PDF Viewer overlay
    if (openPdf != null) {
        BackHandler {
            openPdf = null
            renderedBitmap = null
            onClearPdfAnalysis()
        }
        PdfViewerOverlay(
            doc = openPdf!!,
            currentPage = currentPage,
            bitmap = renderedBitmap,
            pdfError = pdfError,
            question = pdfQuestion,
            analysisState = pdfAnalysisState,
            onQuestionChange = { pdfQuestion = it },
            onPrevPage = { if (currentPage > 0) currentPage-- },
            onNextPage = { if (currentPage < openPdf!!.pageCount - 1) currentPage++ },
            onAnalyze = {
                renderedBitmap?.let { onAnalyzePdfPage(it, pdfQuestion) }
            },
            onSaveAnalysisAsPdf = { analysisText ->
                scope.launch {
                    val notesName = "notes_${openPdf!!.fileName.removeSuffix(".pdf")}_p${currentPage + 1}.pdf"
                    PdfToolkit.createStudyNotesPdf(
                        context = context,
                        title = "${openPdf!!.fileName} (Page ${currentPage + 1})",
                        bodyText = analysisText,
                        desiredName = notesName
                    ).onSuccess {
                        onPdfListUpdated(PdfToolkit.listSavedPdfs(context))
                    }
                }
            },
            onClose = {
                openPdf = null
                renderedBitmap = null
                onClearPdfAnalysis()
            }
        )
        return
    }

    if (showCreateNotesDialog) {
        CreateNotesPdfDialog(
            onDismiss = { showCreateNotesDialog = false },
            onCreate = { title, body ->
                showCreateNotesDialog = false
                scope.launch {
                    PdfToolkit.createStudyNotesPdf(
                        context = context,
                        title = title,
                        bodyText = body
                    ).onSuccess { created ->
                        onPdfListUpdated(PdfToolkit.listSavedPdfs(context))
                        openPdf = created
                        currentPage = 0
                    }
                }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("library_tab_pdfs")
                    ) {
                        Text("PDF Tutor")
                    }
                    SegmentedButton(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("library_tab_animations")
                    ) {
                        Text("Animations")
                    }
                }
            }

            if (mode == 0) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("import_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import PDF")
                        }
                        FilledTonalButton(
                            onClick = { showCreateNotesDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("create_notes_pdf_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Notes PDF")
                        }
                    }
                }

                if (pdfError != null) {
                    item { ErrorBanner(pdfError.orEmpty()) }
                }

                item {
                    SectionHeader(
                        title = "Your PDF Library",
                        subtitle = "All PDFs stay private on your device. Tap any page to ask Gemini Vision!"
                    )
                }

                if (pdfList.isEmpty()) {
                    item {
                        EmptyIllustrationCard(
                            title = "No PDFs yet",
                            subtitle = "Import an NCTB textbook chapter or homework worksheet, or export clean study notes as PDF."
                        )
                    }
                } else {
                    items(pdfList, key = { it.absolutePath }) { doc ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    openPdf = doc
                                    currentPage = 0
                                    onClearPdfAnalysis()
                                },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${doc.pageCount} pages · ${doc.sizeKb} KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            PdfToolkit.deletePdf(doc.absolutePath)
                                            onPdfListUpdated(PdfToolkit.listSavedPdfs(context))
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete PDF")
                                }
                            }
                        }
                    }
                }
            } else {
                // Animations Lab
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
                            Text(
                                text = "Animation Lab",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Generate interactive HTML5/Canvas simulations with Play/Pause/Sliders right on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = animTopic,
                                onValueChange = { animTopic = it },
                                label = { Text("Concept to animate") },
                                placeholder = { Text("e.g., Projectile motion, Simple pendulum") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("animation_topic_input"),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(StudyConstants.ANIMATION_PRESETS) { (topic, subj) ->
                                    AssistChip(
                                        onClick = {
                                            animTopic = topic
                                            animSubject = subj
                                        },
                                        label = { Text(topic) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    onGenerateAnimation(
                                        animTopic.ifBlank { "Velocity vs Acceleration" },
                                        animSubject
                                    )
                                },
                                enabled = animationGenState !is UiState.Loading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_animation_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (animationGenState is UiState.Loading) "Building animation..." else "Create Interactive Animation")
                            }
                        }
                    }
                }

                when (animationGenState) {
                    is UiState.Loading -> item { LoadingCard("Animation Designer is coding your interactive lesson...") }
                    is UiState.Error -> item { ErrorBanner(animationGenState.message) }
                    else -> Unit
                }

                item {
                    SectionHeader(
                        title = "Saved Interactive Lessons",
                        subtitle = "Tap any lesson to play offline inside Bondhu AI"
                    )
                }

                when (animationsState) {
                    is UiState.Loading -> item { LoadingCard("Loading saved animations...") }
                    is UiState.Error -> item { ErrorBanner(animationsState.message) }
                    is UiState.Success -> {
                        val list = animationsState.data
                        if (list.isEmpty()) {
                            item {
                                EmptyIllustrationCard(
                                    title = "No animations yet",
                                    subtitle = "Pick a preset like Projectile Motion above and watch Physics come alive!"
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { lesson ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { playingAnim = lesson },
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(
                                                "${lesson.subject} · ${lesson.summary}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onDeleteAnimation(lesson.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete animation")
                                        }
                                    }
                                }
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
private fun EmptyIllustrationCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_lessons_1797696467075),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PdfViewerOverlay(
    doc: PdfDocItem,
    currentPage: Int,
    bitmap: Bitmap?,
    pdfError: String?,
    question: String,
    analysisState: UiState<String>?,
    onQuestionChange: (String) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onAnalyze: () -> Unit,
    onSaveAnalysisAsPdf: (String) -> Unit,
    onClose: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close PDF viewer")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(doc.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Page ${currentPage + 1} of ${doc.pageCount}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onPrevPage, enabled = currentPage > 0) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                }
                IconButton(onClick = onNextPage, enabled = currentPage < doc.pageCount - 1) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                }
            }
        }

        if (pdfError != null) {
            item { ErrorBanner(pdfError) }
        }

        item {
            if (bitmap != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "PDF page ${currentPage + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                LoadingCard("Rendering page ${currentPage + 1}...")
            }
        }

        item {
            OutlinedTextField(
                value = question,
                onValueChange = onQuestionChange,
                label = { Text("Ask AI about this page (optional)") },
                placeholder = { Text("e.g., Explain formula 2 or solve problem #3 step by step") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Button(
                onClick = onAnalyze,
                enabled = bitmap != null && analysisState !is UiState.Loading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (analysisState is UiState.Loading) "Reading page..." else "Explain This Page with AI Vision")
            }
        }

        when (analysisState) {
            is UiState.Loading -> item { LoadingCard("Analyzing textbook page...") }
            is UiState.Error -> item { ErrorBanner(analysisState.message) }
            is UiState.Success -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("AI Page Guide", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(analysisState.data, style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { onSaveAnalysisAsPdf(analysisState.data) }) {
                            Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Explanation as Notes PDF")
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun AnimationPlayerOverlay(
    lesson: AnimationLesson,
    onClose: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close animation player")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(lesson.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(lesson.subject, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.builtInZoomControls = false
                    settings.displayZoomControls = false
                    // Keep player strictly sandboxed to local HTML lesson.
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = true
                    }
                    loadDataWithBaseURL(null, lesson.htmlContent, "text/html", "UTF-8", null)
                }
            },
            update = { webView ->
                webView.tag = lesson.id
            }
        )
    }
}

@Composable
private fun CreateNotesPdfDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Study Notes PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    placeholder = { Text("Physics Ch 2 Formulas") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Notes content") },
                    placeholder = { Text("v = u + at\ns = ut + 0.5at^2...") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(title.ifBlank { "Class 9 Notes" }, body.ifBlank { "Revision notes." }) }
            ) {
                Text("Create PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
