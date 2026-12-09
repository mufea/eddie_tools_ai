package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChatGptTopBar(
    activeTab: String,
    selectedModel: AiModel,
    availableModels: List<AiModel>,
    customModels: List<AiModel>,
    onOpenDrawer: () -> Unit,
    onNewChatClick: () -> Unit,
    onSelectModel: (AiModel) -> Unit,
    onDeleteCustomModel: (String) -> Unit,
    onDeleteAllCustomModels: () -> Unit,
    onOpenAddModelDialog: () -> Unit,
    onBackToChat: () -> Unit,
    isRefreshingModels: Boolean = false,
    onRefreshModels: () -> Unit = {},
    canExportChat: Boolean = false,
    onExportChatClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillContainerColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val pillBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.5f else 0.7f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Left squircle sidebar toggle button
        Surface(
            onClick = onOpenDrawer,
            shape = RoundedCornerShape(14.dp),
            color = pillContainerColor,
            shadowElevation = if (isDark) 0.dp else 2.dp,
            border = BorderStroke(0.75.dp, pillBorderColor),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(44.dp)
                .testTag("open_sidebar_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                ChatGptMenuIcon(
                    tint = MaterialTheme.colorScheme.onSurface,
                    size = 20.dp
                )
            }
        }

        val tabTitle = when (activeTab) {
            "image_gen" -> strings.imageStudio
            "video_gen" -> strings.videoStudio
            "ai_code" -> strings.codeStudio
            "music_gen" -> strings.musicStudio
            "voice_ai" -> strings.voiceMode
            "ai_vision" -> strings.visionAnalyzer
            "doc_intelligence" -> strings.docPdfShort
            "math_tutor" -> strings.mathScienceShort
            "web_researcher" -> strings.webResearcherShort
            "ai_writer" -> strings.copywriterShort
            "social_gen" -> strings.socialStudio
            "token_history" -> strings.tokenHistory
            else -> strings.profEddie
        }

        val usesTopBarModelSelector = activeTab !in setOf("image_gen", "video_gen", "music_gen", "token_history")

        // Center subtle model / active mode pill
        if (usesTopBarModelSelector) {
            var dropdownExpanded by remember { mutableStateOf(false) }
            val menuScope = rememberCoroutineScope()

            fun dismissTopMenuThen(action: () -> Unit) {
                dropdownExpanded = false
                menuScope.launch {
                    delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                    action()
                }
            }

            LaunchedEffect(dropdownExpanded) {
                if (dropdownExpanded) {
                    delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                    onRefreshModels()
                }
            }

            DisposableEffect(activeTab) {
                onDispose { dropdownExpanded = false }
            }

            Box(modifier = Modifier.align(Alignment.Center)) {
                Surface(
                    onClick = {
                        dropdownExpanded = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = pillContainerColor.copy(alpha = 0.92f),
                    border = BorderStroke(0.75.dp, pillBorderColor.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("model_selector_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChatProviderLogo(
                            provider = selectedModel.provider,
                            size = 16.dp,
                            monochromeTint = MaterialTheme.colorScheme.onSurface
                        )
                        if (activeTab == "chat") {
                            Text(
                                text = "Prof Eddie",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    letterSpacing = (-0.1).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 125.dp)
                            )
                        }
                        Text(
                            text = "· ${selectedModel.displayName}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 105.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Select Provider & Model",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border(),
                    modifier = Modifier.width(344.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (activeTab == "chat") {
                                strings.aiModelsCost
                            } else {
                                "$tabTitle • ${strings.aiModelsCost}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isRefreshingModels) {
                            CircularProgressIndicator(
                                strokeWidth = 1.75.dp,
                                modifier = Modifier.size(15.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            IconButton(
                                onClick = onRefreshModels,
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("refresh_proxy_models_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Models from Proxy",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))

                    val allModels = availableModels + customModels
                    val groupedModels = allModels.groupBy { it.provider }
                    groupedModels.forEach { (provider, models) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            ChatProviderLogo(
                                provider = provider,
                                size = 15.dp,
                                monochromeTint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = provider.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        models.forEach { model ->
                            val isSelected = model.apiValue == selectedModel.apiValue
                            val isCustom = customModels.any { it.apiValue == model.apiValue }
                            val modelTitleText = model.displayName.ifBlank { model.apiValue }
                            val cleanDescription = model.subtitle
                                .replace(" (${model.apiValue})", "")
                                .trim()
                                .ifBlank { model.apiValue.ifBlank { model.provider } }
                            val costLabel = model.tokenPrice
                                .replace(Regex("""\s*/\s*250\s*words\b""", RegexOption.IGNORE_CASE), "")
                                .trim()
                                .ifBlank { formatTokenCostPer250Words(model.costPer250Words) }
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                leadingIcon = {
                                    ChatProviderLogo(
                                        provider = model.provider,
                                        size = 18.dp,
                                        monochromeTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = modelTitleText,
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                        fontSize = 12.5.sp
                                                    ),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                                    } else {
                                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                                    }
                                                ) {
                                                    Text(
                                                        text = costLabel,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = JetBrainsMonoFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 9.5.sp
                                                        ),
                                                        color = if (isSelected) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSecondaryContainer
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = cleanDescription,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isCustom) {
                                            IconButton(
                                                onClick = {
                                                    dismissTopMenuThen { onDeleteCustomModel(model.apiValue) }
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Model",
                                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    dismissTopMenuThen { onSelectModel(model) }
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }

                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.addNewAiModel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        onClick = {
                            dismissTopMenuThen { onOpenAddModelDialog() }
                        },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                    )

                    if (customModels.isNotEmpty()) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.deleteAllModels,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            },
                            onClick = {
                                dismissTopMenuThen { onDeleteAllCustomModels() }
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                onClick = onBackToChat,
                shape = RoundedCornerShape(16.dp),
                color = pillContainerColor.copy(alpha = 0.92f),
                border = BorderStroke(0.75.dp, pillBorderColor.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .heightIn(min = 38.dp)
                    .testTag("active_tab_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tabTitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            letterSpacing = (-0.1).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "· ${strings.tabBackToChatSuffix}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Right squircle Export (when chat active) & New Chat buttons
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (activeTab == "chat" && canExportChat) {
                Surface(
                    onClick = onExportChatClick,
                    shape = RoundedCornerShape(14.dp),
                    color = pillContainerColor,
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    border = BorderStroke(0.75.dp, pillBorderColor),
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("export_chat_top_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = strings.exportChat,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Surface(
                onClick = onNewChatClick,
                shape = RoundedCornerShape(14.dp),
                color = pillContainerColor,
                shadowElevation = if (isDark) 0.dp else 2.dp,
                border = BorderStroke(0.75.dp, pillBorderColor),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("new_chat_top_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ChatGptNewChatComposeIcon(
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 19.dp
                    )
                }
            }
        }
    }
}
