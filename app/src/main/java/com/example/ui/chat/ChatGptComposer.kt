package com.example.ui.chat

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatGptComposer(
    inputText: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit,
    onAgenticClick: () -> Unit,
    isLoading: Boolean,
    isWebSearchEnabled: Boolean,
    onWebSearchToggle: (Boolean) -> Unit,
    selectedImageProvider: String = "OpenAI",
    selectedImageModel: String = "gpt-image-2.6-flare",
    onEngineSelected: (provider: String, model: String) -> Unit = { _, _ -> },
    attachedImages: List<ChatAttachedImage> = emptyList(),
    attachedImageBitmap: Bitmap? = null,
    attachedImageLabel: String? = null,
    attachedFileName: String? = null,
    attachedFileMeta: String? = null,
    isReadingAttachment: Boolean = false,
    attachmentError: String? = null,
    onClearAttachment: () -> Unit = {},
    onRemoveAttachedImage: (String) -> Unit = {},
    onAddMoreImagesClick: () -> Unit = {},
    onClearAttachmentError: () -> Unit = {},
    onCameraClick: () -> Unit = {},
    onGalleryClick: () -> Unit = {},
    onFilesClick: () -> Unit = {},
    onOpenTemplatesClick: () -> Unit = {},
    onInputFocusChanged: (Boolean) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val isDrawMode = inputText.startsWith("/draw", ignoreCase = true) ||
            inputText.startsWith("/image", ignoreCase = true) ||
            inputText.startsWith("/generate", ignoreCase = true)

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showAttachmentSheet by remember { mutableStateOf(false) }
    val attachmentSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()

    fun dismissAttachmentSheetAndRun(action: () -> Unit = {}) {
        sheetScope.launch {
            try {
                attachmentSheetState.hide()
            } finally {
                showAttachmentSheet = false
                action()
            }
        }
    }

    val cleanPromptText: () -> String = {
        when {
            inputText.startsWith("/draw", ignoreCase = true) -> inputText.substring(5).trim()
            inputText.startsWith("/image", ignoreCase = true) -> inputText.substring(6).trim()
            inputText.startsWith("/generate", ignoreCase = true) -> inputText.substring(9).trim()
            else -> inputText
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 12.dp)
        ) {
        // File attachment read error banner
        AnimatedVisibility(visible = !attachmentError.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("attachment_error_banner"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = strings.fileReadFailed,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.fileReadFailed,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = attachmentError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    IconButton(
                        onClick = onClearAttachmentError,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("clear_attachment_error_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.close,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        val effectiveImages = remember(attachedImages, attachedImageBitmap, attachedImageLabel) {
            if (attachedImages.isNotEmpty()) {
                attachedImages
            } else if (attachedImageBitmap != null) {
                listOf(
                    ChatAttachedImage(
                        id = "single_preview",
                        bitmap = attachedImageBitmap,
                        label = attachedImageLabel ?: "Attached photo"
                    )
                )
            } else {
                emptyList()
            }
        }

        // Pending attachment preview (Camera / Multi-Gallery 1-4 / Files)
        AnimatedVisibility(visible = effectiveImages.isNotEmpty() || attachedFileName != null || isReadingAttachment) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("pending_attachment_preview"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                if (effectiveImages.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.attachedPhotosCountFormat.replace("{count}", "${effectiveImages.size}"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.imageReadyForEddie,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onClearAttachment,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("clear_attachment_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove attachment",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            itemsIndexed(effectiveImages, key = { idx, item -> "${item.id}_$idx" }) { idx, item ->
                                Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .testTag("attached_image_preview_$idx")
                                ) {
                                    Image(
                                        bitmap = item.bitmap.asImageBitmap(),
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.Black.copy(alpha = 0.62f),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.68f))
                                            .clickable {
                                                if (attachedImages.isNotEmpty()) {
                                                    onRemoveAttachedImage(item.id)
                                                } else {
                                                    onClearAttachment()
                                                }
                                            }
                                            .testTag("remove_attached_image_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove ${item.label}",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            if (effectiveImages.size < 4) {
                                item(key = "add_more_images_tile") {
                                    Surface(
                                        onClick = onAddMoreImagesClick,
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier
                                            .size(76.dp)
                                            .testTag("add_more_images_button")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            ChatGptImageGalleryIcon(
                                                tint = MaterialTheme.colorScheme.primary,
                                                size = 20.dp
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = strings.addMorePhotos,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isReadingAttachment) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                ChatGptFileIcon(
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = 22.dp
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachedFileName ?: strings.files,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isReadingAttachment) {
                                    strings.readingFile
                                } else {
                                    attachedFileMeta ?: strings.fileAttached
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onClearAttachment,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("clear_attachment_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove attachment",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Conditional active mode chips (hidden by default to keep home screen airy)
        AnimatedVisibility(visible = isDrawMode || isWebSearchEnabled) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isWebSearchEnabled) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.searchTheWeb.removeSuffix("..."),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.close,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { onWebSearchToggle(false) }
                                )
                            }
                        }
                    }

                    if (isDrawMode) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.createImage,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Exit Create Image Mode",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { onTextChange(cleanPromptText()) }
                                )
                            }
                        }
                    }
                }

                if (isDrawMode) {
                    val engines = listOf(
                        Triple("GPT Image 2.6 Flare", "gpt-image-2.6-flare", "OpenAI"),
                        Triple("GPT Image 2.6 Sunburst", "gpt-image-2.6-sunburst", "OpenAI"),
                        Triple("GPT Image 2.5 Flare", "gpt-image-2.5-flare", "OpenAI"),
                        Triple("GPT Image 2.5 Sunburst", "gpt-image-2.5-sunburst", "OpenAI"),
                        Triple("GPT Image 2", "gpt-image-2", "OpenAI"),
                        Triple("Flux Schnell", "flux/schnell", "Fal AI"),
                        Triple("Nano Banana", "nano-banana", "Fal AI"),
                        Triple("Nano Banana Pro", "nano-banana-pro", "Fal AI"),
                        Triple("Flux Realism", "flux-realism", "Fal AI"),
                        Triple("Imagen 4", "imagen4", "Fal AI"),
                        Triple("Stable SD3", "sd3", "Stability"),
                        Triple("Core", "core", "Stability"),
                        Triple("Ultra", "ultra", "Stability")
                    )
                    var drawEngineDropdownExpanded by remember { mutableStateOf(false) }
                    val selectedEngine = engines.firstOrNull { (_, modelId, provider) ->
                        selectedImageProvider == provider && selectedImageModel == modelId
                    } ?: engines.first()

                    ExposedDropdownMenuBox(
                        expanded = drawEngineDropdownExpanded,
                        onExpandedChange = { drawEngineDropdownExpanded = !drawEngineDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = "${selectedEngine.first} (${selectedEngine.third})",
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text(strings.imageEngine) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = drawEngineDropdownExpanded)
                            },
                            colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                            shape = ThemedDropdownDefaults.AnchorShape,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .testTag("composer_draw_engine_dropdown")
                        )
                        ExposedDropdownMenu(
                            expanded = drawEngineDropdownExpanded,
                            onDismissRequest = { drawEngineDropdownExpanded = false },
                            shape = ThemedDropdownDefaults.MenuShape,
                            containerColor = ThemedDropdownDefaults.containerColor(),
                            tonalElevation = 0.dp,
                            shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                            border = ThemedDropdownDefaults.border()
                        ) {
                            engines.forEach { (displayName, modelId, provider) ->
                                val isSelected = selectedImageProvider == provider && selectedImageModel == modelId
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                                    colors = ThemedDropdownDefaults.itemColors(isSelected),
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = provider,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    onClick = {
                                        drawEngineDropdownExpanded = false
                                        sheetScope.launch {
                                            delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                            onEngineSelected(provider, modelId)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main Prof Eddie floating two-tier chat card
        val cardColor = if (isDark) {
            Color(0xFF1D1F24)
        } else {
            MaterialTheme.colorScheme.surface
        }
        val controlPillColor = if (isDark) {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
        }
        val activeAccent = MaterialTheme.colorScheme.primary
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = cardColor,
            tonalElevation = if (isDark) 2.dp else 1.dp,
            shadowElevation = if (isDark) 2.dp else 8.dp,
            border = BorderStroke(
                width = 0.9.dp,
                color = when {
                    isWebSearchEnabled -> activeAccent.copy(alpha = 0.65f)
                    isDrawMode -> Color(0xFF4F46E5).copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.42f else 0.30f)
                }
            )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top area: roomy borderless multi-line text input
                BasicTextField(
                    value = inputText,
                    onValueChange = onTextChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
                        .onFocusChanged { onInputFocusChanged(it.isFocused) }
                        .testTag("chat_input_field"),
                    maxLines = 6,
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = when {
                                        effectiveImages.size > 1 -> strings.askAboutImages
                                        effectiveImages.isNotEmpty() -> strings.askAboutImage
                                        attachedFileName != null -> strings.askAboutFile
                                        isDrawMode -> strings.describeImage
                                        isWebSearchEnabled -> strings.searchTheWeb
                                        else -> strings.askProfEddie
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.5.sp,
                                        lineHeight = 22.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // Bottom action strip: '+', Web, and Agentic on left; Mic and standalone up-arrow Send circle on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { showAttachmentSheet = true },
                            shape = CircleShape,
                            color = controlPillColor,
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("composer_plus_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ChatGptPlusIcon(
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    size = 18.dp
                                )
                            }
                        }

                        Surface(
                            onClick = { onWebSearchToggle(!isWebSearchEnabled) },
                            shape = RoundedCornerShape(50),
                            color = if (isWebSearchEnabled) {
                                activeAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
                            } else {
                                controlPillColor
                            },
                            border = if (isWebSearchEnabled) {
                                BorderStroke(0.85.dp, activeAccent.copy(alpha = 0.55f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .height(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("composer_web_search_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ChatGptSearchIcon(
                                    tint = if (isWebSearchEnabled) activeAccent else MaterialTheme.colorScheme.onSurface,
                                    size = 15.dp
                                )
                                Text(
                                    text = strings.composerWebBtn,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isWebSearchEnabled) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 13.sp
                                    ),
                                    color = if (isWebSearchEnabled) activeAccent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            onClick = onAgenticClick,
                            shape = RoundedCornerShape(50),
                            color = activeAccent.copy(alpha = if (isDark) 0.16f else 0.10f),
                            border = BorderStroke(
                                width = 0.85.dp,
                                color = activeAccent.copy(alpha = if (isDark) 0.42f else 0.26f)
                            ),
                            modifier = Modifier
                                .height(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("agentic_mode_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ChatGptAgenticIcon(
                                    tint = activeAccent,
                                    size = 15.dp
                                )
                                Text(
                                    text = strings.composerAgenticBtn,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = activeAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onMicClick,
                            shape = CircleShape,
                            color = controlPillColor,
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("composer_mic_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ChatGptMicIcon(
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    size = 18.dp
                                )
                            }
                        }

                        val hasTextOrAttachment = inputText.isNotBlank() || effectiveImages.isNotEmpty() || attachedFileName != null
                        val canSend = !isReadingAttachment && hasTextOrAttachment
                        val busyAction = isLoading || isReadingAttachment

                        val sendInteractionSource = remember { MutableInteractionSource() }
                        val isSendPressed by sendInteractionSource.collectIsPressedAsState()
                        val sendScale by animateFloatAsState(
                            targetValue = if (isSendPressed && canSend && !busyAction) 0.90f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "send_arrow_scale"
                        )
                        val sendContainerColor by animateColorAsState(
                            targetValue = when {
                                busyAction -> MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
                                canSend -> if (isDark) MaterialTheme.colorScheme.primary else Color(0xFF0E1014)
                                else -> controlPillColor.copy(alpha = if (isDark) 0.55f else 0.65f)
                            },
                            label = "send_arrow_container"
                        )
                        val sendContentColor by animateColorAsState(
                            targetValue = when {
                                busyAction || canSend -> if (isDark) MaterialTheme.colorScheme.onPrimary else Color.White
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f)
                            },
                            label = "send_arrow_content"
                        )

                        Surface(
                            onClick = onSend,
                            enabled = canSend && !busyAction,
                            interactionSource = sendInteractionSource,
                            shape = CircleShape,
                            color = sendContainerColor,
                            tonalElevation = if (canSend && !busyAction) 2.dp else 0.dp,
                            shadowElevation = if (canSend && !busyAction) 3.dp else 0.dp,
                            border = if (!canSend && !busyAction) {
                                BorderStroke(
                                    width = 0.75.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = if (isDark) 0.28f else 0.18f)
                                )
                            } else {
                                null
                            },
                            modifier = Modifier
                                .size(40.dp)
                                .minimumInteractiveComponentSize()
                                .graphicsLayer {
                                    scaleX = sendScale
                                    scaleY = sendScale
                                }
                                .semantics {
                                    contentDescription = strings.composerSendBtn
                                }
                                .testTag("send_message_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (busyAction) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = sendContentColor
                                    )
                                } else {
                                    ChatGptUpArrowSendIcon(
                                        tint = sendContentColor,
                                        size = 19.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // '+' Attachment Bottom Sheet: Camera, Gallery & Files only
    if (showAttachmentSheet) {
        ModalBottomSheet(
            onDismissRequest = { dismissAttachmentSheetAndRun() },
            sheetState = attachmentSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = strings.addAttachment,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AttachmentOptionTile(
                        label = strings.camera,
                        accentColor = Color(0xFF0F766E),
                        icon = { tint ->
                            ChatGptCameraIcon(tint = tint, size = 24.dp)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_camera_button"),
                        onClick = {
                            dismissAttachmentSheetAndRun(onCameraClick)
                        }
                    )

                    AttachmentOptionTile(
                        label = strings.galleryMulti,
                        accentColor = Color(0xFF4F46E5),
                        icon = { tint ->
                            ChatGptImageGalleryIcon(tint = tint, size = 24.dp)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_gallery_button"),
                        onClick = {
                            dismissAttachmentSheetAndRun(onGalleryClick)
                        }
                    )

                    AttachmentOptionTile(
                        label = strings.files,
                        accentColor = Color(0xFFD97706),
                        icon = { tint ->
                            ChatGptFileIcon(tint = tint, size = 24.dp)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("attach_files_button"),
                        onClick = {
                            dismissAttachmentSheetAndRun(onFilesClick)
                        }
                    )
                }

                Surface(
                    onClick = { dismissAttachmentSheetAndRun(onOpenTemplatesClick) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("attach_templates_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF0F766E).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✦",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F766E)
                                )
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.promptTemplates,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.promptTemplatesSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun AttachmentOptionTile(
    label: String,
    accentColor: Color,
    icon: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = modifier.defaultMinSize(minHeight = 92.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                icon(accentColor)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
