package com.example.ui.chat

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.formatTextWithProfEddieBranding

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EddieSocialMediaGeneratorView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onGenerate: (
        idea: String,
        tone: String,
        goal: String,
        audience: String,
        outputLanguage: String,
        includeHashtags: Boolean,
        includeEmojis: Boolean,
        selectedPlatforms: Set<String>
    ) -> Unit,
    onUpdateDraft: (platformKey: String, newText: String) -> Unit = { _, _ -> },
    onRefineDraft: (platformKey: String, instruction: String) -> Unit = { _, _ -> },
    onGenerateVisual: (platformKey: String) -> Unit = {},
    onRestoreCampaign: (SocialCampaignSnapshot) -> Unit = {},
    onClear: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val appLanguage = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val isIndonesian = appLanguage == AppLanguage.INDONESIAN

    var ideaInput by remember { mutableStateOf(uiState.socialIdea) }
    var audienceInput by remember { mutableStateOf(uiState.socialAudience) }
    var selectedTone by remember { mutableStateOf(uiState.socialTone.ifBlank { "Professional" }) }
    var selectedGoal by remember { mutableStateOf(uiState.socialGoal.ifBlank { "Awareness & Reach" }) }
    var selectedOutputLanguage by remember { mutableStateOf(uiState.socialOutputLanguage.ifBlank { "Auto" }) }
    var includeHashtags by remember { mutableStateOf(uiState.socialIncludeHashtags) }
    var includeEmojis by remember { mutableStateOf(uiState.socialIncludeEmojis) }
    var selectedPlatforms by remember {
        mutableStateOf(
            uiState.socialSelectedPlatforms.ifEmpty { setOf("LinkedIn", "Twitter", "Instagram", "TikTok") }
        )
    }

    var selectedPlatformTab by remember { mutableStateOf("LinkedIn") }
    var isEditMode by remember { mutableStateOf(false) }

    val templates = remember { defaultSocialTemplates() }

    val goalOptions = remember(isIndonesian) {
        listOf(
            "Awareness & Reach" to (if (isIndonesian) "Jangkauan" else "Awareness"),
            "Engagement" to (if (isIndonesian) "Interaksi" else "Engagement"),
            "Product Launch" to (if (isIndonesian) "Peluncuran" else "Product Launch"),
            "Education" to (if (isIndonesian) "Edukasi" else "Education"),
            "Conversion & Sales" to (if (isIndonesian) "Konversi" else "Conversion")
        )
    }

    val toneOptions = remember(isIndonesian) {
        listOf(
            "Professional" to (if (isIndonesian) "Profesional" else "Professional"),
            "Witty" to (if (isIndonesian) "Cerdas & Ringkas" else "Witty & Bold"),
            "Storytelling" to "Storytelling",
            "Urgent" to (if (isIndonesian) "Mendesak" else "Urgent"),
            "Aesthetic" to (if (isIndonesian) "Minimalis" else "Minimalist"),
            "Casual" to (if (isIndonesian) "Santai" else "Conversational")
        )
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

    val hasAnyDraft = uiState.socialLinkedInPost.isNotBlank() ||
        uiState.socialTwitterPost.isNotBlank() ||
        uiState.socialInstagramPost.isNotBlank() ||
        uiState.socialTikTokPost.isNotBlank()

    val draftReadyCount = listOf(
        uiState.socialLinkedInPost,
        uiState.socialTwitterPost,
        uiState.socialInstagramPost,
        uiState.socialTikTokPost
    ).count { it.isNotBlank() }

    fun shareContent(platformName: String, text: String) {
        if (text.isBlank()) return
        try {
            val brandedText = formatTextWithProfEddieBranding(text, strings.shareBrandingFooter)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "$platformName Draft · Prof Eddie")
                putExtra(Intent.EXTRA_TEXT, brandedText)
            }
            val shareIntent = Intent.createChooser(sendIntent, "Share $platformName Draft")
            context.startActivity(shareIntent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                if (isIndonesian) "Gagal membuka menu bagikan." else "Could not launch sharing.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun copyToClipboard(text: String, label: String) {
        if (text.isBlank()) return
        clipboardManager.setText(AnnotatedString(text))
        Toast.makeText(
            context,
            if (isIndonesian) "$label berhasil disalin!" else "$label copied to clipboard!",
            Toast.LENGTH_SHORT
        ).show()
    }

    val scrollState = rememberScrollState()
    val isKeyboardVisible = WindowInsets.isImeVisible
    LaunchedEffect(uiState.socialIsLoading) {
        if (uiState.socialIsLoading) {
            scrollState.animateScrollTo(0)
        }
    }
    LaunchedEffect(isKeyboardVisible) {
        if (isKeyboardVisible && !hasAnyDraft) {
            scrollState.animateScrollTo(scrollState.maxValue)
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
            // 1. Atmospheric Hero Studio Header
            val activeSocialAiModel = remember(
                uiState.socialSelectedProvider,
                uiState.socialSelectedModel,
                uiState.selectedModel,
                uiState.availableModels,
                uiState.customModels
            ) {
                resolveActiveModelForTab(uiState, "social_gen")
            }
            SocialHeroBanner(
                isIndonesian = isIndonesian,
                formattedCredits = uiState.getFormattedTokens(),
                draftReadyCount = draftReadyCount,
                activeProvider = activeSocialAiModel.provider,
                activeModelLabel = activeSocialAiModel.apiValue
            )

            // 2. Quick-Start Campaign Starter Templates
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isIndonesian) "INSPIRASI KAMPANYE CEPAT" else "QUICK-START CAMPAIGN TEMPLATES",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (isIndonesian) "Ketuk untuk isi otomatis" else "Tap to autofill",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(templates, key = { it.id }) { tpl ->
                        val title = if (isIndonesian) tpl.titleId else tpl.titleEn
                        val category = if (isIndonesian) tpl.categoryId else tpl.categoryEn
                        val ideaText = if (isIndonesian) tpl.ideaId else tpl.ideaEn
                        val isActiveTemplate = ideaInput.trim() == ideaText

                        Card(
                            modifier = Modifier
                                .width(172.dp)
                                .clickable {
                                    ideaInput = ideaText
                                    selectedTone = tpl.suggestedTone
                                    selectedGoal = tpl.suggestedGoal
                                }
                                .testTag("social_template_${tpl.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActiveTemplate) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (isActiveTemplate) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tpl.codeIndex,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                                    ) {
                                        Text(
                                            text = category,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ideaText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            // 3. Recent Campaign History Switcher
            if (uiState.socialRecentCampaigns.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isIndonesian) "KAMPANYE TERAKHIR" else "RECENT CAMPAIGNS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.socialRecentCampaigns, key = { it.id }) { snap ->
                            val isCurrent = snap.idea == uiState.socialIdea && snap.tone == uiState.socialTone
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onRestoreCampaign(snap)
                                        ideaInput = snap.idea
                                        selectedTone = snap.tone
                                        selectedGoal = snap.goal
                                        audienceInput = snap.audience
                                    },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = snap.idea,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                    Text(
                                        text = "• ${snap.tone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Synthesis Loading State
            AnimatedVisibility(
                visible = uiState.socialIsLoading,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SocialSynthesisLoadingCard(
                    idea = ideaInput.ifBlank { uiState.socialIdea },
                    isIndonesian = isIndonesian
                )
            }

            // 5. Generated Output & Live Native Preview Workspace
            AnimatedVisibility(
                visible = !uiState.socialIsLoading && hasAnyDraft,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val visiblePlatforms = remember(uiState.socialSelectedPlatforms) {
                    SocialPlatformSpec.entries
                        .filter { uiState.socialSelectedPlatforms.contains(it.key) }
                        .ifEmpty { SocialPlatformSpec.entries.toList() }
                }
                LaunchedEffect(visiblePlatforms) {
                    if (visiblePlatforms.none { it.key == selectedPlatformTab }) {
                        selectedPlatformTab = visiblePlatforms.first().key
                    }
                }
                val activeSpec = SocialPlatformSpec.fromKey(selectedPlatformTab)
                val activeDraft = when (activeSpec) {
                    SocialPlatformSpec.LINKEDIN -> uiState.socialLinkedInPost
                    SocialPlatformSpec.TWITTER -> uiState.socialTwitterPost
                    SocialPlatformSpec.INSTAGRAM -> uiState.socialInstagramPost
                    SocialPlatformSpec.TIKTOK -> uiState.socialTikTokPost
                }
                val activeBestTime = when (activeSpec) {
                    SocialPlatformSpec.LINKEDIN -> uiState.socialLinkedInBestTime
                    SocialPlatformSpec.TWITTER -> uiState.socialTwitterBestTime
                    SocialPlatformSpec.INSTAGRAM -> uiState.socialInstagramBestTime
                    SocialPlatformSpec.TIKTOK -> uiState.socialTikTokBestTime
                }
                val activeImageUrl = when (activeSpec) {
                    SocialPlatformSpec.LINKEDIN -> uiState.socialLinkedInImageUrl
                    SocialPlatformSpec.TWITTER -> uiState.socialTwitterImageUrl
                    SocialPlatformSpec.INSTAGRAM -> uiState.socialInstagramImageUrl
                    SocialPlatformSpec.TIKTOK -> uiState.socialTikTokImageUrl
                }
                val activeImagePrompt = when (activeSpec) {
                    SocialPlatformSpec.LINKEDIN -> uiState.socialLinkedInImagePrompt
                    SocialPlatformSpec.TWITTER -> uiState.socialTwitterImagePrompt
                    SocialPlatformSpec.INSTAGRAM -> uiState.socialInstagramImagePrompt
                    SocialPlatformSpec.TIKTOK -> uiState.socialTikTokImagePrompt
                }

                val extractedHashtags = remember(activeDraft) {
                    Regex("#[\\p{L}\\p{N}_]+")
                        .findAll(activeDraft)
                        .map { it.value }
                        .distinct()
                        .toList()
                }
                val wordCount = remember(activeDraft) {
                    activeDraft.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("social_results_workspace"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Top Row: Title + Copy All + Clear
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isIndonesian) "HASIL KAMPANYE SIAP TAYANG" else "CAMPAIGN WORKSPACE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.9.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${uiState.socialGoal} • ${uiState.socialTone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val bundle = buildString {
                                            if (uiState.socialLinkedInPost.isNotBlank()) {
                                                append("=== LinkedIn ===\n${uiState.socialLinkedInPost}\n\n")
                                            }
                                            if (uiState.socialTwitterPost.isNotBlank()) {
                                                append("=== X / Twitter ===\n${uiState.socialTwitterPost}\n\n")
                                            }
                                            if (uiState.socialInstagramPost.isNotBlank()) {
                                                append("=== Instagram ===\n${uiState.socialInstagramPost}\n\n")
                                            }
                                            if (uiState.socialTikTokPost.isNotBlank()) {
                                                append("=== TikTok / Reels ===\n${uiState.socialTikTokPost}\n")
                                            }
                                        }.trim()
                                        copyToClipboard(
                                            bundle,
                                            if (isIndonesian) "Semua draft" else "All drafts"
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("social_copy_all_button")
                                ) {
                                    Text(
                                        text = if (isIndonesian) "Salin Semua" else "Copy All",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        isEditMode = false
                                        onClear()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("social_clear_drafts_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = if (isIndonesian) "Hapus draft" else "Clear drafts",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Hook Strategy Tip
                        if (uiState.socialHookTip.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = uiState.socialHookTip,
                                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        // Platform Switcher Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            visiblePlatforms.forEach { spec ->
                                val isSelected = selectedPlatformTab == spec.key
                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedPlatformTab = spec.key }
                                        .testTag("social_platform_tab_${spec.key.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) spec.accentColor.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) spec.accentColor
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected) spec.accentColor
                                                    else spec.accentColor.copy(alpha = 0.72f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = spec.badgeCode,
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = spec.shortName,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) spec.accentColor
                                            else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Preview vs Edit Toggle + Character Meter
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = !isEditMode,
                                    onClick = { isEditMode = false },
                                    label = {
                                        Text(
                                            text = if (isIndonesian) "Pratinjau Feed" else "Feed Preview",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = activeSpec.accentColor.copy(alpha = 0.16f),
                                        selectedLabelColor = activeSpec.accentColor,
                                        selectedLeadingIconColor = activeSpec.accentColor
                                    ),
                                    modifier = Modifier.testTag("social_preview_mode_chip")
                                )
                                FilterChip(
                                    selected = isEditMode,
                                    onClick = { isEditMode = true },
                                    label = {
                                        Text(
                                            text = if (isIndonesian) "Edit & Poles" else "Edit & Refine",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = activeSpec.accentColor.copy(alpha = 0.16f),
                                        selectedLabelColor = activeSpec.accentColor,
                                        selectedLeadingIconColor = activeSpec.accentColor
                                    ),
                                    modifier = Modifier.testTag("social_edit_mode_chip")
                                )
                            }

                            val charCount = activeDraft.length
                            val limit = activeSpec.charLimit
                            val isOverLimit = limit != null && charCount > limit
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (limit != null) "$charCount / $limit" else "$charCount chars",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isOverLimit) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (isIndonesian) "$wordCount kata" else "$wordCount words",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // X/Twitter Character Limit Progress Bar
                        if (activeSpec == SocialPlatformSpec.TWITTER) {
                            val ratio = (activeDraft.length / 280f).coerceIn(0f, 1f)
                            val over = activeDraft.length > 280
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = if (over) MaterialTheme.colorScheme.error else activeSpec.accentColor,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        // Main Draft View (Native Feed Preview OR Inline Editor)
                        if (isEditMode) {
                            OutlinedTextField(
                                value = activeDraft,
                                onValueChange = { onUpdateDraft(activeSpec.key, it) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("social_draft_editor"),
                                minLines = 5,
                                maxLines = 12,
                                shape = RoundedCornerShape(14.dp),
                                label = {
                                    Text(
                                        if (isIndonesian) "Edit naskah ${activeSpec.displayName}"
                                        else "Edit ${activeSpec.displayName} draft"
                                    )
                                }
                            )
                        } else {
                            SocialFeedPreviewCard(
                                spec = activeSpec,
                                authorName = uiState.currentUserProfile?.username ?: "Prof Eddie Creator",
                                authorPhotoUrl = uiState.currentUserProfile?.photoUrl,
                                draftText = activeDraft,
                                bestTimeText = activeBestTime,
                                imageUrl = activeImageUrl,
                                imagePrompt = activeImagePrompt,
                                isGeneratingImage = uiState.socialGeneratingImageForPlatform == activeSpec.key,
                                isIndonesian = isIndonesian,
                                onGenerateAiImage = { onGenerateVisual(activeSpec.key) },
                                onSaveImage = {
                                    if (activeImageUrl.isNotBlank()) {
                                        downloadAndroidImage(
                                            context = context,
                                            imageUrl = activeImageUrl,
                                            prompt = "${activeSpec.key}_social_visual"
                                        ) { savedPath ->
                                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                                Toast.makeText(
                                                    context,
                                                    savedPath ?: if (isIndonesian) "Gambar tersimpan!" else "Image saved!",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onCopyPrompt = {
                                    copyToClipboard(
                                        activeImagePrompt,
                                        if (isIndonesian) "Prompt visual" else "Art prompt"
                                    )
                                }
                            )
                        }

                        // AI Quick Refine Modifiers
                        val isRefining = uiState.socialRefiningPlatform == activeSpec.key
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isIndonesian) "POLES CEPAT DENGAN AI" else "AI QUICK REFINE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (isRefining) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }

                            val refineActions = remember(isIndonesian) {
                                if (isIndonesian) {
                                    listOf(
                                        "Lebih Singkat" to "Make it 35% shorter, tighter, and more concise while keeping the core hook",
                                        "Hook Lebih Kuat" to "Rewrite the opening line to be dramatically more curiosity-inducing and scroll-stopping",
                                        "Tambah CTA" to "Add a stronger interactive call-to-action at the end asking readers to comment or save",
                                        "Terjemah EN/ID" to "Translate fluently to the opposite language between Indonesian and English while keeping native tone"
                                    )
                                } else {
                                    listOf(
                                        "Shorter" to "Make it 35% shorter, punchier, and easier to skim",
                                        "Stronger Hook" to "Upgrade the opening hook to be much bolder and scroll-stopping",
                                        "Boost CTA" to "End with an engaging question or save/share call-to-action",
                                        "Translate ID/EN" to "Translate fluently to Indonesian if currently English, or English if currently Indonesian"
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                refineActions.forEach { (label, instruction) ->
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !isRefining) {
                                                onRefineDraft(activeSpec.key, instruction)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                        )
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Extracted Hashtags Quick Copy Strip
                        if (extractedHashtags.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isIndonesian) "HASHTAG SIAP SALIN" else "EXTRACTED HASHTAGS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (isIndonesian) "Salin Hashtag" else "Copy Hashtags",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = activeSpec.accentColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                copyToClipboard(
                                                    extractedHashtags.joinToString(" "),
                                                    "Hashtags"
                                                )
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    extractedHashtags.forEach { tag ->
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { copyToClipboard(tag, tag) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = activeSpec.accentColor.copy(alpha = 0.1f)
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = activeSpec.accentColor,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        // Copy & Share Primary Action Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { copyToClipboard(activeDraft, activeSpec.displayName) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("social_copy_draft_button"),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (isIndonesian) "Salin Draft" else "Copy Draft",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = { shareContent(activeSpec.displayName, activeDraft) },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("social_share_draft_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = activeSpec.accentColor,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isIndonesian) "Bagikan Post" else "Share Post",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 6. Campaign Builder Input Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("social_builder_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: Idea + Randomize Dice
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isIndonesian) "1. IDE ATAU KONSEP KAMPANYE" else "1. CAMPAIGN IDEA OR CONCEPT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val nextTpl = templates.filterNot {
                                            val txt = if (isIndonesian) it.ideaId else it.ideaEn
                                            txt == ideaInput.trim()
                                        }.randomOrNull() ?: templates.first()
                                        ideaInput = if (isIndonesian) nextTpl.ideaId else nextTpl.ideaEn
                                        selectedTone = nextTpl.suggestedTone
                                        selectedGoal = nextTpl.suggestedGoal
                                    }
                                    .testTag("social_random_idea_button"),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isIndonesian) "Isi Contoh" else "Sample Idea",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = ideaInput,
                            onValueChange = { ideaInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_idea_input"),
                            placeholder = {
                                Text(
                                    if (isIndonesian) {
                                        "Contoh: meluncurkan aplikasi catatan AI untuk mahasiswa dengan ringkasan otomatis..."
                                    } else {
                                        "e.g. launching a sustainable cold-brew coffee brand in biodegradable cans..."
                                    }
                                )
                            },
                            trailingIcon = {
                                if (ideaInput.isNotEmpty()) {
                                    IconButton(onClick = { ideaInput = "" }) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear idea"
                                        )
                                    }
                                }
                            },
                            minLines = 2,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    // Section 2: Campaign Goal
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isIndonesian) "2. TUJUAN KAMPANYE" else "2. CAMPAIGN GOAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            goalOptions.forEach { (key, label) ->
                                val isSel = selectedGoal == key
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedGoal = key }
                                        .testTag("social_goal_${key.lowercase().replace(" ", "_")}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Section 3: Copywriting Tone & Style
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isIndonesian) "3. GAYA BAHASA & VIBE" else "3. COPYWRITING TONE & VIBE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            toneOptions.forEach { (key, label) ->
                                val isSel = selectedTone == key
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { selectedTone = key }
                                        .testTag("social_tone_${key.lowercase()}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSel) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (isSel) 1.5.dp else 1.dp,
                                        color = if (isSel) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                    )
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Section 4: Target Audience + Output Language + Switches
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isIndonesian) "4. AUDIENS, BAHASA & PENGATURAN" else "4. AUDIENCE, LANGUAGE & FORMAT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.9.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = audienceInput,
                            onValueChange = { audienceInput = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("social_audience_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    if (isIndonesian) "Target Audiens (opsional)" else "Target Audience (optional)"
                                )
                            },
                            placeholder = {
                                Text(
                                    if (isIndonesian) "Contoh: Gen Z kreator, pemilik UMKM, developer..."
                                    else "e.g. startup founders, Gen Z creators, busy parents..."
                                )
                            }
                        )

                        Text(
                            text = if (isIndonesian) "Bahasa Output" else "Output Language",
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
                                        .testTag("social_language_${key.lowercase().replace(" ", "_")}"),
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
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = includeHashtags,
                                onClick = { includeHashtags = !includeHashtags },
                                label = { Text("#Hashtags", fontSize = 12.sp) },
                                leadingIcon = if (includeHashtags) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null
                            )
                            FilterChip(
                                selected = includeEmojis,
                                onClick = { includeEmojis = !includeEmojis },
                                label = { Text(if (isIndonesian) "Gunakan Emoji" else "Use Emoji", fontSize = 12.sp) },
                                leadingIcon = if (includeEmojis) {
                                    {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                } else null
                            )
                            SocialPlatformSpec.entries.forEach { spec ->
                                val active = selectedPlatforms.contains(spec.key)
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        selectedPlatforms = if (active && selectedPlatforms.size > 1) {
                                            selectedPlatforms - spec.key
                                        } else {
                                            selectedPlatforms + spec.key
                                        }
                                    },
                                    label = { Text(spec.shortName, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = spec.accentColor.copy(alpha = 0.16f),
                                        selectedLabelColor = spec.accentColor
                                    )
                                )
                            }
                        }
                    }

                    // Generate Campaign Button
                    Button(
                        onClick = {
                            if (ideaInput.trim().isNotBlank()) {
                                isEditMode = false
                                onGenerate(
                                    ideaInput.trim(),
                                    selectedTone,
                                    selectedGoal,
                                    audienceInput.trim(),
                                    selectedOutputLanguage,
                                    includeHashtags,
                                    includeEmojis,
                                    selectedPlatforms
                                )
                            } else {
                                Toast.makeText(
                                    context,
                                    if (isIndonesian) "Masukkan ide kampanye terlebih dahulu."
                                    else "Please enter your campaign idea first.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("social_generate_button"),
                        shape = RoundedCornerShape(14.dp),
                        enabled = !uiState.socialIsLoading,
                        contentPadding = PaddingValues(vertical = 14.dp)
                    ) {
                        if (uiState.socialIsLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isIndonesian) "Meracik 4 Platform..." else "Generating 4 Platforms...",
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = if (isIndonesian) {
                                    "Buat Konten ${selectedPlatforms.size} Platform & Konsep Visual"
                                } else {
                                    "Generate ${selectedPlatforms.size}-Platform Posts & Visual Concepts"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
