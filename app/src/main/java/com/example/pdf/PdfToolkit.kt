package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.data.PdfDocItem
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PdfToolkit {
    private const val PDF_FOLDER = "bondhu_pdfs"
    private const val MAX_FILE_BYTES = 25L * 1024L * 1024L

    private fun getPdfDir(context: Context): File =
        File(context.filesDir, PDF_FOLDER).apply { mkdirs() }

    private fun safeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "study_doc_${System.currentTimeMillis()}.pdf" }
        return if (base.lowercase().endsWith(".pdf")) base else "$base.pdf"
    }

    suspend fun listSavedPdfs(context: Context): List<PdfDocItem> = withContext(Dispatchers.IO) {
        val dir = getPdfDir(context)
        dir.listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                PdfDocItem(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    sizeKb = (file.length() / 1024L).coerceAtLeast(1L),
                    pageCount = getPageCount(file)
                )
            } ?: emptyList()
    }

    suspend fun importPdfFromUri(context: Context, uri: Uri): Result<PdfDocItem> = withContext(Dispatchers.IO) {
        try {
            val resolvedName = queryDisplayName(context, uri) ?: "document_${System.currentTimeMillis()}.pdf"
            val targetName = safeFileName(resolvedName)
            val targetFile = File(getPdfDir(context), targetName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                var total = 0L
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_FILE_BYTES) {
                            targetFile.delete()
                            return@withContext Result.failure(IllegalArgumentException("PDF is larger than 25 MB limit."))
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open selected PDF."))

            val pages = getPageCount(targetFile)
            if (pages <= 0) {
                targetFile.delete()
                return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid readable PDF."))
            }

            Result.success(
                PdfDocItem(
                    fileName = targetFile.name,
                    absolutePath = targetFile.absolutePath,
                    sizeKb = (targetFile.length() / 1024L).coerceAtLeast(1L),
                    pageCount = pages
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renderPageBitmap(
        filePath: String,
        pageIndex: Int,
        maxWidthPx: Int = 1080
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val file = File(filePath)
            if (!file.exists()) return@withContext Result.failure(IllegalArgumentException("PDF file missing."))
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) {
                        return@withContext Result.failure(IllegalStateException("PDF has no pages."))
                    }
                    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val scale = maxWidthPx.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetW = (page.width * scale).toInt().coerceIn(320, 1400)
                        val targetH = (page.height * scale).toInt().coerceIn(320, 2000)
                        val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        Result.success(bitmap)
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createStudyNotesPdf(
        context: Context,
        title: String,
        bodyText: String,
        desiredName: String = "bondhu_notes_${System.currentTimeMillis()}.pdf"
    ): Result<PdfDocItem> = withContext(Dispatchers.IO) {
        try {
            val targetName = safeFileName(desiredName)
            val file = File(getPdfDir(context), targetName)
            val doc = PdfDocument()
            val pageW = 595
            val pageH = 842
            val margin = 44f
            val maxLineWidth = pageW - margin * 2

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D4A3E")
                textSize = 18f
                isFakeBoldText = true
            }
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#455751")
                textSize = 10f
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#14211D")
                textSize = 11.5f
            }

            val wrappedLines = wrapText(bodyText, bodyPaint, maxLineWidth)
            val lineHeight = 16.5f
            var pageNumber = 1
            var lineIdx = 0

            while (lineIdx < wrappedLines.size || pageNumber == 1) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                var y = 52f
                if (pageNumber == 1) {
                    canvas.drawText(title.take(60), margin, y, titlePaint)
                    y += 18f
                    canvas.drawText("Generated by Bondhu AI · Class 9 Study Notes", margin, y, metaPaint)
                    y += 12f
                    val rulePaint = Paint().apply {
                        color = Color.parseColor("#F5B841")
                        strokeWidth = 2f
                    }
                    canvas.drawLine(margin, y, pageW - margin, y, rulePaint)
                    y += 22f
                }

                while (lineIdx < wrappedLines.size && y < pageH - 46f) {
                    canvas.drawText(wrappedLines[lineIdx], margin, y, bodyPaint)
                    y += lineHeight
                    lineIdx++
                }

                canvas.drawText("Page $pageNumber", pageW - margin - 40f, pageH - 22f, metaPaint)
                doc.finishPage(page)
                pageNumber++
                if (pageNumber > 20 || lineIdx >= wrappedLines.size) break
            }

            FileOutputStream(file).use { doc.writeTo(it) }
            doc.close()

            Result.success(
                PdfDocItem(
                    fileName = file.name,
                    absolutePath = file.absolutePath,
                    sizeKb = (file.length() / 1024L).coerceAtLeast(1L),
                    pageCount = getPageCount(file)
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePdf(filePath: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (file.exists()) file.delete() else false
    }

    private fun getPageCount(file: File): Int = try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { it.pageCount }
        }
    } catch (_: Exception) {
        0
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val out = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (paragraph.isBlank()) {
                out.add("")
                return@forEach
            }
            val words = paragraph.split(Regex("\\s+"))
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current.clear()
                    current.append(candidate)
                } else {
                    if (current.isNotEmpty()) out.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) out.add(current.toString())
        }
        return out
    }
}
