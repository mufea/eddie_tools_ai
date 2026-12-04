package com.example.ui.chat

import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.NanoBananaContextPart
import com.example.data.NanoBananaProInput
import com.example.ui.theme.ThemedDropdownDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NanoBananaProParametersCard(
    input: NanoBananaProInput,
    onInputChange: (NanoBananaProInput) -> Unit,
    seedText: String,
    onSeedTextChange: (String) -> Unit,
    temperatureText: String,
    onTemperatureTextChange: (String) -> Unit,
    topPText: String,
    onTopPTextChange: (String) -> Unit,
    maxOutputTokensText: String,
    onMaxOutputTokensTextChange: (String) -> Unit,
    savedHistoryJson: String,
    lastDescription: String,
    onUpdateSavedHistoryJson: (String) -> Unit,
    onClearSavedHistory: () -> Unit,
    isSubscribed: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAdvancedOptions by remember { mutableStateOf(false) }
    var aspectDropdownExpanded by remember { mutableStateOf(false) }
    var showAddTextNoteDialog by remember { mutableStateOf(false) }
    var textNoteDraft by remember { mutableStateOf("") }
    var showAddSignatureDialog by remember { mutableStateOf(false) }
    var signatureDraft by remember { mutableStateOf("") }
    var showHistoryJsonDialog by remember { mutableStateOf(false) }
    var historyJsonDraft by remember(savedHistoryJson) { mutableStateOf(savedHistoryJson) }

    val imageContextCount = remember(input.contextParts) {
        input.contextParts.count { it.type == "image" }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            if (imageContextCount >= 14) {
                Toast.makeText(context, "Maximum of 14 reference images reached.", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            val fileName = getFileName(context, uri)
            scope.launch(Dispatchers.IO) {
                val dataUri = try {
                    val bitmap = decodeSampledBitmapFromUri(context, uri, 1536, 1536)
                    if (bitmap != null) {
                        val resized = resizeBitmapToMax(bitmap, 1536)
                        val baos = ByteArrayOutputStream()
                        resized.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                        val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                        "data:image/jpeg;base64,$b64"
                    } else null
                } catch (_: Exception) {
                    null
                }
                withContext(Dispatchers.Main) {
                    if (dataUri != null) {
                        val updatedParts = input.contextParts + NanoBananaContextPart(
                            type = "image",
                            mimeType = "image/jpeg",
                            dataUri = dataUri,
                            fileName = fileName.ifBlank { "Reference Image" }
                        )
                        onInputChange(input.copy(contextParts = updatedParts))
                    } else {
                        Toast.makeText(context, "Could not read selected image.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileName(context, uri)
            val resolvedMime = context.contentResolver.getType(uri)
                ?.takeIf { it == "application/pdf" || it.startsWith("text/") }
                ?: if (fileName.endsWith(".pdf", ignoreCase = true)) "application/pdf" else "text/plain"

            scope.launch(Dispatchers.IO) {
                var errorMessage: String? = null
                val dataUri = try {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    if (bytes == null || bytes.isEmpty()) {
                        errorMessage = "Selected file is empty."
                        null
                    } else if (bytes.size > 15 * 1024 * 1024) {
                        errorMessage = "Document exceeds the 15 MB size limit."
                        null
                    } else {
                        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        "data:$resolvedMime;base64,$b64"
                    }
                } catch (_: Exception) {
                    errorMessage = "Could not read selected document."
                    null
                }
                withContext(Dispatchers.Main) {
                    if (dataUri != null) {
                        val updatedParts = input.contextParts + NanoBananaContextPart(
                            type = "document",
                            mimeType = resolvedMime,
                            dataUri = dataUri,
                            fileName = fileName.ifBlank { "Document" }
                        )
                        onInputChange(input.copy(contextParts = updatedParts))
                    } else if (errorMessage != null) {
                        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    val aspectRatioOptions = remember {
        listOf(
            "auto" to "Auto",
            "1:1" to "1:1 (Square)",
            "16:9" to "16:9 (Widescreen)",
            "9:16" to "9:16 (Vertical)",
            "4:3" to "4:3 (Classic)",
            "3:4" to "3:4 (Portrait)",
            "3:2" to "3:2 (Landscape)",
            "2:3" to "2:3 (Tall)",
            "5:4" to "5:4 (Print)",
            "4:5" to "4:5 (Social)",
            "21:9" to "21:9 (Ultrawide)",
            "4:1" to "4:1 (Wide Banner)",
            "1:4" to "1:4 (Vertical Strip)",
            "8:1" to "8:1 (Panorama)",
            "1:8" to "1:8 (Skyscraper)"
        )
    }

    val activeAdvancedCount = remember(
        input.systemPrompt,
        input.contextParts,
        input.returnHistory,
        input.thinkingLevel,
        input.includeThoughts,
        temperatureText,
        topPText,
        maxOutputTokensText,
        savedHistoryJson
    ) {
        var count = 0
        if (input.systemPrompt.isNotBlank()) count++
        if (input.contextParts.isNotEmpty()) count++
        if (input.returnHistory || (input.useHistory && savedHistoryJson.isNotBlank())) count++
        if (input.thinkingLevel != null || input.includeThoughts != null) count++
        if (temperatureText.isNotBlank() || topPText.isNotBlank() || maxOutputTokensText.isNotBlank()) count++
        count
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "2. Nano Banana Pro Settings",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Aspect Ratio
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val selectedAspectLabel = aspectRatioOptions
                    .firstOrNull { it.first == input.aspectRatio }
                    ?.second ?: input.aspectRatio

                ExposedDropdownMenuBox(
                    expanded = aspectDropdownExpanded,
                    onExpandedChange = { aspectDropdownExpanded = !aspectDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedAspectLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Aspect Ratio") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = aspectDropdownExpanded)
                        },
                        colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                        shape = ThemedDropdownDefaults.AnchorShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                            .testTag("nano_banana_pro_aspect_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = aspectDropdownExpanded,
                        onDismissRequest = { aspectDropdownExpanded = false },
                        shape = ThemedDropdownDefaults.MenuShape,
                        containerColor = ThemedDropdownDefaults.containerColor(),
                        tonalElevation = 0.dp,
                        shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                        border = ThemedDropdownDefaults.border()
                    ) {
                        aspectRatioOptions.forEach { (enumVal, label) ->
                            val isSelected = input.aspectRatio == enumVal
                            DropdownMenuItem(
                                modifier = ThemedDropdownDefaults.itemModifier(isSelected)
                                    .testTag("nano_banana_pro_aspect_$enumVal"),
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
                                    aspectDropdownExpanded = false
                                    onInputChange(input.copy(aspectRatio = enumVal))
                                }
                            )
                        }
                    }
                }
            }

            // Resolution (1K, 2K, 4K)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Resolution",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Default: 1K",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("1K", "2K", "4K").forEach { res ->
                        val isSelected = input.resolution.equals(res, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onInputChange(input.copy(resolution = res)) },
                            modifier = Modifier.weight(1f).testTag("nano_banana_pro_resolution_$res"),
                            label = {
                                Text(
                                    text = res,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                    }
                }
            }

            // Number of Images (1..4)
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
                        val isSelected = input.numImages == num
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 48.dp)
                                .clickable { onInputChange(input.copy(numImages = num)) }
                                .testTag("nano_banana_pro_num_images_$num"),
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

            // Output Format (jpeg, png, webp)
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
                        text = "Default: PNG",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("png" to "PNG", "jpeg" to "JPEG", "webp" to "WEBP").forEach { (fmt, label) ->
                        val isSelected = input.outputFormat.equals(fmt, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onInputChange(input.copy(outputFormat = fmt)) },
                            modifier = Modifier.weight(1f).testTag("nano_banana_pro_format_$fmt"),
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        )
                    }
                }
            }

            // Safety Tolerance (1..6)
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
                        text = "Default: 4",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "1 = most strict, 6 = least strict.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("1", "2", "3", "4", "5", "6").forEach { level ->
                        val isSelected = input.safetyTolerance == level
                        FilterChip(
                            selected = isSelected,
                            onClick = { onInputChange(input.copy(safetyTolerance = level)) },
                            modifier = Modifier.weight(1f).testTag("nano_banana_pro_safety_$level"),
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

            // Seed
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
                        modifier = Modifier.weight(1f).testTag("nano_banana_pro_seed_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedButton(
                        onClick = { onSeedTextChange((100000..999999).random().toString()) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("nano_banana_pro_random_seed_button")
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

            // Enable Web Search
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Web Search",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Use the latest information from the web when generating.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = input.enableWebSearch,
                    onCheckedChange = { onInputChange(input.copy(enableWebSearch = it)) },
                    modifier = Modifier.testTag("nano_banana_pro_web_search_switch")
                )
            }

            // Limit Generations
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Limit Generations",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Limit each prompting round to a single generation.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = input.limitGenerations,
                    onCheckedChange = { onInputChange(input.copy(limitGenerations = it)) },
                    modifier = Modifier.testTag("nano_banana_pro_limit_generations_switch")
                )
            }

            // Sync Mode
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
                        text = "Return media as a data URI without saving to request history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = input.syncMode,
                    onCheckedChange = { onInputChange(input.copy(syncMode = it)) },
                    modifier = Modifier.testTag("nano_banana_pro_sync_mode_switch")
                )
            }

            // Collapsible Advanced & Native Options (keeps the main input area clean)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { showAdvancedOptions = !showAdvancedOptions }
                    .testTag("nano_banana_pro_advanced_toggle"),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Advanced & Native Options",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (activeAdvancedCount > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "$activeAdvancedCount active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = if (showAdvancedOptions) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (showAdvancedOptions) "Collapse advanced options" else "Expand advanced options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = showAdvancedOptions) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                ) {
                    // System Prompt
                    OutlinedTextField(
                        value = input.systemPrompt,
                        onValueChange = { onInputChange(input.copy(systemPrompt = it)) },
                        label = { Text("System Prompt") },
                        placeholder = { Text("Optional instruction to steer style and persona") },
                        minLines = 2,
                        maxLines = 4,
                        trailingIcon = {
                            if (input.systemPrompt.isNotEmpty()) {
                                IconButton(
                                    onClick = { onInputChange(input.copy(systemPrompt = "")) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear system prompt",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("nano_banana_pro_system_prompt")
                    )

                    // Context References (Text, Image up to 14, Document PDF/TXT, Signature)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Context References",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Images: $imageContextCount / 14",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = imageContextCount < 14,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("nano_banana_pro_add_image")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Image", maxLines = 1, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    documentPickerLauncher.launch(arrayOf("application/pdf", "text/plain"))
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("nano_banana_pro_add_doc")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF / Text", maxLines = 1, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { showAddTextNoteDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("nano_banana_pro_add_note")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Note", maxLines = 1, fontSize = 12.sp)
                            }
                        }

                        if (input.contextParts.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                input.contextParts.forEachIndexed { idx, part ->
                                    val label = when (part.type) {
                                        "image" -> "Image: ${part.fileName.ifBlank { "Reference" }}"
                                        "document" -> "Document (${part.mimeType.substringAfter('/')}): ${part.fileName}"
                                        "signature" -> "Thought Signature (${part.thoughtSignature.take(18)}...)"
                                        else -> "Note: ${part.text}"
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. $label",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (idx > 0) {
                                                IconButton(
                                                    onClick = {
                                                        val mutable = input.contextParts.toMutableList()
                                                        val item = mutable.removeAt(idx)
                                                        mutable.add(idx - 1, item)
                                                        onInputChange(input.copy(contextParts = mutable))
                                                    },
                                                    modifier = Modifier.size(36.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.KeyboardArrowUp,
                                                        contentDescription = "Move up",
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    val mutable = input.contextParts.toMutableList()
                                                    mutable.removeAt(idx)
                                                    onInputChange(input.copy(contextParts = mutable))
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Remove context item",
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showAddSignatureDialog = true },
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Text("Add Thought Signature", fontSize = 12.sp)
                            }
                        }
                    }

                    // Return History & Conversation Replay
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Return History",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Capture reusable native turns and thought signatures for follow-ups.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = input.returnHistory,
                                onCheckedChange = { onInputChange(input.copy(returnHistory = it)) },
                                modifier = Modifier.testTag("nano_banana_pro_return_history_switch")
                            )
                        }

                        if (savedHistoryJson.isNotBlank()) {
                            val savedTurnsCount = remember(savedHistoryJson) {
                                try {
                                    JSONArray(savedHistoryJson).length()
                                } catch (_: Exception) {
                                    0
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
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
                                                text = "Replay Saved Conversation",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "$savedTurnsCount native message turn(s) ready",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = input.useHistory,
                                            onCheckedChange = { onInputChange(input.copy(useHistory = it)) },
                                            modifier = Modifier.testTag("nano_banana_pro_replay_history_switch")
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { showHistoryJsonDialog = true },
                                            modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                                        ) {
                                            Text("Inspect JSON", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = onClearSavedHistory,
                                            modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                                        ) {
                                            Text("Clear History", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { showHistoryJsonDialog = true },
                                    modifier = Modifier.heightIn(min = 40.dp)
                                ) {
                                    Text("Import History JSON", fontSize = 12.sp)
                                }
                            }
                        }

                        if (lastDescription.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Last Output Summary",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = lastDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Thinking Effort & Include Thoughts
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Thinking Effort",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf<Pair<String?, String>>(null to "Default", "high" to "High").forEach { (lvl, label) ->
                                val isSelected = input.thinkingLevel == lvl
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onInputChange(input.copy(thinkingLevel = lvl)) },
                                    modifier = Modifier.weight(1f).testTag("nano_banana_pro_thinking_${lvl ?: "default"}"),
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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
                            text = "Thought Summaries",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf<Pair<Boolean?, String>>(
                                null to "Default",
                                true to "Include",
                                false to "Omit"
                            ).forEach { (value, label) ->
                                val isSelected = input.includeThoughts == value
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onInputChange(input.copy(includeThoughts = value)) },
                                    modifier = Modifier.weight(1f).testTag("nano_banana_pro_thoughts_${label.lowercase()}"),
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // Sampling & Max Output Tokens
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sampling & Output Limit",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = temperatureText,
                                onValueChange = { newVal ->
                                    if (newVal.isEmpty() || newVal.matches(Regex("^\\d{0,1}(\\.\\d{0,2})?$"))) {
                                        onTemperatureTextChange(newVal)
                                    }
                                },
                                label = { Text("Temp") },
                                placeholder = { Text("1.0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("nano_banana_pro_temperature"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = topPText,
                                onValueChange = { newVal ->
                                    if (newVal.isEmpty() || newVal.matches(Regex("^\\d{0,1}(\\.\\d{0,2})?$"))) {
                                        onTopPTextChange(newVal)
                                    }
                                },
                                label = { Text("Top P") },
                                placeholder = { Text("0.95") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f).testTag("nano_banana_pro_top_p"),
                                shape = RoundedCornerShape(10.dp)
                            )
                            OutlinedTextField(
                                value = maxOutputTokensText,
                                onValueChange = { newVal ->
                                    if (newVal.all { it.isDigit() } && newVal.length <= 6) {
                                        onMaxOutputTokensTextChange(newVal)
                                    }
                                },
                                label = { Text("Max Tok") },
                                placeholder = { Text("Default") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f).testTag("nano_banana_pro_max_tokens"),
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                        Text(
                            text = "Leave fields blank to use provider defaults.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showAddTextNoteDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextNoteDialog = false },
            title = { Text("Add Context Note") },
            text = {
                OutlinedTextField(
                    value = textNoteDraft,
                    onValueChange = { textNoteDraft = it },
                    placeholder = { Text("Enter ordered text context to append to the prompt") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = textNoteDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onInputChange(
                                input.copy(
                                    contextParts = input.contextParts + NanoBananaContextPart(
                                        type = "text",
                                        text = trimmed
                                    )
                                )
                            )
                        }
                        textNoteDraft = ""
                        showAddTextNoteDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextNoteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddSignatureDialog) {
        AlertDialog(
            onDismissRequest = { showAddSignatureDialog = false },
            title = { Text("Add Thought Signature") },
            text = {
                OutlinedTextField(
                    value = signatureDraft,
                    onValueChange = { signatureDraft = it },
                    placeholder = { Text("Paste provider thought signature token") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = signatureDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onInputChange(
                                input.copy(
                                    contextParts = input.contextParts + NanoBananaContextPart(
                                        type = "signature",
                                        thoughtSignature = trimmed
                                    )
                                )
                            )
                        }
                        signatureDraft = ""
                        showAddSignatureDialog = false
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSignatureDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHistoryJsonDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryJsonDialog = false },
            title = { Text("Native Conversation History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Paste or inspect the JSON array of native GeminiMessage turns.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = historyJsonDraft,
                        onValueChange = { historyJsonDraft = it },
                        placeholder = { Text("[{\"role\":\"user\",\"parts\":[...]}]") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = historyJsonDraft.trim()
                        if (trimmed.isEmpty()) {
                            onUpdateSavedHistoryJson("")
                            showHistoryJsonDialog = false
                        } else {
                            try {
                                JSONArray(trimmed)
                                onUpdateSavedHistoryJson(trimmed)
                                showHistoryJsonDialog = false
                            } catch (_: Exception) {
                                Toast.makeText(context, "Invalid JSON array format.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHistoryJsonDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
