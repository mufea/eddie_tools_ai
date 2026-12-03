package com.example.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.db.GeneratedImageEntity

@Composable
fun KlingO1ReferenceParametersCard(
    title: String = "Kling O1 Reference Parameters",
    combinedImages: List<GeneratedImageEntity>,
    selectedReferenceImageIds: SnapshotStateList<String>,
    onUploadReferenceImage: () -> Unit,
    onAddReferenceImageUrl: (String) -> Unit,
    klingElements: SnapshotStateList<KlingV3ComboElementInput>,
    enableSafetyChecker: Boolean,
    onEnableSafetyCheckerChange: (Boolean) -> Unit,
    onMaxAssetsReached: () -> Unit,
    maxTotalAssets: Int = 7
) {
    val totalCombinedAssets = selectedReferenceImageIds.size + klingElements.size
    val canAddMoreAssets = totalCombinedAssets < maxTotalAssets
    var customRefUrlInput by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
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
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Combined Assets Counter Banner (Elements + Reference Images <= 7)
            Surface(
                color = if (totalCombinedAssets > maxTotalAssets) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    if (totalCombinedAssets > maxTotalAssets) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Reference Images + Elements Quota",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (totalCombinedAssets > maxTotalAssets) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$totalCombinedAssets / $maxTotalAssets max",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (totalCombinedAssets > maxTotalAssets) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            // 1. Reference Images (image_urls: @Image1, @Image2, ...)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Reference Images (${selectedReferenceImageIds.size} selected · @Image1..@Image$maxTotalAssets)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Additional reference images for style/appearance. Reference in prompt as @Image1, @Image2, etc. Maximum $maxTotalAssets total with Elements.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            .size(88.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (canAddMoreAssets) 0.08f else 0.03f))
                            .border(
                                1.dp,
                                if (canAddMoreAssets) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                if (canAddMoreAssets) {
                                    onUploadReferenceImage()
                                } else {
                                    onMaxAssetsReached()
                                }
                            }
                            .testTag("kling_o1_ref_upload_image_url_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Upload Reference Image",
                                tint = if (canAddMoreAssets) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Upload\n@Image",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (canAddMoreAssets) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    combinedImages.forEach { img ->
                        val refIdx = selectedReferenceImageIds.indexOf(img.id)
                        val isRefSelected = refIdx >= 0
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(
                                    width = if (isRefSelected) 3.dp else 1.dp,
                                    color = if (isRefSelected) MaterialTheme.colorScheme.primary else Color.Gray,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    if (isRefSelected) {
                                        selectedReferenceImageIds.removeAt(refIdx)
                                    } else if (canAddMoreAssets) {
                                        selectedReferenceImageIds.add(img.id)
                                    } else {
                                        onMaxAssetsReached()
                                    }
                                }
                                .testTag("kling_o1_ref_image_item_${img.id}")
                        ) {
                            AsyncImage(
                                model = img.imageUrl,
                                contentDescription = img.prompt,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                error = painterResource(id = android.R.drawable.ic_menu_gallery)
                            )
                            if (isRefSelected) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "@Image${refIdx + 1}",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customRefUrlInput,
                        onValueChange = { customRefUrlInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("kling_o1_ref_image_url_input"),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        placeholder = { Text("Paste reference image URL...", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )
                    Button(
                        onClick = {
                            val trimmed = customRefUrlInput.trim()
                            if (trimmed.isNotEmpty()) {
                                if (canAddMoreAssets) {
                                    onAddReferenceImageUrl(trimmed)
                                    customRefUrlInput = ""
                                } else {
                                    onMaxAssetsReached()
                                }
                            }
                        },
                        enabled = customRefUrlInput.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("kling_o1_ref_add_url_button")
                    ) {
                        Text("Add")
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

            // 2. Elements (list<OmniVideoElementInput>: @Element1, @Element2, ...)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Elements (@Element1, @Element2...)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Characters/objects to include in the video. Reference in prompt as @Element1, @Element2, etc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            if (canAddMoreAssets) {
                                klingElements.add(
                                    KlingV3ComboElementInput(
                                        name = "@Element${klingElements.size + 1}",
                                        type = "image_set"
                                    )
                                )
                            } else {
                                onMaxAssetsReached()
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("kling_o1_ref_add_element_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Element", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                if (klingElements.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                                RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No elements added (optional).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                } else {
                    klingElements.forEachIndexed { index, element ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "@Element${index + 1}" + if (element.name.isNotBlank() && element.name != "@Element${index + 1}") " • ${element.name}" else "",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { klingElements.removeAt(index) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("kling_o1_ref_delete_element_$index")
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Element",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = element.frontalImage,
                                    onValueChange = { newVal ->
                                        klingElements[index] = element.copy(frontalImage = newVal)
                                    },
                                    label = { Text("Frontal Image URL (Required)", style = MaterialTheme.typography.labelSmall) },
                                    placeholder = { Text("https://example.com/frontal.jpg") },
                                    isError = element.frontalImage.isBlank(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("kling_o1_ref_element_frontal_$index"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp)
                                )

                                if (combinedImages.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        combinedImages.forEach { img ->
                                            val isSelectedFrontal = element.frontalImage == img.imageUrl
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .border(
                                                        width = if (isSelectedFrontal) 2.dp else 1.dp,
                                                        color = if (isSelectedFrontal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                                        shape = RoundedCornerShape(6.dp)
                                                    )
                                                    .clickable {
                                                        klingElements[index] = element.copy(frontalImage = img.imageUrl)
                                                    }
                                            ) {
                                                AsyncImage(
                                                    model = img.imageUrl,
                                                    contentDescription = "Use as frontal image for Element ${index + 1}",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop,
                                                    error = painterResource(id = android.R.drawable.ic_menu_gallery)
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = element.referenceImages,
                                    onValueChange = { newVal ->
                                        klingElements[index] = element.copy(referenceImages = newVal)
                                    },
                                    label = { Text("Reference Image URLs (optional, 1-3 comma-separated)", style = MaterialTheme.typography.labelSmall) },
                                    placeholder = { Text("https://example.com/side.jpg, https://example.com/back.jpg") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("kling_o1_ref_element_refs_$index"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3. Safety Checker (enable_safety_checker, default: true)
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
                        text = "Safety Checker",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Disabling safety checks requires account authorization; unauthorized requests are always checked.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enableSafetyChecker,
                    onCheckedChange = onEnableSafetyCheckerChange,
                    modifier = Modifier.testTag("kling_o1_ref_safety_checker_switch")
                )
            }
        }
    }
}
