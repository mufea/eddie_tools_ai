package com.example.ui.chat

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ChatExportFormat
import com.example.data.ChatExportHelper
import com.example.data.ChatMessage
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.launch
import java.io.File

data class PromptTemplateItem(
    val id: String,
    val category: String,
    val title: String,
    val description: String,
    val promptText: String,
    val accentColor: Color
)

@Composable
fun FollowUpSuggestionsBar(
    latestModelText: String,
    onChipClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val suggestions = remember(latestModelText, strings) {
        buildList {
            if (latestModelText.contains("```")) {
                add(strings.followUpExplainCode)
            }
            add(strings.followUpSummarize)
            add(strings.followUpExample)
            add(strings.followUpTranslateEn)
            add(strings.followUpStepByStep)
        }.distinct().take(4)
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        itemsIndexed(suggestions) { idx, suggestion ->
            Surface(
                onClick = { onChipClick(suggestion) },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .testTag("followup_chip_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = suggestion,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromptTemplatesSheet(
    onDismiss: () -> Unit,
    onSelectTemplate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val isIndonesian = currentLanguage == AppLanguage.INDONESIAN

    val templates = remember(isIndonesian) {
        if (isIndonesian) {
            listOf(
                PromptTemplateItem(
                    id = "email_pro",
                    category = "Email",
                    title = "Email Bisnis Profesional",
                    description = "Buat email formal yang rapi untuk klien, tim, atau atasan",
                    promptText = "Buatkan email profesional ke [penerima/jabatan] mengenai [topik utama] dengan nada sopan, jelas, dan poin tindakan di akhir.",
                    accentColor = Color(0xFF0F766E)
                ),
                PromptTemplateItem(
                    id = "email_followup",
                    category = "Email",
                    title = "Follow-Up Sopan",
                    description = "Menindaklanjuti pesan atau penawaran tanpa terkesan memaksa",
                    promptText = "Tuliskan pesan follow-up singkat dan sopan terkait [proposal/meeting] yang dikirim pada [waktu] agar segera mendapat kabar.",
                    accentColor = Color(0xFF0F766E)
                ),
                PromptTemplateItem(
                    id = "summary_bullets",
                    category = "Ringkasan",
                    title = "Ringkasan Eksekutif (5 Poin)",
                    description = "Ubah artikel, rapat, atau dokumen panjang jadi poin inti",
                    promptText = "Ringkas teks berikut menjadi 5 poin paling penting, sertakan kesimpulan utama dan daftar langkah tindak lanjut:\n\n[tempel teks di sini]",
                    accentColor = Color(0xFF4F46E5)
                ),
                PromptTemplateItem(
                    id = "proofread_polish",
                    category = "Proofreading",
                    title = "Proofread & Perbaiki Tata Bahasa",
                    description = "Koreksi ejaan, struktur kalimat, dan buat lebih enak dibaca",
                    promptText = "Lakukan proofreading pada teks berikut. Perbaiki ejaan, tanda baca, dan buat bahasanya lebih mengalir tanpa mengubah makna asli:\n\n[tempel teks di sini]",
                    accentColor = Color(0xFFD97706)
                ),
                PromptTemplateItem(
                    id = "content_ideas",
                    category = "Ide Konten",
                    title = "Ide Konten & Hook Viral",
                    description = "Hasilkan 10 ide postingan lengkap dengan hook pembuka dan CTA",
                    promptText = "Buatkan 10 ide konten [Instagram/TikTok/LinkedIn] bertema [niche/topik] untuk target audiens [siapa], lengkap dengan hook pembuka dan CTA.",
                    accentColor = Color(0xFFDB2777)
                ),
                PromptTemplateItem(
                    id = "code_review",
                    category = "Coding",
                    title = "Review Kode & Cari Bug",
                    description = "Periksa potensi bug, performa, dan sarankan refactor bersih",
                    promptText = "Tinjau kode berikut, temukan potensi bug atau masalah performa, lalu berikan versi yang sudah diperbaiki:\n\n```\n[tempel kode di sini]\n```",
                    accentColor = Color(0xFF2563EB)
                )
            )
        } else {
            listOf(
                PromptTemplateItem(
                    id = "email_pro",
                    category = "Email",
                    title = "Professional Business Email",
                    description = "Draft a polished, concise email with clear action items",
                    promptText = "Write a professional email to [recipient/role] about [topic] with a polite, clear tone and clear next steps.",
                    accentColor = Color(0xFF0F766E)
                ),
                PromptTemplateItem(
                    id = "email_followup",
                    category = "Email",
                    title = "Polite Follow-Up",
                    description = "Follow up on a proposal or conversation smoothly",
                    promptText = "Draft a short, courteous follow-up message regarding [proposal/meeting] sent on [date] to ask for an update.",
                    accentColor = Color(0xFF0F766E)
                ),
                PromptTemplateItem(
                    id = "summary_bullets",
                    category = "Summary",
                    title = "Executive Bullet Summary",
                    description = "Distill long notes or articles into key takeaways",
                    promptText = "Summarize the text below into 5 clear bullet points, highlighting key insights and action items:\n\n[paste text here]",
                    accentColor = Color(0xFF4F46E5)
                ),
                PromptTemplateItem(
                    id = "proofread_polish",
                    category = "Proofreading",
                    title = "Proofread & Polish Clarity",
                    description = "Fix grammar, flow, and tone while keeping your voice",
                    promptText = "Proofread the following text for grammar, punctuation, and clarity without changing its original meaning:\n\n[paste text here]",
                    accentColor = Color(0xFFD97706)
                ),
                PromptTemplateItem(
                    id = "content_ideas",
                    category = "Content",
                    title = "Social Content & Hooks",
                    description = "Generate 10 high-engagement content angles with hooks",
                    promptText = "Generate 10 engaging [LinkedIn/TikTok/Instagram] content ideas about [topic] for [target audience], including opening hooks and CTAs.",
                    accentColor = Color(0xFFDB2777)
                ),
                PromptTemplateItem(
                    id = "code_review",
                    category = "Coding",
                    title = "Code Review & Bug Audit",
                    description = "Spot edge-case bugs, bottlenecks, and cleaner patterns",
                    promptText = "Review the code below for bugs, edge cases, and performance improvements, then provide a clean refactored version:\n\n```\n[paste code here]\n```",
                    accentColor = Color(0xFF2563EB)
                )
            )
        }
    }

    val categories = remember(templates, strings.all) {
        listOf(strings.all) + templates.map { it.category }.distinct()
    }
    var selectedCategory by remember(categories) { mutableStateOf(categories.first()) }
    val visibleTemplates = remember(templates, selectedCategory, strings.all) {
        if (selectedCategory == strings.all) templates else templates.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.promptTemplates,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.promptTemplatesSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories) { category ->
                    val isSelected = category == selectedCategory
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleTemplates, key = { it.id }) { item ->
                    Surface(
                        onClick = { onSelectTemplate(item.promptText) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("template_item_${item.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = item.accentColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = item.category,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = item.accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportChatDialog(
    sessionTitle: String,
    modelName: String,
    messages: List<ChatMessage>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val isIndonesian = currentLanguage == AppLanguage.INDONESIAN
    val scope = rememberCoroutineScope()
    var selectedFormat by remember { mutableStateOf(ChatExportFormat.PDF) }
    var isExporting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.exportChatTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = strings.exportChatSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ChatExportFormat.entries.forEach { format ->
                    val isSelected = selectedFormat == format
                    val formatSubtitle = when (format) {
                        ChatExportFormat.PDF -> if (isIndonesian) {
                            "Dokumen A4 rapi dengan layout halaman otomatis"
                        } else {
                            "Clean A4 paginated document ready to read or print"
                        }
                        ChatExportFormat.MARKDOWN -> if (isIndonesian) {
                            "Format Markdown lengkap dengan heading & blok kode"
                        } else {
                            "Structured Markdown preserving headings & code blocks"
                        }
                        ChatExportFormat.TXT -> if (isIndonesian) {
                            "Teks polos ringan yang mudah dibuka di mana saja"
                        } else {
                            "Lightweight plain-text transcript for universal viewing"
                        }
                    }

                    Surface(
                        onClick = { if (!isExporting) selectedFormat = format },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("export_format_${format.extension}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = format.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = formatSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = format.displayLabel,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            isExporting = true
                            scope.launch {
                                val result = ChatExportHelper.exportAndPrepareShare(
                                    context = context,
                                    sessionTitle = sessionTitle,
                                    modelName = modelName,
                                    messages = messages,
                                    format = selectedFormat,
                                    saveToDownloads = true
                                )
                                isExporting = false
                                result.onSuccess { outcome ->
                                    val locationText = outcome.savedLocation ?: outcome.fileName
                                    Toast.makeText(
                                        context,
                                        strings.exportSuccessFormat.replace("{file}", locationText),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onDismiss()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.localizedMessage ?: "Export failed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !isExporting && messages.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("export_save_downloads_button")
                    ) {
                        Text(strings.exportSaveDownloads)
                    }

                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            scope.launch {
                                val result = ChatExportHelper.exportAndPrepareShare(
                                    context = context,
                                    sessionTitle = sessionTitle,
                                    modelName = modelName,
                                    messages = messages,
                                    format = selectedFormat,
                                    saveToDownloads = true
                                )
                                isExporting = false
                                result.onSuccess { outcome ->
                                    outcome.shareIntent?.let { shareIntent ->
                                        context.startActivity(
                                            Intent.createChooser(shareIntent, strings.exportChatTitle)
                                        )
                                    }
                                    val locationText = outcome.savedLocation ?: outcome.fileName
                                    Toast.makeText(
                                        context,
                                        strings.exportSuccessFormat.replace("{file}", locationText),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    onDismiss()
                                }.onFailure { err ->
                                    Toast.makeText(
                                        context,
                                        err.localizedMessage ?: "Export failed",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        enabled = !isExporting && messages.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("export_share_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.exportShareFile)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isExporting
            ) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun MessageTextWithOptionalAttachedImages(
    message: ChatMessage,
    mainText: String,
    contentColor: Color
) {
    val existingPaths = remember(message.localImagePaths) {
        message.localImagePaths.filter { it.isNotBlank() && File(it).exists() }
    }
    if (existingPaths.isEmpty()) {
        MarkdownText(
            text = mainText,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            color = contentColor
        )
        return
    }

    var zoomedImagePath by remember { mutableStateOf<String?>(null) }
    val cleanBodyText = remember(mainText) {
        val trimmed = mainText.trim()
        if ((trimmed.startsWith("[Image:") || trimmed.startsWith("[Images (")) && trimmed.contains("\n")) {
            trimmed.substringAfter("\n").trim()
        } else {
            trimmed
        }
    }

    Column(
        modifier = Modifier.padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (existingPaths.size == 1) {
            val singlePath = existingPaths.first()
            Box(
                modifier = Modifier
                    .widthIn(max = 220.dp)
                    .heightIn(max = 200.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
                    .clickable { zoomedImagePath = singlePath }
                    .testTag("message_attached_image_0")
            ) {
                AsyncImage(
                    model = File(singlePath),
                    contentDescription = "Attached image 1",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            val rows = remember(existingPaths) { existingPaths.chunked(2) }
            Column(
                modifier = Modifier.widthIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rows.forEachIndexed { rowIndex, rowPaths ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowPaths.forEachIndexed { colIndex, path ->
                            val globalIdx = rowIndex * 2 + colIndex
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.25f))
                                    .clickable { zoomedImagePath = path }
                                    .testTag("message_attached_image_$globalIdx")
                            ) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = "Attached image ${globalIdx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.Black.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = "${globalIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (rowPaths.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (cleanBodyText.isNotBlank()) {
            MarkdownText(
                text = cleanBodyText,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                color = contentColor
            )
        }
    }

    zoomedImagePath?.let { path ->
        val strings = LocalAppStrings.current
        Dialog(
            onDismissRequest = { zoomedImagePath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { zoomedImagePath = null }
            ) {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Zoomed attached image",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                IconButton(
                    onClick = { zoomedImagePath = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.close,
                        tint = Color.White
                    )
                }
            }
        }
    }
}


