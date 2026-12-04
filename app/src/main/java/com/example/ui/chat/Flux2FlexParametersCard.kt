package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ThemedDropdownDefaults
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun Flux2FlexParametersCard(
    imageSize: String,
    onImageSizeChange: (String) -> Unit,
    customWidthText: String,
    onCustomWidthTextChange: (String) -> Unit,
    customHeightText: String,
    onCustomHeightTextChange: (String) -> Unit,
    seedText: String,
    onSeedTextChange: (String) -> Unit,
    safetyTolerance: String,
    onSafetyToleranceChange: (String) -> Unit,
    enableSafetyChecker: Boolean,
    onEnableSafetyCheckerChange: (Boolean) -> Unit,
    outputFormat: String,
    onOutputFormatChange: (String) -> Unit,
    syncMode: Boolean,
    onSyncModeChange: (Boolean) -> Unit,
    guidanceScale: Float,
    onGuidanceScaleChange: (Float) -> Unit,
    numInferenceSteps: Int,
    onNumInferenceStepsChange: (Int) -> Unit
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
    val toleranceLevels = listOf("1", "2", "3", "4", "5")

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
                    contentDescription = "Flux 2 Flex Settings",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "2. Flux 2 Flex Settings",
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
                            .testTag("flux2_flex_size_dropdown")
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
                                    .testTag("flux2_flex_size_$enumVal"),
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
                            modifier = Modifier.weight(1f).testTag("flux2_flex_custom_width"),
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
                            modifier = Modifier.weight(1f).testTag("flux2_flex_custom_height"),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Inference Steps: $numInferenceSteps",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Default: 28",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = numInferenceSteps.toFloat(),
                    onValueChange = { onNumInferenceStepsChange(it.toInt().coerceIn(1, 50)) },
                    valueRange = 1f..50f,
                    steps = 48,
                    modifier = Modifier.fillMaxWidth().testTag("flux2_flex_steps_slider")
                )
            }

            Column {
                val guidanceFormatted = String.format(Locale.US, "%.1f", guidanceScale)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Guidance Scale: $guidanceFormatted",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Default: 3.5",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = guidanceScale,
                    onValueChange = {
                        val stepped = (Math.round(it * 2f) / 2f).coerceIn(0f, 20f)
                        onGuidanceScaleChange(stepped)
                    },
                    valueRange = 0f..20f,
                    steps = 39,
                    modifier = Modifier.fillMaxWidth().testTag("flux2_flex_guidance_slider")
                )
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
                            modifier = Modifier.weight(1f).testTag("flux2_flex_format_$fmt"),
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
                    text = "1 = most strict, 5 = most permissive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    toleranceLevels.forEach { level ->
                        val isSelected = safetyTolerance == level
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSafetyToleranceChange(level) },
                            modifier = Modifier.weight(1f).testTag("flux2_flex_safety_$level"),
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
                        modifier = Modifier.weight(1f).testTag("flux2_flex_seed_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedButton(
                        onClick = { onSeedTextChange((100000..999999).random().toString()) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flux2_flex_random_seed_button")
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
                    modifier = Modifier.testTag("flux2_flex_sync_mode_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Safety Checker",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Filter unsafe outputs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enableSafetyChecker,
                    onCheckedChange = onEnableSafetyCheckerChange,
                    modifier = Modifier.testTag("flux2_flex_safety_switch")
                )
            }
        }
    }
}
