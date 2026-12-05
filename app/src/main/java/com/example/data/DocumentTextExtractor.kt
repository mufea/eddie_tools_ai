package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream

sealed class DocumentExtractionResult {
    data class Success(
        val text: String,
        val fileTypeLabel: String,
        val pageCount: Int? = null,
        val charCount: Int = text.length,
        val wordCount: Int = 0,
        val isTruncated: Boolean = false
    ) : DocumentExtractionResult()

    data class Error(
        val message: String
    ) : DocumentExtractionResult()
}

object DocumentTextExtractor {
    private const val MAX_FILE_BYTES = 25L * 1024L * 1024L // 25 MB
    private const val MAX_PLAIN_TEXT_BYTES = 2 * 1024 * 1024 // 2 MB
    private const val MAX_XML_ENTRY_BYTES = 10 * 1024 * 1024 // 10 MB
    private const val MAX_STORED_CHARS = 100_000

    @Volatile
    private var pdfBoxInitialized = false

    @Synchronized
    private fun ensurePdfBoxInitialized(context: Context) {
        if (!pdfBoxInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
        }
    }

    fun extract(context: Context, uri: Uri, fileName: String): DocumentExtractionResult {
        val declaredSize = queryFileSize(context, uri)
        if (declaredSize != null && declaredSize == 0L) {
            return DocumentExtractionResult.Error("File '$fileName' kosong (0 byte).")
        }
        if (declaredSize != null && declaredSize > MAX_FILE_BYTES) {
            return DocumentExtractionResult.Error("Ukuran file '$fileName' melebihi batas maksimal 25 MB.")
        }

        val mimeType = (context.contentResolver.getType(uri) ?: "").lowercase()
        val lowerName = fileName.lowercase()

        val rawStream = try {
            context.contentResolver.openInputStream(uri)
        } catch (e: SecurityException) {
            return DocumentExtractionResult.Error("Izin akses ke file '$fileName' ditolak. Silakan pilih file ulang.")
        } catch (e: Exception) {
            return DocumentExtractionResult.Error("Tidak dapat membuka file '$fileName': ${e.localizedMessage ?: "kesalahan akses"}")
        } ?: return DocumentExtractionResult.Error("Tidak dapat membuka file '$fileName'. File mungkin sudah dipindahkan atau dihapus.")

        return rawStream.use { stream ->
            val buffered = BufferedInputStream(stream, 64 * 1024)
            buffered.mark(32)
            val header = ByteArray(16)
            val headerRead = buffered.read(header)
            if (headerRead <= 0) {
                return@use DocumentExtractionResult.Error("File '$fileName' kosong atau tidak dapat dibaca.")
            }
            buffered.reset()

            val isPdfMagic = headerRead >= 4 &&
                header[0] == '%'.code.toByte() &&
                header[1] == 'P'.code.toByte() &&
                header[2] == 'D'.code.toByte() &&
                header[3] == 'F'.code.toByte()

            val isZipMagic = headerRead >= 4 &&
                header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte()) &&
                (header[3] == 0x04.toByte() || header[3] == 0x06.toByte() || header[3] == 0x08.toByte())

            val isOle2Magic = headerRead >= 8 &&
                header[0] == 0xD0.toByte() &&
                header[1] == 0xCF.toByte() &&
                header[2] == 0x11.toByte() &&
                header[3] == 0xE0.toByte() &&
                header[4] == 0xA1.toByte() &&
                header[5] == 0xB1.toByte() &&
                header[6] == 0x1A.toByte() &&
                header[7] == 0xE1.toByte()

            val isRtfMagic = headerRead >= 5 &&
                header[0] == '{'.code.toByte() &&
                header[1] == '\\'.code.toByte() &&
                header[2] == 'r'.code.toByte() &&
                header[3] == 't'.code.toByte() &&
                header[4] == 'f'.code.toByte()

            val isPdf = isPdfMagic || lowerName.endsWith(".pdf") || mimeType.contains("pdf")
            val isDocx = lowerName.endsWith(".docx") ||
                lowerName.endsWith(".docm") ||
                mimeType.contains("wordprocessingml")
            val isXlsx = lowerName.endsWith(".xlsx") ||
                lowerName.endsWith(".xlsm") ||
                mimeType.contains("spreadsheetml")
            val isPptx = lowerName.endsWith(".pptx") ||
                lowerName.endsWith(".pptm") ||
                mimeType.contains("presentationml")
            val isLegacyDoc = !isDocx && (lowerName.endsWith(".doc") || mimeType == "application/msword")
            val isLegacyXls = !isXlsx && (lowerName.endsWith(".xls") || mimeType == "application/vnd.ms-excel")
            val isLegacyPpt = !isPptx && (lowerName.endsWith(".ppt") || mimeType == "application/vnd.ms-powerpoint")

            when {
                isPdf -> extractPdf(context, buffered, fileName)
                isDocx || isXlsx || isPptx -> {
                    if (isOle2Magic) {
                        DocumentExtractionResult.Error(
                            "File '$fileName' terenkripsi/dilindungi kata sandi atau bukan format Office OOXML standar."
                        )
                    } else when {
                        isDocx -> extractDocx(buffered, fileName)
                        isXlsx -> extractXlsx(buffered, fileName)
                        else -> extractPptx(buffered, fileName)
                    }
                }
                isLegacyDoc -> {
                    when {
                        isZipMagic -> extractOfficeZipAuto(buffered, fileName)
                        isRtfMagic -> extractRtf(buffered, fileName)
                        isOle2Magic -> DocumentExtractionResult.Error(
                            "Format Word lama (.doc biner) belum didukung. Simpan ulang sebagai .docx atau .pdf terlebih dahulu."
                        )
                        else -> extractPlainText(buffered, fileName, header, headerRead)
                    }
                }
                isLegacyXls -> {
                    when {
                        isZipMagic -> extractOfficeZipAuto(buffered, fileName)
                        isOle2Magic -> DocumentExtractionResult.Error(
                            "Format Excel lama (.xls biner) belum didukung. Simpan ulang sebagai .xlsx atau .csv terlebih dahulu."
                        )
                        else -> extractPlainText(buffered, fileName, header, headerRead)
                    }
                }
                isLegacyPpt -> {
                    when {
                        isZipMagic -> extractOfficeZipAuto(buffered, fileName)
                        isOle2Magic -> DocumentExtractionResult.Error(
                            "Format PowerPoint lama (.ppt biner) belum didukung. Simpan ulang sebagai .pptx atau .pdf terlebih dahulu."
                        )
                        else -> extractPlainText(buffered, fileName, header, headerRead)
                    }
                }
                isRtfMagic -> extractRtf(buffered, fileName)
                isZipMagic -> extractOfficeZipAuto(buffered, fileName)
                isOle2Magic -> DocumentExtractionResult.Error(
                    "Format dokumen Office biner lama pada '$fileName' belum didukung. Gunakan format .docx, .xlsx, .pptx, .pdf, atau teks."
                )
                else -> extractPlainText(buffered, fileName, header, headerRead)
            }
        }
    }

    private fun queryFileSize(context: Context, uri: Uri): Long? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx != -1 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractPdf(context: Context, inputStream: InputStream, fileName: String): DocumentExtractionResult {
        return try {
            ensurePdfBoxInitialized(context)
            val document = PDDocument.load(inputStream)
            try {
                val pageCount = document.numberOfPages
                if (pageCount <= 0) {
                    return DocumentExtractionResult.Error("File PDF '$fileName' tidak memiliki halaman.")
                }
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                val raw = stripper.getText(document) ?: ""
                val cleaned = normalizeExtractedText(raw)
                if (cleaned.isBlank()) {
                    return DocumentExtractionResult.Error(
                        "PDF '$fileName' ($pageCount halaman) tidak memiliki teks yang dapat diekstrak (kemungkinan berupa dokumen hasil scan/gambar)."
                    )
                }
                buildSuccessResult(
                    text = cleaned,
                    fileTypeLabel = "PDF",
                    pageCount = pageCount
                )
            } finally {
                try {
                    document.close()
                } catch (_: Exception) {
                }
            }
        } catch (_: InvalidPasswordException) {
            DocumentExtractionResult.Error("File PDF '$fileName' dilindungi kata sandi dan tidak dapat dibuka.")
        } catch (e: OutOfMemoryError) {
            DocumentExtractionResult.Error("File PDF '$fileName' terlalu besar atau kompleks untuk diproses di perangkat.")
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "struktur PDF rusak atau tidak valid"
            DocumentExtractionResult.Error("Gagal membaca PDF '$fileName': $detail.")
        }
    }

    private fun readZipEntries(
        inputStream: InputStream,
        predicate: (String) -> Boolean
    ): Map<String, ByteArray> {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name.replace('\\', '/')
                    if (predicate(name.lowercase())) {
                        entries[name] = readBoundedBytes(zis, MAX_XML_ENTRY_BYTES)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return entries
    }

    private fun extractOfficeZipAuto(inputStream: InputStream, fileName: String): DocumentExtractionResult {
        return try {
            val entries = readZipEntries(inputStream) { lower ->
                lower.startsWith("word/") || lower.startsWith("xl/") || lower.startsWith("ppt/")
            }
            val keysLower = entries.keys.map { it.lowercase() }.toSet()
            when {
                "word/document.xml" in keysLower -> extractDocxFromEntries(entries, fileName)
                keysLower.any { it.startsWith("xl/worksheets/") && it.endsWith(".xml") } ->
                    extractXlsxFromEntries(entries, fileName)
                keysLower.any { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") } ->
                    extractPptxFromEntries(entries, fileName)
                else -> DocumentExtractionResult.Error(
                    "File '$fileName' adalah arsip terkompresi yang bukan dokumen DOCX, XLSX, atau PPTX."
                )
            }
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "arsip rusak atau tidak didukung"
            DocumentExtractionResult.Error("Gagal membaca arsip '$fileName': $detail.")
        }
    }

    private fun extractDocx(inputStream: InputStream, fileName: String): DocumentExtractionResult {
        return try {
            val entries = readZipEntries(inputStream) { lower ->
                lower == "word/document.xml" ||
                    (lower.startsWith("word/header") && lower.endsWith(".xml")) ||
                    (lower.startsWith("word/footer") && lower.endsWith(".xml")) ||
                    lower == "word/footnotes.xml" ||
                    lower == "word/endnotes.xml"
            }
            extractDocxFromEntries(entries, fileName)
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "arsip DOCX rusak atau tidak didukung"
            DocumentExtractionResult.Error("Gagal membaca DOCX '$fileName': $detail.")
        }
    }

    private fun extractDocxFromEntries(entries: Map<String, ByteArray>, fileName: String): DocumentExtractionResult {
        val byLower = entries.entries.associate { it.key.lowercase() to it.value }
        val mainXml = byLower["word/document.xml"]
            ?: return DocumentExtractionResult.Error(
                "File '$fileName' bukan dokumen DOCX yang valid (word/document.xml tidak ditemukan)."
            )

        val parts = mutableListOf<String>()
        byLower.entries
            .filter { it.key.startsWith("word/header") && it.key.endsWith(".xml") }
            .sortedBy { it.key }
            .forEach { (_, bytes) ->
                val text = parseWordprocessingXml(bytes)
                if (text.isNotBlank()) parts.add(text)
            }
        val bodyText = parseWordprocessingXml(mainXml)
        if (bodyText.isNotBlank()) parts.add(bodyText)
        byLower["word/footnotes.xml"]?.let { bytes ->
            val text = parseWordprocessingXml(bytes)
            if (text.isNotBlank()) parts.add(text)
        }
        byLower["word/endnotes.xml"]?.let { bytes ->
            val text = parseWordprocessingXml(bytes)
            if (text.isNotBlank()) parts.add(text)
        }
        byLower.entries
            .filter { it.key.startsWith("word/footer") && it.key.endsWith(".xml") }
            .sortedBy { it.key }
            .forEach { (_, bytes) ->
                val text = parseWordprocessingXml(bytes)
                if (text.isNotBlank()) parts.add(text)
            }

        val combined = normalizeExtractedText(parts.joinToString("\n\n"))
        if (combined.isBlank()) {
            return DocumentExtractionResult.Error(
                "Dokumen DOCX '$fileName' tidak mengandung teks yang dapat dibaca (kemungkinan kosong atau hanya berisi gambar)."
            )
        }

        return buildSuccessResult(
            text = combined,
            fileTypeLabel = "DOCX"
        )
    }

    private fun extractXlsx(inputStream: InputStream, fileName: String): DocumentExtractionResult {
        return try {
            val entries = readZipEntries(inputStream) { lower ->
                lower == "xl/workbook.xml" ||
                    lower == "xl/_rels/workbook.xml.rels" ||
                    lower == "xl/sharedstrings.xml" ||
                    (lower.startsWith("xl/worksheets/") && lower.endsWith(".xml"))
            }
            extractXlsxFromEntries(entries, fileName)
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "arsip XLSX rusak atau tidak didukung"
            DocumentExtractionResult.Error("Gagal membaca XLSX '$fileName': $detail.")
        }
    }

    private fun extractXlsxFromEntries(entries: Map<String, ByteArray>, fileName: String): DocumentExtractionResult {
        val byLower = entries.entries.associate { it.key.lowercase() to it.value }
        val worksheetEntries = byLower.entries
            .filter { it.key.startsWith("xl/worksheets/") && it.key.endsWith(".xml") }
            .associate { it.key to it.value }

        if (worksheetEntries.isEmpty()) {
            return DocumentExtractionResult.Error(
                "File '$fileName' bukan dokumen Excel XLSX yang valid (worksheet tidak ditemukan)."
            )
        }

        val sharedStrings = byLower["xl/sharedstrings.xml"]?.let { parseXlsxSharedStrings(it) } ?: emptyList()
        val relTargets = byLower["xl/_rels/workbook.xml.rels"]?.let { parseRelationshipsXml(it, "xl/") } ?: emptyMap()
        val orderedSheets = byLower["xl/workbook.xml"]?.let { parseWorkbookSheetsXml(it, relTargets) } ?: emptyList()

        val resolvedSheets: List<Pair<String, ByteArray>> = if (orderedSheets.isNotEmpty()) {
            orderedSheets.mapNotNull { (sheetName, pathLower) ->
                worksheetEntries[pathLower]?.let { sheetName to it }
            }.ifEmpty {
                sortedNumericEntries(worksheetEntries).mapIndexed { index, (_, bytes) ->
                    "Sheet ${index + 1}" to bytes
                }
            }
        } else {
            sortedNumericEntries(worksheetEntries).mapIndexed { index, (_, bytes) ->
                "Sheet ${index + 1}" to bytes
            }
        }

        val sheetBlocks = mutableListOf<String>()
        for ((sheetName, sheetBytes) in resolvedSheets) {
            val tableText = parseXlsxWorksheetXml(sheetBytes, sharedStrings)
            if (tableText.isNotBlank()) {
                sheetBlocks.add("[Sheet: $sheetName]\n$tableText")
            }
        }

        val combined = normalizeExtractedText(sheetBlocks.joinToString("\n\n"))
        if (combined.isBlank()) {
            return DocumentExtractionResult.Error(
                "Spreadsheet XLSX '$fileName' kosong atau tidak memiliki sel berisi data/teks."
            )
        }

        return buildSuccessResult(
            text = combined,
            fileTypeLabel = "XLSX",
            pageCount = resolvedSheets.size
        )
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val strings = mutableListOf<String>()
        val current = StringBuilder()
        var insideSi = false
        var insideT = false
        var skipDepth = 0

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name?.substringAfter(':')?.lowercase()) {
                        "si" -> {
                            insideSi = true
                            current.setLength(0)
                        }
                        "rph" -> if (insideSi) skipDepth++
                        "t" -> if (insideSi && skipDepth == 0) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (insideSi && insideT && skipDepth == 0) {
                        current.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name?.substringAfter(':')?.lowercase()) {
                        "rph" -> if (skipDepth > 0) skipDepth--
                        "t" -> insideT = false
                        "si" -> {
                            if (insideSi) {
                                strings.add(current.toString())
                                insideSi = false
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return strings
    }

    private fun parseRelationshipsXml(xmlBytes: ByteArray, basePrefix: String): Map<String, String> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val rels = mutableMapOf<String, String>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG &&
                parser.name?.substringAfter(':')?.lowercase() == "relationship"
            ) {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) {
                    val normalized = normalizeZipRelativePath(basePrefix, target).lowercase()
                    rels[id] = normalized
                }
            }
            eventType = parser.next()
        }
        return rels
    }

    private fun parseWorkbookSheetsXml(
        xmlBytes: ByteArray,
        relTargets: Map<String, String>
    ): List<Pair<String, String>> {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val sheets = mutableListOf<Pair<String, String>>()
        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG &&
                parser.name?.substringAfter(':')?.lowercase() == "sheet"
            ) {
                val name = parser.getAttributeValue(null, "name") ?: "Sheet"
                val relId = parser.getAttributeValue(null, "r:id")
                    ?: (0 until parser.attributeCount).firstOrNull {
                        parser.getAttributeName(it).substringAfter(':').equals("id", ignoreCase = true)
                    }?.let { parser.getAttributeValue(it) }
                val target = relId?.let { relTargets[it] }
                if (!target.isNullOrBlank()) {
                    sheets.add(name to target)
                }
            }
            eventType = parser.next()
        }
        return sheets
    }

    private fun parseXlsxWorksheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): String {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val sheetOut = StringBuilder()
        val rowCells = sortedMapOf<Int, String>()
        var insideRow = false
        var insideCell = false
        var cellType = ""
        var cellColIndex = 0
        var nextSequentialCol = 0
        var insideV = false
        var insideIs = false
        var insideT = false
        var skipRphDepth = 0
        val vBuffer = StringBuilder()
        val inlineBuffer = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name?.substringAfter(':')?.lowercase()) {
                        "row" -> {
                            insideRow = true
                            rowCells.clear()
                            nextSequentialCol = 0
                        }
                        "c" -> if (insideRow) {
                            insideCell = true
                            cellType = (parser.getAttributeValue(null, "t") ?: "").lowercase()
                            val ref = parser.getAttributeValue(null, "r")
                            cellColIndex = parseColumnIndexFromRef(ref) ?: nextSequentialCol
                            nextSequentialCol = cellColIndex + 1
                            vBuffer.setLength(0)
                            inlineBuffer.setLength(0)
                        }
                        "v" -> if (insideCell) insideV = true
                        "is" -> if (insideCell) insideIs = true
                        "rph" -> if (insideIs) skipRphDepth++
                        "t" -> if (insideIs && skipRphDepth == 0) insideT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text ?: ""
                    if (insideCell) {
                        if (insideV) vBuffer.append(text)
                        if (insideIs && insideT && skipRphDepth == 0) inlineBuffer.append(text)
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name?.substringAfter(':')?.lowercase()) {
                        "rph" -> if (skipRphDepth > 0) skipRphDepth--
                        "t" -> insideT = false
                        "is" -> insideIs = false
                        "v" -> insideV = false
                        "c" -> if (insideCell) {
                            val rawVal = vBuffer.toString()
                            val resolved = when (cellType) {
                                "s" -> {
                                    val idx = rawVal.trim().toIntOrNull()
                                    if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else rawVal
                                }
                                "inlinestr" -> inlineBuffer.toString()
                                "b" -> when (rawVal.trim()) {
                                    "1" -> "TRUE"
                                    "0" -> "FALSE"
                                    else -> rawVal
                                }
                                else -> rawVal
                            }.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim()

                            if (resolved.isNotEmpty()) {
                                rowCells[cellColIndex] = resolved
                            }
                            insideCell = false
                        }
                        "row" -> if (insideRow) {
                            if (rowCells.isNotEmpty()) {
                                val rowLine = StringBuilder()
                                var prevCol = rowCells.firstKey()
                                for ((col, value) in rowCells) {
                                    if (rowLine.isNotEmpty()) {
                                        val gap = (col - prevCol).coerceIn(1, 6)
                                        repeat(gap) { rowLine.append('\t') }
                                    }
                                    rowLine.append(value)
                                    prevCol = col
                                }
                                sheetOut.append(rowLine).append('\n')
                            }
                            insideRow = false
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return sheetOut.toString()
    }

    private fun parseColumnIndexFromRef(cellRef: String?): Int? {
        if (cellRef.isNullOrBlank()) return null
        var col = 0
        var hasLetter = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                hasLetter = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                hasLetter = true
            } else {
                break
            }
        }
        return if (hasLetter) col - 1 else null
    }

    private fun extractPptx(inputStream: InputStream, fileName: String): DocumentExtractionResult {
        return try {
            val entries = readZipEntries(inputStream) { lower ->
                (lower.startsWith("ppt/slides/slide") && lower.endsWith(".xml")) ||
                    (lower.startsWith("ppt/slides/_rels/slide") && lower.endsWith(".xml.rels")) ||
                    (lower.startsWith("ppt/notesslides/notesslide") && lower.endsWith(".xml"))
            }
            extractPptxFromEntries(entries, fileName)
        } catch (e: Exception) {
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "arsip PPTX rusak atau tidak didukung"
            DocumentExtractionResult.Error("Gagal membaca PPTX '$fileName': $detail.")
        }
    }

    private fun extractPptxFromEntries(entries: Map<String, ByteArray>, fileName: String): DocumentExtractionResult {
        val byLower = entries.entries.associate { it.key.lowercase() to it.value }
        val slideEntries = sortedNumericEntries(
            byLower.filterKeys { it.startsWith("ppt/slides/slide") && it.endsWith(".xml") }
        )

        if (slideEntries.isEmpty()) {
            return DocumentExtractionResult.Error(
                "File '$fileName' bukan presentasi PowerPoint PPTX yang valid (slide tidak ditemukan)."
            )
        }

        val slideBlocks = mutableListOf<String>()
        slideEntries.forEachIndexed { index, (slidePath, slideBytes) ->
            val slideNum = extractTrailingNumber(slidePath) ?: (index + 1)
            val slideText = normalizeExtractedText(parseDrawingMlXml(slideBytes))

            val slideFileName = slidePath.substringAfterLast('/')
            val relsPath = "ppt/slides/_rels/$slideFileName.rels"
            val notesText = byLower[relsPath]?.let { relsBytes ->
                val relTargets = parseRelationshipsXml(relsBytes, "ppt/slides/")
                val notePath = relTargets.values.firstOrNull {
                    it.startsWith("ppt/notesslides/") && it.endsWith(".xml")
                }
                notePath?.let { byLower[it] }?.let { noteBytes ->
                    normalizeExtractedText(parseDrawingMlXml(noteBytes))
                }
            }.orEmpty()

            if (slideText.isNotBlank() || notesText.isNotBlank()) {
                val block = buildString {
                    append("[Slide $slideNum]")
                    if (slideText.isNotBlank()) {
                        append('\n').append(slideText)
                    }
                    if (notesText.isNotBlank()) {
                        append("\n[Speaker Notes]\n").append(notesText)
                    }
                }
                slideBlocks.add(block)
            }
        }

        val combined = normalizeExtractedText(slideBlocks.joinToString("\n\n"))
        if (combined.isBlank()) {
            return DocumentExtractionResult.Error(
                "Presentasi PPTX '$fileName' (${slideEntries.size} slide) tidak mengandung teks yang dapat dibaca (kemungkinan hanya berisi gambar/grafis)."
            )
        }

        return buildSuccessResult(
            text = combined,
            fileTypeLabel = "PPTX",
            pageCount = slideEntries.size
        )
    }

    private fun parseDrawingMlXml(xmlBytes: ByteArray): String {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val sb = StringBuilder()
        var inTextTag = false

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    when (parser.name?.substringAfter(':')?.lowercase()) {
                        "t" -> inTextTag = true
                        "tab" -> sb.append('\t')
                        "br" -> sb.append('\n')
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inTextTag) {
                        sb.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name?.substringAfter(':')?.lowercase()) {
                        "t" -> inTextTag = false
                        "tc" -> if (sb.isNotEmpty() && sb.last() != '\t' && sb.last() != '\n') sb.append('\t')
                        "tr", "p" -> if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    }
                }
            }
            eventType = parser.next()
        }
        return sb.toString()
    }

    private fun normalizeZipRelativePath(basePrefix: String, target: String): String {
        val cleanTarget = target.replace('\\', '/')
        if (cleanTarget.startsWith("/")) {
            return cleanTarget.removePrefix("/")
        }
        val combined = if (cleanTarget.startsWith(basePrefix, ignoreCase = true)) {
            cleanTarget
        } else {
            "$basePrefix$cleanTarget"
        }
        val segments = mutableListOf<String>()
        for (part in combined.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (segments.isNotEmpty()) segments.removeAt(segments.lastIndex)
                else -> segments.add(part)
            }
        }
        return segments.joinToString("/")
    }

    private fun sortedNumericEntries(entries: Map<String, ByteArray>): List<Map.Entry<String, ByteArray>> {
        return entries.entries.sortedWith(
            compareBy<Map.Entry<String, ByteArray>> { extractTrailingNumber(it.key) ?: Int.MAX_VALUE }
                .thenBy { it.key }
        )
    }

    private fun extractTrailingNumber(path: String): Int? {
        val fileName = path.substringAfterLast('/')
        val digits = Regex("(\\d+)\\.xml$", RegexOption.IGNORE_CASE).find(fileName)?.groupValues?.getOrNull(1)
        return digits?.toIntOrNull()
    }

    private fun parseWordprocessingXml(xmlBytes: ByteArray): String {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        val sb = StringBuilder()
        var inTextTag = false
        var skipDepth = 0

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val localName = parser.name?.substringAfter(':')?.lowercase() ?: ""
                    when (localName) {
                        "deltext", "instrtext", "del", "fallback" -> {
                            skipDepth++
                        }
                        "t" -> {
                            if (skipDepth == 0) inTextTag = true
                        }
                        "tab" -> {
                            if (skipDepth == 0) sb.append('\t')
                        }
                        "br", "cr" -> {
                            if (skipDepth == 0) sb.append('\n')
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inTextTag && skipDepth == 0) {
                        sb.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    val localName = parser.name?.substringAfter(':')?.lowercase() ?: ""
                    when (localName) {
                        "deltext", "instrtext", "del", "fallback" -> {
                            if (skipDepth > 0) skipDepth--
                        }
                        "t" -> {
                            inTextTag = false
                        }
                        "tc" -> {
                            if (skipDepth == 0 && sb.isNotEmpty() && sb.last() != '\t' && sb.last() != '\n') {
                                sb.append('\t')
                            }
                        }
                        "tr", "p" -> {
                            if (skipDepth == 0 && sb.isNotEmpty() && sb.last() != '\n') {
                                sb.append('\n')
                            }
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return sb.toString()
    }

    private fun extractRtf(inputStream: InputStream, fileName: String): DocumentExtractionResult {
        return try {
            val bytes = readBoundedBytes(inputStream, MAX_PLAIN_TEXT_BYTES)
            val raw = String(bytes, StandardCharsets.ISO_8859_1)
            val cleaned = stripRtfToPlainText(raw)
            val normalized = normalizeExtractedText(cleaned)
            if (normalized.isBlank()) {
                DocumentExtractionResult.Error("Dokumen RTF '$fileName' kosong atau tidak mengandung teks yang dapat diekstrak.")
            } else {
                buildSuccessResult(text = normalized, fileTypeLabel = "RTF")
            }
        } catch (e: Exception) {
            DocumentExtractionResult.Error("Gagal membaca file RTF '$fileName': ${e.localizedMessage ?: "kesalahan baca"}")
        }
    }

    private fun stripRtfToPlainText(rtf: String): String {
        val out = StringBuilder()
        var i = 0
        var groupDepth = 0
        var ignoreGroupDepth = Int.MAX_VALUE
        val skippedDestinations = setOf("fonttbl", "colortbl", "stylesheet", "info", "pict", "object", "header", "footer")

        while (i < rtf.length) {
            val ch = rtf[i]
            when (ch) {
                '{' -> {
                    groupDepth++
                    i++
                }
                '}' -> {
                    if (groupDepth <= ignoreGroupDepth) {
                        ignoreGroupDepth = Int.MAX_VALUE
                    }
                    groupDepth = (groupDepth - 1).coerceAtLeast(0)
                    i++
                }
                '\\' -> {
                    if (i + 1 >= rtf.length) break
                    val next = rtf[i + 1]
                    when {
                        next == '\\' || next == '{' || next == '}' -> {
                            if (groupDepth < ignoreGroupDepth) out.append(next)
                            i += 2
                        }
                        next == '\'' && i + 3 < rtf.length -> {
                            val hex = rtf.substring(i + 2, i + 4)
                            val code = hex.toIntOrNull(16)
                            if (code != null && groupDepth < ignoreGroupDepth) {
                                out.append(code.toChar())
                            }
                            i += 4
                        }
                        next == '*' -> {
                            if (groupDepth < ignoreGroupDepth) ignoreGroupDepth = groupDepth
                            i += 2
                        }
                        next.isLetter() -> {
                            var end = i + 1
                            while (end < rtf.length && rtf[end].isLetter()) end++
                            val word = rtf.substring(i + 1, end)
                            // Skip optional numeric parameter
                            var paramEnd = end
                            if (paramEnd < rtf.length && (rtf[paramEnd] == '-' || rtf[paramEnd].isDigit())) {
                                if (rtf[paramEnd] == '-') paramEnd++
                                while (paramEnd < rtf.length && rtf[paramEnd].isDigit()) paramEnd++
                            }
                            if (paramEnd < rtf.length && rtf[paramEnd] == ' ') paramEnd++

                            if (word in skippedDestinations && groupDepth < ignoreGroupDepth) {
                                ignoreGroupDepth = groupDepth
                            } else if (groupDepth < ignoreGroupDepth) {
                                when (word) {
                                    "par", "line" -> out.append('\n')
                                    "tab" -> out.append('\t')
                                }
                            }
                            i = paramEnd
                        }
                        else -> i += 2
                    }
                }
                '\r', '\n' -> i++
                else -> {
                    if (groupDepth < ignoreGroupDepth) out.append(ch)
                    i++
                }
            }
        }
        return out.toString()
    }

    private fun extractPlainText(
        inputStream: InputStream,
        fileName: String,
        header: ByteArray,
        headerRead: Int
    ): DocumentExtractionResult {
        // Reject known non-document binary media headers (PNG, JPEG, GIF, RIFF, MP3/ID3)
        if (looksLikeBinaryMedia(header, headerRead)) {
            return DocumentExtractionResult.Error(
                "File '$fileName' berupa berkas biner/media, bukan dokumen teks/PDF/DOCX."
            )
        }

        val bytes = try {
            readBoundedBytes(inputStream, MAX_PLAIN_TEXT_BYTES)
        } catch (e: Exception) {
            return DocumentExtractionResult.Error("Gagal membaca file '$fileName': ${e.localizedMessage ?: "kesalahan baca"}")
        }

        if (bytes.isEmpty()) {
            return DocumentExtractionResult.Error("File '$fileName' kosong (0 byte).")
        }

        val (charset, offset) = detectCharsetAndBomOffset(bytes)
        if (charset == StandardCharsets.UTF_8 && hasBinaryControlBytes(bytes, offset)) {
            return DocumentExtractionResult.Error(
                "Format file '$fileName' tampaknya merupakan berkas biner yang tidak didukung sebagai teks."
            )
        }

        val decoded = String(bytes, offset, bytes.size - offset, charset)
        val normalized = normalizeExtractedText(decoded)
        if (normalized.isBlank()) {
            return DocumentExtractionResult.Error("File '$fileName' tidak berisi teks yang dapat dibaca.")
        }

        val ext = fileName.substringAfterLast('.', "").uppercase().ifBlank { "TXT" }
        return buildSuccessResult(
            text = normalized,
            fileTypeLabel = ext
        )
    }

    private fun readBoundedBytes(inputStream: InputStream, maxBytes: Int): ByteArray {
        val baos = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buffer.size, maxBytes - total)
            val read = inputStream.read(buffer, 0, toRead)
            if (read <= 0) break
            baos.write(buffer, 0, read)
            total += read
        }
        return baos.toByteArray()
    }

    private fun detectCharsetAndBomOffset(bytes: ByteArray): Pair<Charset, Int> {
        return when {
            bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte() -> StandardCharsets.UTF_8 to 3
            bytes.size >= 2 &&
                bytes[0] == 0xFE.toByte() &&
                bytes[1] == 0xFF.toByte() -> StandardCharsets.UTF_16BE to 2
            bytes.size >= 2 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xFE.toByte() -> StandardCharsets.UTF_16LE to 2
            else -> StandardCharsets.UTF_8 to 0
        }
    }

    private fun hasBinaryControlBytes(bytes: ByteArray, offset: Int): Boolean {
        val sampleLimit = minOf(bytes.size, offset + 4096)
        val sampleLen = sampleLimit - offset
        if (sampleLen <= 0) return false
        var suspicious = 0
        for (i in offset until sampleLimit) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return true
            if (b < 0x20 && b != 0x09 && b != 0x0A && b != 0x0D) {
                suspicious++
            }
        }
        return suspicious.toDouble() / sampleLen.toDouble() > 0.10
    }

    private fun looksLikeBinaryMedia(header: ByteArray, len: Int): Boolean {
        if (len >= 4) {
            // PNG
            if (header[0] == 0x89.toByte() && header[1] == 0x50.toByte() && header[2] == 0x4E.toByte() && header[3] == 0x47.toByte()) return true
            // GIF
            if (header[0] == 'G'.code.toByte() && header[1] == 'I'.code.toByte() && header[2] == 'F'.code.toByte()) return true
            // ELF / EXE
            if (header[0] == 0x7F.toByte() && header[1] == 'E'.code.toByte() && header[2] == 'L'.code.toByte() && header[3] == 'F'.code.toByte()) return true
        }
        if (len >= 3) {
            // JPEG
            if (header[0] == 0xFF.toByte() && header[1] == 0xD8.toByte() && header[2] == 0xFF.toByte()) return true
            // ID3 (MP3)
            if (header[0] == 'I'.code.toByte() && header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()) return true
        }
        return false
    }

    private fun normalizeExtractedText(raw: String): String {
        return raw
            .replace("\u0000", "")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lines()
            .joinToString("\n") { it.trimEnd() }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private fun buildSuccessResult(
        text: String,
        fileTypeLabel: String,
        pageCount: Int? = null
    ): DocumentExtractionResult.Success {
        val isTruncated = text.length > MAX_STORED_CHARS
        val finalText = if (isTruncated) text.take(MAX_STORED_CHARS) else text
        val wordCount = finalText.split(Regex("\\s+")).count { it.isNotBlank() }
        return DocumentExtractionResult.Success(
            text = finalText,
            fileTypeLabel = fileTypeLabel,
            pageCount = pageCount,
            charCount = finalText.length,
            wordCount = wordCount,
            isTruncated = isTruncated
        )
    }
}
