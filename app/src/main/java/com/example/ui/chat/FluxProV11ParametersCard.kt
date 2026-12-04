package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ThemedDropdownDefaults

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FluxProV11ParametersCard(
    imageSize: String,
    onImageSizeChange: (String) -> Unit,
    customWidthText: String,
    onCustomWidthTextChange: (String) -> Unit,
    customHeightText: String,
    onCustomHeightTextChange: (String) -> Unit,
    seedText: String,
    onSeedTextChange: (String) -> Unit,
    syncMode: Boolean,
    onSyncModeChange: (Boolean) -> Unit,
    numImages: Int,
    onNumImagesChange: (Int) -> Unit,
    outputFormat: String,
    onOutputFormatChange: (String) -> Unit,
    safetyTolerance: String,
    onSafetyToleranceChange: (String) -> Unit,
    enhancePrompt: Boolean,
    onEnhancePromptChange: (Boolean) -> Unit,
    isSubscribed: Boolean
) {
    val sizePresets = listOf(
        "landscape_4_3" to "Landscape 4:3",
        "landscape_16_9" to "Landscape 16:9",
        "portrait_4_3" to "Portrait 4:3",
        "portrait_16_9" to "Portrait 16:9",
        "square_hd" to "Square HD",
        "square" to "Square",
        "custom" to "Custom"
    )
    val formatOptions = listOf("jpeg", "png")
    val toleranceLevels = listOf("1", "2", "3", "4", "5", "6")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = "Flux Pro v1.1 Settings",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "2. Flux Pro v1.1 Settings",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Image Size",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Default: Landscape 4:3",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                var imageSizeDropdownExpanded by remember { mutableStateOf(false) }
                val selectedSizeLabel = sizePresets.firstOrNull { it.first == imageSize }?.second ?: imageSize
                ExposedDropdownMenuBox(
                    expanded = imageSizeDropdownExpanded,
                    onExpandedChange = { imageSizeDropdownExpanded = !imageSizeDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedSizeLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Resolution Canvas") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = imageSizeDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("flux_pro_v11_size_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = imageSizeDropdownExpanded,
                        onDismissRequest = { imageSizeDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        sizePresets.forEach { (enumVal, label) ->
                            val isSelected = imageSize == enumVal
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("flux_pro_v11_size_$enumVal"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                text = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Info,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    imageSizeDropdownExpanded = false
                                    onImageSizeChange(enumVal)
                                }
                            )
                        }
                    }
                }

                if (imageSize == "custom") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customWidthText,
                            onValueChange = { newVal ->
                                if (newVal.all { it.isDigit() } && newVal.length <= 4) {
                                    onCustomWidthTextChange(newVal)
                                }
                            },
                            label = { Text("Width") },
                            placeholder = { Text("1280") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("flux_pro_v11_custom_width"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedTextField(
                            value = customHeightText,
                            onValueChange = { newVal ->
                                if (newVal.all { it.isDigit() } && newVal.length <= 4) {
                                    onCustomHeightTextChange(newVal)
                                }
                            },
                            label = { Text("Height") },
                            placeholder = { Text("720") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("flux_pro_v11_custom_height"),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Number of Images",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Default: 1",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                ) {
                    val numbers = listOf(1, 2, 3, 4)
                    val badgeColor = if (isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFFFB100)
                    val badgeTextColor = if (isSubscribed) MaterialTheme.colorScheme.onPrimary else Color(0xFF111111)
                    numbers.forEach { num ->
                        val isSelected = numImages == num
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .clickable { onNumImagesChange(num) }
                                .testTag("flux_pro_v11_num_images_$num"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize().padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "$num",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (num > 1) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Surface(color = badgeColor, shape = RoundedCornerShape(4.dp)) {
                                        Text(
                                            text = "PRO",
                                            color = badgeTextColor,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Output Format",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Default: JPEG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    formatOptions.forEach { fmt ->
                        val isSelected = outputFormat == fmt
                        FilterChip(
                            selected = isSelected,
                            onClick = { onOutputFormatChange(fmt) },
                            modifier = Modifier.weight(1f).testTag("flux_pro_v11_format_$fmt"),
                            label = {
                                Text(
                                    text = fmt.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Safety Tolerance",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Default: 2",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "1 = most strict, 5/6 = most permissive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    toleranceLevels.forEach { level ->
                        val isSelected = safetyTolerance == level
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSafetyToleranceChange(level) },
                            modifier = Modifier.weight(1f).testTag("flux_pro_v11_safety_$level"),
                            label = {
                                Text(
                                    text = level,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Seed",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { newVal ->
                            if (newVal.all { it.isDigit() } && newVal.length <= 10) {
                                onSeedTextChange(newVal)
                            }
                        },
                        placeholder = { Text("Leave blank for random") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("flux_pro_v11_seed_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedButton(
                        onClick = { onSeedTextChange((100000..999999).random().toString()) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flux_pro_v11_random_seed_button")
                    ) {
                        Text("Random")
                    }
                    if (seedText.isNotEmpty()) {
                        IconButton(
                            onClick = { onSeedTextChange("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear seed",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Sync Mode",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Return image as a data URI without saving to request history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = syncMode,
                    onCheckedChange = onSyncModeChange,
                    modifier = Modifier.testTag("flux_pro_v11_sync_mode_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Enhance Prompt",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Automatically enhance prompt for higher quality results.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enhancePrompt,
                    onCheckedChange = onEnhancePromptChange,
                    modifier = Modifier.testTag("flux_pro_v11_enhance_prompt_switch")
                )
            }
        }
    }
}
