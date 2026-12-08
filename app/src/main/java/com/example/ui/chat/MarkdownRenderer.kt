package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface MarkdownBlock {
    data class Paragraph(val text: String) : MarkdownBlock
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data class BlockQuote(val text: String) : MarkdownBlock
    data class BulletItem(val marker: String, val text: String) : MarkdownBlock
    data object Divider : MarkdownBlock
}

@Composable
fun RichMarkdownContent(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = MaterialTheme.typography.bodyLarge
) {
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    if (blocks.isEmpty()) {
        Text(text = "", modifier = modifier, color = color, style = style)
        return
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val headingStyle = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    InlineMarkdownText(
                        raw = block.text,
                        color = color,
                        style = headingStyle
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    InlineMarkdownText(
                        raw = block.text,
                        color = color,
                        style = style
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = block.marker,
                            style = style.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        InlineMarkdownText(
                            raw = block.text,
                            color = color,
                            style = style,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.BlockQuote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        InlineMarkdownText(
                            raw = block.text,
                            color = color.takeIf { it != Color.Unspecified }
                                ?: MaterialTheme.colorScheme.onSurfaceVariant,
                            style = style.copy(fontStyle = FontStyle.Italic),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        thickness = 0.8.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                }

                is MarkdownBlock.CodeBlock -> {
                    MarkdownCodeBlockCard(
                        language = block.language,
                        code = block.code
                    )
                }

                is MarkdownBlock.Table -> {
                    MarkdownTableCard(
                        headers = block.headers,
                        rows = block.rows,
                        baseStyle = style
                    )
                }
            }
        }
    }
}

@Composable
private fun MarkdownCodeBlockCard(
    language: String,
    code: String
) {
    val strings = LocalAppStrings.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copiedRecently by remember(code) { mutableStateOf(false) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (isDark) Color(0xFF0E131D) else Color(0xFFF3F6FB)
    val headerColor = if (isDark) Color(0xFF171E2C) else Color(0xFFE6ECF5)
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.28f else 0.22f)
    val highlightedCode = remember(code, language, isDark) {
        highlightCodeSyntax(code = code, language = language, isDark = isDark)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("code_block_card"),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "code" }.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                TextButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(code))
                        copiedRecently = true
                        scope.launch {
                            delay(2000)
                            copiedRecently = false
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("copy_code_button")
                ) {
                    if (copiedRecently) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = strings.codeCopied,
                            modifier = Modifier.size(14.dp),
                            tint = Color(0xFF22C55E)
                        )
                    } else {
                        val iconTint = MaterialTheme.colorScheme.onSurfaceVariant
                        Canvas(modifier = Modifier.size(13.dp)) {
                            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx())
                            drawRoundRect(
                                color = iconTint,
                                topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.28f, size.height * 0.28f),
                                size = androidx.compose.ui.geometry.Size(size.width * 0.64f, size.height * 0.64f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                                style = stroke
                            )
                            drawPath(
                                path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(size.width * 0.68f, size.height * 0.16f)
                                    lineTo(size.width * 0.68f, size.height * 0.08f)
                                    lineTo(size.width * 0.08f, size.height * 0.08f)
                                    lineTo(size.width * 0.08f, size.height * 0.72f)
                                    lineTo(size.width * 0.16f, size.height * 0.72f)
                                },
                                color = iconTint,
                                style = stroke
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (copiedRecently) strings.codeCopied else strings.copyCode,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (copiedRecently) {
                            Color(0xFF22C55E)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            HorizontalDivider(thickness = 0.75.dp, color = borderColor)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = highlightedCode,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.5.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun MarkdownTableCard(
    headers: List<String>,
    rows: List<List<String>>,
    baseStyle: TextStyle
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.30f else 0.25f)
    val headerBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.32f else 0.45f)
    val altRowBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.20f else 0.35f)
    val colCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("markdown_table_card"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(headerBg)
                        .height(IntrinsicSize.Min)
                ) {
                    for (c in 0 until colCount) {
                        val headerText = headers.getOrNull(c).orEmpty()
                        Box(
                            modifier = Modifier
                                .widthIn(min = 96.dp, max = 220.dp)
                                .fillMaxHeight()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            InlineMarkdownText(
                                raw = headerText,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = baseStyle.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        if (c < colCount - 1) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(borderColor)
                            )
                        }
                    }
                }

                // Data Rows
                rows.forEachIndexed { rIdx, rowCells ->
                    HorizontalDivider(thickness = 0.8.dp, color = borderColor)
                    Row(
                        modifier = Modifier
                            .background(if (rIdx % 2 == 1) altRowBg else Color.Transparent)
                            .height(IntrinsicSize.Min)
                    ) {
                        for (c in 0 until colCount) {
                            val cellText = rowCells.getOrNull(c).orEmpty()
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 96.dp, max = 220.dp)
                                    .fillMaxHeight()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                InlineMarkdownText(
                                    raw = cellText,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = baseStyle.copy(
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp
                                    )
                                )
                            }
                            if (c < colCount - 1) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(borderColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineMarkdownText(
    raw: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val inlineCodeBg = if (isDark) Color(0xFF263042) else Color(0xFFE5EAF3)
    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = remember(raw, isDark, linkColor) {
        buildInlineAnnotatedString(
            text = raw,
            inlineCodeBg = inlineCodeBg,
            linkColor = linkColor
        )
    }

    Text(
        text = annotated,
        modifier = modifier,
        color = color,
        style = style
    )
}

private fun parseMarkdownBlocks(rawText: String): List<MarkdownBlock> {
    if (rawText.isBlank()) return emptyList()
    val lines = rawText.replace("\r\n", "\n").split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            val joined = paragraphBuffer.joinToString("\n").trim()
            if (joined.isNotEmpty()) {
                blocks.add(MarkdownBlock.Paragraph(joined))
            }
            paragraphBuffer.clear()
        }
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        // 1. Fenced code block (```lang ... ```)
        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size && lines[i].trim().startsWith("```")) {
                i++
            }
            blocks.add(MarkdownBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // 2. Markdown Table detection (header row + separator row)
        if (i + 1 < lines.size &&
            trimmed.contains("|") &&
            isTableSeparatorLine(lines[i + 1])
        ) {
            flushParagraph()
            val headers = parseTableRow(trimmed)
            i += 2
            val tableRows = mutableListOf<List<String>>()
            while (i < lines.size) {
                val rowTrimmed = lines[i].trim()
                if (rowTrimmed.isEmpty() || !rowTrimmed.contains("|") || rowTrimmed.startsWith("```")) {
                    break
                }
                tableRows.add(parseTableRow(rowTrimmed))
                i++
            }
            blocks.add(MarkdownBlock.Table(headers, tableRows))
            continue
        }

        // 3. Blank line
        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        // 4. Horizontal rule
        if (trimmed.matches(Regex("""^([-*_])\1{2,}$"""))) {
            flushParagraph()
            blocks.add(MarkdownBlock.Divider)
            i++
            continue
        }

        // 5. Headings (#, ##, ###, ####)
        val headingMatch = Regex("""^(#{1,4})\s+(.+)$""").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            blocks.add(
                MarkdownBlock.Heading(
                    level = headingMatch.groupValues[1].length.coerceIn(1, 3),
                    text = headingMatch.groupValues[2].trim()
                )
            )
            i++
            continue
        }

        // 6. Blockquote (> ...)
        if (trimmed.startsWith(">")) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                i++
            }
            blocks.add(MarkdownBlock.BlockQuote(quoteLines.joinToString("\n")))
            continue
        }

        // 7. Bullet / Numbered List items
        val unorderedMatch = Regex("""^[-*•]\s+(.+)$""").find(trimmed)
        val orderedMatch = Regex("""^(\d+[.)])\s+(.+)$""").find(trimmed)
        if (unorderedMatch != null) {
            flushParagraph()
            blocks.add(MarkdownBlock.BulletItem("•", unorderedMatch.groupValues[1]))
            i++
            continue
        } else if (orderedMatch != null) {
            flushParagraph()
            blocks.add(MarkdownBlock.BulletItem(orderedMatch.groupValues[1], orderedMatch.groupValues[2]))
            i++
            continue
        }

        // 8. Normal paragraph line
        paragraphBuffer.add(line)
        i++
    }

    flushParagraph()
    return blocks
}

private fun isTableSeparatorLine(line: String): Boolean {
    val trimmed = line.trim().removePrefix("|").removeSuffix("|")
    if (!line.contains("|") && !trimmed.contains("-")) return false
    val cells = trimmed.split("|").map { it.trim() }
    if (cells.isEmpty()) return false
    return cells.all { cell -> cell.matches(Regex("""^:?-{2,}:?$""")) }
}

private fun parseTableRow(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith("|")) s = s.drop(1)
    if (s.endsWith("|")) s = s.dropLast(1)
    return s.split("|").map { it.trim() }
}

private fun buildInlineAnnotatedString(
    text: String,
    inlineCodeBg: Color,
    linkColor: Color
): AnnotatedString {
    val tokenRegex = Regex(
        """(`[^`\n]+`)|(\*\*[^*\n]+?\*\*)|(\*[^*\n]+?\*)|(~~[^~\n]+?~~)|(\[([^\]\n]+)\]\((https?://[^\s)]+)\))|(https?://[^\s<>)\]]+)"""
    )

    return buildAnnotatedString {
        var cursor = 0
        tokenRegex.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                append(text.substring(cursor, match.range.first))
            }
            val raw = match.value
            when {
                match.groupValues[1].isNotEmpty() -> {
                    val codeContent = raw.substring(1, raw.length - 1)
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            background = inlineCodeBg,
                            fontSize = 13.sp
                        )
                    ) {
                        append(" $codeContent ")
                    }
                }

                match.groupValues[2].isNotEmpty() -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(raw.substring(2, raw.length - 2))
                    }
                }

                match.groupValues[3].isNotEmpty() -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(raw.substring(1, raw.length - 1))
                    }
                }

                match.groupValues[4].isNotEmpty() -> {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(raw.substring(2, raw.length - 2))
                    }
                }

                match.groupValues[5].isNotEmpty() -> {
                    val label = match.groupValues[6]
                    val url = match.groupValues[7]
                    withLink(
                        LinkAnnotation.Url(
                            url = url,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        )
                    ) {
                        append(label)
                    }
                }

                match.groupValues[8].isNotEmpty() -> {
                    withLink(
                        LinkAnnotation.Url(
                            url = raw,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline
                                )
                            )
                        )
                    ) {
                        append(raw)
                    }
                }
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            append(text.substring(cursor))
        }
    }
}

private val codeKeywords = setOf(
    "abstract", "actual", "and", "as", "async", "await", "boolean", "break", "by", "case",
    "catch", "char", "class", "companion", "const", "continue", "data", "def", "default",
    "defer", "delete", "do", "double", "elif", "else", "enum", "expect", "export", "extends",
    "false", "final", "finally", "float", "for", "from", "fun", "function", "go", "if",
    "implements", "import", "in", "init", "int", "interface", "internal", "is", "lambda",
    "lateinit", "let", "long", "match", "new", "nil", "none", "not", "null", "object", "of",
    "operator", "or", "out", "override", "package", "private", "protected", "public", "raise",
    "return", "sealed", "select", "self", "static", "string", "struct", "super", "suspend",
    "switch", "this", "throw", "throws", "true", "try", "type", "typealias", "typeof", "val",
    "var", "void", "when", "where", "while", "with", "yield", "SELECT", "FROM", "WHERE",
    "INSERT", "INTO", "UPDATE", "DELETE", "JOIN", "ORDER", "GROUP", "BY", "CREATE", "TABLE"
)

private fun highlightCodeSyntax(
    code: String,
    language: String,
    isDark: Boolean
): AnnotatedString {
    val baseColor = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    val commentColor = if (isDark) Color(0xFF64748B) else Color(0xFF6B7280)
    val stringColor = if (isDark) Color(0xFF86EFAC) else Color(0xFF15803D)
    val keywordColor = if (isDark) Color(0xFFC084FC) else Color(0xFF7C3AED)
    val numberColor = if (isDark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val annotationColor = if (isDark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    val typeColor = if (isDark) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

    val tokenRegex = Regex(
        """(//[^\n]*|#[^\n]*|/\*[\s\S]*?\*/)|(""" +
            """"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')|""" +
            """(@[A-Za-z_]\w*)|""" +
            """(\b\d+(?:\.\d+)?[fFlLuU]?\b)|""" +
            """(\b[A-Za-z_]\w*\b)"""
    )

    val isMarkdownOrPlain = language.equals("text", true) ||
        language.equals("txt", true) ||
        language.equals("plaintext", true)

    return buildAnnotatedString {
        withStyle(SpanStyle(color = baseColor)) {
            if (isMarkdownOrPlain) {
                append(code)
                return@withStyle
            }
            var cursor = 0
            tokenRegex.findAll(code).forEach { match ->
                if (match.range.first > cursor) {
                    append(code.substring(cursor, match.range.first))
                }
                val token = match.value
                val style = when {
                    match.groupValues[1].isNotEmpty() ->
                        SpanStyle(color = commentColor, fontStyle = FontStyle.Italic)
                    match.groupValues[2].isNotEmpty() ->
                        SpanStyle(color = stringColor)
                    match.groupValues[3].isNotEmpty() ->
                        SpanStyle(color = annotationColor)
                    match.groupValues[4].isNotEmpty() ->
                        SpanStyle(color = numberColor)
                    token in codeKeywords ->
                        SpanStyle(color = keywordColor, fontWeight = FontWeight.SemiBold)
                    token.firstOrNull()?.isUpperCase() == true && token.length > 1 ->
                        SpanStyle(color = typeColor)
                    else -> null
                }
                if (style != null) {
                    withStyle(style) { append(token) }
                } else {
                    append(token)
                }
                cursor = match.range.last + 1
            }
            if (cursor < code.length) {
                append(code.substring(cursor))
            }
        }
    }
}
