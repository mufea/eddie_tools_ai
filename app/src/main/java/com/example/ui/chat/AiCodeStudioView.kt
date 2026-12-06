package com.example.ui.chat

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentExtractionResult
import com.example.data.DocumentTextExtractor
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class CodeProviderOption(
    val id: String,
    val displayName: String,
    val tagline: String
)

private data class CodeModelOption(
    val displayName: String,
    val modelId: String,
    val subtitle: String
)

private val codeProviderOptions = listOf(
    CodeProviderOption(
        id = "Auto",
        displayName = "Auto (Follow Main Chat)",
        tagline = "Uses the model currently active in Main Chat"
    ),
    CodeProviderOption(
        id = "OpenAI",
        displayName = "OpenAI",
        tagline = "GPT-4o mini, GPT-4o, GPT-4.1 & GPT-5"
    ),
    CodeProviderOption(
        id = "Anthropic",
        displayName = "Claude (Anthropic)",
        tagline = "Deep architecture, refactoring & security audits"
    ),
    CodeProviderOption(
        id = "Deepseek",
        displayName = "DeepSeek",
        tagline = "Fast, high-precision algorithmic & systems coding"
    ),
    CodeProviderOption(
        id = "Xai",
        displayName = "Grok (xAI)",
        tagline = "Rapid debugging & multi-language synthesis"
    )
)

private fun codeModelsForProvider(provider: String): List<CodeModelOption> {
    return when (provider) {
        "Anthropic" -> listOf(
            CodeModelOption("Claude Sonnet 5", "claude-sonnet-5", "Balanced code architecture, review & debugging"),
            CodeModelOption("Claude Opus 5", "claude-opus-5", "Deepest reasoning for complex refactoring & security")
        )
        "Deepseek" -> listOf(
            CodeModelOption("DeepSeek Chat", "deepseek-chat", "Cost-efficient coding, algorithms & bug fixing")
        )
        "Xai" -> listOf(
            CodeModelOption("Grok 4.3", "grok-4.3", "Fast code synthesis & multi-language conversion")
        )
        else -> listOf(
            CodeModelOption("GPT-4o mini", "gpt-4o-mini", "Low-latency everyday coding & quick fixes"),
            CodeModelOption("GPT-5", "gpt-5-2025-08-07", "Flagship reasoning for complex system design"),
            CodeModelOption("GPT-5 mini", "gpt-5-mini-2025-08-07", "Next-gen fast coding & code review"),
            CodeModelOption("GPT-5 nano", "gpt-5-nano", "Ultra-fast snippets & lightweight debugging"),
            CodeModelOption("GPT-4o", "gpt-4o", "Balanced flagship clarity & architecture"),
            CodeModelOption("GPT-4.1", "gpt-4.1", "High-precision refactoring & multi-file logic"),
            CodeModelOption("GPT-4.1 mini", "gpt-4.1-mini", "Crisp, economical code generation")
        )
    }
}

private val codeLanguageExtensions: Map<String, List<String>> = linkedMapOf(
    "Kotlin" to listOf("kt", "kts"),
    "Python" to listOf("py", "pyw", "pyi"),
    "Java" to listOf("java"),
    "C" to listOf("c", "h"),
    "PHP" to listOf("php", "phtml", "php5"),
    "Pascal" to listOf("pas", "pp", "dpr", "inc", "lpr"),
    "BASIC" to listOf("bas", "vb", "vbs"),
    "Perl" to listOf("pl", "pm", "t"),
    "Go" to listOf("go"),
    "Rust" to listOf("rs"),
    "C++" to listOf("cpp", "cc", "cxx", "hpp", "hh", "hxx", "h"),
    "TypeScript" to listOf("ts", "tsx", "mts", "cts"),
    "C#" to listOf("cs"),
    "Swift" to listOf("swift"),
    "JavaScript" to listOf("js", "jsx", "mjs", "cjs")
)

private val allAllowedCodeExtensions: Set<String> = codeLanguageExtensions.values.flatten().toSet()

private fun resolveLanguageForCodeExtension(extension: String, currentLanguage: String): String? {
    val ext = extension.lowercase()
    if (ext !in allAllowedCodeExtensions) return null
    if (ext == "h" && currentLanguage == "C++") return "C++"
    return codeLanguageExtensions.entries.firstOrNull { ext in it.value }?.key
}

private fun primaryExtensionsSummary(): String {
    return codeLanguageExtensions.values.joinToString(", ") { ".${it.first()}" }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EddieAiCodeStudioView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    onGenerateCode: (String, String, String, String) -> Unit,
    onClearOutput: () -> Unit,
    onSubscriptionRequired: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onProviderChange: (String) -> Unit = {},
    onModelChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val menuScope = rememberCoroutineScope()

    var selectedLanguage by remember { mutableStateOf("Kotlin") }
    var selectedTask by remember { mutableStateOf("Code Generation") }
    var targetLanguage by remember { mutableStateOf("Python") }
    var inputCodePrompt by remember { mutableStateOf("") }
    var uploadedFileName by remember { mutableStateOf("") }
    var uploadedFileMeta by remember { mutableStateOf("") }
    var uploadErrorMessage by remember { mutableStateOf("") }
    var isReadingCodeFile by remember { mutableStateOf(false) }
    var providerDropdownExpanded by remember { mutableStateOf(false) }
    var modelDropdownExpanded by remember { mutableStateOf(false) }

    val activeProvider = remember(uiState.codeSelectedProvider) {
        when (uiState.codeSelectedProvider.trim().lowercase()) {
            "auto" -> "Auto"
            "anthropic", "claude" -> "Anthropic"
            "deepseek" -> "Deepseek"
            "xai", "grok" -> "Xai"
            else -> "OpenAI"
        }
    }
    val activeProviderOption = remember(activeProvider) {
        codeProviderOptions.firstOrNull { it.id == activeProvider } ?: codeProviderOptions.first()
    }
    val availableModels = remember(activeProvider) {
        if (activeProvider == "Auto") emptyList() else codeModelsForProvider(activeProvider)
    }
    val activeModelOption = remember(availableModels, uiState.codeSelectedModel) {
        availableModels.firstOrNull { it.modelId == uiState.codeSelectedModel }
            ?: availableModels.firstOrNull()
    }
    val resolvedLogoProvider = remember(activeProvider, uiState.selectedModel.provider) {
        if (activeProvider == "Auto") uiState.selectedModel.provider else activeProvider
    }
    val activeEngineSummary = remember(activeProvider, activeModelOption, uiState.selectedModel) {
        if (activeProvider == "Auto") {
            "Auto • ${uiState.selectedModel.displayName} (${uiState.selectedModel.apiValue})"
        } else {
            val name = activeModelOption?.displayName ?: uiState.codeSelectedModel
            val id = activeModelOption?.modelId ?: uiState.codeSelectedModel
            "$name ($id)"
        }
    }

    val codePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val realFileName = getFileName(context, uri)
            val ext = realFileName.substringAfterLast('.', "").lowercase()
            val matchedLanguage = resolveLanguageForCodeExtension(ext, selectedLanguage)
            if (matchedLanguage == null) {
                val extDisplay = if (ext.isNotBlank()) ".$ext" else "(no extension)"
                val selectedExts = codeLanguageExtensions[selectedLanguage].orEmpty().joinToString(", ") { ".$it" }
                uploadErrorMessage = "Unsupported file extension '$extDisplay'. Upload a code file matching Step 1 languages ($selectedLanguage: $selectedExts; all supported: ${primaryExtensionsSummary()})."
                return@rememberLauncherForActivityResult
            }

            uploadErrorMessage = ""
            isReadingCodeFile = true
            scope.launch(Dispatchers.IO) {
                val result = try {
                    DocumentTextExtractor.extract(context, uri, realFileName)
                } catch (e: Exception) {
                    DocumentExtractionResult.Error(
                        "Failed to read '$realFileName': ${e.localizedMessage ?: "unexpected error"}"
                    )
                }
                withContext(Dispatchers.Main) {
                    isReadingCodeFile = false
                    when (result) {
                        is DocumentExtractionResult.Success -> {
                            selectedLanguage = matchedLanguage
                            if (selectedTask == "Code Generation") {
                                selectedTask = "Code Review & Bug Hunter"
                            }
                            inputCodePrompt = result.text
                            uploadedFileName = realFileName
                            val lineCount = result.text.lines().size
                            uploadedFileMeta = "$matchedLanguage • $lineCount lines" +
                                if (result.isTruncated) " • Capped at 100k chars" else ""
                            uploadErrorMessage = ""
                            Toast.makeText(
                                context,
                                "Loaded '$realFileName' ($matchedLanguage)",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        is DocumentExtractionResult.Error -> {
                            uploadErrorMessage = result.message
                        }
                    }
                }
            }
        }
    }

    val scrollState = rememberScrollState()
    val isKeyboardVisible = WindowInsets.isImeVisible

    LaunchedEffect(scrollState.maxValue, isKeyboardVisible) {
        if (isKeyboardVisible) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }
    
    // Available popular languages in the world
    val programmingLanguages = listOf(
        "Kotlin" to false,       // Language name to IsPremium
        "Python" to false,
        "Java" to false,
        "C" to false,
        "PHP" to false,
        "Pascal" to false,
        "BASIC" to false,
        "Perl" to false,
        "Go" to true,
        "Rust" to true,
        "C++" to true,
        "TypeScript" to true,
        "C#" to true,
        "Swift" to true,
        "JavaScript" to true
    )

    // Code Tasks
    val codeActions = listOf(
        Triple("Code Generation", "Write new code from your functional description.", false),
        Triple("Code Review & Bug Hunter", "Comprehensive code review, security vulnerability audit & bug fix.", false),
        Triple("Bug Finder & Debugger", "Find errors, syntax bugs, and runtime exceptions.", false),
        Triple("Refactor & Optimization", "Optimize algorithm efficiency, readability, and speed.", true),
        Triple("Language Converter", "Convert code structure from one language to another.", true)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
            .background(Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Developer Area (Non-Sticky Header)
            Card(
                modifier = Modifier
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Build,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Eddie AI Code Studio & Reviewer",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Intelligent assistant for code generation, bug hunting, automated code review, and optimization.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Quota and Subscription Info Banner (Integrated plan logic)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.isSubscribed) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                    } else {
                        Color(0xFFFFB100).copy(alpha = 0.15f)
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    if (uiState.isSubscribed) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    } else {
                        Color(0xFFFFB100).copy(alpha = 0.5f)
                    }
                )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFD48200),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = if (uiState.isSubscribed) "Status: Eddie Developer PRO" else "Status: Free Trial",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (uiState.isSubscribed) MaterialTheme.colorScheme.primary else Color(0xFFD48200)
                            )
                        }

                        if (!uiState.isSubscribed) {
                            Surface(
                                color = Color(0xFFFFB100),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "${uiState.codeFreeQueriesLeft} Left",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (uiState.isSubscribed) {
                            "Unlimited Access Active! You have infinite quota across OpenAI, Claude, DeepSeek & Grok models for generating any language including Rust, Go, C++, and multi-language converters."
                        } else {
                            "AI Code Subscription Scheme: Free Account is limited to 3 queries / day for Kotlin, Python, and Java. Unlock Go, Rust, C++, Refactoring, & functional Language Converters with Eddie Premium subscription!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }

            // AI Provider & Model ID Selector Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AI CODING ENGINE",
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
                                        "Main Chat (${uiState.selectedModel.apiValue})"
                                    } else {
                                        activeModelOption?.modelId ?: activeProvider
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = JetBrainsMonoFontFamily,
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
                        onExpandedChange = {
                            if (!uiState.codeIsLoading) {
                                providerDropdownExpanded = !providerDropdownExpanded
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = activeProviderOption.displayName,
                            onValueChange = {},
                            readOnly = true,
                            enabled = !uiState.codeIsLoading,
                            singleLine = true,
                            label = { Text("AI Provider") },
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
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !uiState.codeIsLoading)
                                .testTag("code_studio_provider_dropdown")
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
                            codeProviderOptions.forEach { option ->
                                val isSelected = option.id == activeProviderOption.id
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                        .testTag("code_studio_provider_option_${option.id.lowercase()}"),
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
                                                text = option.displayName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (option.id == "Auto") {
                                                    "Active: ${uiState.selectedModel.displayName} (${uiState.selectedModel.apiValue})"
                                                } else {
                                                    option.tagline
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
                                .testTag("code_studio_auto_model_banner"),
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
                                        text = "Active Main Chat Model: ${uiState.selectedModel.displayName}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${uiState.selectedModel.provider} • Model ID: ${uiState.selectedModel.apiValue}",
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
                                if (!uiState.codeIsLoading) {
                                    modelDropdownExpanded = !modelDropdownExpanded
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = "${activeModelOption.displayName} (${activeModelOption.modelId})",
                                onValueChange = {},
                                readOnly = true,
                                enabled = !uiState.codeIsLoading,
                                singleLine = true,
                                label = { Text("AI Model & Model ID") },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelDropdownExpanded)
                                },
                                colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                                shape = ThemedDropdownDefaults.AnchorShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = !uiState.codeIsLoading)
                                    .testTag("code_studio_model_dropdown")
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
                                            .testTag("code_studio_model_option_${modelOption.modelId}"),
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
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            // STEP 1: CHOOSE PROGRAMMING LANGUAGE
            Text(
                text = "1. Choose Programming Language",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            // Wrapping language pills list
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                programmingLanguages.forEach { (lang, isPremium) ->
                    val isSelected = selectedLanguage == lang
                    val showProTag = isPremium && !uiState.isSubscribed
                    
                    Surface(
                        modifier = Modifier
                            .clickable {
                                selectedLanguage = lang
                            }
                            .clip(RoundedCornerShape(8.dp)),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            if (showProTag) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Surface(
                                    color = Color(0xFFFFB100),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "PRO",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // STEP 2: CHOOSE TASK / ACTION CATEGORY
            Text(
                text = "2. Choose AI-Code Task Type",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                codeActions.forEach { (action, subtitle, isPremium) ->
                    val isSelected = selectedTask == action
                    val showProTag = isPremium && !uiState.isSubscribed

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTask = action },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedTask = action }
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = action,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (showProTag) {
                                        Surface(
                                            color = Color(0xFFFFB100),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "PRO",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Target language selection if doing language conversion
            if (selectedTask == "Language Converter") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Choose Target Language:",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    programmingLanguages.map { it.first }.forEach { lang ->
                        val isSelected = targetLanguage == lang
                        Surface(
                            modifier = Modifier
                                .clickable { targetLanguage = lang }
                                .clip(RoundedCornerShape(8.dp)),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Text(
                                text = lang,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // STEP 3: INPUT AREA
            val inputLabelText = when (selectedTask) {
                "Code Generation" -> "Describe the program you want to build..."
                "Code Review & Bug Hunter" -> "Paste your $selectedLanguage code here for in-depth security & bug review..."
                "Bug Finder & Debugger" -> "Paste your code here to debug..."
                "Refactor & Optimization" -> "Paste your code to optimize..."
                "Language Converter" -> "Paste your $selectedLanguage code to convert to $targetLanguage..."
                else -> "Enter text or description..."
            }

            Text(
                text = "3. Enter Description or Upload Code",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            // Upload Code File Card (extensions matched to Option #1 languages)
            val selectedLangExtensions = codeLanguageExtensions[selectedLanguage]
                .orEmpty()
                .joinToString(", ") { ".$it" }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Upload Source Code File",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$selectedLanguage: $selectedLangExtensions • Matches all Option 1 languages",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    codePickerLauncher.launch(arrayOf("text/*", "*/*"))
                                } catch (e: Exception) {
                                    uploadErrorMessage = "Could not open file picker: ${e.message}"
                                }
                            },
                            enabled = !isReadingCodeFile && !uiState.codeIsLoading,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("code_studio_upload_button")
                        ) {
                            if (isReadingCodeFile) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Reading...", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Upload source code file",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Upload Code", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    AnimatedVisibility(visible = uploadedFileName.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("code_studio_loaded_file_banner"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = uploadedFileName,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (uploadedFileMeta.isNotBlank()) {
                                        Text(
                                            text = uploadedFileMeta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        uploadedFileName = ""
                                        uploadedFileMeta = ""
                                        inputCodePrompt = ""
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear uploaded code file",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = uploadErrorMessage.isNotBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("code_studio_upload_error"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Upload error",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = uploadErrorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { uploadErrorMessage = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss upload error",
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = inputCodePrompt,
                onValueChange = { inputCodePrompt = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(
                        min = if (isKeyboardVisible) 100.dp else 150.dp,
                        max = if (isKeyboardVisible) 180.dp else 300.dp
                    )
                    .testTag("code_studio_code_input"),
                placeholder = {
                    Text(
                        text = inputLabelText,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                maxLines = 15,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                )
            )

            // CTA GENERATE
            Button(
                onClick = {
                    if (inputCodePrompt.isNotBlank()) {
                        onGenerateCode(selectedLanguage, selectedTask, targetLanguage, inputCodePrompt)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("run_code_intelligence_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                enabled = !uiState.codeIsLoading && inputCodePrompt.isNotBlank()
            ) {
                if (uiState.codeIsLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "RUN EDDIE-CODE INTELLIGENCE",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            // RESULTS WINDOW
            if (uiState.codeOutput.isNotBlank() || uiState.codeIsLoading) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI Code Processing Result",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { onCopyText(uiState.codeOutput) },
                            enabled = uiState.codeOutput.isNotBlank()
                        ) {
                            Text("📋", fontSize = 16.sp)
                        }
                        IconButton(
                            onClick = { onShareText(uiState.codeOutput) },
                            enabled = uiState.codeOutput.isNotBlank()
                        ) {
                            Text(" Share", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = onClearOutput
                        ) {
                            Text("🧹", fontSize = 16.sp)
                        }
                    }
                }

                if (uiState.codeIsLoading) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Eddie AI is processing your program logic...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Engine: $activeEngineSummary",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (uiState.codeOutput.isNotBlank()) {
                    // Elevated beautiful Code Container
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF1E1E1E) // Absolute Pro Dark IDE background
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            // Syntax status bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color.Red))
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFB100)))
                                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color.Green))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$selectedLanguage - IDE Viewer",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = Color.LightGray
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = selectedTask,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            HorizontalDivider(color = Color.Gray.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(8.dp))

                            // Output text
                            SelectionContainer {
                                MarkdownText(
                                    text = uiState.codeOutput,
                                    color = Color(0xFFA9B7C6), // High contrast IDE white/gray style text
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.5.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

