package com.example.ui.chat

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatExportFormat
import com.example.data.ChatExportHelper
import com.example.data.ChatMessage
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.launch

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
                    .defaultMinSize(minHeight = 34.dp)
                    .testTag("followup_chip_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFormat by remember { mutableStateOf(ChatExportFormat.PDF) }
    var isExporting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.exportChatTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChatExportFormat.entries.forEach { format ->
                    val isSelected = selectedFormat == format
                    val subtitle = when (format) {
                        ChatExportFormat.PDF -> "Formatted A4 document ready to print or share"
                        ChatExportFormat.MARKDOWN -> "Preserves headings, code blocks & tables"
                        ChatExportFormat.TXT -> "Lightweight universal plain text log"
                    }
                    Surface(
                        onClick = { if (!isExporting) selectedFormat = format },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.25.dp else 0.75.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("export_format_${format.extension}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = format.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = strings.selected,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = !isExporting && messages.isNotEmpty(),
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val res = ChatExportHelper.exportAndPrepareShare(
                                context = context,
                                sessionTitle = sessionTitle,
                                modelName = modelName,
                                messages = messages,
                                format = selectedFormat,
                                saveToDownloads = true
                            )
                            isExporting = false
                            res.onSuccess { outcome ->
                                val msg = strings.exportSuccessFormat.replace(
                                    "{file}",
                                    outcome.savedLocation ?: outcome.fileName
                                )
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                onDismiss()
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("export_save_downloads_button")
                ) {
                    Text(strings.exportSaveDownloads, maxLines = 1)
                }

                Button(
                    enabled = !isExporting && messages.isNotEmpty(),
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val res = ChatExportHelper.exportAndPrepareShare(
                                context = context,
                                sessionTitle = sessionTitle,
                                modelName = modelName,
                                messages = messages,
                                format = selectedFormat,
                                saveToDownloads = true
                            )
                            isExporting = false
                            res.onSuccess { outcome ->
                                outcome.shareIntent?.let { shareIntent ->
                                    context.startActivity(Intent.createChooser(shareIntent, strings.exportChatTitle))
                                }
                                onDismiss()
                            }.onFailure { err ->
                                Toast.makeText(context, err.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    modifier = Modifier.testTag("export_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.exportShareFile, maxLines = 1)
                }
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isExporting,
                onClick = onDismiss
            ) {
                Text(strings.cancel)
            }
        }
    )
}
