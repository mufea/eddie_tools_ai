package com.example.ui.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class VoiceProviderOption(
    val id: String,
    val displayName: String,
    val tagline: String
)

private data class VoiceModelOption(
    val displayName: String,
    val modelId: String,
    val subtitle: String
)

private val voiceProviderOptions = listOf(
    VoiceProviderOption("OpenAI", "OpenAI", "Ultra-fast GPT mini, nano & 4o"),
    VoiceProviderOption("Anthropic", "Claude (Anthropic)", "Natural, expressive voice reasoning"),
    VoiceProviderOption("Xai", "Grok (xAI)", "Witty, fast conversational AI"),
    VoiceProviderOption("Deepseek", "DeepSeek", "Crisp, logical concise replies")
)

private fun voiceModelsForProvider(provider: String): List<VoiceModelOption> {
    return when (provider) {
        "Anthropic" -> listOf(
            VoiceModelOption("Claude Sonnet 5", "claude-sonnet-5", "Balanced natural conversation"),
            VoiceModelOption("Claude Opus 5", "claude-opus-5", "Deep synthesis & nuanced answers")
        )
        "Xai" -> listOf(
            VoiceModelOption("Grok 4.3", "grok-4.3", "Fast, lively conversational intelligence")
        )
        "Deepseek" -> listOf(
            VoiceModelOption("DeepSeek Chat", "deepseek-chat", "Fast, accurate dialogue")
        )
        else -> listOf(
            VoiceModelOption("GPT-4o mini", "gpt-4o-mini", "Low-latency balanced voice"),
            VoiceModelOption("GPT-5 mini", "gpt-5-mini-2025-08-07", "Next-gen lightweight reasoning"),
            VoiceModelOption("GPT-5 nano", "gpt-5-nano", "Instant ultra-lightweight voice"),
            VoiceModelOption("GPT-4.1 mini", "gpt-4.1-mini", "Crisp smart everyday voice"),
            VoiceModelOption("GPT-4.1 nano", "gpt-4.1-nano", "Fastest OpenAI nano model"),
            VoiceModelOption("GPT-4o", "gpt-4o", "Rich flagship intelligence")
        )
    }
}

@Composable
private fun VoicePulseVisualizer(
    isSpeakActive: Boolean,
    isLoading: Boolean,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "VoicePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeakActive) 1.2f else if (isLoading) 1.12f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeakActive) 600 else 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    val waveAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = if (isSpeakActive) 0.6f else if (isLoading) 0.4f else 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeakActive) 600 else 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "WaveAlpha"
    )

    Box(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(124.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = waveAlpha),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(96.dp)
                .scale(pulseScale * 0.95f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                )
                .clickable { onMicClick() }
                .testTag("voice_studio_mic_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isSpeakActive) "🔊" else if (isLoading) "⏳" else "🎙️",
                style = TextStyle(fontSize = 28.sp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EddieConversationalVoiceView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onMicClick: () -> Unit,
    onClearChat: () -> Unit,
    onStopTts: () -> Unit,
    onProviderChange: (String) -> Unit = {},
    onModelChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    var providerDropdownExpanded by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }
    val menuScope = rememberCoroutineScope()

    val activeProvider = remember(uiState.selectedVoiceProvider) {
        when (uiState.selectedVoiceProvider.trim().lowercase()) {
            "anthropic", "claude" -> "Anthropic"
            "xai", "grok" -> "Xai"
            "deepseek" -> "Deepseek"
            else -> "OpenAI"
        }
    }
    val activeProviderOption = remember(activeProvider) {
        voiceProviderOptions.firstOrNull { it.id == activeProvider } ?: voiceProviderOptions.first()
    }
    val availableModels = remember(activeProvider) {
        voiceModelsForProvider(activeProvider)
    }
    val activeModelOption = remember(availableModels, uiState.selectedVoiceModel) {
        availableModels.firstOrNull { it.modelId == uiState.selectedVoiceModel }
            ?: availableModels.first()
    }

    // Auto scroll bottom
    LaunchedEffect(uiState.voiceChatLog.size) {
        if (uiState.voiceChatLog.isNotEmpty()) {
            listState.animateScrollToItem(uiState.voiceChatLog.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(paddingValues)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Info Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = strings.voiceAssistantTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.voiceAssistantSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                // Voice Provider Dropdown
                ExposedDropdownMenuBox(
                    expanded = providerDropdownExpanded,
                    onExpandedChange = { providerDropdownExpanded = !providerDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = activeProviderOption.displayName,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text(strings.voiceProviderLabel) },
                        leadingIcon = {
                            ChatProviderLogo(
                                provider = activeProviderOption.id,
                                size = 18.dp,
                                monochromeTint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = providerDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("voice_studio_provider_dropdown")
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
                        voiceProviderOptions.forEach { option ->
                            val isSelected = option.id == activeProviderOption.id
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("voice_studio_provider_option_${option.id}"),
                                colors = ThemedDropdownDefaults.itemColors(isSelected),
                                leadingIcon = {
                                    ChatProviderLogo(
                                        provider = option.id,
                                        size = 18.dp,
                                        monochromeTint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                text = {
                                    Column {
                                        Text(
                                            text = option.displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = option.tagline,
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

                // Voice Model Dropdown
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
                        label = { Text(strings.voiceModelLabel) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("voice_studio_model_dropdown")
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
                                    .testTag("voice_studio_model_option_${modelOption.modelId}"),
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
                                            text = modelOption.subtitle,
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

        Spacer(modifier = Modifier.height(10.dp))

        // Main Waveform and Voice Indicator Visualizer (isolated & clipped so it never recomposes or overlaps dropdowns)
        VoicePulseVisualizer(
            isSpeakActive = uiState.voiceIsSpeakActive,
            isLoading = uiState.voiceIsLoading,
            onMicClick = onMicClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Real-Time Transcript Display
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f))
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.voiceTranscriptTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (uiState.voiceIsSpeakActive) {
                            TextButton(onClick = onStopTts) {
                                Text(strings.stopVoice, fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        if (uiState.voiceChatLog.isNotEmpty()) {
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Clean Chat",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                if (uiState.voiceChatLog.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.voiceEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(uiState.voiceChatLog) { (message, isUser) ->
                            val alignment = if (isUser) Alignment.End else Alignment.Start
                            val containerColor = if (isUser) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                            val textColor = if (isUser) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = alignment
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 16.dp,
                                                topEnd = 16.dp,
                                                bottomStart = if (isUser) 16.dp else 4.dp,
                                                bottomEnd = if (isUser) 4.dp else 16.dp
                                            )
                                        )
                                        .background(containerColor)
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .widthIn(max = 280.dp)
                                ) {
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textColor
                                    )
                                }
                            }
                        }
                        
                        if (uiState.voiceIsLoading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Text(strings.voiceAnalyzing, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Trigger Button
            Button(
                onClick = onMicClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("voice_studio_start_button")
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🎙️", fontSize = 20.sp)
                    Text(strings.connectStartSpeaking, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
