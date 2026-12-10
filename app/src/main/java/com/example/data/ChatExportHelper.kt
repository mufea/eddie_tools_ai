package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ChatExportFormat(
    val extension: String,
    val mimeType: String,
    val displayLabel: String
) {
    PDF("pdf", "application/pdf", "PDF (.pdf)"),
    MARKDOWN("md", "text/markdown", "Markdown (.md)"),
    TXT("txt", "text/plain", "Text (.txt)")
}

data class ChatExportOutcome(
    val fileName: String,
    val savedLocation: String?,
    val shareIntent: Intent?
)

object ChatExportHelper {

    suspend fun exportAndPrepareShare(
        context: Context,
        sessionTitle: String,
        modelName: String,
        messages: List<ChatMessage>,
        format: ChatExportFormat,
        saveToDownloads: Boolean = true
    ): Result<ChatExportOutcome> = withContext(Dispatchers.IO) {
        runCatching {
            val safeBaseTitle = sessionTitle
                .replace(Regex("[^a-zA-Z0-9._-]+"), "_")
                .trim('_')
                .ifBlank { "ProfEddie_Chat" }
                .take(40)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val fileName = "${safeBaseTitle}_$stamp.${format.extension}"

            val bytes = when (format) {
                ChatExportFormat.MARKDOWN -> buildMarkdownTranscript(sessionTitle, modelName, messages).toByteArray(Charsets.UTF_8)
                ChatExportFormat.TXT -> buildPlainTextTranscript(sessionTitle, modelName, messages).toByteArray(Charsets.UTF_8)
                ChatExportFormat.PDF -> buildPdfBytes(sessionTitle, modelName, messages)
            }

            val savedLocation = if (saveToDownloads) {
                saveBytesToDownloads(context, fileName, format.mimeType, bytes)
            } else {
                null
            }

            val shareIntent = createShareIntent(context, fileName, format.mimeType, bytes)
            ChatExportOutcome(
                fileName = fileName,
                savedLocation = savedLocation,
                shareIntent = shareIntent
            )
        }
    }

    private fun buildMarkdownTranscript(
        sessionTitle: String,
        modelName: String,
        messages: List<ChatMessage>
    ): String {
        val exportTime = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
        val msgFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        return buildString {
            appendLine("# ${sessionTitle.ifBlank { "Prof Eddie Conversation" }}")
            appendLine()
            appendLine("- **Model**: $modelName")
            appendLine("- **Exported**: $exportTime")
            appendLine("- **Messages**: ${messages.size}")
            appendLine()
            appendLine("---")
            appendLine()
            messages.forEach { msg ->
                val sender = if (msg.role == Role.USER) "You" else "Prof Eddie"
                val timeStr = runCatching { msgFmt.format(Date(msg.timestamp)) }.getOrDefault("")
                appendLine("### $sender${if (timeStr.isNotBlank()) " · $timeStr" else ""}")
                appendLine()
                appendLine(cleanMessageText(msg.text))
                appendLine()
                appendLine("---")
                appendLine()
            }
            appendLine("*Generated & shared with Prof Eddie AI*")
        }
    }

    private fun buildPlainTextTranscript(
        sessionTitle: String,
        modelName: String,
        messages: List<ChatMessage>
    ): String {
        val exportTime = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
        val msgFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
        return buildString {
            appendLine(sessionTitle.ifBlank { "Prof Eddie Conversation" })
            appendLine("Model: $modelName | Exported: $exportTime")
            appendLine("============================================================")
            appendLine()
            messages.forEach { msg ->
                val sender = if (msg.role == Role.USER) "YOU" else "PROF EDDIE"
                val timeStr = runCatching { msgFmt.format(Date(msg.timestamp)) }.getOrDefault("")
                appendLine("[$sender${if (timeStr.isNotBlank()) " - $timeStr" else ""}]")
                appendLine(cleanMessageText(msg.text))
                appendLine()
                appendLine("------------------------------------------------------------")
                appendLine()
            }
            appendLine("— Generated & shared with Prof Eddie AI")
        }
    }

    private fun buildPdfBytes(
        sessionTitle: String,
        modelName: String,
        messages: List<ChatMessage>
    ): ByteArray {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val contentWidth = (pageWidth - margin * 2).toInt()
        val exportTime = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
        val msgFmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
        }
        val userHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D4ED8")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val modelHeaderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F766E")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
        }
        val dividerPaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            pdf.finishPage(page)
            pageNum++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = margin
        }

        fun drawStaticLayout(text: String, paint: TextPaint, extraSpacingAfter: Float = 8f) {
            val safeText = text.ifBlank { " " }
            val layout = StaticLayout.Builder
                .obtain(safeText, 0, safeText.length, paint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.15f)
                .build()

            var lineIdx = 0
            while (lineIdx < layout.lineCount) {
                val lineHeight = (layout.getLineBottom(lineIdx) - layout.getLineTop(lineIdx)).toFloat()
                if (y + lineHeight > pageHeight - margin) {
                    newPage()
                }
                val start = layout.getLineStart(lineIdx)
                val end = layout.getLineEnd(lineIdx)
                val lineText = safeText.substring(start, end).trimEnd('\n', '\r')
                canvas.drawText(lineText, margin, y - layout.getLineAscent(lineIdx), paint)
                y += lineHeight
                lineIdx++
            }
            y += extraSpacingAfter
        }

        drawStaticLayout(sessionTitle.ifBlank { "Prof Eddie Conversation" }, titlePaint, 4f)
        drawStaticLayout("Model: $modelName  •  Exported: $exportTime", metaPaint, 8f)
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        y += 14f

        messages.forEach { msg ->
            if (y > pageHeight - margin - 48f) {
                newPage()
            }
            val senderLabel = if (msg.role == Role.USER) "YOU" else "PROF EDDIE"
            val timeStr = runCatching { msgFmt.format(Date(msg.timestamp)) }.getOrDefault("")
            val headerPaint = if (msg.role == Role.USER) userHeaderPaint else modelHeaderPaint
            drawStaticLayout("$senderLabel${if (timeStr.isNotBlank()) " · $timeStr" else ""}", headerPaint, 3f)
            drawStaticLayout(cleanMessageText(msg.text), bodyPaint, 10f)
            if (y < pageHeight - margin - 8f) {
                canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
                y += 10f
            }
        }

        if (y > pageHeight - margin - 24f) {
            newPage()
        }
        drawStaticLayout("Generated & shared with Prof Eddie AI", metaPaint, 0f)

        pdf.finishPage(page)
        val out = ByteArrayOutputStream()
        pdf.writeTo(out)
        pdf.close()
        return out.toByteArray()
    }

    private fun cleanMessageText(text: String): String {
        val tokenIndex = listOf("\n\n---\n*Deducted Price:", "\n\n---\n*🪙")
            .map { text.indexOf(it) }
            .filter { it != -1 }
            .minOrNull() ?: -1
        return if (tokenIndex != -1) text.substring(0, tokenIndex).trim() else text.trim()
    }

    private fun saveBytesToDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    "Downloads/$fileName"
                } else {
                    null
                }
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                file.writeBytes(bytes)
                file.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun createShareIntent(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Intent? {
        return try {
            val exportDir = File(context.cacheDir, "exports")
            if (!exportDir.exists()) exportDir.mkdirs()
            val cacheFile = File(exportDir, fileName)
            cacheFile.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cacheFile)
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "$fileName — Prof Eddie AI")
                putExtra(Intent.EXTRA_TEXT, "Shared via Prof Eddie AI")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Exception) {
            null
        }
    }
}
