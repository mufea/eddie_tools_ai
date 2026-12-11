package com.example.ui.graphics

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.data.db.GeneratedImageEntity
import com.example.ui.chat.ChatUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

private const val MAX_UNDO_HISTORY = 20

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EddieGraphicsStudioView(
    uiState: ChatUiState,
    paddingValues: PaddingValues,
    pendingSourceUrl: String?,
    pendingSourceLabel: String?,
    onClearPendingSource: () -> Unit,
    onSaveToImageStudio: (prompt: String, aspectRatio: String, savedFilePath: String) -> Unit,
    onSendToVisionAnalyzer: (Uri?, Bitmap) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var sourceFullBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sourcePreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewOutputBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var sourceLabel by remember { mutableStateOf("Local Graphic") }
    var isLoadingSource by remember { mutableStateOf(false) }
    var isRenderingPreview by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    var activeTool by remember { mutableStateOf(GraphicsToolCategory.ADJUST) }
    var editState by remember { mutableStateOf(GraphicsEditState()) }

    val undoStack = remember { mutableStateListOf<GraphicsEditState>() }
    val redoStack = remember { mutableStateListOf<GraphicsEditState>() }

    var estimatedExportBytes by remember { mutableIntStateOf(0) }
    var showAiGalleryPicker by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun pushUndoAndSet(next: GraphicsEditState) {
        if (next == editState) return
        undoStack.add(editState)
        if (undoStack.size > MAX_UNDO_HISTORY) {
            undoStack.removeAt(0)
        }
        redoStack.clear()
        editState = next
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        val prev = undoStack.removeAt(undoStack.lastIndex)
        redoStack.add(editState)
        editState = prev
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        val next = redoStack.removeAt(redoStack.lastIndex)
        undoStack.add(editState)
        editState = next
    }

    fun applyLoadedBitmap(bitmap: Bitmap, label: String) {
        val clamped = GraphicsBitmapProcessor.clampToMaxDimension(bitmap)
        val previewBase = GraphicsBitmapProcessor.createPreviewBaseBitmap(clamped)
        sourceFullBitmap = clamped
        sourcePreviewBitmap = previewBase
        previewOutputBitmap = null
        sourceLabel = label
        undoStack.clear()
        redoStack.clear()
        editState = GraphicsEditState.initialForDimensions(clamped.width, clamped.height)
    }

    // Auto-load image if opened from AI Image Studio
    LaunchedEffect(pendingSourceUrl) {
        val src = pendingSourceUrl?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        isLoadingSource = true
        val decoded = GraphicsBitmapProcessor.decodeBitmapFromSource(context, src)
        isLoadingSource = false
        if (decoded != null) {
            applyLoadedBitmap(decoded, pendingSourceLabel ?: "AI Artwork")
        } else {
            Toast.makeText(context, "Could not decode selected image.", Toast.LENGTH_SHORT).show()
        }
        onClearPendingSource()
    }

    // Zero-permission Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isLoadingSource = true
                val bmp = GraphicsBitmapProcessor.decodeBitmapFromUri(context, uri)
                isLoadingSource = false
                if (bmp != null) {
                    applyLoadedBitmap(bmp, "Gallery Photo")
                } else {
                    Toast.makeText(context, "Failed to open selected image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Zero-permission Camera capture via FileProvider
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                isLoadingSource = true
                val bmp = GraphicsBitmapProcessor.decodeBitmapFromUri(context, uri)
                isLoadingSource = false
                if (bmp != null) {
                    applyLoadedBitmap(bmp, "Camera Capture")
                } else {
                    Toast.makeText(context, "Failed to read captured photo.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchCameraCapture() {
        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val photoFile = File(dir, "camera_raw_${System.currentTimeMillis()}.jpg")
            val uri = GraphicsBitmapProcessor.getFileProviderUri(context, photoFile)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            Toast.makeText(context, "Camera unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    // Live background preview rendering (off UI thread, prevents ANR)
    LaunchedEffect(sourcePreviewBitmap, editState, activeTool) {
        val basePreview = sourcePreviewBitmap ?: return@LaunchedEffect
        val fullBmp = sourceFullBitmap ?: basePreview
        isRenderingPreview = true
        // Subtle debounce when dragging sliders rapidly
        delay(24)
        val previewState = if (activeTool == GraphicsToolCategory.CROP) {
            editState.copy(cropLeft = 0f, cropTop = 0f, cropRight = 1f, cropBottom = 1f)
        } else {
            editState
        }
        val rendered = withContext(Dispatchers.Default) {
            GraphicsBitmapProcessor.renderEditedBitmap(
                source = basePreview,
                state = previewState,
                isPreview = true,
                sourceFullWidth = fullBmp.width,
                sourceFullHeight = fullBmp.height
            )
        }
        previewOutputBitmap = rendered
        isRenderingPreview = false
    }

    // Async output size estimation whenever format/quality/dimensions/preview change
    LaunchedEffect(
        previewOutputBitmap,
        editState.exportFormat,
        editState.exportQuality,
        editState.resizeMode,
        editState.resizeWidth,
        editState.resizeHeight,
        editState.resizePercent,
        editState.resizeMaxDimension,
        editState.hasCustomResize
    ) {
        val prev = previewOutputBitmap ?: return@LaunchedEffect
        val fullBmp = sourceFullBitmap ?: prev
        val (outW, outH) = GraphicsBitmapProcessor.computeFinalDimensions(fullBmp.width, fullBmp.height, editState)
        val est = withContext(Dispatchers.Default) {
            val sampleBytes = GraphicsBitmapProcessor.compressBitmap(prev, editState.exportFormat, editState.exportQuality).size
            val previewPixels = maxOf(1L, prev.width.toLong() * prev.height.toLong())
            val fullPixels = maxOf(1L, outW.toLong() * outH.toLong())
            ((sampleBytes.toDouble() * fullPixels.toDouble()) / previewPixels.toDouble()).toInt().coerceAtLeast(1024)
        }
        estimatedExportBytes = est
    }

    suspend fun renderFullExportBytes(): Triple<Bitmap, ByteArray, Pair<Int, Int>>? {
        val full = sourceFullBitmap ?: return null
        return withContext(Dispatchers.Default) {
            val rendered = GraphicsBitmapProcessor.renderEditedBitmap(
                source = full,
                state = editState,
                isPreview = false,
                sourceFullWidth = full.width,
                sourceFullHeight = full.height
            )
            val bytes = GraphicsBitmapProcessor.compressBitmap(
                bitmap = rendered,
                format = editState.exportFormat,
                quality = editState.exportQuality
            )
            Triple(rendered, bytes, rendered.width to rendered.height)
        }
    }

    fun downloadEditedToGallery() {
        scope.launch {
            isExporting = true
            val result = renderFullExportBytes()
            if (result != null) {
                val (bmp, bytes, _) = result
                val savedPath = GraphicsBitmapProcessor.saveExportToGallery(
                    context = context,
                    bytes = bytes,
                    format = editState.exportFormat
                )
                if (bmp !== sourceFullBitmap) bmp.recycle()
                isExporting = false
                Toast.makeText(
                    context,
                    if (savedPath != null) "Downloaded to $savedPath" else "Failed to download image",
                    Toast.LENGTH_LONG
                ).show()
            } else {
                isExporting = false
            }
        }
    }

    fun saveEditedToImageStudio() {
        scope.launch {
            isExporting = true
            val result = renderFullExportBytes()
            if (result != null) {
                val (bmp, bytes, dims) = result
                val permanentDir = File(context.filesDir, "generated_images").apply { mkdirs() }
                val outFile = File(permanentDir, "graphics_edit_${System.currentTimeMillis()}.${editState.exportFormat.extension}")
                withContext(Dispatchers.IO) { outFile.writeBytes(bytes) }
                if (bmp !== sourceFullBitmap) bmp.recycle()
                onSaveToImageStudio(
                    "Edited in Graphics Studio ($sourceLabel)",
                    "${dims.first}:${dims.second}",
                    outFile.absolutePath
                )
                isExporting = false
                Toast.makeText(context, "Saved to AI Image Studio collection!", Toast.LENGTH_SHORT).show()
            } else {
                isExporting = false
            }
        }
    }

    fun cancelEditingSession() {
        sourceFullBitmap = null
        sourcePreviewBitmap = null
        previewOutputBitmap = null
        sourceLabel = "Local Graphic"
        undoStack.clear()
        redoStack.clear()
        editState = GraphicsEditState()
        estimatedExportBytes = 0
        Toast.makeText(context, "Editing cancelled.", Toast.LENGTH_SHORT).show()
    }

    val scrollState = rememberScrollState()
    val fullW = sourceFullBitmap?.width ?: 0
    val fullH = sourceFullBitmap?.height ?: 0
    val (croppedW, croppedH) = remember(fullW, fullH, editState) {
        if (fullW > 0 && fullH > 0) {
            GraphicsBitmapProcessor.computeCroppedDimensions(fullW, fullH, editState)
        } else 0 to 0
    }
    val (finalW, finalH) = remember(fullW, fullH, editState) {
        if (fullW > 0 && fullH > 0) {
            GraphicsBitmapProcessor.computeFinalDimensions(fullW, fullH, editState)
        } else 0 to 0
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- 1. Studio Header + Undo/Redo Controls ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.graphicsStudio,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = strings.graphicsStudioSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Source & History Action Row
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
                        .testTag("graphics_pick_gallery_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.graphicsPickGallery, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { launchCameraCapture() },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("graphics_take_photo_button")
                ) {
                    Text(strings.graphicsTakePhoto, maxLines = 1)
                }

                OutlinedButton(
                    onClick = { showAiGalleryPicker = true },
                    enabled = uiState.generatedImages.isNotEmpty(),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("graphics_from_ai_studio_button")
                ) {
                    Text(strings.graphicsFromAiStudio, maxLines = 1)
                }

                if (sourceFullBitmap != null) {
                    IconButton(
                        onClick = { performUndo() },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("graphics_undo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.graphicsUndo)
                    }
                    IconButton(
                        onClick = { performRedo() },
                        enabled = redoStack.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("graphics_redo_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = strings.graphicsRedo)
                    }
                    IconButton(
                        onClick = {
                            val full = sourceFullBitmap ?: return@IconButton
                            pushUndoAndSet(GraphicsEditState.initialForDimensions(full.width, full.height))
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("graphics_reset_all_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.graphicsReset)
                    }
                }
            }
        }

        // --- 2. Interactive Live Preview Canvas ---
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (isDark) Color(0xFF14171D) else Color(0xFFF3F5F8),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            if (isLoadingSource) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (sourceFullBitmap == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.graphicsEmptyTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.graphicsEmptySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val displayedBmp = previewOutputBitmap ?: sourcePreviewBitmap
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 380.dp)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (displayedBmp != null) {
                            InteractiveGraphicsPreviewCanvas(
                                bitmap = displayedBmp,
                                editState = editState,
                                activeTool = activeTool,
                                onUpdateCrop = { l, t, r, b ->
                                    editState = editState.copy(cropLeft = l, cropTop = t, cropRight = r, cropBottom = b)
                                },
                                onCommitCrop = { l, t, r, b ->
                                    pushUndoAndSet(
                                        editState.copy(cropLeft = l, cropTop = t, cropRight = r, cropBottom = b)
                                    )
                                },
                                onUpdateWatermarkPos = { nx, ny ->
                                    editState = editState.copy(
                                        watermarkPreset = GraphicsWatermarkPreset.CUSTOM,
                                        watermarkNormX = nx,
                                        watermarkNormY = ny
                                    )
                                },
                                onCommitWatermarkPos = { nx, ny ->
                                    pushUndoAndSet(
                                        editState.copy(
                                            watermarkPreset = GraphicsWatermarkPreset.CUSTOM,
                                            watermarkNormX = nx,
                                            watermarkNormY = ny
                                        )
                                    )
                                }
                            )
                        }

                        if (isRenderingPreview) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(99.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                                    Text("Updating", fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    // Bottom Metadata Strip
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$sourceLabel • ${finalW}×${finalH} px",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${editState.exportFormat.label} ~ ${GraphicsBitmapProcessor.formatByteSize(estimatedExportBytes)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // --- 3. Quick Save, Cancel & Download Bar + Tool Category Strip ---
        if (sourceFullBitmap != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { cancelEditingSession() },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("graphics_edit_cancel_button")
                ) {
                    Text(
                        text = strings.cancel,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                FilledTonalButton(
                    onClick = { downloadEditedToGallery() },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("graphics_edit_download_button")
                ) {
                    Text(
                        text = strings.download,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { saveEditedToImageStudio() },
                    enabled = !isExporting,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("graphics_edit_save_button")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            text = strings.save,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val toolTabs = listOf(
                GraphicsToolCategory.CROP to strings.graphicsToolCrop,
                GraphicsToolCategory.TRANSFORM to strings.graphicsToolTransform,
                GraphicsToolCategory.RESIZE to strings.graphicsToolResize,
                GraphicsToolCategory.ADJUST to strings.graphicsToolAdjust,
                GraphicsToolCategory.FILTER to strings.graphicsToolFilter,
                GraphicsToolCategory.WATERMARK to strings.graphicsToolWatermark,
                GraphicsToolCategory.FRAME to strings.graphicsToolFrame,
                GraphicsToolCategory.EXPORT to strings.graphicsToolExport
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .align(Alignment.CenterHorizontally)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                toolTabs.forEach { (category, label) ->
                    val selected = activeTool == category
                    FilterChip(
                        selected = selected,
                        onClick = { activeTool = category },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("graphics_tool_tab_${category.name.lowercase()}")
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                GraphicsToolPanelContent(
                    activeTool = activeTool,
                    editState = editState,
                    croppedWidth = croppedW,
                    croppedHeight = croppedH,
                    finalWidth = finalW,
                    finalHeight = finalH,
                    estimatedExportSizeText = GraphicsBitmapProcessor.formatByteSize(estimatedExportBytes),
                    isExporting = isExporting,
                    strings = strings,
                    onPreviewStateChange = { editState = it },
                    onCommitStateChange = { pushUndoAndSet(it) },
                    onSaveToGallery = { downloadEditedToGallery() },
                    onShareImage = {
                        scope.launch {
                            isExporting = true
                            val result = renderFullExportBytes()
                            if (result != null) {
                                val (bmp, bytes, _) = result
                                val file = GraphicsBitmapProcessor.saveExportToCacheFile(
                                    context = context,
                                    bytes = bytes,
                                    format = editState.exportFormat
                                )
                                if (bmp !== sourceFullBitmap) bmp.recycle()
                                isExporting = false
                                if (file != null) {
                                    val shareUri = GraphicsBitmapProcessor.getFileProviderUri(context, file)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = editState.exportFormat.mimeType
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        putExtra(Intent.EXTRA_TEXT, strings.shareBrandingFooter)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.graphicsShareImage))
                                } else {
                                    Toast.makeText(context, "Failed to prepare share file.", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                isExporting = false
                            }
                        }
                    },
                    onSendToImageStudio = { saveEditedToImageStudio() },
                    onSendToVision = {
                        scope.launch {
                            isExporting = true
                            val result = renderFullExportBytes()
                            if (result != null) {
                                val (bmp, bytes, _) = result
                                val file = GraphicsBitmapProcessor.saveExportToCacheFile(
                                    context = context,
                                    bytes = bytes,
                                    format = editState.exportFormat,
                                    prefix = "vision_input"
                                )
                                val visionBmp = GraphicsBitmapProcessor.clampToMaxDimension(bmp, 1024)
                                if (bmp !== visionBmp && bmp !== sourceFullBitmap) bmp.recycle()
                                val uri = file?.let { GraphicsBitmapProcessor.getFileProviderUri(context, it) }
                                isExporting = false
                                onSendToVisionAnalyzer(uri, visionBmp)
                            } else {
                                isExporting = false
                            }
                        }
                    }
                )
            }
        }
    }

    // --- Modal Bottom Sheet: Pick Artwork from AI Image Studio ---
    if (showAiGalleryPicker) {
        ModalBottomSheet(
            onDismissRequest = { showAiGalleryPicker = false }
        ) {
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
                if (uiState.generatedImages.isEmpty()) {
                    Text(
                        text = "No generated artworks yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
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
                                            applyLoadedBitmap(decoded, img.prompt.take(28).ifBlank { "AI Artwork" })
                                        } else {
                                            Toast.makeText(context, "Could not load selected artwork.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .testTag("graphics_ai_pick_${img.id}")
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
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InteractiveGraphicsPreviewCanvas(
    bitmap: Bitmap,
    editState: GraphicsEditState,
    activeTool: GraphicsToolCategory,
    onUpdateCrop: (Float, Float, Float, Float) -> Unit,
    onCommitCrop: (Float, Float, Float, Float) -> Unit,
    onUpdateWatermarkPos: (Float, Float) -> Unit,
    onCommitWatermarkPos: (Float, Float) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val imgRatio = bitmap.width.coerceAtLeast(1).toFloat() / bitmap.height.coerceAtLeast(1).toFloat()
    val primaryColor = MaterialTheme.colorScheme.primary

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val availW = maxWidth
        val availH = 340.dp
        val fitWidth = (availH * imgRatio).coerceAtMost(availW)
        val fitHeight = (fitWidth / imgRatio).coerceIn(140.dp, availH)

        Box(
            modifier = Modifier
                .width(fitWidth)
                .height(fitHeight)
                .clip(RoundedCornerShape(12.dp))
                .onSizeChanged { boxSize = it }
        ) {
        // Checkerboard backdrop for transparent images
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

        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Edited graphic preview",
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Interactive Crop Overlay with 4 draggable corners + center pan
        if (activeTool == GraphicsToolCategory.CROP && boxSize.width > 0 && boxSize.height > 0) {
            var activeDragTarget by remember { mutableIntStateOf(0) } // 1=TL, 2=TR, 3=BL, 4=BR, 5=MOVE
            var latestL by remember(editState.cropLeft) { mutableFloatStateOf(editState.cropLeft) }
            var latestT by remember(editState.cropTop) { mutableFloatStateOf(editState.cropTop) }
            var latestR by remember(editState.cropRight) { mutableFloatStateOf(editState.cropRight) }
            var latestB by remember(editState.cropBottom) { mutableFloatStateOf(editState.cropBottom) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(editState.cropRatio, boxSize) {
                        detectDragGestures(
                            onDragStart = { start ->
                                val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                val nx = start.x / w
                                val ny = start.y / h
                                val hitRadius = 0.12f
                                activeDragTarget = when {
                                    abs(nx - latestL) < hitRadius && abs(ny - latestT) < hitRadius -> 1
                                    abs(nx - latestR) < hitRadius && abs(ny - latestT) < hitRadius -> 2
                                    abs(nx - latestL) < hitRadius && abs(ny - latestB) < hitRadius -> 3
                                    abs(nx - latestR) < hitRadius && abs(ny - latestB) < hitRadius -> 4
                                    nx in latestL..latestR && ny in latestT..latestB -> 5
                                    else -> 0
                                }
                            },
                            onDragEnd = {
                                if (activeDragTarget != 0) {
                                    onCommitCrop(latestL, latestT, latestR, latestB)
                                    activeDragTarget = 0
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val w = boxSize.width.toFloat().coerceAtLeast(1f)
                                val h = boxSize.height.toFloat().coerceAtLeast(1f)
                                val dx = dragAmount.x / w
                                val dy = dragAmount.y / h
                                val minSpan = 0.12f

                                when (activeDragTarget) {
                                    1 -> {
                                        latestL = (latestL + dx).coerceIn(0f, latestR - minSpan)
                                        latestT = (latestT + dy).coerceIn(0f, latestB - minSpan)
                                    }
                                    2 -> {
                                        latestR = (latestR + dx).coerceIn(latestL + minSpan, 1f)
                                        latestT = (latestT + dy).coerceIn(0f, latestB - minSpan)
                                    }
                                    3 -> {
                                        latestL = (latestL + dx).coerceIn(0f, latestR - minSpan)
                                        latestB = (latestB + dy).coerceIn(latestT + minSpan, 1f)
                                    }
                                    4 -> {
                                        latestR = (latestR + dx).coerceIn(latestL + minSpan, 1f)
                                        latestB = (latestB + dy).coerceIn(latestT + minSpan, 1f)
                                    }
                                    5 -> {
                                        val spanW = latestR - latestL
                                        val spanH = latestB - latestT
                                        val nl = (latestL + dx).coerceIn(0f, 1f - spanW)
                                        val nt = (latestT + dy).coerceIn(0f, 1f - spanH)
                                        latestL = nl
                                        latestT = nt
                                        latestR = nl + spanW
                                        latestB = nt + spanH
                                    }
                                }
                                onUpdateCrop(latestL, latestT, latestR, latestB)
                            }
                        )
                    }
            ) {
                val left = editState.cropLeft * size.width
                val top = editState.cropTop * size.height
                val right = editState.cropRight * size.width
                val bottom = editState.cropBottom * size.height
                val dimColor = Color.Black.copy(alpha = 0.52f)

                // Outer dimmed mask
                drawRect(dimColor, Offset.Zero, Size(size.width, top))
                drawRect(dimColor, Offset(0f, bottom), Size(size.width, size.height - bottom))
                drawRect(dimColor, Offset(0f, top), Size(left, bottom - top))
                drawRect(dimColor, Offset(right, top), Size(size.width - right, bottom - top))

                // Rule-of-thirds grid + border
                val cropW = (right - left).coerceAtLeast(1f)
                val cropH = (bottom - top).coerceAtLeast(1f)
                drawRect(
                    color = Color.White,
                    topLeft = Offset(left, top),
                    size = Size(cropW, cropH),
                    style = Stroke(width = 2.dp.toPx())
                )
                for (i in 1..2) {
                    val gx = left + cropW * (i / 3f)
                    val gy = top + cropH * (i / 3f)
                    drawLine(Color.White.copy(alpha = 0.45f), Offset(gx, top), Offset(gx, bottom), 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.45f), Offset(left, gy), Offset(right, gy), 1.dp.toPx())
                }

                // Corner handles
                val handleR = 8.dp.toPx()
                listOf(
                    Offset(left, top),
                    Offset(right, top),
                    Offset(left, bottom),
                    Offset(right, bottom)
                ).forEach { corner ->
                    drawCircle(color = primaryColor, radius = handleR, center = corner)
                    drawCircle(color = Color.White, radius = handleR, center = corner, style = Stroke(2.dp.toPx()))
                }
            }
        }

        // Interactive Drag Target for Watermark Position
        if (activeTool == GraphicsToolCategory.WATERMARK &&
            editState.watermarkText.isNotBlank() &&
            boxSize.width > 0 &&
            boxSize.height > 0
        ) {
            var wmX by remember(editState.watermarkNormX) { mutableFloatStateOf(editState.watermarkNormX) }
            var wmY by remember(editState.watermarkNormY) { mutableFloatStateOf(editState.watermarkNormY) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(boxSize) {
                        detectDragGestures(
                            onDragEnd = { onCommitWatermarkPos(wmX, wmY) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                wmX = (wmX + dragAmount.x / boxSize.width.toFloat()).coerceIn(0.05f, 0.95f)
                                wmY = (wmY + dragAmount.y / boxSize.height.toFloat()).coerceIn(0.05f, 0.95f)
                                onUpdateWatermarkPos(wmX, wmY)
                            }
                        )
                    }
            )
        }
        }
    }
}
