package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun VideoProviderLogoIcon(provider: String, monochromeTint: Color) {
    when (provider) {
        "OpenAI" -> Icon(
            painter = painterResource(id = R.drawable.ic_openai),
            contentDescription = "OpenAI",
            tint = monochromeTint,
            modifier = Modifier.size(18.dp)
        )
        "Veo" -> Icon(
            painter = painterResource(id = R.drawable.ic_veo),
            contentDescription = "Veo",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
        "FalAI" -> Icon(
            painter = painterResource(id = R.drawable.ic_fal_ai),
            contentDescription = "Fal AI",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
        "Alibaba" -> Icon(
            painter = painterResource(id = R.drawable.ic_alibaba_wan),
            contentDescription = "Alibaba AI",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
        "Kling" -> Icon(
            painter = painterResource(id = R.drawable.ic_kling),
            contentDescription = "Kling AI",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
        "PixVerse" -> Icon(
            painter = painterResource(id = R.drawable.ic_pixverse),
            contentDescription = "PixVerse",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
        "Minimax" -> Icon(
            painter = painterResource(id = R.drawable.ic_minimax),
            contentDescription = "MiniMax",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
        "Xai", "xAI" -> Icon(
            painter = painterResource(id = R.drawable.ic_xai),
            contentDescription = "xAI",
            tint = monochromeTint,
            modifier = Modifier.size(18.dp)
        )
        "Bytedance" -> Icon(
            painter = painterResource(id = R.drawable.ic_bytedance),
            contentDescription = "Bytedance",
            tint = monochromeTint,
            modifier = Modifier.size(18.dp)
        )
        "Heygen" -> Icon(
            painter = painterResource(id = R.drawable.ic_heygen),
            contentDescription = "HeyGen",
            tint = monochromeTint,
            modifier = Modifier.size(18.dp)
        )
        "LTX" -> Icon(
            painter = painterResource(id = R.drawable.ic_ltx),
            contentDescription = "LTX",
            tint = monochromeTint,
            modifier = Modifier.size(18.dp)
        )
        else -> Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = provider,
            tint = monochromeTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoModeProviderModelCard(
    selectedVideoMode: String,
    selectedVideoProvider: String,
    selectedVideoModel: String,
    isSubscribed: Boolean,
    onModeChange: (String) -> Unit,
    onProviderChange: (String) -> Unit,
    onModelChange: (String) -> Unit
) {
    val menuScope = rememberCoroutineScope()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Settings Icon",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "AI Video Studio Configuration",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val modes = listOf("Text to Video", "Image to Video", "Reference to Video")
            var videoModeDropdownExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = videoModeDropdownExpanded,
                onExpandedChange = { videoModeDropdownExpanded = !videoModeDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedVideoMode,
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Generation Mode") },
                    leadingIcon = {
                        val icon = when (selectedVideoMode) {
                            "Text to Video" -> Icons.Default.Edit
                            "Reference to Video" -> Icons.Default.Star
                            else -> Icons.Default.Face
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = videoModeDropdownExpanded)
                    },
                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                    shape = ThemedDropdownDefaults.AnchorShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag("video_studio_mode_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = videoModeDropdownExpanded,
                    onDismissRequest = { videoModeDropdownExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    modes.forEach { mode ->
                        val isSelected = selectedVideoMode == mode
                        val icon = when (mode) {
                            "Text to Video" -> Icons.Default.Edit
                            "Reference to Video" -> Icons.Default.Star
                            else -> Icons.Default.Face
                        }
                        DropdownMenuItem(
                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = {
                                Text(
                                    text = mode,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                videoModeDropdownExpanded = false
                                menuScope.launch {
                                    delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                    onModeChange(mode)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val providers = when (selectedVideoMode) {
                "Text to Video" -> listOf("Veo", "Alibaba", "Kling", "Bytedance", "PixVerse", "Minimax", "LTX")
                "Reference to Video" -> listOf("Kling", "xAI", "Alibaba")
                else -> listOf("Veo", "Alibaba", "Kling", "Bytedance", "PixVerse", "Xai", "Minimax", "Heygen")
            }
            var videoProviderDropdownExpanded by remember { mutableStateOf(false) }
            var videoModelDropdownExpanded by remember { mutableStateOf(false) }

            ExposedDropdownMenuBox(
                expanded = videoProviderDropdownExpanded,
                onExpandedChange = { videoProviderDropdownExpanded = !videoProviderDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedVideoProvider,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("AI Video Provider") },
                    leadingIcon = {
                        VideoProviderLogoIcon(
                            provider = selectedVideoProvider,
                            monochromeTint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = videoProviderDropdownExpanded)
                    },
                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                    shape = ThemedDropdownDefaults.AnchorShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag("video_studio_provider_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = videoProviderDropdownExpanded,
                    onDismissRequest = { videoProviderDropdownExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    providers.forEach { provider ->
                        val isSelected = selectedVideoProvider == provider
                        DropdownMenuItem(
                            modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                .testTag("video_studio_provider_option_$provider"),
                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                            text = {
                                Text(
                                    text = provider,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingIcon = {
                                VideoProviderLogoIcon(
                                    provider = provider,
                                    monochromeTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                videoProviderDropdownExpanded = false
                                menuScope.launch {
                                    delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                    onProviderChange(provider)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val models = getVideoProviderModels(selectedVideoMode, selectedVideoProvider)
            val sortedModels = if (selectedVideoProvider == "LTX") {
                models
            } else if (selectedVideoProvider == "Kling" || selectedVideoProvider == "Veo" || selectedVideoProvider == "Bytedance" || selectedVideoProvider == "PixVerse" || selectedVideoProvider.equals("xAI", ignoreCase = true)) {
                models.sortedBy { it.first.lowercase() }
            } else {
                models.sortedBy { it.third }
            }

            val selectedVideoEntry = sortedModels.firstOrNull { it.second == selectedVideoModel }
                ?: sortedModels.firstOrNull()
            val selectedVideoDisplay = selectedVideoEntry?.first ?: selectedVideoModel
            val selectedVideoPriceIdx = selectedVideoDisplay.lastIndexOf('(')
            val selectedVideoBaseName = if (selectedVideoPriceIdx != -1) selectedVideoDisplay.substring(0, selectedVideoPriceIdx).trim() else selectedVideoDisplay
            val selectedVideoPriceText = if (selectedVideoPriceIdx != -1) selectedVideoDisplay.substring(selectedVideoPriceIdx).replace("(", "").replace(")", "").trim() else ""
            val selectedVideoIsPro = (selectedVideoEntry?.third ?: 0.0) > 200.0
            val selectedVideoSummary = buildString {
                append(selectedVideoBaseName)
                if (selectedVideoIsPro) append(" [PRO]")
                if (selectedVideoPriceText.isNotEmpty()) append(" • $selectedVideoPriceText")
            }

            ExposedDropdownMenuBox(
                expanded = videoModelDropdownExpanded,
                onExpandedChange = { videoModelDropdownExpanded = !videoModelDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedVideoSummary,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("AI Video Model") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = videoModelDropdownExpanded)
                    },
                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                    shape = ThemedDropdownDefaults.AnchorShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag("video_studio_model_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = videoModelDropdownExpanded,
                    onDismissRequest = { videoModelDropdownExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    sortedModels.forEach { (displayName, modelId, tokenCost) ->
                        val isSelected = selectedVideoModel == modelId
                        val isPro = tokenCost > 200.0
                        val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                        val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                        val priceStartIndex = displayName.lastIndexOf('(')
                        val baseName = if (priceStartIndex != -1) displayName.substring(0, priceStartIndex).trim() else displayName
                        val priceText = if (priceStartIndex != -1) displayName.substring(priceStartIndex).replace("(", "").replace(")", "").trim() else ""

                        DropdownMenuItem(
                            modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                .testTag("video_studio_model_option_$modelId"),
                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                            text = {
                                Column(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = baseName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isPro) {
                                            Surface(
                                                color = badgeColor,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "PRO",
                                                    color = badgeTextColor,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (priceText.isNotEmpty()) {
                                        Text(
                                            text = if (priceText.contains("Free", ignoreCase = true)) "Free" else priceText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                videoModelDropdownExpanded = false
                                menuScope.launch {
                                    delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
                                    onModelChange(modelId)
                                }
                            }
                        )
                    }
                }
            }

            val modelDescription = resolveVideoModelDescription(
                provider = selectedVideoProvider,
                model = selectedVideoModel,
                mode = selectedVideoMode
            )

            modelDescription?.let { description ->
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Model Info",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp).padding(top = 2.dp)
                        )
                        Column {
                            val actualKlingId = resolveActualKlingModelId(selectedVideoModel)
                            if (selectedVideoProvider != "Kling" && selectedVideoProvider != "Veo" && selectedVideoProvider != "Bytedance" && selectedVideoProvider != "PixVerse" && selectedVideoProvider != "Alibaba" && selectedVideoProvider != "Minimax" && selectedVideoProvider != "Heygen" && selectedVideoProvider != "LTX" && !selectedVideoModel.lowercase().contains("minimax") && !selectedVideoModel.contains("grok-imagine-video") && !selectedVideoModel.contains("luma") && !selectedVideoModel.contains("happy-horse") && !selectedVideoModel.contains("wan-3.0") && !selectedVideoModel.lowercase().contains("heygen")) {
                                Text(
                                    text = if (actualKlingId != null) "$selectedVideoModel ($actualKlingId)" else selectedVideoModel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                            }
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getVideoProviderModels(mode: String, provider: String): List<Triple<String, String, Double>> = when (mode) {
    "Text to Video" -> when (provider) {
        "Veo" -> listOf(
            Triple("Veo 3", "veo3", 800.0),
            Triple("Veo 3 Fast", "veo3-fast", 300.0),
            Triple("Veo 3.1", "fal-ai/veo3.1", 800.0),
            Triple("Veo 3.1 Fast", "fal-ai/veo3.1/fast", 300.0),
            Triple("Veo 3.1 Lite", "fal-ai/veo3.1/lite", 200.0)
        )
        "Alibaba" -> listOf(
            Triple("Happy Horse", "alibaba/happy-horse/text-to-video", 125.0),
            Triple("Happy Horse v1.1", "alibaba/happy-horse/v1.1/text-to-video", 125.0),
            Triple("Wan 3.0", "alibaba/wan-3.0/text-to-video", 125.0),
            Triple("Wan 3.0 Prime", "alibaba/wan-3.0-prime/text-to-video", 150.0)
        )
        "Kling" -> listOf(
            Triple("Kling v3 4k", "fal-ai/kling-video/v3/4k/text-to-video", 625.0),
            Triple("Kling o3 4k", "fal-ai/kling-video/o3/4k/text-to-video", 575.0),
            Triple("Kling O3 Standard", "fal-ai/kling-video/o3/standard/text-to-video", 150.0),
            Triple("Kling O3 Pro", "fal-ai/kling-video/o3/pro/text-to-video", 175.0),
            Triple("Kling v3 Turbo standard", "kling-video/v3/turbo/standard/text-to-video", 175.0),
            Triple("Kling v3 Turbo pro", "kling-video/v3/turbo/pro/text-to-video", 225.0),
            Triple("Kling v2.5 Turbo Pro", "kling-2.5-turbo/pro/text-to-video", 150.0),
            Triple("Kling v3 standard", "Kling v3 standard", 175.0),
            Triple("Kling v2.6 pro", "Kling v2.6 pro", 350.0),
            Triple("Kling v3 pro", "Kling v3 pro", 350.0),
            Triple("Kling V4", "kling/v4/text-to-video", 325.0),
            Triple("Kling V4 Flash", "kling/v4/flash/text-to-video", 150.0)
        )
        "Bytedance" -> listOf(
            Triple("Seedance 2.0 Fast", "bytedance/seedance-2.0/fast/text-to-video", 350.0),
            Triple("Seedance 2.0 us", "bytedance/seedance-2.0/us/text-to-video", 425.0),
            Triple("Seedance 2.5 Flash", "bytedance/seedance-2.5/flash/text-to-video", 200.0),
            Triple("Seedance 2.5 us", "bytedance/seedance-2.5/us/text-to-video", 625.0)
        )
        "PixVerse" -> listOf(
            Triple("PixVerse V6 Cinematic", "fal-ai/pixverse/v6/text-to-video", 150.0),
            Triple("Pixverse v5.6", "fal-ai/pixverse/v5.6/text-to-video", 120.0),
            Triple("PixVerse 5.5", "fal-ai/pixverse/v5.5/text-to-video", 120.0)
        )
        "Minimax" -> listOf(
            Triple("Hailuo 02 Standard", "fal-ai/minimax/hailuo-02/standard/text-to-video", 80.0),
            Triple("Hailuo 02 Pro", "fal-ai/minimax/hailuo-02/pro/text-to-video", 130.0),
            Triple("Hailuo 2.3 Standard", "fal-ai/minimax/hailuo-2.3/standard/text-to-video", 80.0),
            Triple("Hailuo 2.3 Pro", "fal-ai/minimax/hailuo-2.3/pro/text-to-video", 135.0),
            Triple("H3", "minimax/h3/text-to-video", 200.0),
            Triple("H3 lora", "minimax/h3/text-to-video/lora", 250.0)
        )
        "LTX" -> listOf(
            Triple("LTX 2.5 Pro", "lightricks/ltx-2.5/text-to-video/pro", 360.0),
            Triple("LTX 2.5 Fast", "lightricks/ltx-2.5/text-to-video/fast", 180.0),
            Triple("LTX 2.3 Lora", "fal-ai/ltx-2.3-quality/text-to-video/lora", 170.0),
            Triple("LTX 2.3", "fal-ai/ltx-2.3-quality/text-to-video", 135.0),
            Triple("LTX 2.3 22b distilled Lora", "fal-ai/ltx-2.3-22b/distilled/text-to-video/lora", 80.0),
            Triple("LTX 2.3 22b distilled", "fal-ai/ltx-2.3-22b/distilled/text-to-video", 70.0),
            Triple("LTX 2.3 22b lora", "fal-ai/ltx-2.3-22b/text-to-video/lora", 100.0)
        )
        else -> emptyList()
    }
    "Reference to Video" -> when (provider) {
        "Kling" -> listOf(
            Triple("Kling O1", "fal-ai/kling-video/o1/reference-to-video", 175.0),
            Triple("Kling O1 Standard", "fal-ai/kling-video/o1/standard/reference-to-video", 150.0),
            Triple("Kling O3 Standard", "fal-ai/kling-video/o3/standard/reference-to-video", 150.0),
            Triple("Kling O3 Pro", "fal-ai/kling-video/o3/pro/reference-to-video", 175.0),
            Triple("Kling O3 4K", "fal-ai/kling-video/o3/4k/reference-to-video", 575.0)
        )
        "xAI", "Xai" -> listOf(
            Triple("Grok Imagine 1.5 Reference", "xai/grok-imagine-video/v1.5/reference-to-video", 200.0),
            Triple("Grok Imagine Reference", "xai/grok-imagine-video/reference-to-video", 150.0)
        )
        "Alibaba" -> listOf(
            Triple("Happy Horse Reference", "alibaba/happy-horse/reference-to-video", 125.0),
            Triple("Happy Horse v1.1 Reference", "alibaba/happy-horse/v1.1/reference-to-video", 125.0)
        )
        else -> emptyList()
    }
    else -> when (provider) {
        "Veo" -> listOf(
            Triple("Veo 3.1", "fal-ai/veo3.1", 800.0),
            Triple("Veo 3.1 Fast", "fal-ai/veo3.1/fast", 300.0),
            Triple("Veo 3.1 Lite", "fal-ai/veo3.1/lite", 200.0)
        )
        "Xai" -> listOf(
            Triple("Xai Grok Imagine", "xai/grok-imagine-video/image-to-video", 125.0),
            Triple("Grok Imagine 1.5", "xai/grok-imagine-video/v1.5/image-to-video", 125.0)
        )
        "Kling" -> listOf(
            Triple("Kling Avatar v1 Standard", "fal-ai/kling-video/v1/standard/ai-avatar", 125.0),
            Triple("Kling Avatar v1 Pro", "fal-ai/kling-video/v1/pro/ai-avatar", 175.0),
            Triple("Kling Avatar v2 Standard", "fal-ai/kling-video/ai-avatar/v2/standard", 125.0),
            Triple("Kling Avatar v2 Pro", "fal-ai/kling-video/ai-avatar/v2/pro", 175.0),
            Triple("Kling v2.5 Turbo pro", "fal-ai/kling-video/v2.5-turbo/pro/image-to-video", 150.0),
            Triple("Kling v2.5 Turbo standard", "fal-ai/kling-video/v2.5-turbo/standard/image-to-video", 150.0),
            Triple("Kling v2.6 Pro", "fal-ai/kling-video/v2.6/pro/image-to-video", 350.0),
            Triple("Kling v3 standard", "fal-ai/kling-video/v3/standard/image-to-video", 175.0),
            Triple("Kling v3 pro", "fal-ai/kling-video/v3/pro/image-to-video", 350.0),
            Triple("Kling v3 4k", "fal-ai/kling-video/v3/4k/image-to-video", 600.0),
            Triple("Kling v3 Turbo pro", "fal-ai/kling-video/v3/turbo/pro/image-to-video", 225.0),
            Triple("Kling v3 Turbo standard", "fal-ai/kling-video/v3/turbo/standard/image-to-video", 175.0),
            Triple("Kling O1", "fal-ai/kling-video/o1/image-to-video", 175.0),
            Triple("Kling O1 Standard", "fal-ai/kling-video/o1/standard/image-to-video", 175.0),
            Triple("Kling O3 Standard", "fal-ai/kling-video/o3/standard/image-to-video", 150.0),
            Triple("Kling O3 Pro", "fal-ai/kling-video/o3/pro/image-to-video", 175.0),
            Triple("Kling O3 4k", "fal-ai/kling-video/o3/4k/image-to-video", 575.0),
            Triple("Kling V4", "kling/v4/image-to-video", 350.0),
            Triple("Kling V4 Flash", "kling/v4/flash/image-to-video", 150.0)
        )
        "Bytedance" -> listOf(
            Triple("Bytedance 2.5 Flash", "bytedance/seedance-2.5/flash/image-to-video", 200.0),
            Triple("Seedance 2.5 us", "bytedance/seedance-2.5/us/image-to-video", 625.0),
            Triple("Seedance 2.0 Fast", "bytedance/seedance-2.0/fast/image-to-video", 350.0),
            Triple("Seedance 2.0 us", "bytedance/seedance-2.0/us/image-to-video", 425.0)
        )
        "PixVerse" -> listOf(
            Triple("Pixverse v6", "fal-ai/pixverse/v6/image-to-video", 150.0),
            Triple("Pixverse C1", "fal-ai/pixverse/c1/image-to-video", 150.0),
            Triple("PixVerse 5.6", "fal-ai/pixverse/v5.6/image-to-video", 120.0)
        )
        "Alibaba" -> listOf(
            Triple("Happy Horse", "alibaba/happy-horse/image-to-video", 125.0),
            Triple("Happy Horse v1.1", "alibaba/happy-horse/v1.1/image-to-video", 125.0),
            Triple("Wan 3.0", "alibaba/wan-3.0/image-to-video", 125.0),
            Triple("Wan 3.0 Prime", "alibaba/wan-3.0-prime/image-to-video", 150.0)
        )
        "Minimax" -> listOf(
            Triple("Hailuo 02 Standard", "fal-ai/minimax/hailuo-02/standard/image-to-video", 75.0),
            Triple("Hailuo 02 Pro", "fal-ai/minimax/hailuo-02/pro/image-to-video", 130.0),
            Triple("Hailuo 2.3 Standard", "fal-ai/minimax/hailuo-2.3/standard/image-to-video", 80.0),
            Triple("Hailuo 2.3 Pro", "fal-ai/minimax/hailuo-2.3/pro/image-to-video", 140.0),
            Triple("H3", "minimax/h3/image-to-video", 200.0),
            Triple("H3 lora", "minimax/h3/image-to-video/lora", 250.0)
        )
        "Heygen" -> listOf(
            Triple("Avatar 6 Turbo", "heygen/avatar-6/turbo/image-to-video", 100.0),
            Triple("Avatar 6", "heygen/avatar-6/image-to-video", 175.0),
            Triple("Heygen Video", "heygen/heygen-video/image-to-video", 75.0),
            Triple("Avatar 4", "fal-ai/heygen/avatar4/image-to-video", 175.0)
        )
        else -> emptyList()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoCinematicStyleDropdown(
    styles: List<Pair<String, Boolean>>,
    selectedStyle: String,
    isSubscribed: Boolean,
    onSelectStyle: (String) -> Unit
) {
    var styleDropdownExpanded by remember { mutableStateOf(false) }
    val selectedStyleEntry = styles.firstOrNull { it.first == selectedStyle } ?: styles.first()
    val selectedStyleSummary = buildString {
        append(selectedStyleEntry.first)
        if (selectedStyleEntry.second) append(" [PRO]")
    }

    Column {
        Text(
            text = "Select Cinematic Style",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ExposedDropdownMenuBox(
            expanded = styleDropdownExpanded,
            onExpandedChange = { styleDropdownExpanded = !styleDropdownExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedStyleSummary,
                onValueChange = {},
                readOnly = true,
                label = { Text("Cinematic Style") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = styleDropdownExpanded)
                },
                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                shape = ThemedDropdownDefaults.AnchorShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .testTag("video_studio_style_dropdown")
            )
            ExposedDropdownMenu(
                expanded = styleDropdownExpanded,
                onDismissRequest = { styleDropdownExpanded = false },
                shape = ThemedDropdownDefaults.MenuShape,
                containerColor = ThemedDropdownDefaults.containerColor(),
                tonalElevation = 0.dp,
                shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                border = ThemedDropdownDefaults.border()
            ) {
                styles.forEach { (styleName, isPro) ->
                    val isSelected = selectedStyle == styleName
                    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                    DropdownMenuItem(
                        modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                            .testTag("video_studio_style_option_$styleName"),
                        colors = ThemedDropdownDefaults.itemColors(isSelected),
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = styleName,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isPro) {
                                    Surface(
                                        color = badgeColor,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "PRO",
                                            color = badgeTextColor,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Star,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            styleDropdownExpanded = false
                            onSelectStyle(styleName)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OpenAiVideoSizeDropdown(
    selectedVideoModel: String,
    selectedOpenAiSize: String,
    isSubscribed: Boolean,
    onSelectOpenAiSize: (String) -> Unit
) {
    val openAiSizes = if (selectedVideoModel.lowercase().trim() == "sora 2") {
        listOf(
            "720x1280" to false to "Portrait (Vertical)",
            "1280x720" to false to "Landscape (Horizontal)"
        )
    } else if (selectedVideoModel.lowercase().trim() == "sora 2 pro") {
        listOf(
            "720x1280" to false to "Portrait (Vertical)",
            "1280x720" to false to "Landscape (Horizontal)",
            "1024x1792" to true to "HD Portrait pro",
            "1792x1024" to true to "HD Landscape pro",
            "1080x1920" to true to "FHD Portrait pro",
            "1920x1080" to true to "FHD Landscape pro"
        )
    } else {
        listOf(
            "720x1280" to false to "Portrait (Vertical)",
            "1280x720" to false to "Landscape (Horizontal)",
            "1024x1792" to true to "HD Portrait pro",
            "1792x1024" to true to "HD Landscape pro"
        )
    }
    var openAiSizeDropdownExpanded by remember { mutableStateOf(false) }
    val selectedOpenAiEntry = openAiSizes.firstOrNull { it.first.first == selectedOpenAiSize } ?: openAiSizes.first()
    val selectedOpenAiSummary = buildString {
        append(selectedOpenAiEntry.first.first)
        if (selectedOpenAiEntry.first.second) append(" [PRO]")
        if (selectedOpenAiEntry.second.isNotBlank()) append(" • ${selectedOpenAiEntry.second}")
    }

    Column {
        Text(
            text = "Video Size",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ExposedDropdownMenuBox(
            expanded = openAiSizeDropdownExpanded,
            onExpandedChange = { openAiSizeDropdownExpanded = !openAiSizeDropdownExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedOpenAiSummary,
                onValueChange = {},
                readOnly = true,
                label = { Text("Video Resolution / Size") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = openAiSizeDropdownExpanded)
                },
                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                shape = ThemedDropdownDefaults.AnchorShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .testTag("video_studio_openai_size_dropdown")
            )
            ExposedDropdownMenu(
                expanded = openAiSizeDropdownExpanded,
                onDismissRequest = { openAiSizeDropdownExpanded = false },
                shape = ThemedDropdownDefaults.MenuShape,
                containerColor = ThemedDropdownDefaults.containerColor(),
                tonalElevation = 0.dp,
                shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                border = ThemedDropdownDefaults.border()
            ) {
                openAiSizes.forEach { item ->
                    val sizeOpt = item.first.first
                    val isPro = item.first.second
                    val label = item.second
                    val isSelected = selectedOpenAiSize == sizeOpt
                    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                    DropdownMenuItem(
                        modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                            .testTag("video_studio_openai_size_option_$sizeOpt"),
                        colors = ThemedDropdownDefaults.itemColors(isSelected),
                        text = {
                            Column(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = sizeOpt,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPro) {
                                        Surface(
                                            color = badgeColor,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "PRO",
                                                color = badgeTextColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (label.isNotBlank()) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Build,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            openAiSizeDropdownExpanded = false
                            onSelectOpenAiSize(sizeOpt)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoAspectRatioDropdown(
    aspectRatios: List<Pair<Pair<String, Boolean>, String>>,
    selectedAspectRatio: String,
    isSubscribed: Boolean,
    onSelectAspectRatio: (String) -> Unit
) {
    var aspectRatioDropdownExpanded by remember { mutableStateOf(false) }
    val selectedAspectEntry = aspectRatios.firstOrNull { it.first.first == selectedAspectRatio } ?: aspectRatios.first()
    val selectedAspectSummary = buildString {
        append(selectedAspectEntry.first.first)
        if (selectedAspectEntry.first.second) append(" [PRO]")
        if (selectedAspectEntry.second.isNotBlank()) append(" • ${selectedAspectEntry.second}")
    }

    Column {
        Text(
            text = "Video Aspect Ratio",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ExposedDropdownMenuBox(
            expanded = aspectRatioDropdownExpanded,
            onExpandedChange = { aspectRatioDropdownExpanded = !aspectRatioDropdownExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedAspectSummary,
                onValueChange = {},
                readOnly = true,
                label = { Text("Video Aspect Ratio") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = aspectRatioDropdownExpanded)
                },
                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                shape = ThemedDropdownDefaults.AnchorShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .testTag("video_studio_aspect_ratio_dropdown")
            )
            ExposedDropdownMenu(
                expanded = aspectRatioDropdownExpanded,
                onDismissRequest = { aspectRatioDropdownExpanded = false },
                shape = ThemedDropdownDefaults.MenuShape,
                containerColor = ThemedDropdownDefaults.containerColor(),
                tonalElevation = 0.dp,
                shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                border = ThemedDropdownDefaults.border()
            ) {
                aspectRatios.forEach { item ->
                    val ratioPair = item.first
                    val ratio = ratioPair.first
                    val isPro = ratioPair.second
                    val label = item.second
                    val isSelected = selectedAspectRatio == ratio
                    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                    DropdownMenuItem(
                        modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                        colors = ThemedDropdownDefaults.itemColors(isSelected),
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = ratio,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPro) {
                                        Surface(
                                            color = badgeColor,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "PRO",
                                                color = badgeTextColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (label.isNotBlank()) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        onClick = {
                            onSelectAspectRatio(ratio)
                            aspectRatioDropdownExpanded = false
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoResolutionDropdown(
    resolutions: List<Pair<Pair<String, Boolean>, String>>,
    selectedResolution: String,
    selectedVideoProvider: String,
    selectedVideoModel: String,
    isSubscribed: Boolean,
    onSelectResolution: (String) -> Unit
) {
    var resolutionDropdownExpanded by remember { mutableStateOf(false) }
    val selectedResolutionEntry = resolutions.firstOrNull { it.first.first == selectedResolution } ?: resolutions.first()
    val selectedResolutionSummary = buildString {
        append(selectedResolutionEntry.first.first)
        if (selectedResolutionEntry.first.second) append(" [PRO]")
        if (selectedResolutionEntry.second.isNotBlank()) append(" • ${selectedResolutionEntry.second}")
    }

    Column {
        Text(
            text = "Video Resolution",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-2.3/standard/image-to-video") {
            Text(
                text = "Your request will cost 80 credit per 6 second video generation, and a 150 credit per 10 second video generation.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else if ((selectedVideoProvider == "FalAI" || selectedVideoProvider == "Minimax") && selectedVideoModel == "fal-ai/minimax/hailuo-2.3/pro/image-to-video") {
            Text(
                text = "Your request will cost 140 credit per video generation.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        ExposedDropdownMenuBox(
            expanded = resolutionDropdownExpanded,
            onExpandedChange = { resolutionDropdownExpanded = !resolutionDropdownExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedResolutionSummary,
                onValueChange = {},
                readOnly = true,
                label = { Text("Video Resolution") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = resolutionDropdownExpanded)
                },
                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                shape = ThemedDropdownDefaults.AnchorShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .testTag("video_studio_resolution_dropdown")
            )
            ExposedDropdownMenu(
                expanded = resolutionDropdownExpanded,
                onDismissRequest = { resolutionDropdownExpanded = false },
                shape = ThemedDropdownDefaults.MenuShape,
                containerColor = ThemedDropdownDefaults.containerColor(),
                tonalElevation = 0.dp,
                shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                border = ThemedDropdownDefaults.border()
            ) {
                resolutions.forEach { item ->
                    val res = item.first.first
                    val isPro = item.first.second
                    val label = item.second
                    val isSelected = selectedResolution == res
                    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                    DropdownMenuItem(
                        modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                            .testTag("video_studio_resolution_option_$res"),
                        colors = ThemedDropdownDefaults.itemColors(isSelected),
                        text = {
                            Column(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = res,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPro) {
                                        Surface(
                                            color = badgeColor,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "PRO",
                                                color = badgeTextColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (label.isNotBlank()) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Build,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            resolutionDropdownExpanded = false
                            onSelectResolution(res)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VideoDurationDropdown(
    durations: List<Pair<Pair<String, Boolean>, String>>,
    selectedDuration: String,
    isSubscribed: Boolean,
    onSelectDuration: (String) -> Unit
) {
    var durationDropdownExpanded by remember { mutableStateOf(false) }
    val selectedDurationEntry = durations.firstOrNull { it.first.first == selectedDuration } ?: durations.first()
    val selectedDurationSummary = buildString {
        append(selectedDurationEntry.first.first)
        if (selectedDurationEntry.first.second) append(" [PRO]")
        if (selectedDurationEntry.second.isNotBlank()) append(" • ${selectedDurationEntry.second}")
    }

    Column {
        Text(
            text = "Video Duration",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        ExposedDropdownMenuBox(
            expanded = durationDropdownExpanded,
            onExpandedChange = { durationDropdownExpanded = !durationDropdownExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedDurationSummary,
                onValueChange = {},
                readOnly = true,
                label = { Text("Video Duration") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = durationDropdownExpanded)
                },
                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                shape = ThemedDropdownDefaults.AnchorShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .testTag("video_studio_duration_dropdown")
            )
            ExposedDropdownMenu(
                expanded = durationDropdownExpanded,
                onDismissRequest = { durationDropdownExpanded = false },
                shape = ThemedDropdownDefaults.MenuShape,
                containerColor = ThemedDropdownDefaults.containerColor(),
                tonalElevation = 0.dp,
                shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                border = ThemedDropdownDefaults.border()
            ) {
                durations.forEach { item ->
                    val dur = item.first.first
                    val isPro = item.first.second
                    val label = item.second
                    val isSelected = selectedDuration == dur
                    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)

                    DropdownMenuItem(
                        modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                            .testTag("video_studio_duration_option_$dur"),
                        colors = ThemedDropdownDefaults.itemColors(isSelected),
                        text = {
                            Column(
                                modifier = Modifier.padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = dur,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isPro) {
                                        Surface(
                                            color = badgeColor,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "PRO",
                                                color = badgeTextColor,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (label.isNotBlank()) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            durationDropdownExpanded = false
                            onSelectDuration(dur)
                        }
                    )
                }
            }
        }
    }
}
