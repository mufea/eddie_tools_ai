package com.example.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun AlibabaWanParametersCard(
    isWan30: Boolean = false,
    isWan30Prime: Boolean = false,
    isWan31ImageToVideo: Boolean = false,
    isWan30PrimeImageToVideo: Boolean = false,
    isHappyHorse11: Boolean = false,
    isHappyHorse11Ref: Boolean = false,
    isHappyHorseRef: Boolean = false,
    enhancePrompt: Boolean = true,
    onEnhancePromptChange: (Boolean) -> Unit = {},
    enableThinking: Boolean = false,
    onEnableThinkingChange: (Boolean) -> Unit = {},
    seedText: String,
    onSeedTextChange: (String) -> Unit,
    autoFix: Boolean,
    onAutoFixChange: (Boolean) -> Unit,
    showEndImageUrl: Boolean = false,
    endImageUrl: String = "",
    onEndImageUrlChange: (String) -> Unit = {}
) {
    val showWan30Controls = isWan30 || isWan30Prime || isWan31ImageToVideo || isWan30PrimeImageToVideo
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = "Alibaba Parameters",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = when {
                    isWan30PrimeImageToVideo -> "Alibaba Wan 3.0 Prime Image-to-Video Parameters"
                    isWan31ImageToVideo -> "Alibaba Wan 3.0 Image-to-Video Parameters"
                    isWan30Prime -> "Alibaba Wan 3.0 Prime Engine Parameters"
                    isWan30 -> "Alibaba Wan 3.0 Engine Parameters"
                    isHappyHorse11Ref -> "Alibaba Happy Horse v1.1 Reference Engine Parameters"
                    isHappyHorseRef -> "Alibaba Happy Horse Reference Engine Parameters"
                    isHappyHorse11 -> "Alibaba Happy Horse v1.1 Engine Parameters"
                    else -> "Alibaba Happy Horse Engine Parameters"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (showWan30Controls) {
            // Enable Prompt Expansion (Boolean)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Enable Prompt Expansion",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enable intelligent prompt rewriting. Disabling it can save roughly 20-60 seconds of latency but is likely to degrade generation quality.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enhancePrompt,
                    onCheckedChange = onEnhancePromptChange
                )
            }

            // Enable Thinking (Boolean)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Enable Thinking",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enable enhanced reasoning before generation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enableThinking,
                    onCheckedChange = onEnableThinkingChange
                )
            }
        }

        // Seed
        Column {
            Text(
                text = "Seed",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = seedText,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() }) {
                            onSeedTextChange(newValue)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = { Text("Random seed (e.g., 123456)", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                )
                Button(
                    onClick = {
                        val randomSeed = (100000..999999).random()
                        onSeedTextChange(randomSeed.toString())
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(56.dp)
                ) {
                    Text("Random")
                }
            }
        }

        // Enable Safety Checker (Boolean)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = "Enable Safety Checker",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (showWan30Controls || isHappyHorse11 || isHappyHorse11Ref || isHappyHorseRef) {
                        "Enable content moderation for input and output. Disabling it requires account authorization; unauthorized requests are always checked."
                    } else {
                        "If enabled, the content safety checker will filter NSFW or inappropriate generations."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = autoFix,
                onCheckedChange = onAutoFixChange
            )
        }

        if (showEndImageUrl) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "End Image URL (Optional)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Last frame of the generated video. Requires a selected reference start image.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = endImageUrl,
                    onValueChange = onEndImageUrlChange,
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = { Text("https://example.com/end-frame.jpg", style = MaterialTheme.typography.bodyMedium) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                )
            }
        }
    }
}
