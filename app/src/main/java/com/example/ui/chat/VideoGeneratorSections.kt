package com.example.ui.chat

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.db.GeneratedImageEntity
import com.example.data.db.GeneratedVideoEntity
import com.example.ui.theme.ThemedDropdownDefaults

@Composable
fun VideoReferenceImagePickerCard(
    selectedVideoProvider: String,
    selectedVideoModel: String,
    selectedAspectRatio: String,
    isKlingO1: Boolean,
    isKlingV4: Boolean,
    isKlingV4Flash: Boolean,
    combinedImages: List<GeneratedImageEntity>,
    selectedImageId: String,
    onSelectImageId: (String) -> Unit,
    selectedReferenceImageIds: SnapshotStateList<String>,
    onUploadClick: () -> Unit
) {
    val context = LocalContext.current
    val mLowerSel = selectedVideoModel.lowercase().trim()
    val isHappyHorse11RefSelection = selectedVideoProvider == "Alibaba" &&
        mLowerSel.contains("happy-horse/v1.1/reference-to-video")
    val isHappyHorse0RefSelection = selectedVideoProvider == "Alibaba" &&
        mLowerSel.contains("happy-horse/reference-to-video")
    val isHappyHorseRefSelection = isHappyHorse11RefSelection || isHappyHorse0RefSelection

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = "Image Selector",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = when {
                        isHappyHorseRefSelection -> "Select Reference Images (${selectedReferenceImageIds.size}/9):"
                        mLowerSel.contains("ai-avatar") -> "Select Avatar Image (image_url):"
                        mLowerSel == "minimax/h3/image-to-video" || mLowerSel == "minimax/h3/image-to-video/lora" -> "Select First Frame Image (Optional · image_url):"
                        mLowerSel.contains("seedance-2.5/flash/image-to-video") || mLowerSel.contains("seedance-2.5/us/image-to-video") || mLowerSel.contains("seedance-2.0/fast/image-to-video") || mLowerSel.contains("seedance-2.0/us/image-to-video") -> "Select Starting Frame Image (image_url):"
                        mLowerSel.contains("luma/agent/ray/v3.2/image-to-video") -> "Select First Frame Image (image_url):"
                        isKlingO1 -> "Select Start Image (First Frame · @Image1):"
                        isKlingV4 || isKlingV4Flash -> "Select Start Image (First Frame):"
                        else -> "Select Reference Image:"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = when {
                    mLowerSel.contains("ai-avatar") ->
                        "The image to use as your avatar. Accepts: JPEG, JPG, PNG, WEBP."
                    mLowerSel == "minimax/h3/image-to-video" || mLowerSel == "minimax/h3/image-to-video/lora" ->
                        "Optional first frame image (tap selected image again to clear). Output canvas follows it, or End Image if omitted, or 16:9 T2V if both are omitted."
                    mLowerSel.contains("luma/agent/ray/v3.2/image-to-video") ->
                        "URL of the image used as the first frame of the video. Mutually exclusive with Multi-Keyframe mode."
                    mLowerSel.contains("seedance-2.5/flash/image-to-video") || mLowerSel.contains("seedance-2.5/us/image-to-video") || mLowerSel.contains("seedance-2.0/fast/image-to-video") || mLowerSel.contains("seedance-2.0/us/image-to-video") ->
                        "The starting frame image to animate. Supported formats: JPEG, PNG, WebP, BMP, TIFF, GIF, HEIC, HEIF. Max 30 MB."
                    isKlingO1 ->
                        "Accepts: JPEG, JPG, PNG, WEBP up to 50MB, min 300×300px, ratio 0.40–2.50"
                    isKlingV4Flash ->
                        "Accepts: JPEG, JPG, PNG, WEBP up to 30MB, min 300×300px, ratio 0.40–2.50 (start frame only; no end frame)"
                    isKlingV4 ->
                        "Accepts: JPEG, JPG, PNG, WEBP up to 30MB, min 300×300px, ratio 0.40–2.50"
                    isHappyHorse11RefSelection ->
                        "Select 1–9 images for character1..character9. Accepts: JPEG, JPG, PNG, WEBP (min 400px shortest side) up to 20MB each."
                    isHappyHorse0RefSelection ->
                        "Select 1–9 images for character1..character9. Accepts: JPEG, JPG, PNG, WEBP (min 400px shortest side) up to 10MB each."
                    selectedVideoProvider == "Alibaba" && mLowerSel.contains("happy-horse/v1.1/image-to-video") ->
                        "Accepts: JPEG, JPG, PNG, BMP, WEBP (min 300px, ratio 1:2.5–2.5:1) up to 20MB"
                    selectedVideoProvider == "Alibaba" && mLowerSel.contains("happy-horse") ->
                        "Accepts: JPEG, JPG, PNG, BMP, WEBP (min 300px, ratio 1:2.5–2.5:1) up to 10MB"
                    selectedVideoProvider == "Kling" || selectedVideoProvider == "Bytedance" || selectedVideoProvider == "PixVerse" || selectedVideoProvider == "Xai" || selectedVideoProvider == "Alibaba" ->
                        "Accepts: .jpg/.png up to 10MB"
                    else -> "Accepts: .jpg/.png up to 10MB matching chosen aspect ratio ($selectedAspectRatio)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onUploadClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Upload Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Upload\nImage",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                combinedImages.forEach { img ->
                    val refIdx = if (isHappyHorseRefSelection) selectedReferenceImageIds.indexOf(img.id) else -1
                    val isImgSelected = if (isHappyHorseRefSelection) refIdx >= 0 else (selectedImageId == img.id)
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (isImgSelected) 3.dp else 1.dp,
                                color = if (isImgSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                if (isHappyHorseRefSelection) {
                                    if (refIdx >= 0) {
                                        selectedReferenceImageIds.removeAt(refIdx)
                                    } else if (selectedReferenceImageIds.size < 9) {
                                        selectedReferenceImageIds.add(img.id)
                                    } else {
                                        Toast.makeText(context, "Maximum 9 reference images allowed.", Toast.LENGTH_SHORT).show()
                                    }
                                } else if (mLowerSel == "minimax/h3/image-to-video" || mLowerSel == "minimax/h3/image-to-video/lora") {
                                    onSelectImageId(if (selectedImageId == img.id) "" else img.id)
                                } else {
                                    onSelectImageId(img.id)
                                }
                            }
                    ) {
                        AsyncImage(
                            model = img.imageUrl,
                            contentDescription = img.prompt,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            error = painterResource(id = android.R.drawable.ic_menu_gallery)
                        )
                        if (isImgSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isHappyHorseRefSelection) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "character${refIdx + 1}",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (combinedImages.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No generated images available yet. You can click the '+ Upload Image' card above to use a custom image, or generate one in the 'Eddie Image Studio' tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun VideoSora2ParametersCard(
    isOpenAiSora2Pro: Boolean,
    soraModelSnapshot: String,
    soraCharacterIds: String,
    soraDeleteVideo: Boolean,
    soraDetectAndBlockIp: Boolean,
    onUpdateSoraSettings: (deleteVideo: Boolean, modelSnapshot: String, detectAndBlockIp: Boolean, characterIds: String) -> Unit
) {
    Spacer(modifier = Modifier.height(16.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isOpenAiSora2Pro) "OpenAI Sora 2 Pro Advanced Parameters" else "OpenAI Sora 2 Advanced Parameters",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!isOpenAiSora2Pro) {
                Text(
                    text = "Model Snapshot",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val snapshots = listOf("sora-2", "sora-2-2025-12-08", "sora-2-2025-10-06")
                    snapshots.forEach { snapshot ->
                        val isSel = soraModelSnapshot == snapshot
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onUpdateSoraSettings(
                                        soraDeleteVideo,
                                        snapshot,
                                        soraDetectAndBlockIp,
                                        soraCharacterIds
                                    )
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        ) {
                            Text(
                                text = snapshot,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
            }

            Text(
                text = "Character IDs",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "Enter up to two character IDs (comma separated) to persist style identity across frames. Refer to them by name in your prompt.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                modifier = Modifier.padding(bottom = 6.dp)
            )
            OutlinedTextField(
                value = soraCharacterIds,
                onValueChange = { ids ->
                    onUpdateSoraSettings(
                        soraDeleteVideo,
                        soraModelSnapshot,
                        soraDetectAndBlockIp,
                        ids
                    )
                },
                placeholder = { Text("e.g. char_123, char_456") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                textStyle = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = soraDeleteVideo,
                            onCheckedChange = { isChecked ->
                                onUpdateSoraSettings(
                                    isChecked,
                                    soraModelSnapshot,
                                    soraDetectAndBlockIp,
                                    soraCharacterIds
                                )
                            }
                        )
                        Text(
                            text = "Delete Video",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        text = "Deletes from storage after generation for maximum privacy.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 32.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = soraDetectAndBlockIp,
                            onCheckedChange = { isChecked ->
                                onUpdateSoraSettings(
                                    soraDeleteVideo,
                                    soraModelSnapshot,
                                    isChecked,
                                    soraCharacterIds
                                )
                            }
                        )
                        Text(
                            text = "IP Protection",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        text = "Detects and blocks known intellectual property references.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(start = 32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VideoAudioOptionSelector(
    selectedVideoProvider: String,
    selectedVideoModel: String,
    isBytedance: Boolean,
    isAlibabaVideo: Boolean,
    selectedAudioOption: String,
    onSelectAudioOption: (String) -> Unit
) {
    Column {
        Text(
            text = "Generate Audio",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        if (isBytedance) {
            Text(
                text = "Whether to generate synchronized audio for the video, including sound effects, ambient sounds, and lip-synced speech. The cost of video generation is the same regardless of whether audio is generated or not.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else if (selectedVideoProvider == "PixVerse") {
            Text(
                text = "Generate immersive sound effects, background soundtracks, or atmospheric audio synchronized directly with your video flow.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else if (isAlibabaVideo && selectedVideoModel.lowercase().trim().contains("wan-3.0")) {
            Text(
                text = "Include generated audio synchronized with your video.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(4.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val audioOptions = listOf("On", "Off")
            audioOptions.forEach { opt ->
                val isSelected = selectedAudioOption == opt
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectAudioOption(opt) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (opt == "On") "On" else "Off",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (opt == "On") "Dynamic soundtrack" else "Mute / Video only",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoShotTypeSelector(
    selectedShotType: String,
    onSelectShotType: (String) -> Unit
) {
    Spacer(modifier = Modifier.height(16.dp))
    Column {
        Text(
            text = "Shot Type",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val shotOptions = listOf("customize", "intelligent")
            shotOptions.forEach { opt ->
                val isSelected = selectedShotType == opt
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectShotType(opt) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (opt == "customize") "Customize" else "Intelligent",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (opt == "customize") "Manual structure" else "Auto structure",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoBytedanceParametersCard(
    isSeedance25Flash: Boolean = false,
    isSeedance25Us: Boolean = false,
    isSeedance20Fast: Boolean = false,
    isSeedance20Us: Boolean = false,
    showEndImageUrl: Boolean = false,
    endImageUrl: String = "",
    onEndImageUrlChange: (String) -> Unit = {},
    onUploadEndImage: () -> Unit = {},
    selectedBitrateMode: String,
    onSelectBitrateMode: (String) -> Unit,
    draftMode: Boolean = false,
    onDraftModeChange: (Boolean) -> Unit = {},
    selectedCodec: String = "auto",
    onSelectCodec: (String) -> Unit = {},
    selectedOutputFormat: String = "mp4",
    onSelectOutputFormat: (String) -> Unit = {},
    returnLastFrame: Boolean = false,
    onReturnLastFrameChange: (Boolean) -> Unit = {},
    endUserIdText: String,
    onEndUserIdChange: (String) -> Unit
) {
    val isSeedance25 = isSeedance25Flash || isSeedance25Us
    val showCodecAndLastFrame = isSeedance25 || isSeedance20Fast || isSeedance20Us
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
                contentDescription = "Bytedance Parameters",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = when {
                    isSeedance25Us -> "ByteDance Seedance 2.5 US Parameters"
                    isSeedance25Flash -> "ByteDance Seedance 2.5 Flash Parameters"
                    isSeedance20Us -> "ByteDance Seedance 2.0 US Parameters"
                    isSeedance20Fast -> "ByteDance Seedance 2.0 Fast Parameters"
                    else -> "ByteDance Seedance 2.0 Parameters"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (showEndImageUrl) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ending Frame Image (end_image_url · Optional)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "When provided, the generated video will transition from the starting image to this ending image. Supported formats: JPEG, PNG, WebP, BMP, TIFF, GIF, HEIC, HEIF. Max 30 MB.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = endImageUrl,
                        onValueChange = onEndImageUrlChange,
                        modifier = Modifier.weight(1f),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        placeholder = { Text("https://example.com/end-frame.png", style = MaterialTheme.typography.bodyMedium) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )
                    OutlinedButton(
                        onClick = onUploadEndImage,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Upload End Frame Image",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Upload")
                    }
                }
            }
        }

        if (isSeedance25Us) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDraftModeChange(!draftMode) },
                shape = RoundedCornerShape(12.dp),
                color = if (draftMode) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(
                    width = if (draftMode) 1.5.dp else 1.dp,
                    color = if (draftMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Draft Preview Mode (480p)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Generate a draft preview at 480p, overriding resolution. Returns a draft_id for completing the draft at 1080p or 4k within 14 days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = draftMode,
                        onCheckedChange = onDraftModeChange
                    )
                }
            }
        }

        Column {
            Text(
                text = "Bitrate Mode",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                text = "Output bitrate mode. 'high' requests a higher-quality, larger-file encode from the model; 'standard' uses the default bitrate.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val bitrates = listOf("standard", "high")
                bitrates.forEach { mode ->
                    val isSelected = selectedBitrateMode == mode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectBitrateMode(mode) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        )
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (showCodecAndLastFrame) {
            Column {
                Text(
                    text = "Codec",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Text(
                    text = "'auto' uses the default video codec; US backend output is kept unchanged. 'H264' and 'H265' select H.264 and H.265 respectively.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val codecs = listOf("auto", "H264", "H265")
                    codecs.forEach { codec ->
                        val isSelected = selectedCodec == codec
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectCodec(codec) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                            )
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (codec == "auto") "Auto" else codec,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (isSeedance25) {
                Column {
                    Text(
                        text = "Output Format",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        text = "'mp4' is broadly compatible with browsers, mobile devices and media players. 'mov' targets professional post-production such as color grading, keying and compositing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val formats = listOf("mp4", "mov")
                        formats.forEach { fmt ->
                            val isSelected = selectedOutputFormat == fmt
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectOutputFormat(fmt) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = fmt.uppercase(),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onReturnLastFrameChange(!returnLastFrame) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Return Last Frame",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "If enabled, also return the last frame of the generated video as an image.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = returnLastFrame,
                        onCheckedChange = onReturnLastFrameChange
                    )
                }
            }
        }

        Column {
            Text(
                text = "End User ID",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                text = "The unique user ID of the end user.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            OutlinedTextField(
                value = endUserIdText,
                onValueChange = onEndUserIdChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodyMedium,
                placeholder = { Text("e.g., aistudio-user-default", style = MaterialTheme.typography.bodyMedium) },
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

@Composable
fun VideoCollectionSection(
    generatedVideos: List<GeneratedVideoEntity>,
    onSelectVideoForPlay: (GeneratedVideoEntity) -> Unit,
    onEditVideo: (GeneratedVideoEntity) -> Unit,
    onDeleteVideo: (String) -> Unit
) {
    val context = LocalContext.current
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), modifier = Modifier.padding(vertical = 8.dp))

    val videosPerPage = 4
    var videoCurrentPage by remember { mutableStateOf(1) }
    val totalVideoPages = maxOf(1, (generatedVideos.size + videosPerPage - 1) / videosPerPage)

    LaunchedEffect(generatedVideos.size) {
        if (videoCurrentPage > totalVideoPages) {
            videoCurrentPage = totalVideoPages
        }
    }

    val paginatedVideos = remember(generatedVideos, videoCurrentPage) {
        val startIndex = (videoCurrentPage - 1) * videosPerPage
        val endIndex = minOf(startIndex + videosPerPage, generatedVideos.size)
        if (startIndex < generatedVideos.size && startIndex >= 0) {
            generatedVideos.subList(startIndex, endIndex)
        } else {
            emptyList()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Your AI Video Collection",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (generatedVideos.isNotEmpty()) {
                val startNum = (videoCurrentPage - 1) * videosPerPage + 1
                val endNum = minOf(videoCurrentPage * videosPerPage, generatedVideos.size)
                Text(
                    text = "Showing $startNum–$endNum of ${generatedVideos.size} videos • Page $videoCurrentPage of $totalVideoPages",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (generatedVideos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                    shape = RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No videos rendered yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Modify your descriptive words above to render your first video!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp).padding(top = 4.dp)
                )
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            paginatedVideos.forEach { video ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectVideoForPlay(video) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val modelDisplayName = if (video.model.isNotBlank()) {
                                val m = video.model.lowercase()
                                when {
                                    m.contains("grok-imagine-video") -> "Grok"
                                    m.contains("pixverse/v6/text-to-video") || m.contains("pixverse/v6/image-to-video") -> "Pixverse v6"
                                    m.contains("pixverse/v5.6/text-to-video") || m.contains("pixverse/v5.6/image-to-video") -> "Pixverse v5.6"
                                    m.contains("pixverse/v5.5/text-to-video") -> "Pixverse v5.5"
                                    m.contains("pixverse/c1/image-to-video") -> "Pixverse C1"
                                    m.contains("pixverse") -> "Pixverse"
                                    else -> video.model
                                }
                            } else "Video"

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Play Video",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = video.prompt,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = modelDisplayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val artDisplayName = if (video.style.isNotBlank()) video.style else "Cinematic Style"
                                Text(
                                    text = "$artDisplayName (${video.aspectRatio} • ${video.resolution})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                DownloadIconButton(
                                    onClick = {
                                        Toast.makeText(context, "Downloading video...", Toast.LENGTH_SHORT).show()
                                        downloadAndroidVideo(context, video.videoUrl, video.id) { path ->
                                            if (path != null) {
                                                if (path.contains("System background download started")) {
                                                    Toast.makeText(context, "Background download started! Check notifications", Toast.LENGTH_LONG).show()
                                                } else {
                                                    Toast.makeText(context, "Saved video to $path", Toast.LENGTH_LONG).show()
                                                }
                                            } else {
                                                Toast.makeText(context, "Failed to download video", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    size = 28.dp,
                                    modifier = Modifier.testTag("video_download_button_${video.id}")
                                )
                                IconButton(
                                    onClick = { onEditVideo(video) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Video",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteVideo(video.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (totalVideoPages > 1) {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (videoCurrentPage > 1) videoCurrentPage-- },
                        enabled = videoCurrentPage > 1,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous Page",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Prev", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                    }

                    var videoPageDropdownExpanded by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            onClick = { videoPageDropdownExpanded = true },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .testTag("video_page_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Page $videoCurrentPage / $totalVideoPages",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "Select Video Page",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = videoPageDropdownExpanded,
                            onDismissRequest = { videoPageDropdownExpanded = false },
                            shape = ThemedDropdownDefaults.MenuShape,
                            containerColor = ThemedDropdownDefaults.containerColor(),
                            tonalElevation = 0.dp,
                            shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                            border = ThemedDropdownDefaults.border()
                        ) {
                            (1..totalVideoPages).forEach { p ->
                                val isCurrent = p == videoCurrentPage
                                DropdownMenuItem(
                                    modifier = ThemedDropdownDefaults.itemModifier(isCurrent),
                                    colors = ThemedDropdownDefaults.itemColors(isCurrent),
                                    text = {
                                        Text(
                                            text = "Page $p of $totalVideoPages",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        videoCurrentPage = p
                                        videoPageDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { if (videoCurrentPage < totalVideoPages) videoCurrentPage++ },
                        enabled = videoCurrentPage < totalVideoPages,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Next", style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Next Page",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPromptInputCard(
    prompt: String,
    onPromptChange: (String) -> Unit,
    shuffledQuickPrompts: List<String>,
    useStoryboard: Boolean,
    onUseStoryboardChange: (Boolean) -> Unit,
    storyboardShots: SnapshotStateList<Pair<MutableState<String>, MutableState<String>>>,
    isKlingV3Standard: Boolean,
    isKlingV3Pro: Boolean,
    isKlingV3TurboPro: Boolean,
    isKlingV3TurboStandard: Boolean,
    isKlingO3_4k: Boolean,
    isKlingO3Standard: Boolean,
    isKlingO3Pro: Boolean,
    isKlingO3Reference: Boolean,
    isKlingV3_4k: Boolean,
    isKlingV4: Boolean,
    isKlingV4T2V: Boolean,
    isKlingV4Flash: Boolean,
    isKlingV4FlashT2V: Boolean,
    isKlingO1: Boolean,
    isKlingO1Reference: Boolean,
    isKlingAvatarV2: Boolean
) {
    val supportsStoryboard = isKlingV3Standard || isKlingV3Pro || isKlingV3TurboPro ||
        isKlingV3TurboStandard || isKlingO3_4k || isKlingO3Standard || isKlingO3Pro ||
        isKlingO3Reference || isKlingV3_4k || isKlingV4

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Describe Your Video Storyline",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            if (supportsStoryboard) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !useStoryboard,
                        onClick = { onUseStoryboardChange(false) },
                        label = { Text("Single Prompt") }
                    )
                    FilterChip(
                        selected = useStoryboard,
                        onClick = { onUseStoryboardChange(true) },
                        label = { Text("Multi-shot Storyboard") }
                    )
                }
            }

            if (supportsStoryboard && useStoryboard) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val totalDuration = storyboardShots.sumOf { it.second.value.toIntOrNull() ?: 5 }
                    val maxStoryboardDuration = if (isKlingV4) 30 else 15
                    val durationOutOfRange = if (isKlingV4) (totalDuration < 3 || totalDuration > 30) else totalDuration > 15

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Storyboard Duration: ${totalDuration}s / ${maxStoryboardDuration}s",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (durationOutOfRange) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${storyboardShots.size} / 6 Shots",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (durationOutOfRange) {
                        Text(
                            text = if (isKlingV4) {
                                "Total duration of storyboard shots must be between 3 and 30 seconds."
                            } else {
                                "Total duration of all storyboard shots must not exceed 15 seconds."
                            },
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    storyboardShots.forEachIndexed { index, shot ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Shot #${index + 1}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (storyboardShots.size > 1) {
                                        IconButton(
                                            onClick = { storyboardShots.removeAt(index) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove Shot",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                OutlinedTextField(
                                    value = shot.first.value,
                                    onValueChange = { shot.first.value = it },
                                    placeholder = { Text("Prompt for shot #${index + 1}...") },
                                    modifier = Modifier.fillMaxWidth().height(70.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    textStyle = MaterialTheme.typography.bodyMedium
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Duration: ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))

                                    val durationOptions = if (isKlingV4) {
                                        (1..30).map { it.toString() }
                                    } else {
                                        listOf("3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15")
                                    }
                                    var expandedDurationDropdown by remember { mutableStateOf(false) }

                                    Box {
                                        OutlinedButton(
                                            onClick = { expandedDurationDropdown = true },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text("${shot.second.value} seconds", style = MaterialTheme.typography.bodySmall)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = expandedDurationDropdown,
                                            onDismissRequest = { expandedDurationDropdown = false },
                                            shape = ThemedDropdownDefaults.MenuShape,
                                            containerColor = ThemedDropdownDefaults.containerColor(),
                                            tonalElevation = 0.dp,
                                            shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                                            border = ThemedDropdownDefaults.border()
                                        ) {
                                            durationOptions.forEach { sOpt ->
                                                val isSel = shot.second.value == sOpt
                                                DropdownMenuItem(
                                                    modifier = ThemedDropdownDefaults.itemModifier(isSel),
                                                    colors = ThemedDropdownDefaults.itemColors(isSel),
                                                    text = { Text("$sOpt seconds") },
                                                    onClick = {
                                                        expandedDurationDropdown = false
                                                        shot.second.value = sOpt
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (storyboardShots.size < 6) {
                        OutlinedButton(
                            onClick = {
                                storyboardShots.add(mutableStateOf("") to mutableStateOf("5"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "Add Shot")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Storyboard Shot")
                        }
                    }
                }
            } else {
                if (isKlingO1) {
                    Text(
                        text = "Use @Image1 to reference the start frame, @Image2 to reference the end frame.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else if (isKlingO1Reference) {
                    Text(
                        text = "Take @Element1, @Element2 to reference elements and @Image1, @Image2 to reference images in order.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else if (isKlingO3Reference) {
                    Text(
                        text = "Reference style images as @Image1, @Image2 and elements as @Element1, @Element2. Either Prompt or Multi-shot Storyboard is required (not both).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                } else if (isKlingAvatarV2) {
                    Text(
                        text = "Prompt for video generation (default value: \".\").",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = onPromptChange,
                    placeholder = {
                        Text(
                            when {
                                isKlingO1 -> "Example: Smoothly transition from @Image1 to @Image2 as the camera orbits..."
                                isKlingO1Reference -> "Example: @Element1 walking beside @Element2 in the visual style of @Image1..."
                                isKlingO3Reference -> "Example: @Element1 walking along a sunlit boardwalk in the style of @Image1..."
                                isKlingAvatarV2 -> "Default: . (Describe expressions, gestures, or camera movement...)"
                                isKlingV4FlashT2V -> "Describe the video scene, motion, and camera movement..."
                                isKlingV4Flash -> "Optional: Describe the shot..."
                                isKlingV4T2V -> "Describe the video scene, motion, and camera movement..."
                                isKlingV4 -> "Optional: Describe the motion, or leave empty to animate frames automatically..."
                                else -> "Example: Drone camera slowly gliding over tropical beach waves during a golden sunset at dusk..."
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            var videoQuickPromptExpanded by remember { mutableStateOf(false) }
            val matchedVideoQuickPrompt = shuffledQuickPrompts.firstOrNull { it == prompt }
            ExposedDropdownMenuBox(
                expanded = videoQuickPromptExpanded,
                onExpandedChange = { videoQuickPromptExpanded = !videoQuickPromptExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = matchedVideoQuickPrompt ?: "Choose a quick inspiration prompt...",
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    label = { Text("Quick Inspiration") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = videoQuickPromptExpanded)
                    },
                    colors = ThemedDropdownDefaults.outlinedTextFieldColors(),
                    shape = ThemedDropdownDefaults.AnchorShape,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        .testTag("video_quick_inspiration_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = videoQuickPromptExpanded,
                    onDismissRequest = { videoQuickPromptExpanded = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    shuffledQuickPrompts.forEach { text ->
                        val isSelected = prompt == text
                        DropdownMenuItem(
                            modifier = ThemedDropdownDefaults.itemModifier(isSelected),
                            colors = ThemedDropdownDefaults.itemColors(isSelected),
                            text = {
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            onClick = {
                                onPromptChange(text)
                                videoQuickPromptExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

