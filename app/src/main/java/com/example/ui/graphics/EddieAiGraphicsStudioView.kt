package com.example.ui.graphics

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AiGraphicsExecutionResult
import com.example.data.db.GeneratedImageEntity
import com.example.ui.chat.ChatUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_AI_HISTORY = 12

private data class AiGraphicsHistoryEntry(
    val sourceBitmap: Bitmap,
    val resultBitmap: Bitmap?,
    val cachedCutout: Bitmap?,
    val detectedBoxes: List<DetectedPrivacyBox>,
    val summaryNote: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EddieAiGraphicsStudioView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    pendingSourceUrl: String?,
    pendingSourceLabel: String?,
    onClearPendingSource: () -> Unit,
    onRunAiTool: (
        tool: AiGraphicsTool,
        sourceBitmap: Bitmap,
        params: AiGraphicsParametersState,
        brushStrokes: List<AiBrushStroke>,
        cachedSubjectCutout: Bitmap?,
        onSuccess: (AiGraphicsExecutionResult) -> Unit
    ) -> Unit,
    onSaveToImageStudio: (prompt: String, aspectRatio: String, savedFilePath: String) -> Unit,
    onOpenInLocalGraphicsEditor: (sourceFilePath: String, label: String) -> Unit,
    onSendToVisionAnalyzer: (Uri?, Bitmap) -> Unit,
    onClearAiLog: () -> Unit,
    onOpenTopUp: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var resultBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cachedSubjectCutout by remember { mutableStateOf<Bitmap?>(null) }
    var detectedBoxes by remember { mutableStateOf<List<DetectedPrivacyBox>>(emptyList()) }
    var sourceLabel by remember { mutableStateOf("AI Photo") }
    var lastSummaryNote by remember { mutableStateOf("") }

    var selectedCategory by remember { mutableStateOf(AiGraphicsCategory.CORE) }
    var selectedTool by remember { mutableStateOf(AiGraphicsTool.BG_REMOVE) }
    var params by remember { mutableStateOf(AiGraphicsParametersState()) }

    val brushStrokes = remember { mutableStateListOf<AiBrushStroke>() }
    var brushRadiusNorm by remember { mutableFloatStateOf(0.045f) }
    var isEraserMode by remember { mutableStateOf(false) }

    var compareBeforeAfter by remember { mutableStateOf(false) }
    var compareSplitFraction by remember { mutableFloatStateOf(0.5f) }

    val undoStack = remember { mutableStateListOf<AiGraphicsHistoryEntry>() }
    val redoStack = remember { mutableStateListOf<AiGraphicsHistoryEntry>() }

    var isLoadingSource by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var showAiGalleryPicker by remember { mutableStateOf(false) }
    var showLogConsole by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun pushHistorySnapshot() {
        val currentSrc = sourceBitmap ?: return
        undoStack.add(
            AiGraphicsHistoryEntry(
                sourceBitmap = currentSrc,
                resultBitmap = resultBitmap,
                cachedCutout = cachedSubjectCutout,
                detectedBoxes = detectedBoxes,
                summaryNote = lastSummaryNote
            )
        )
        if (undoStack.size > MAX_AI_HISTORY) {
            undoStack.removeAt(0)
        }
        redoStack.clear()
    }

    fun performUndo() {
        val currentSrc = sourceBitmap ?: return
        if (undoStack.isEmpty()) return
        redoStack.add(
            AiGraphicsHistoryEntry(
                sourceBitmap = currentSrc,
                resultBitmap = resultBitmap,
                cachedCutout = cachedSubjectCutout,
                detectedBoxes = detectedBoxes,
                summaryNote = lastSummaryNote
            )
        )
        val prev = undoStack.removeAt(undoStack.lastIndex)
        sourceBitmap = prev.sourceBitmap
        resultBitmap = prev.resultBitmap
        cachedSubjectCutout = prev.cachedCutout
        detectedBoxes = prev.detectedBoxes
        lastSummaryNote = prev.summaryNote
        compareBeforeAfter = prev.resultBitmap != null
    }

    fun performRedo() {
        val currentSrc = sourceBitmap ?: return
        if (redoStack.isEmpty()) return
        undoStack.add(
            AiGraphicsHistoryEntry(
                sourceBitmap = currentSrc,
                resultBitmap = resultBitmap,
                cachedCutout = cachedSubjectCutout,
                detectedBoxes = detectedBoxes,
                summaryNote = lastSummaryNote
            )
        )
        val next = redoStack.removeAt(redoStack.lastIndex)
        sourceBitmap = next.sourceBitmap
        resultBitmap = next.resultBitmap
        cachedSubjectCutout = next.cachedCutout
        detectedBoxes = next.detectedBoxes
        lastSummaryNote = next.summaryNote
        compareBeforeAfter = next.resultBitmap != null
    }

    fun loadNewSourceBitmap(bmp: Bitmap, label: String) {
        val bounded = GraphicsBitmapProcessor.clampToMaxDimension(bmp, 2048)
        sourceBitmap = bounded
        resultBitmap = null
        cachedSubjectCutout = null
        detectedBoxes = emptyList()
        brushStrokes.clear()
        undoStack.clear()
        redoStack.clear()
        sourceLabel = label
        lastSummaryNote = ""
        compareBeforeAfter = false
    }

    // Auto-load handoff image from AI Image Studio or Local Graphics Studio
    LaunchedEffect(pendingSourceUrl) {
        val src = pendingSourceUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        isLoadingSource = true
        val decoded = GraphicsBitmapProcessor.decodeBitmapFromSource(context, src)
        isLoadingSource = false
        if (decoded != null) {
            loadNewSourceBitmap(decoded, pendingSourceLabel ?: "AI Artwork")
        } else {
            Toast.makeText(context, "Could not decode selected image.", Toast.LENGTH_SHORT).show()
        }
        onClearPendingSource()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isLoadingSource = true
                val bmp = GraphicsBitmapProcessor.decodeBitmapFromUri(context, uri)
                isLoadingSource = false
                if (bmp != null) loadNewSourceBitmap(bmp, "Gallery Photo")
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                isLoadingSource = true
                val bmp = GraphicsBitmapProcessor.decodeBitmapFromUri(context, uri)
                isLoadingSource = false
                if (bmp != null) loadNewSourceBitmap(bmp, "Camera Capture")
            }
        }
    }

    fun launchCamera() {
        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val photoFile = File(dir, "ai_gfx_cam_${System.currentTimeMillis()}.jpg")
            val uri = GraphicsBitmapProcessor.getFileProviderUri(context, photoFile)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(context, "Camera unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    val showBrushOverlay = sourceBitmap != null &&
        selectedTool.usesBrushMask &&
        !(selectedTool == AiGraphicsTool.SELECTIVE_ADJUST && params.selectiveUseSubjectMask) &&
        !(compareBeforeAfter && resultBitmap != null)

    val activeExportBitmap = resultBitmap ?: sourceBitmap
    val activeExportFormat = remember(selectedTool, activeExportBitmap) {
        if (selectedTool == AiGraphicsTool.BG_REMOVE || (activeExportBitmap?.hasAlpha() == true)) {
            GraphicsExportFormat.PNG
        } else {
            GraphicsExportFormat.JPEG
        }
    }

    val estimatedCost = AiGraphicsTokenPricing.estimateCost(selectedTool, params)
    val costLabel = if (estimatedCost <= 0.0) "Free" else if (estimatedCost % 1.0 == 0.0) "${estimatedCost.toInt()} Cr" else "$estimatedCost Cr"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- 1. Studio Header + Credits + Image Pickers ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.aiGraphicsStudio,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.aiGraphicsStudioSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = onOpenTopUp,
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_gfx_credit_chip")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${uiState.getFormattedTokens()} Cr",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFD48200)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_gfx_pick_gallery_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.graphicsPickGallery, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { launchCamera() },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_gfx_take_photo_button")
                ) {
                    Text(strings.graphicsTakePhoto, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showAiGalleryPicker = true },
                    enabled = uiState.generatedImages.isNotEmpty(),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_gfx_from_ai_studio_button")
                ) {
                    Text(strings.graphicsFromAiStudio, maxLines = 1)
                }

                if (sourceBitmap != null) {
                    IconButton(
                        onClick = { performUndo() },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_gfx_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.graphicsUndo)
                    }
                    IconButton(
                        onClick = { performRedo() },
                        enabled = redoStack.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_gfx_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = strings.graphicsRedo)
                    }
                    IconButton(
                        onClick = {
                            resultBitmap = null
                            detectedBoxes = emptyList()
                            brushStrokes.clear()
                            compareBeforeAfter = false
                            lastSummaryNote = ""
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_gfx_reset_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.graphicsReset)
                    }
                }
            }
        }

        // --- 2. Interactive Canvas + Before/After Split + Brush Mask Overlay ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isDark) Color(0xFF14171D) else Color(0xFFF3F5F8),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            if (isLoadingSource) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (sourceBitmap == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = strings.graphicsEmptyTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.aiGraphicsStudioSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val srcBmp = sourceBitmap!!
                val displayBmp = if (showBrushOverlay) srcBmp else (resultBitmap ?: srcBmp)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Status / Resolution + Compare Toggle Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${displayBmp.width} × ${displayBmp.height} px",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (resultBitmap != null && !showBrushOverlay) {
                            FilterChip(
                                selected = compareBeforeAfter,
                                onClick = { compareBeforeAfter = !compareBeforeAfter },
                                label = { Text(strings.aiGraphicsCompareLabel, fontSize = 11.sp) },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .testTag("ai_gfx_compare_toggle")
                            )
                        }
                    }

                    AiGraphicsInteractiveCanvas(
                        sourceBitmap = srcBmp,
                        resultBitmap = resultBitmap,
                        compareBeforeAfter = compareBeforeAfter && !showBrushOverlay,
                        compareSplit = compareSplitFraction,
                        showBrushOverlay = showBrushOverlay,
                        brushStrokes = brushStrokes,
                        brushRadiusNorm = brushRadiusNorm,
                        isEraserMode = isEraserMode,
                        detectedBoxes = if (resultBitmap != null && selectedTool == AiGraphicsTool.PRIVACY_DETECT) detectedBoxes else emptyList(),
                        isProcessing = uiState.aiGraphicsIsLoading,
                        onAddBrushStroke = { stroke -> brushStrokes.add(stroke) }
                    )

                    if (compareBeforeAfter && resultBitmap != null && !showBrushOverlay) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Before", style = MaterialTheme.typography.labelSmall)
                            Slider(
                                value = compareSplitFraction,
                                onValueChange = { compareSplitFraction = it },
                                valueRange = 0.05f..0.95f,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_gfx_compare_slider")
                            )
                            Text("After", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    if (showBrushOverlay) {
                        Text(
                            text = "Paint with your finger over the target area on the image above (${brushStrokes.size} stroke(s)).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (lastSummaryNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lastSummaryNote,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // --- 3. Category Tabs + 12 AI Tools Strip ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiGraphicsCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            val firstInCat = AiGraphicsTool.entries.first { it.category == cat }
                            if (selectedTool.category != cat) {
                                selectedTool = firstInCat
                            }
                        },
                        label = { Text(cat.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("ai_gfx_category_${cat.name.lowercase()}")
                    )
                }
            }

            val toolsInCat = remember(selectedCategory) {
                AiGraphicsTool.entries.filter { it.category == selectedCategory }
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(toolsInCat, key = { it.id }) { tool ->
                    val isSelected = selectedTool == tool
                    val toolCost = AiGraphicsTokenPricing.estimateCost(tool, params)
                    val toolCostStr = if (toolCost <= 0.0) "Free" else if (toolCost % 1.0 == 0.0) "${toolCost.toInt()} Cr" else "$toolCost Cr"
                    Surface(
                        onClick = {
                            selectedTool = tool
                            if (tool.usesBrushMask) compareBeforeAfter = false
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .widthIn(min = 148.dp, max = 185.dp)
                            .defaultMinSize(minHeight = 76.dp)
                            .testTag("ai_gfx_tool_${tool.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tool.shortBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = toolCostStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    color = Color(0xFFD48200)
                                )
                            }
                            Text(
                                text = tool.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // --- 4. Tool Parameters Card + Primary Execute Button ---
            AiGraphicsToolParametersCard(
                tool = selectedTool,
                params = params,
                onParamsChange = { params = it },
                brushRadiusNorm = brushRadiusNorm,
                onBrushRadiusChange = { brushRadiusNorm = it },
                isEraserMode = isEraserMode,
                onEraserModeChange = { isEraserMode = it },
                brushStrokeCount = brushStrokes.size,
                onUndoBrushStroke = {
                    if (brushStrokes.isNotEmpty()) brushStrokes.removeAt(brushStrokes.lastIndex)
                },
                onClearBrushMask = { brushStrokes.clear() },
                hasCachedSubjectCutout = cachedSubjectCutout != null,
                isSubscribed = uiState.isSubscribed
            )

            Button(
                onClick = {
                    val activeSrc = sourceBitmap
                    if (activeSrc == null) {
                        Toast.makeText(context, "Select or capture a photo first.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    onRunAiTool(
                        selectedTool,
                        activeSrc,
                        params,
                        brushStrokes.toList(),
                        cachedSubjectCutout
                    ) { execResult ->
                        pushHistorySnapshot()
                        resultBitmap = execResult.resultBitmap
                        if (execResult.subjectCutoutBitmap != null) {
                            cachedSubjectCutout = execResult.subjectCutoutBitmap
                        }
                        detectedBoxes = execResult.detectedBoxes
                        lastSummaryNote = execResult.summaryNote
                        compareBeforeAfter = false
                    }
                },
                enabled = sourceBitmap != null && !uiState.aiGraphicsIsLoading,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ai_gfx_run_button")
            ) {
                if (uiState.aiGraphicsIsLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Processing on AI Cluster...", fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = "${strings.aiGraphicsRunBtn} ($costLabel)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }

            // --- 5. Export, Chain & App Integration Bar ---
            if (activeExportBitmap != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Output & Workflow Actions",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        if (resultBitmap != null) {
                            FilledTonalButton(
                                onClick = {
                                    val res = resultBitmap ?: return@FilledTonalButton
                                    pushHistorySnapshot()
                                    sourceBitmap = res
                                    resultBitmap = null
                                    brushStrokes.clear()
                                    compareBeforeAfter = false
                                    Toast.makeText(context, "Applied as new base input for chaining!", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_apply_chain_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Apply Result as New Base Input (Chain Tools)")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val bmp = activeExportBitmap
                                    scope.launch {
                                        isExporting = true
                                        val bytes = withContext(Dispatchers.Default) {
                                            GraphicsBitmapProcessor.compressBitmap(bmp, activeExportFormat, 95)
                                        }
                                        val savedPath = GraphicsBitmapProcessor.saveExportToGallery(
                                            context = context,
                                            bytes = bytes,
                                            format = activeExportFormat,
                                            prefix = "eddie_ai_gfx"
                                        )
                                        isExporting = false
                                        Toast.makeText(
                                            context,
                                            if (savedPath != null) "Saved to $savedPath" else "Failed to save image.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_save_gallery_button")
                            ) {
                                Text(strings.graphicsSaveGallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = {
                                    val bmp = activeExportBitmap
                                    scope.launch {
                                        isExporting = true
                                        val bytes = withContext(Dispatchers.Default) {
                                            GraphicsBitmapProcessor.compressBitmap(bmp, activeExportFormat, 95)
                                        }
                                        val file = GraphicsBitmapProcessor.saveExportToCacheFile(
                                            context = context,
                                            bytes = bytes,
                                            format = activeExportFormat,
                                            prefix = "eddie_ai_gfx"
                                        )
                                        isExporting = false
                                        if (file != null) {
                                            val uri = GraphicsBitmapProcessor.getFileProviderUri(context, file)
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = activeExportFormat.mimeType
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TEXT, strings.shareBrandingFooter)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(intent, strings.graphicsShareImage))
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_share_button")
                            ) {
                                Text(strings.graphicsShareImage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val bmp = activeExportBitmap
                                    scope.launch {
                                        isExporting = true
                                        val bytes = withContext(Dispatchers.Default) {
                                            GraphicsBitmapProcessor.compressBitmap(bmp, activeExportFormat, 95)
                                        }
                                        val dir = File(context.filesDir, "generated_images").apply { mkdirs() }
                                        val outFile = File(dir, "ai_gfx_saved_${System.currentTimeMillis()}.${activeExportFormat.extension}")
                                        withContext(Dispatchers.IO) { outFile.writeBytes(bytes) }
                                        onSaveToImageStudio(
                                            "AI Graphics (${selectedTool.title}): $sourceLabel",
                                            "${bmp.width}:${bmp.height}",
                                            outFile.absolutePath
                                        )
                                        isExporting = false
                                        Toast.makeText(context, "Saved to AI Image Studio!", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_to_image_studio_button")
                            ) {
                                Text(strings.graphicsSendToImageStudio, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                            }

                            OutlinedButton(
                                onClick = {
                                    val bmp = activeExportBitmap
                                    scope.launch {
                                        isExporting = true
                                        val bytes = withContext(Dispatchers.Default) {
                                            GraphicsBitmapProcessor.compressBitmap(bmp, activeExportFormat, 95)
                                        }
                                        val file = GraphicsBitmapProcessor.saveExportToCacheFile(
                                            context = context,
                                            bytes = bytes,
                                            format = activeExportFormat,
                                            prefix = "ai_gfx_handoff"
                                        )
                                        isExporting = false
                                        if (file != null) {
                                            onOpenInLocalGraphicsEditor(file.absolutePath, selectedTool.title)
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_to_local_editor_button")
                            ) {
                                Text("Local Editor", maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 12.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val bmp = activeExportBitmap
                                scope.launch {
                                    isExporting = true
                                    val bytes = withContext(Dispatchers.Default) {
                                        GraphicsBitmapProcessor.compressBitmap(bmp, activeExportFormat, 92)
                                    }
                                    val file = GraphicsBitmapProcessor.saveExportToCacheFile(
                                        context = context,
                                        bytes = bytes,
                                        format = activeExportFormat,
                                        prefix = "vision_ai_gfx"
                                    )
                                    val visionBmp = GraphicsBitmapProcessor.clampToMaxDimension(bmp, 1024)
                                    val uri = file?.let { GraphicsBitmapProcessor.getFileProviderUri(context, it) }
                                    isExporting = false
                                    onSendToVisionAnalyzer(uri, visionBmp)
                                }
                            },
                            enabled = !isExporting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ai_gfx_to_vision_button")
                        ) {
                            Text(strings.graphicsSendToVision, maxLines = 1)
                        }
                    }
                }
            }

            // --- 6. AI Processing Log Console ---
            if (uiState.aiGraphicsLog.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = { showLogConsole = !showLogConsole },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = if (showLogConsole) "Hide AI Processing Log" else "Show AI Processing Log",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                            TextButton(
                                onClick = onClearAiLog,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ai_gfx_clear_log_button")
                            ) {
                                Text(strings.clear, fontSize = 12.sp)
                            }
                        }
                        AnimatedVisibility(visible = showLogConsole) {
                            Text(
                                text = uiState.aiGraphicsLog.trim(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Modal Bottom Sheet: Pick Artwork from AI Image Studio ---
    if (showAiGalleryPicker) {
        ModalBottomSheet(onDismissRequest = { showAiGalleryPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pick from AI Image Studio",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 110.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                ) {
                    items(uiState.generatedImages, key = { it.id }) { img: GeneratedImageEntity ->
                        Surface(
                            onClick = {
                                showAiGalleryPicker = false
                                scope.launch {
                                    isLoadingSource = true
                                    val decoded = GraphicsBitmapProcessor.decodeBitmapFromSource(context, img.imageUrl)
                                    isLoadingSource = false
                                    if (decoded != null) {
                                        loadNewSourceBitmap(decoded, img.prompt.take(28).ifBlank { "AI Artwork" })
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .aspectRatio(1f)
                                .testTag("ai_gfx_gallery_pick_${img.id}")
                        ) {
                            AsyncImage(
                                model = img.imageUrl,
                                contentDescription = img.prompt,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AiGraphicsInteractiveCanvas(
    sourceBitmap: Bitmap,
    resultBitmap: Bitmap?,
    compareBeforeAfter: Boolean,
    compareSplit: Float,
    showBrushOverlay: Boolean,
    brushStrokes: List<AiBrushStroke>,
    brushRadiusNorm: Float,
    isEraserMode: Boolean,
    detectedBoxes: List<DetectedPrivacyBox>,
    isProcessing: Boolean,
    onAddBrushStroke: (AiBrushStroke) -> Unit
) {
    val activeBitmap = if (showBrushOverlay) sourceBitmap else (resultBitmap ?: sourceBitmap)
    val imgRatio = activeBitmap.width.coerceAtLeast(1).toFloat() / activeBitmap.height.coerceAtLeast(1).toFloat()
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availW = maxWidth
        val availH = 340.dp
        val fitWidth = (availH * imgRatio).coerceAtMost(availW)
        val fitHeight = (fitWidth / imgRatio).coerceIn(150.dp, availH)

        Box(
            modifier = Modifier
                .width(fitWidth)
                .height(fitHeight)
                .clip(RoundedCornerShape(12.dp))
                .onSizeChanged { boxSize = it }
        ) {
            // Checkerboard backdrop for transparent PNG previews
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tile = 14.dp.toPx()
                val light = Color(0xFFE5E7EB)
                val dark = Color(0xFFCBD5E1)
                val cols = (size.width / tile).toInt() + 1
                val rows = (size.height / tile).toInt() + 1
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        drawRect(
                            color = if ((r + c) % 2 == 0) light else dark,
                            topLeft = Offset(c * tile, r * tile),
                            size = Size(tile, tile)
                        )
                    }
                }
            }

            if (compareBeforeAfter && resultBitmap != null) {
                Image(
                    bitmap = sourceBitmap.asImageBitmap(),
                    contentDescription = "Original image before AI processing",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
                Image(
                    bitmap = resultBitmap.asImageBitmap(),
                    contentDescription = "Processed image after AI processing",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val splitX = size.width * compareSplit
                            clipRect(left = splitX, top = 0f, right = size.width, bottom = size.height) {
                                this@drawWithContent.drawContent()
                            }
                        }
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val splitX = size.width * compareSplit
                    drawLine(
                        color = Color.White,
                        start = Offset(splitX, 0f),
                        end = Offset(splitX, size.height),
                        strokeWidth = 2.5.dp.toPx()
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 10.dp.toPx(),
                        center = Offset(splitX, size.height / 2f)
                    )
                }
            } else {
                Image(
                    bitmap = activeBitmap.asImageBitmap(),
                    contentDescription = "AI graphics studio canvas preview",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Detected bounding boxes overlay (Faces / License Plates)
            if (detectedBoxes.isNotEmpty() && !compareBeforeAfter) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    detectedBoxes.forEach { box ->
                        val left = box.xmin * size.width
                        val top = box.ymin * size.height
                        val bw = (box.xmax - box.xmin) * size.width
                        val bh = (box.ymax - box.ymin) * size.height
                        drawRect(
                            color = Color(0xFF10B981),
                            topLeft = Offset(left, top),
                            size = Size(bw, bh),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // Interactive Finger Brush Mask Layer (supports real-time eraser via Offscreen compositing)
            if (showBrushOverlay && boxSize.width > 0 && boxSize.height > 0 && !isProcessing) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .pointerInput(brushRadiusNorm, isEraserMode, boxSize) {
                            detectTapGestures { offset ->
                                val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                val pt = Offset((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f))
                                onAddBrushStroke(
                                    AiBrushStroke(
                                        points = listOf(pt),
                                        radiusNorm = brushRadiusNorm,
                                        isEraser = isEraserMode
                                    )
                                )
                            }
                        }
                        .pointerInput(brushRadiusNorm, isEraserMode, boxSize) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                    val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                    activePoints = listOf(
                                        Offset((start.x / w).coerceIn(0f, 1f), (start.y / h).coerceIn(0f, 1f))
                                    )
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                    val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                    val pos = change.position
                                    activePoints = activePoints + Offset(
                                        (pos.x / w).coerceIn(0f, 1f),
                                        (pos.y / h).coerceIn(0f, 1f)
                                    )
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        onAddBrushStroke(
                                            AiBrushStroke(
                                                points = activePoints,
                                                radiusNorm = brushRadiusNorm,
                                                isEraser = isEraserMode
                                            )
                                        )
                                    }
                                    activePoints = emptyList()
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                ) {
                    val maxDim = maxOf(size.width, size.height)
                    val allStrokes = if (activePoints.isNotEmpty()) {
                        brushStrokes + AiBrushStroke(
                            points = activePoints,
                            radiusNorm = brushRadiusNorm,
                            isEraser = isEraserMode
                        )
                    } else {
                        brushStrokes
                    }

                    allStrokes.forEach { stroke ->
                        if (stroke.points.isEmpty()) return@forEach
                        val strokePx = (stroke.radiusNorm * maxDim * 2f).coerceAtLeast(10f)
                        val drawColor = if (stroke.isEraser) Color.Black else Color(0xFFEF4444).copy(alpha = 0.52f)
                        val blend = if (stroke.isEraser) BlendMode.Clear else BlendMode.SrcOver
                        if (stroke.points.size == 1) {
                            val pt = stroke.points.first()
                            drawCircle(
                                color = drawColor,
                                radius = strokePx / 2f,
                                center = Offset(pt.x * size.width, pt.y * size.height),
                                blendMode = blend
                            )
                        } else {
                            val path = Path().apply {
                                moveTo(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
                                for (i in 1 until stroke.points.size) {
                                    lineTo(stroke.points[i].x * size.width, stroke.points[i].y * size.height)
                                }
                            }
                            drawPath(
                                path = path,
                                color = drawColor,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                blendMode = blend
                            )
                        }
                    }
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(color = Color.White)
                        Text(
                            text = "Running AI Graphics Pipeline...",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
