package com.example.ui.chat

import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SearchSnippet
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ResearchProviderOption(
    val id: String,
    val displayNameEn: String,
    val displayNameId: String,
    val taglineEn: String,
    val taglineId: String
)

private data class ResearchModelOption(
    val displayName: String,
    val modelId: String,
    val subtitleEn: String,
    val subtitleId: String
)

private data class ResearchDepthMode(
    val key: String,
    val labelEn: String,
    val labelId: String,
    val subtitleEn: String,
    val subtitleId: String,
    val badge: String
)

private val researchProviderOptions = listOf(
    ResearchProviderOption(
        id = "Auto",
        displayNameEn = "Auto (Follow Main Chat)",
        displayNameId = "Otomatis (Ikuti Chat Utama)",
        taglineEn = "Uses the model currently active in Main Chat",
        taglineId = "Otomatis mengikuti model yang aktif di chat utama"
    ),
    ResearchProviderOption(
        id = "OpenAI",
        displayNameEn = "OpenAI",
        displayNameId = "OpenAI",
        taglineEn = "GPT-4o mini, GPT-4o, GPT-4.1 & GPT-5",
        taglineId = "GPT-4o mini, GPT-4o, GPT-4.1 & GPT-5"
    ),
    ResearchProviderOption(
        id = "Anthropic",
        displayNameEn = "Claude (Anthropic)",
        displayNameId = "Claude (Anthropic)",
        taglineEn = "Deep synthesis, nuance & academic dossiers",
        taglineId = "Sintesis mendalam, terstruktur & analitis"
    ),
    ResearchProviderOption(
        id = "Deepseek",
        displayNameEn = "DeepSeek",
        displayNameId = "DeepSeek",
        taglineEn = "High-efficiency technical & market analysis",
        taglineId = "Analisa teknis & pasar yang efisien"
    ),
    ResearchProviderOption(
        id = "Xai",
        displayNameEn = "Grok (xAI)",
        displayNameId = "Grok (xAI)",
        taglineEn = "Fast multi-source synthesis & trend radar",
        taglineId = "Sintesis cepat & pemetaan tren terkini"
    )
)

private fun researchModelsForProvider(provider: String): List<ResearchModelOption> {
    return when (provider) {
        "Anthropic" -> listOf(
            ResearchModelOption(
                "Claude Sonnet 5",
                "claude-sonnet-5",
                "Balanced multi-source synthesis & clarity",
                "Seimbang untuk sintesis multi-sumber & kejelasan"
            ),
            ResearchModelOption(
                "Claude Opus 5",
                "claude-opus-5",
                "Deepest reasoning for exhaustive research reports",
                "Penalaran terdalam untuk laporan riset lengkap"
            )
        )
        "Deepseek" -> listOf(
            ResearchModelOption(
                "DeepSeek Chat",
                "deepseek-chat",
                "Efficient structured intelligence & citation logic",
                "Analisa terstruktur yang hemat & akurat"
            )
        )
        "Xai" -> listOf(
            ResearchModelOption(
                "Grok 4.3",
                "grok-4.3",
                "Rapid cross-source trend synthesis",
                "Sintesis tren lintas sumber yang cepat"
            )
        )
        else -> listOf(
            ResearchModelOption(
                "GPT-4o mini",
                "gpt-4o-mini",
                "Low-latency everyday research brief",
                "Cepat & ringan untuk ringkasan riset harian"
            ),
            ResearchModelOption(
                "GPT-5",
                "gpt-5-2025-08-07",
                "Flagship reasoning for complex cross-source dossiers",
                "Model flagship untuk riset lintas sumber kompleks"
            ),
            ResearchModelOption(
                "GPT-5 mini",
                "gpt-5-mini-2025-08-07",
                "Next-gen fast synthesis & executive briefs",
                "Sintesis cepat generasi baru & ringkasan eksekutif"
            ),
            ResearchModelOption(
                "GPT-5 nano",
                "gpt-5-nano",
                "Ultra-fast overview & quick intelligence",
                "Ikhtisar ultra-cepat & intelijen ringkas"
            ),
            ResearchModelOption(
                "GPT-4o",
                "gpt-4o",
                "Rich flagship balance & structured clarity",
                "Kejelasan & keseimbangan analisa flagship"
            ),
            ResearchModelOption(
                "GPT-4.1",
                "gpt-4.1",
                "High-precision technical & policy research",
                "Presisi tinggi untuk riset teknis & kebijakan"
            ),
            ResearchModelOption(
                "GPT-4.1 mini",
                "gpt-4.1-mini",
                "Crisp, economical multi-query reporting",
                "Laporan multi-kueri ringkas & efisien"
            )
        )
    }
}

private val researchDepthModes = listOf(
    ResearchDepthMode(
        key = "Quick",
        labelEn = "Quick Brief",
        labelId = "Ringkas Cepat",
        subtitleEn = "Fast executive takeaways",
        subtitleId = "Intisari eksekutif cepat",
        badge = "2x"
    ),
    ResearchDepthMode(
        key = "Standard",
        labelEn = "Standard Deep Dive",
        labelId = "Analisa Standar",
        subtitleEn = "Balanced multi-angle report",
        subtitleId = "Laporan multi-sudut pandang",
        badge = "3x"
    ),
    ResearchDepthMode(
        key = "Exhaustive",
        labelEn = "Exhaustive Dossier",
        labelId = "Riset Mendalam",
        subtitleEn = "Metrics, risks & 2026 outlook",
        subtitleId = "Metrik, risiko & prospek 2026",
        badge = "4x"
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EddieDeepWebResearcherView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onLaunchResearch: (topic: String, depth: String, focusNotes: String, outputLanguage: String) -> Unit,
    onClear: () -> Unit,
    onShare: (String) -> Unit,
    onProviderChange: (String) -> Unit = {},
    onModelChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val menuScope = rememberCoroutineScope()
    val appLanguage = LocalAppLanguage.current
    val isIndonesian = appLanguage == AppLanguage.INDONESIAN

    var topicInput by remember(uiState.researchTopic) { mutableStateOf(uiState.researchTopic) }
    var focusNotesInput by remember { mutableStateOf("") }
    var showFocusField by remember { mutableStateOf(false) }
    var selectedDepth by remember { mutableStateOf(uiState.researchDepth.ifBlank { "Standard" }) }
    var selectedOutputLanguage by remember { mutableStateOf(uiState.researchOutputLanguage.ifBlank { "Auto" }) }
    var providerDropdownExpanded by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }
    var showSourcesExpanded by remember { mutableStateOf(true) }

    val scrollState = rememberScrollState()
    val isKeyboardVisible = WindowInsets.isImeVisible

    LaunchedEffect(isKeyboardVisible) {
        if (isKeyboardVisible) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    val activeProvider = remember(uiState.researchSelectedProvider) {
        when (uiState.researchSelectedProvider.trim().lowercase()) {
            "auto" -> "Auto"
            "anthropic", "claude" -> "Anthropic"
            "deepseek" -> "Deepseek"
            "xai", "grok" -> "Xai"
            else -> "OpenAI"
        }
    }
    val activeProviderOption = remember(activeProvider) {
        researchProviderOptions.firstOrNull { it.id == activeProvider } ?: researchProviderOptions.first()
    }
    val availableModels = remember(activeProvider) {
        if (activeProvider == "Auto") emptyList() else researchModelsForProvider(activeProvider)
    }
    val activeModelOption = remember(availableModels, uiState.researchSelectedModel) {
        availableModels.firstOrNull { it.modelId == uiState.researchSelectedModel }
            ?: availableModels.firstOrNull()
    }
    val resolvedLogoProvider = remember(activeProvider, uiState.selectedModel.provider) {
        if (activeProvider == "Auto") uiState.selectedModel.provider else activeProvider
    }
    val activeEngineSummary = remember(activeProvider, activeModelOption, uiState.selectedModel) {
        if (activeProvider == "Auto") {
            "Auto • ${uiState.selectedModel.displayName} (${uiState.selectedModel.apiValue})"
        } else {
            val name = activeModelOption?.displayName ?: uiState.researchSelectedModel
            val id = activeModelOption?.modelId ?: uiState.researchSelectedModel
            "$name ($id)"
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

    val quickTopicPresets = remember(isIndonesian) {
        if (isIndonesian) {
            listOf(
                "Teknologi Baterai Solid-State 2026",
                "Regulasi & Tata Kelola AI Global",
                "Tren Pasar Saham & Infrastruktur AI",
                "Ekonomi Digital & Fintech Asia Tenggara"
            )
        } else {
            listOf(
                "Solid-State Battery Technology 2026",
                "Global AI Regulation & Policy",
                "AI Infrastructure & Stock Market Outlook",
                "Sustainable Smart-City Economics"
            )
        }
    }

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
            // 1. Atmospheric Research Studio Hero Banner
            ResearchStudioHeroBanner(
                isIndonesian = isIndonesian,
                isResearchActive = uiState.researchIsLoading || uiState.researchReport.isNotBlank(),
                formattedCredits = uiState.getFormattedTokens()
            )

            // 2. AI Engine Selector Card (Auto / OpenAI / Claude / DeepSeek / Grok)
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
                            text = if (isIndonesian) "MESIN AI SINTESIS RISET" else "RESEARCH SYNTHESIS AI ENGINE",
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

                    // Provider Dropdown
                    ExposedDropdownMenuBox(
                        expanded = providerDropdownExpanded,
                        onExpandedChange = {
                            if (!uiState.researchIsLoading) {
                                providerDropdownExpanded = !providerDropdownExpanded
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = if (isIndonesian) activeProviderOption.displayNameId else activeProviderOption.displayNameEn,
                            onValueChange = {},
                            readOnly = true,
                            enabled = !uiState.researchIsLoading,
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
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !uiState.researchIsLoading)
                                .testTag("research_provider_dropdown")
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
                            researchProviderOptions.forEach { option ->
                                val isSelected = option.id == activeProviderOption.id
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                        .testTag("research_provider_option_${option.id.lowercase()}"),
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
                                .testTag("research_auto_model_banner"),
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
                        ExposedDropdownMenuBox(
                            expanded = modelDropdownExpanded,
                            onExpandedChange = {
                                if (!uiState.researchIsLoading) {
                                    modelDropdownExpanded = !modelDropdownExpanded
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = "${activeModelOption.displayName} (${activeModelOption.modelId})",
                                onValueChange = {},
                                readOnly = true,
                                enabled = !uiState.researchIsLoading,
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
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !uiState.researchIsLoading)
                                    .testTag("research_model_dropdown")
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
                                            .testTag("research_model_option_${modelOption.modelId}"),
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

            // 3. Research Mission Configuration Card
            if (uiState.researchReport.isBlank() && !uiState.researchIsLoading) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section 1: Topic & Presets
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isIndonesian) "1. TOPIK & FOKUS PENELITIAN" else "1. RESEARCH TOPIC & ANGLE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )

                            OutlinedTextField(
                                value = topicInput,
                                onValueChange = { topicInput = it },
                                label = {
                                    Text(if (isIndonesian) "Topik Riset Mendalam" else "Deep Research Topic")
                                },
                                placeholder = {
                                    Text(
                                        if (isIndonesian) "Misal: Dampak Komputasi Kuantum terhadap Keamanan Finansial 2026"
                                        else "e.g., Solid-State Battery Economics 2026 or Global AI Regulation"
                                    )
                                },
                                trailingIcon = {
                                    if (topicInput.isNotEmpty()) {
                                        IconButton(
                                            onClick = { topicInput = "" },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = if (isIndonesian) "Hapus topik" else "Clear topic",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("research_topic_input"),
                                shape = RoundedCornerShape(12.dp),
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                )
                            )

                            // Quick topic presets
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isIndonesian) "Inspirasi Topik Cepat" else "Quick Topic Presets",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    quickTopicPresets.forEach { preset ->
                                        val isSel = topicInput.equals(preset, ignoreCase = true)
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { topicInput = preset },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isSel) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            )
                                        ) {
                                            Text(
                                                text = preset,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Collapsible Focus / Specific Questions field
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showFocusField = !showFocusField }
                                    .testTag("research_focus_toggle"),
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
                                            "Sudut Pandang / Pertanyaan Khusus (Opsional)"
                                        } else {
                                            "Custom Research Angle / Questions (Optional)"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = if (showFocusField) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle custom angle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            AnimatedVisibility(visible = showFocusField) {
                                OutlinedTextField(
                                    value = focusNotesInput,
                                    onValueChange = { focusNotesInput = it },
                                    placeholder = {
                                        Text(
                                            if (isIndonesian) {
                                                "Misal: Bandingkan biaya implementasi, pemain utama di Asia, dan regulasi terbaru."
                                            } else {
                                                "e.g., Compare cost benchmarks, key APAC players, and 2026 regulatory hurdles."
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("research_focus_input"),
                                    shape = RoundedCornerShape(12.dp),
                                    minLines = 2,
                                    maxLines = 4,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                        // Section 2: Research Depth Selector
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isIndonesian) "2. KEDALAMAN & CAKUPAN RISET" else "2. RESEARCH DEPTH & SCOPE",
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
                                researchDepthModes.forEach { mode ->
                                    val isSel = selectedDepth == mode.key
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedDepth = mode.key }
                                            .testTag("research_depth_${mode.key.lowercase()}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column {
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
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                else MaterialTheme.colorScheme.surface
                                            ) {
                                                Text(
                                                    text = mode.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontSize = 10.sp
                                                    ),
                                                    color = if (isSel) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

                        // Section 3: Output Language
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isIndonesian) "3. BAHASA LAPORAN AKHIR" else "3. REPORT OUTPUT LANGUAGE",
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
                                outputLanguageOptions.forEach { (key, label) ->
                                    val isSel = selectedOutputLanguage == key
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedOutputLanguage = key }
                                            .testTag("research_language_${key.lowercase().replace(" ", "_")}"),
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
                            onClick = {
                                if (topicInput.isNotBlank()) {
                                    onLaunchResearch(
                                        topicInput.trim(),
                                        selectedDepth,
                                        focusNotesInput.trim(),
                                        selectedOutputLanguage
                                    )
                                } else {
                                    Toast.makeText(
                                        context,
                                        if (isIndonesian) "Masukkan topik penelitian terlebih dahulu."
                                        else "Please enter a research topic first.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("research_launch_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isIndonesian) "Mulai Riset Web Mendalam" else "Launch Deep Web Research",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            // 4. Multi-Stage Autonomous Pipeline & Telemetry Console (while loading)
            AnimatedVisibility(
                visible = uiState.researchIsLoading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                ResearchLivePipelineCard(
                    isIndonesian = isIndonesian,
                    topic = uiState.researchTopic,
                    depth = uiState.researchDepth,
                    currentStage = uiState.researchCurrentStage,
                    activeEngineLabel = activeEngineSummary,
                    logs = uiState.researchProgressLogs
                )
            }

            // 5. Completed Report & Source Intelligence
            AnimatedVisibility(
                visible = uiState.researchReport.isNotBlank() && !uiState.researchIsLoading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val wordCount = remember(uiState.researchReport) {
                    uiState.researchReport.split(Regex("\\s+")).count { it.isNotBlank() }
                }
                val readMinutes = (wordCount / 200).coerceAtLeast(1)

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Telemetry Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResearchMetricTile(
                            label = if (isIndonesian) "Sumber" else "Sources",
                            value = "${uiState.researchSources.size}",
                            modifier = Modifier.weight(1f)
                        )
                        ResearchMetricTile(
                            label = if (isIndonesian) "Kata" else "Words",
                            value = "%,d".format(wordCount),
                            modifier = Modifier.weight(1f)
                        )
                        ResearchMetricTile(
                            label = if (isIndonesian) "Est. Baca" else "Read Time",
                            value = "~$readMinutes min",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Indexed Sources Inspector
                    if (uiState.researchSources.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showSourcesExpanded = !showSourcesExpanded }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isIndonesian) {
                                            "SUMBER TERINDEKS (${uiState.researchSources.size})"
                                        } else {
                                            "INDEXED WEB SOURCES (${uiState.researchSources.size})"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Icon(
                                        imageVector = if (showSourcesExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Toggle sources",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                AnimatedVisibility(visible = showSourcesExpanded) {
                                    Column(
                                        modifier = Modifier.padding(top = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.researchSources.forEachIndexed { idx, source ->
                                            ResearchSourceRow(
                                                index = idx + 1,
                                                snippet = source,
                                                onOpenLink = { link ->
                                                    try {
                                                        uriHandler.openUri(link)
                                                    } catch (_: Exception) {
                                                        Toast.makeText(
                                                            context,
                                                            if (isIndonesian) "Tidak dapat membuka tautan sumber." else "Unable to open source link.",
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Final Synthesized Report Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("research_report_card"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (isIndonesian) "LAPORAN RISET MENDALAM" else "FINAL INTELLIGENCE REPORT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = uiState.researchTopic,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${uiState.researchDepth} • $activeEngineSummary",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(uiState.researchReport))
                                            Toast.makeText(
                                                context,
                                                if (isIndonesian) "Laporan disalin!" else "Report copied to clipboard!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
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
                                        onClick = { onShare(uiState.researchReport) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = if (isIndonesian) "Bagikan laporan" else "Share report",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (uiState.researchTopic.isNotBlank()) {
                                                onLaunchResearch(
                                                    uiState.researchTopic,
                                                    selectedDepth,
                                                    focusNotesInput.trim(),
                                                    selectedOutputLanguage
                                                )
                                            }
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = if (isIndonesian) "Riset ulang" else "Regenerate report",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            )

                            SelectionContainer {
                                Text(
                                    text = uiState.researchReport,
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // New Research CTA
                    OutlinedButton(
                        onClick = onClear,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("research_new_topic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isIndonesian) "Teliti Topik Lain" else "Research Another Topic",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResearchStudioHeroBanner(
    isIndonesian: Boolean,
    isResearchActive: Boolean,
    formattedCredits: String
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val container = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("research_hero_banner"),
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
                        radius = size.minDimension * 0.56f,
                        center = Offset(size.width * 0.93f, size.height * 0.2f)
                    )
                    drawCircle(
                        color = secondary.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.34f,
                        center = Offset(size.width * 0.87f, size.height * 0.8f),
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
                                imageVector = Icons.Default.Search,
                                contentDescription = "Deep Web Research Studio",
                                tint = primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Deep Web Research Studio",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isIndonesian) {
                                    "Agen riset multi-tahap: perencanaan kueri, indeks web, verifikasi sumber & sintesis laporan"
                                } else {
                                    "Multi-stage research agent: query vectors, web indexing, cross-checking & synthesis"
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
                    val tags = if (isIndonesian) {
                        listOf("Multi-Kueri", "Cross-Check Fakta", "Sitasi Sumber", "Multi-Model AI")
                    } else {
                        listOf("Multi-Vector", "Fact Cross-Check", "Source Citations", "Multi-Model AI")
                    }
                    tags.forEach { badgeText ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (isResearchActive) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primary.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isIndonesian) "Riset Aktif" else "Research Active",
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
private fun ResearchLivePipelineCard(
    isIndonesian: Boolean,
    topic: String,
    depth: String,
    currentStage: Int,
    activeEngineLabel: String,
    logs: List<String>
) {
    val stages = remember(isIndonesian) {
        if (isIndonesian) {
            listOf("Kueri", "Crawl", "Verifikasi", "Sintesis")
        } else {
            listOf("Plan", "Crawl", "Verify", "Synthesize")
        }
    }
    val progressFraction = (currentStage.coerceIn(1, 4) / 4f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("research_pipeline_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(18.dp)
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndonesian) "AGEN RISET SEDANG BERJALAN" else "AUTONOMOUS RESEARCH IN PROGRESS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = topic,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$depth • $activeEngineLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "${currentStage.coerceIn(1, 4)}/4",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )

            // 4-step pipeline status indicators
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stages.forEachIndexed { idx, label ->
                    val stepNum = idx + 1
                    val isDone = currentStage > stepNum
                    val isActive = currentStage == stepNum
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            isDone -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            isActive -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                isDone || isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            when {
                                isDone -> {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                isActive -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                                    )
                                }
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = if (isActive || isDone) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Telemetry Log Console
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AGENT TELEMETRY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "LIVE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    )
                    logs.forEach { logLine ->
                        Text(
                            text = logLine,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResearchMetricTile(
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

@Composable
private fun ResearchSourceRow(
    index: Int,
    snippet: SearchSnippet,
    onOpenLink: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onOpenLink(snippet.link) },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "[$index] ${snippet.source}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = snippet.date,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = snippet.title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = snippet.snippet,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
