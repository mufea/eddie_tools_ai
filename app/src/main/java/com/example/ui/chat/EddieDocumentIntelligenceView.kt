package com.example.ui.chat

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentExtractionResult
import com.example.data.DocumentTextExtractor
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class DocProviderOption(
    val id: String,
    val displayNameEn: String,
    val displayNameId: String,
    val taglineEn: String,
    val taglineId: String
)

private data class DocModelOption(
    val displayName: String,
    val modelId: String,
    val subtitleEn: String,
    val subtitleId: String
)

private val docProviderOptions = listOf(
    DocProviderOption(
        id = "Auto",
        displayNameEn = "Auto (Follow Main Chat)",
        displayNameId = "Otomatis (Ikuti Chat Utama)",
        taglineEn = "Automatically uses the model selected in Main Chat",
        taglineId = "Otomatis mengikuti model yang dipilih di chat utama"
    ),
    DocProviderOption(
        id = "OpenAI",
        displayNameEn = "OpenAI",
        displayNameId = "OpenAI",
        taglineEn = "GPT-4o mini, GPT-4o, GPT-4.1 & GPT-5",
        taglineId = "GPT-4o mini, GPT-4o, GPT-4.1 & GPT-5"
    ),
    DocProviderOption(
        id = "Anthropic",
        displayNameEn = "Claude (Anthropic)",
        displayNameId = "Claude (Anthropic)",
        taglineEn = "Deep document synthesis & structured analysis",
        taglineId = "Analisa dokumen mendalam & ringkasan terstruktur"
    ),
    DocProviderOption(
        id = "Deepseek",
        displayNameEn = "DeepSeek",
        displayNameId = "DeepSeek",
        taglineEn = "High-efficiency reasoning & technical reports",
        taglineId = "Penalaran efisien & laporan teknis"
    ),
    DocProviderOption(
        id = "Xai",
        displayNameEn = "Grok (xAI)",
        displayNameId = "Grok (xAI)",
        taglineEn = "Fast synthesis & direct document Q&A",
        taglineId = "Sintesis cepat & tanya-jawab langsung"
    )
)

private fun docModelsForProvider(provider: String): List<DocModelOption> {
    return when (provider) {
        "Anthropic" -> listOf(
            DocModelOption(
                "Claude Sonnet 5",
                "claude-sonnet-5",
                "Balanced long-document comprehension & Q&A",
                "Seimbang untuk pemahaman dokumen & tanya-jawab"
            ),
            DocModelOption(
                "Claude Opus 5",
                "claude-opus-5",
                "Deepest synthesis for dense contracts & research",
                "Analisa paling mendalam untuk riset & kontrak"
            )
        )
        "Deepseek" -> listOf(
            DocModelOption(
                "DeepSeek Chat",
                "deepseek-chat",
                "Cost-efficient structured reasoning & extraction",
                "Penalaran terstruktur yang hemat & akurat"
            )
        )
        "Xai" -> listOf(
            DocModelOption(
                "Grok 4.3",
                "grok-4.3",
                "Fast reasoning & direct executive takeaways",
                "Penalaran cepat & intisari eksekutif langsung"
            )
        )
        else -> listOf(
            DocModelOption(
                "GPT-4o mini",
                "gpt-4o-mini",
                "Fast, lightweight everyday document summary",
                "Cepat & ringan untuk ringkasan dokumen harian"
            ),
            DocModelOption(
                "GPT-5",
                "gpt-5-2025-08-07",
                "Flagship reasoning for complex multi-page analysis",
                "Model flagship untuk analisa dokumen kompleks"
            ),
            DocModelOption(
                "GPT-5 mini",
                "gpt-5-mini-2025-08-07",
                "Next-gen fast reasoning & crisp Q&A",
                "Penalaran generasi terbaru yang cepat"
            ),
            DocModelOption(
                "GPT-5 nano",
                "gpt-5-nano",
                "Ultra-fast extraction & short briefs",
                "Ekstraksi ultra-cepat & ringkasan singkat"
            ),
            DocModelOption(
                "GPT-4o",
                "gpt-4o",
                "Balanced flagship clarity & nuance",
                "Kejelasan & nuansa analisis seimbang"
            ),
            DocModelOption(
                "GPT-4.1",
                "gpt-4.1",
                "High-precision structured extraction & coding docs",
                "Presisi tinggi untuk dokumen teknis & terstruktur"
            ),
            DocModelOption(
                "GPT-4.1 mini",
                "gpt-4.1-mini",
                "Crisp, economical document synthesis",
                "Sintesis dokumen ringkas & efisien"
            )
        )
    }
}

private data class DocSummaryMode(
    val key: String,
    val labelEn: String,
    val labelId: String,
    val subtitleEn: String,
    val subtitleId: String
)

private val docSummaryModes = listOf(
    DocSummaryMode(
        key = "bullet",
        labelEn = "Key Takeaways",
        labelId = "Poin Penting",
        subtitleEn = "Scannable structured bullets",
        subtitleId = "Poin ringkas terstruktur"
    ),
    DocSummaryMode(
        key = "concise",
        labelEn = "Executive Brief",
        labelId = "Ringkasan Eksekutif",
        subtitleEn = "Crisp TL;DR overview",
        subtitleId = "Intisari singkat padat"
    ),
    DocSummaryMode(
        key = "deep",
        labelEn = "Deep Analysis",
        labelId = "Analisa Mendalam",
        subtitleEn = "Themes, evidence & insights",
        subtitleId = "Tema, data & implikasi"
    ),
    DocSummaryMode(
        key = "action",
        labelEn = "Action Items",
        labelId = "Rencana & Aksi",
        subtitleEn = "Next steps, owners & risks",
        subtitleId = "Langkah lanjutan & risiko"
    ),
    DocSummaryMode(
        key = "study",
        labelEn = "Study Notes",
        labelId = "Catatan Belajar",
        subtitleEn = "Concepts, definitions & review",
        subtitleId = "Konsep inti & definisi"
    )
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EddieDocumentIntelligenceView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onDocumentLoaded: (Uri?, String, String, String) -> Unit,
    onSummarizeClick: (style: String, outputLanguage: String) -> Unit,
    onAskQuestionClick: (question: String, outputLanguage: String) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onProviderChange: (String) -> Unit = {},
    onModelChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val menuScope = rememberCoroutineScope()
    val appLanguage = LocalAppLanguage.current
    val isIndonesian = appLanguage == AppLanguage.INDONESIAN

    var summarizationStyle by remember { mutableStateOf("bullet") }
    var selectedOutputLanguage by remember { mutableStateOf(uiState.docOutputLanguage.ifBlank { "Auto" }) }
    var rawTextContentInput by remember { mutableStateOf("") }
    var userQaPrompt by remember { mutableStateOf("") }
    var isUploadingDocument by remember { mutableStateOf(false) }
    var uploadFileName by remember { mutableStateOf("") }
    var uploadErrorMessage by remember { mutableStateOf("") }
    var showExtractedPreview by remember { mutableStateOf(false) }
    var providerDropdownExpanded by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }

    val activeProvider = remember(uiState.docSelectedProvider) {
        when (uiState.docSelectedProvider.trim().lowercase()) {
            "auto" -> "Auto"
            "anthropic", "claude" -> "Anthropic"
            "deepseek" -> "Deepseek"
            "xai", "grok" -> "Xai"
            else -> "OpenAI"
        }
    }
    val activeProviderOption = remember(activeProvider) {
        docProviderOptions.firstOrNull { it.id == activeProvider } ?: docProviderOptions.first()
    }
    val availableModels = remember(activeProvider) {
        if (activeProvider == "Auto") emptyList() else docModelsForProvider(activeProvider)
    }
    val activeModelOption = remember(availableModels, uiState.docSelectedModel) {
        availableModels.firstOrNull { it.modelId == uiState.docSelectedModel }
            ?: availableModels.firstOrNull()
    }
    val resolvedLogoProvider = remember(activeProvider, uiState.selectedModel.provider) {
        if (activeProvider == "Auto") uiState.selectedModel.provider else activeProvider
    }
    val activeEngineLabel = remember(activeProvider, activeModelOption, uiState.selectedModel, isIndonesian) {
        if (activeProvider == "Auto") {
            val prefix = if (isIndonesian) "Auto" else "Auto"
            "$prefix • ${uiState.selectedModel.displayName} (${uiState.selectedModel.apiValue})"
        } else {
            val modelName = activeModelOption?.displayName ?: uiState.docSelectedModel
            val modelId = activeModelOption?.modelId ?: uiState.docSelectedModel
            "$modelName ($modelId)"
        }
    }

    val scrollState = rememberScrollState()
    val isKeyboardVisible = WindowInsets.isImeVisible
    var isQaFocused by remember { mutableStateOf(false) }

    LaunchedEffect(isKeyboardVisible) {
        if (isKeyboardVisible) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    LaunchedEffect(userQaPrompt) {
        if (userQaPrompt.isNotEmpty()) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    LaunchedEffect(isQaFocused) {
        if (isQaFocused) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val outputLanguageOptions = remember(isIndonesian) {
        listOf(
            "Auto" to (if (isIndonesian) "Otomatis" else "Auto"),
            "Bahasa Indonesia" to "Indonesia",
            "English" to "English",
            "Mandarin" to "Mandarin",
            "Hindi" to "Hindi",
            "Spanish" to "Spanish",
            "Arabic" to (if (isIndonesian) "Arab" else "Arabic"),
            "French" to "French"
        )
    }

    val quickQaSuggestions = remember(isIndonesian) {
        if (isIndonesian) {
            listOf(
                "Apa kesimpulan utama dokumen ini?",
                "Sebutkan semua angka, tanggal & metrik penting",
                "Apa risiko atau tantangan utama yang dibahas?",
                "Jelaskan isi dokumen ini secara sederhana"
            )
        } else {
            listOf(
                "What are the main conclusions?",
                "List all key numbers, dates & metrics",
                "What risks or open issues are mentioned?",
                "Explain the core content in simple terms"
            )
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val realFileName = getFileName(context, uri)
            uploadFileName = realFileName
            uploadErrorMessage = ""
            isUploadingDocument = true
            scope.launch(Dispatchers.IO) {
                val result = try {
                    DocumentTextExtractor.extract(context, uri, realFileName)
                } catch (e: Exception) {
                    DocumentExtractionResult.Error(
                        "Failed to read '$realFileName': ${e.localizedMessage ?: "unexpected error"}"
                    )
                }
                withContext(Dispatchers.Main) {
                    isUploadingDocument = false
                    when (result) {
                        is DocumentExtractionResult.Success -> {
                            uploadErrorMessage = ""
                            showExtractedPreview = false
                            val unitLabel = when (result.fileTypeLabel) {
                                "XLSX" -> if (isIndonesian) "sheet" else "sheets"
                                "PPTX" -> if (isIndonesian) "slide" else "slides"
                                else -> if (isIndonesian) "halaman" else "pages"
                            }
                            val metaSummary = buildString {
                                append(result.fileTypeLabel)
                                result.pageCount?.let { append(" • $it $unitLabel") }
                                if (result.isTruncated) {
                                    append(if (isIndonesian) " • Terpotong pada 100rb kar" else " • Capped at 100k chars")
                                }
                            }
                            onDocumentLoaded(uri, realFileName, result.text, metaSummary)
                            rawTextContentInput = ""
                            Toast.makeText(
                                context,
                                if (isIndonesian) "Dokumen '$realFileName' berhasil dimuat." else "Document '$realFileName' loaded.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        is DocumentExtractionResult.Error -> {
                            onDocumentLoaded(null, "", "", "")
                            uploadErrorMessage = result.message
                            Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    val launchDocumentPicker = {
        try {
            documentPickerLauncher.launch(
                arrayOf(
                    "application/pdf",
                    "text/plain",
                    "text/*",
                    "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/vnd.ms-excel",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/vnd.ms-powerpoint",
                    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "*/*"
                )
            )
        } catch (e: Exception) {
            uploadErrorMessage = if (isIndonesian) {
                "Tidak dapat membuka pemilih dokumen di perangkat ini."
            } else {
                "Could not open file selector: ${e.message}"
            }
        }
    }

    val hasDocumentLoaded = uiState.docSelectedName.isNotBlank() || uiState.docContentText.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Atmospheric Document Intelligence Hero Banner
            DocumentStudioHeroBanner(
                isIndonesian = isIndonesian,
                hasDocumentLoaded = hasDocumentLoaded,
                formattedCredits = uiState.getFormattedTokens()
            )

            // 1.5 AI Engine Selection Card (Auto / OpenAI / Claude / DeepSeek / Grok)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isIndonesian) "MESIN AI ANALISA & Q&A" else "ANALYSIS & Q&A AI ENGINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ChatProviderLogo(
                                    provider = resolvedLogoProvider,
                                    size = 13.dp,
                                    monochromeTint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (activeProvider == "Auto") {
                                        if (isIndonesian) "Ikuti Chat Utama" else "Main Chat"
                                    } else {
                                        activeModelOption?.displayName ?: activeProvider
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // AI Provider Dropdown
                    ExposedDropdownMenuBox(
                        expanded = providerDropdownExpanded,
                        onExpandedChange = { providerDropdownExpanded = !providerDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = if (isIndonesian) activeProviderOption.displayNameId else activeProviderOption.displayNameEn,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = {
                                Text(if (isIndonesian) "Provider AI" else "AI Provider")
                            },
                            leadingIcon = {
                                if (activeProvider == "Auto") {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    ChatProviderLogo(
                                        provider = activeProviderOption.id,
                                        size = 18.dp,
                                        monochromeTint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerDropdownExpanded)
                            },
                            colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                            shape = ThemedDropdownDefaults.AnchorShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .testTag("doc_intel_provider_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = providerDropdownExpanded,
                            onDismissRequest = { providerDropdownExpanded = false },
                            shape = ThemedDropdownDefaults.MenuShape,
                            containerColor = ThemedDropdownDefaults.containerColor(),
                            tonalElevation = 0.dp,
                            shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                            border = ThemedDropdownDefaults.border()
                        ) {
                            docProviderOptions.forEach { option ->
                                val isSelected = option.id == activeProviderOption.id
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                        .testTag("doc_intel_provider_option_${option.id.lowercase()}"),
                                    colors = ThemedDropdownDefaults.itemColors(isSelected),
                                    leadingIcon = {
                                        if (option.id == "Auto") {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            ChatProviderLogo(
                                                provider = option.id,
                                                size = 18.dp,
                                                monochromeTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    text = {
                                        Column {
                                            Text(
                                                text = if (isIndonesian) option.displayNameId else option.displayNameEn,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (option.id == "Auto") {
                                                    if (isIndonesian) {
                                                        "Aktif: ${uiState.selectedModel.displayName} (${uiState.selectedModel.provider})"
                                                    } else {
                                                        "Active: ${uiState.selectedModel.displayName} (${uiState.selectedModel.provider})"
                                                    }
                                                } else {
                                                    if (isIndonesian) option.taglineId else option.taglineEn
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    onClick = {
                                        providerDropdownExpanded = false
                                        menuScope.launch {
                                            delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                            onProviderChange(option.id)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (activeProvider == "Auto") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("doc_intel_auto_model_banner"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChatProviderLogo(
                                    provider = uiState.selectedModel.provider,
                                    size = 18.dp,
                                    monochromeTint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isIndonesian) {
                                            "Model Chat Utama Aktif: ${uiState.selectedModel.displayName}"
                                        } else {
                                            "Active Main Chat Model: ${uiState.selectedModel.displayName}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${uiState.selectedModel.provider} • ${uiState.selectedModel.apiValue}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else if (activeModelOption != null) {
                        // Specific Model Dropdown
                        ExposedDropdownMenuBox(
                            expanded = modelDropdownExpanded,
                            onExpandedChange = { modelDropdownExpanded = !modelDropdownExpanded },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = "${activeModelOption.displayName} (${activeModelOption.modelId})",
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                label = {
                                    Text(if (isIndonesian) "Model AI" else "AI Model Engine")
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded)
                                },
                                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                shape = ThemedDropdownDefaults.AnchorShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                    .testTag("doc_intel_model_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = modelDropdownExpanded,
                                onDismissRequest = { modelDropdownExpanded = false },
                                shape = ThemedDropdownDefaults.MenuShape,
                                containerColor = ThemedDropdownDefaults.containerColor(),
                                tonalElevation = 0.dp,
                                shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                border = ThemedDropdownDefaults.border()
                            ) {
                                availableModels.forEach { modelOption ->
                                    val isSelected = modelOption.modelId == activeModelOption.modelId
                                    DropdownMenuItem(
                                        modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                            .testTag("doc_intel_model_option_${modelOption.modelId}"),
                                        colors = ThemedDropdownDefaults.itemColors(isSelected),
                                        text = {
                                            Column {
                                                Text(
                                                    text = "${modelOption.displayName} • ${modelOption.modelId}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isIndonesian) modelOption.subtitleId else modelOption.subtitleEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        },
                                        onClick = {
                                            modelDropdownExpanded = false
                                            onModelChange(modelOption.modelId)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Parsing Progress Card
            AnimatedVisibility(
                visible = isUploadingDocument,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIndonesian) {
                                        "Membaca ${uploadFileName.ifBlank { "Dokumen" }}..."
                                    } else {
                                        "Parsing ${uploadFileName.ifBlank { "Document" }}..."
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isIndonesian) {
                                        "Mengekstrak teks asli & struktur dokumen di perangkat..."
                                    } else {
                                        "Extracting real document structure and text locally..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        )
                    }
                }
            }

            // 3. Document Read Error Banner
            AnimatedVisibility(
                visible = uploadErrorMessage.isNotBlank() && !isUploadingDocument,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doc_intel_error_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Document read error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isIndonesian) "Gagal membaca dokumen" else "Failed to read document",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = uploadErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        IconButton(
                            onClick = { uploadErrorMessage = "" },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // 4. Document Upload / Manual Text Ingestion Card
            if (!hasDocumentLoaded && !isUploadingDocument) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isIndonesian) "1. SUMBER DOKUMEN" else "1. DOCUMENT SOURCE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Dropzone-inspired File Picker Card
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { launchDocumentPicker() }
                                .testTag("doc_intel_upload_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Upload document",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = if (isIndonesian) "Unggah Berkas Dokumen" else "Upload Document File",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isIndonesian) {
                                        "Mendukung PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), RTF, TXT, JSON, & CSV (maks 25 MB)"
                                    } else {
                                        "Supports PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), RTF, TXT, JSON, & CSV (max 25 MB)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Button(
                                    onClick = { launchDocumentPicker() },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("doc_intel_upload_button")
                                ) {
                                    Text(
                                        text = if (isIndonesian) "Pilih Dokumen dari Perangkat" else "Browse Document from Device",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Text(
                                text = if (isIndonesian) "ATAU TEMPEL TEKS" else "OR PASTE TEXT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }

                        OutlinedTextField(
                            value = rawTextContentInput,
                            onValueChange = { rawTextContentInput = it },
                            placeholder = {
                                Text(
                                    if (isIndonesian) "Tempel laporan, artikel, transkrip, atau catatan panjang di sini..."
                                    else "Paste an article, report, transcript, or notes here..."
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 200.dp)
                                .testTag("doc_intel_paste_input"),
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.bodySmall,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isIndonesian) {
                                    "${rawTextContentInput.length} karakter"
                                } else {
                                    "${rawTextContentInput.length} characters"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    uploadErrorMessage = ""
                                    showExtractedPreview = false
                                    onDocumentLoaded(
                                        null,
                                        "pasted-notes.txt",
                                        rawTextContentInput.trim(),
                                        if (isIndonesian) "Teks Manual" else "Pasted Text"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                enabled = rawTextContentInput.isNotBlank(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("doc_intel_load_pasted_button")
                            ) {
                                Text(
                                    text = if (isIndonesian) "Muat Teks untuk Analisa" else "Load Text for Analysis",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // 5. Loaded Document Telemetry & Content Preview Card
            if (hasDocumentLoaded) {
                val lowerSelected = uiState.docSelectedName.lowercase()
                val (fileBadgeLabel, badgeTint) = when {
                    lowerSelected.endsWith(".pdf") -> "PDF" to Color(0xFFDC2626)
                    lowerSelected.endsWith(".docx") || lowerSelected.endsWith(".docm") || lowerSelected.endsWith(".doc") -> "DOC" to Color(0xFF2563EB)
                    lowerSelected.endsWith(".xlsx") || lowerSelected.endsWith(".xlsm") || lowerSelected.endsWith(".xls") -> "XLS" to Color(0xFF059669)
                    lowerSelected.endsWith(".pptx") || lowerSelected.endsWith(".pptm") || lowerSelected.endsWith(".ppt") -> "PPT" to Color(0xFFD97706)
                    lowerSelected.endsWith(".rtf") -> "RTF" to Color(0xFF7C3AED)
                    lowerSelected.endsWith(".txt") || lowerSelected.endsWith(".md") -> "TXT" to Color(0xFF0F766E)
                    else -> "FILE" to MaterialTheme.colorScheme.primary
                }
                val wordCount = remember(uiState.docContentText) {
                    uiState.docContentText.split(Regex("\\s+")).count { it.isNotBlank() }
                }
                val readMinutes = (wordCount / 200).coerceAtLeast(1)

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF059669).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF059669).copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "SIAP DIANALISA" else "READY FOR ANALYSIS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.5.sp
                                        ),
                                        color = Color(0xFF059669)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { launchDocumentPicker() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isIndonesian) "Ganti" else "Replace",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onDocumentLoaded(null, "", "", "")
                                        rawTextContentInput = ""
                                        showExtractedPreview = false
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = if (isIndonesian) "Hapus dokumen" else "Remove document",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = badgeTint.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.35f)),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = fileBadgeLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = badgeTint
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.docSelectedName.ifBlank { "Document" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (uiState.docMetaInfo.isNotBlank()) {
                                    Text(
                                        text = uiState.docMetaInfo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // 3-Column Document Telemetry Strip
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DocStatCell(
                                label = if (isIndonesian) "Karakter" else "Characters",
                                value = formatCompactNumber(uiState.docContentText.length),
                                modifier = Modifier.weight(1f)
                            )
                            DocStatCell(
                                label = if (isIndonesian) "Kata" else "Words",
                                value = formatCompactNumber(wordCount),
                                modifier = Modifier.weight(1f)
                            )
                            DocStatCell(
                                label = if (isIndonesian) "Est. Baca" else "Read Time",
                                value = "~$readMinutes min",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Expandable Extracted Content Preview
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showExtractedPreview = !showExtractedPreview }
                                .testTag("doc_intel_preview_toggle"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isIndonesian) {
                                        "Pratinjau Teks Hasil Ekstraksi"
                                    } else {
                                        "Preview Extracted Content"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (showExtractedPreview) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Toggle preview",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = showExtractedPreview) {
                            val previewText = if (uiState.docContentText.length > 4000) {
                                uiState.docContentText.take(4000) +
                                    if (isIndonesian) "\n\n... [Menampilkan 4.000 karakter pertama]" else "\n\n... [Showing first 4,000 characters]"
                            } else {
                                uiState.docContentText
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            lineHeight = 18.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 220.dp)
                                            .verticalScroll(rememberScrollState())
                                            .padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Summary Configuration Studio Card
            if (uiState.docContentText.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = if (isIndonesian) "2. KONFIGURASI RINGKASAN" else "2. SUMMARY CONFIGURATION",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            docSummaryModes.forEach { mode ->
                                val isSel = summarizationStyle == mode.key
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { summarizationStyle = mode.key }
                                        .testTag("doc_style_${mode.key}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                        Text(
                                            text = if (isIndonesian) mode.labelId else mode.labelEn,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isIndonesian) mode.subtitleId else mode.subtitleEn,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isIndonesian) "Bahasa Hasil" else "Output Language",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                outputLanguageOptions.forEach { (key, label) ->
                                    val isSel = selectedOutputLanguage == key
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedOutputLanguage = key }
                                            .testTag("doc_language_${key.lowercase().replace(" ", "_")}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSel) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { onSummarizeClick(summarizationStyle, selectedOutputLanguage) },
                            enabled = !uiState.docIsLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("doc_intel_summarize_button")
                        ) {
                            if (uiState.docIsLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isIndonesian) "Menganalisa Dokumen..." else "Synthesizing Summary...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isIndonesian) "Buat Ringkasan AI" else "Generate AI Summary",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // 7. Summarization Output Card
            AnimatedVisibility(
                visible = uiState.docSummaryResult.isNotBlank() || uiState.docIsLoading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIndonesian) "Hasil Ringkasan AI" else "AI Summary Result",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val activeMode = docSummaryModes.firstOrNull { it.key == summarizationStyle }
                                if (activeMode != null) {
                                    Text(
                                        text = "${if (isIndonesian) activeMode.labelId else activeMode.labelEn} • $activeEngineLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (uiState.docSummaryResult.isNotBlank() && !uiState.docIsLoading) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onCopyText(uiState.docSummaryResult) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isIndonesian) "Salin" else "Copy",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onShareText(uiState.docSummaryResult) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = if (isIndonesian) "Bagikan" else "Share",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSummarizeClick(summarizationStyle, selectedOutputLanguage) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = if (isIndonesian) "Buat ulang" else "Regenerate",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                        )

                        if (uiState.docIsLoading) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = if (isIndonesian) {
                                        "Menyusun intisari terstruktur dari dokumen..."
                                    } else {
                                        "Synthesizing structured insights from document..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            SelectionContainer {
                                Text(
                                    text = uiState.docSummaryResult,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 8. Interactive Document Q&A Studio Card
            if (uiState.docContentText.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isIndonesian) "3. TANYA JAWAB DOKUMEN (Q&A)" else "3. INTERACTIVE DOCUMENT Q&A",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.9.sp
                                    ),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = if (isIndonesian) {
                                        "Ajukan pertanyaan spesifik langsung berdasarkan isi dokumen."
                                    } else {
                                        "Ask targeted questions grounded strictly in this document."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Quick Suggestion Prompts
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickQaSuggestions.forEach { suggestion ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !uiState.docQaIsLoading) {
                                            userQaPrompt = suggestion
                                            onAskQuestionClick(suggestion, selectedOutputLanguage)
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (uiState.docQaAnswer.isNotBlank() || uiState.docQaIsLoading) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isIndonesian) "Jawaban AI" else "AI Answer",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        if (uiState.docQaAnswer.isNotBlank() && !uiState.docQaIsLoading) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                IconButton(
                                                    onClick = { onCopyText(uiState.docQaAnswer) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = if (isIndonesian) "Salin jawaban" else "Copy answer",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onShareText(uiState.docQaAnswer) },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Share,
                                                        contentDescription = if (isIndonesian) "Bagikan jawaban" else "Share answer",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    if (uiState.docQaIsLoading) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                            Text(
                                                text = if (isIndonesian) "Mencari jawaban di dokumen..." else "Scanning document for answer...",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    } else {
                                        SelectionContainer {
                                            Text(
                                                text = uiState.docQaAnswer,
                                                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = userQaPrompt,
                            onValueChange = { userQaPrompt = it },
                            placeholder = {
                                Text(
                                    if (isIndonesian) "Contoh: 'Siapa pihak utama?' atau 'Berapa total anggarannya?'"
                                    else "e.g. 'Who are the key stakeholders?' or 'What is the total budget?'"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isQaFocused = it.isFocused }
                                .testTag("doc_intel_qa_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                            )
                        )

                        Button(
                            onClick = { onAskQuestionClick(userQaPrompt, selectedOutputLanguage) },
                            enabled = userQaPrompt.isNotBlank() && !uiState.docQaIsLoading,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("doc_intel_ask_button")
                        ) {
                            if (uiState.docQaIsLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (isIndonesian) "Mencari Jawaban..." else "Searching Answer...",
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isIndonesian) "Tanyakan ke AI" else "Ask Document AI",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DocumentStudioHeroBanner(
    isIndonesian: Boolean,
    hasDocumentLoaded: Boolean,
    formattedCredits: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val container = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("doc_intel_hero_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = container.copy(alpha = 0.18f)
        ),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        color = primary.copy(alpha = 0.06f),
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 0.94f, size.height * 0.18f)
                    )
                    drawCircle(
                        color = secondary.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.34f,
                        center = Offset(size.width * 0.88f, size.height * 0.82f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(primary.copy(alpha = 0.12f))
                                .border(1.dp, primary.copy(alpha = 0.22f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = "Document Intelligence Studio",
                                tint = primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Document Intelligence Studio",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isIndonesian) {
                                    "Ekstraksi dokumen nyata, ringkasan multi-gaya & tanya-jawab interaktif"
                                } else {
                                    "Real document parsing, structured summaries & grounded Q&A"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = "$formattedCredits Credits",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("PDF", "DOCX", "XLSX", "PPTX", "RTF", "TXT").forEach { fmt ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Text(
                                text = fmt,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (hasDocumentLoaded) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isIndonesian) "Dokumen Aktif" else "Document Active",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

private fun formatCompactNumber(value: Int): String {
    return "%,d".format(value)
}

internal fun getFileName(context: android.content.Context, uri: Uri): String {
    var fileName: String? = null
    if (uri.scheme == "content") {
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    if (fileName == null) {
        val path = uri.path
        if (path != null) {
            val cut = path.lastIndexOf('/')
            if (cut != -1) {
                fileName = path.substring(cut + 1)
            } else {
                fileName = path
            }
        }
    }
    return fileName?.ifBlank { "document.pdf" } ?: "document.pdf"
}
