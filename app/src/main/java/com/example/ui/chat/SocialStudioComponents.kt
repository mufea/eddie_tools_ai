package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

enum class SocialPlatformSpec(
    val key: String,
    val displayName: String,
    val shortName: String,
    val badgeCode: String,
    val accentColor: Color,
    val secondaryColor: Color,
    val aspectRatio: Float,
    val ratioBadge: String,
    val charLimit: Int?
) {
    LINKEDIN(
        key = "LinkedIn",
        displayName = "LinkedIn",
        shortName = "LinkedIn",
        badgeCode = "in",
        accentColor = Color(0xFF0A66C2),
        secondaryColor = Color(0xFF38BDF8),
        aspectRatio = 1.777f,
        ratioBadge = "1.91:1 • Landscape Card",
        charLimit = 3000
    ),
    TWITTER(
        key = "Twitter",
        displayName = "X / Twitter",
        shortName = "X",
        badgeCode = "𝕏",
        accentColor = Color(0xFF0EA5E9),
        secondaryColor = Color(0xFF6366F1),
        aspectRatio = 1.777f,
        ratioBadge = "16:9 • Feed Card",
        charLimit = 280
    ),
    INSTAGRAM(
        key = "Instagram",
        displayName = "Instagram",
        shortName = "Instagram",
        badgeCode = "IG",
        accentColor = Color(0xFFE1306C),
        secondaryColor = Color(0xFFF59E0B),
        aspectRatio = 0.8f,
        ratioBadge = "4:5 • Portrait Grid",
        charLimit = 2200
    ),
    TIKTOK(
        key = "TikTok",
        displayName = "TikTok / Reels",
        shortName = "Reels",
        badgeCode = "TT",
        accentColor = Color(0xFFFF0050),
        secondaryColor = Color(0xFF00D4C8),
        aspectRatio = 0.72f,
        ratioBadge = "9:16 • Vertical Hook",
        charLimit = 2200
    );

    companion object {
        fun fromKey(key: String): SocialPlatformSpec {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: LINKEDIN
        }
    }
}

data class SocialCampaignTemplate(
    val id: String,
    val codeIndex: String,
    val titleEn: String,
    val titleId: String,
    val categoryEn: String,
    val categoryId: String,
    val ideaEn: String,
    val ideaId: String,
    val suggestedTone: String,
    val suggestedGoal: String
)

fun defaultSocialTemplates(): List<SocialCampaignTemplate> = listOf(
    SocialCampaignTemplate(
        id = "launch",
        codeIndex = "01",
        titleEn = "Product Launch",
        titleId = "Peluncuran Produk",
        categoryEn = "Launch",
        categoryId = "Rilis Baru",
        ideaEn = "Launching a minimalist smart coffee tumbler that keeps drinks hot for 12 hours with zero plastic waste",
        ideaId = "Meluncurkan tumbler kopi pintar minimalis yang menjaga suhu panas 12 jam dan ramah lingkungan tanpa plastik sekali pakai",
        suggestedTone = "Urgent",
        suggestedGoal = "Product Launch"
    ),
    SocialCampaignTemplate(
        id = "story",
        codeIndex = "02",
        titleEn = "Founder Story",
        titleId = "Cerita Founder",
        categoryEn = "Storytelling",
        categoryId = "Cerita Brand",
        ideaEn = "What 100 failed prototypes taught our small design studio before landing our first 10,000 happy customers",
        ideaId = "Pelajaran dari 100 prototipe gagal sebelum studio desain kecil kami akhirnya meraih 10.000 pelanggan pertama",
        suggestedTone = "Storytelling",
        suggestedGoal = "Engagement"
    ),
    SocialCampaignTemplate(
        id = "edu",
        codeIndex = "03",
        titleEn = "3-Step Framework",
        titleId = "Tips Edukatif",
        categoryEn = "Value",
        categoryId = "Edukasi",
        ideaEn = "3 simple daily habits to cut screen fatigue in half while doubling deep creative focus",
        ideaId = "3 kebiasaan sederhana setiap hari untuk mengurangi kelelahan layar dan menggandakan fokus kerja kreatif",
        suggestedTone = "Professional",
        suggestedGoal = "Education"
    ),
    SocialCampaignTemplate(
        id = "promo",
        codeIndex = "04",
        titleEn = "Flash Drop / Promo",
        titleId = "Promo Kilat",
        categoryEn = "Conversion",
        categoryId = "Konversi",
        ideaEn = "48-hour weekend early-bird bundle with 30% bonus perks for creators who sign up before Sunday night",
        ideaId = "Promo spesial akhir pekan 48 jam dengan bonus ekstra 30% khusus kreator sebelum Minggu malam",
        suggestedTone = "Witty",
        suggestedGoal = "Conversion & Sales"
    ),
    SocialCampaignTemplate(
        id = "bts",
        codeIndex = "05",
        titleEn = "Behind the Scenes",
        titleId = "Di Balik Layar",
        categoryEn = "Community",
        categoryId = "Komunitas",
        ideaEn = "Inside our late-night studio workflow turning rough napkin sketches into interactive digital experiences",
        ideaId = "Mengintip proses kreatif tim kami mengubah sketsa kertas sederhana menjadi produk digital interaktif",
        suggestedTone = "Casual",
        suggestedGoal = "Awareness & Reach"
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialHeroBanner(
    isIndonesian: Boolean,
    formattedCredits: String,
    draftReadyCount: Int,
    activeProvider: String = "",
    activeModelLabel: String = ""
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val container = MaterialTheme.colorScheme.primaryContainer
    val surface = MaterialTheme.colorScheme.surface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("social_hero_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = container.copy(alpha = 0.18f)
        ),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawCircle(
                        color = primary.copy(alpha = 0.05f),
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 0.94f, size.height * 0.18f)
                    )
                    drawCircle(
                        color = secondary.copy(alpha = 0.07f),
                        radius = size.minDimension * 0.34f,
                        center = Offset(size.width * 0.88f, size.height * 0.82f),
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        val socialTitle = com.example.ui.i18n.LocalAppStrings.current.socialStudio
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(primary.copy(alpha = 0.12f))
                                .border(1.dp, primary.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = socialTitle,
                                tint = primary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = socialTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isIndonesian) {
                                    "Racik konten multi-platform & arahan visual secara serentak"
                                } else {
                                    "Draft 4-platform native copy, hooks & AI visuals in one flow"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$formattedCredits Credits",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SocialPlatformSpec.entries.forEach { spec ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = surface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(spec.accentColor)
                                )
                                Text(
                                    text = spec.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (activeModelLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primary.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                ChatProviderLogo(
                                    provider = activeProvider.ifBlank { "OpenAI" },
                                    size = 12.dp,
                                    monochromeTint = primary
                                )
                                Text(
                                    text = activeModelLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (draftReadyCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = primary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (isIndonesian) "$draftReadyCount Draft Siap" else "$draftReadyCount Drafts Ready",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SocialSynthesisLoadingCard(
    idea: String,
    isIndonesian: Boolean
) {
    var activeStage by remember { mutableIntStateOf(0) }
    val stages = remember(isIndonesian) {
        if (isIndonesian) {
            listOf(
                "Menganalisis audiens & psikologi hook...",
                "Menulis naskah native untuk LinkedIn, X, Instagram & TikTok...",
                "Menyusun arahan visual AI, hashtag & jam tayang terbaik..."
            )
        } else {
            listOf(
                "Analyzing audience & scroll-stopping hook...",
                "Crafting native copy for LinkedIn, X, Instagram & TikTok...",
                "Composing AI art direction, hashtags & peak post times..."
            )
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1300)
            activeStage = (activeStage + 1) % stages.size
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "social_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("social_loading_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIndonesian) "Menyusun Kampanye Multi-Platform" else "Synthesizing Multi-Platform Campaign",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = idea,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                stages.forEachIndexed { idx, label ->
                    val isCurrent = idx == activeStage
                    val isPassed = idx < activeStage
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isPassed -> MaterialTheme.colorScheme.primary
                                        isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPassed) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isCurrent) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialFeedPreviewCard(
    spec: SocialPlatformSpec,
    authorName: String,
    authorPhotoUrl: String?,
    draftText: String,
    bestTimeText: String,
    imageUrl: String,
    imagePrompt: String,
    isGeneratingImage: Boolean,
    isIndonesian: Boolean,
    onGenerateAiImage: () -> Unit,
    onSaveImage: () -> Unit,
    onCopyPrompt: () -> Unit
) {
    var simulatedLiked by remember(spec.key) { mutableStateOf(false) }
    var simulatedBookmarked by remember(spec.key) { mutableStateOf(false) }
    var likeCount by remember(spec.key) {
        mutableIntStateOf(
            when (spec) {
                SocialPlatformSpec.LINKEDIN -> 148
                SocialPlatformSpec.TWITTER -> 312
                SocialPlatformSpec.INSTAGRAM -> 864
                SocialPlatformSpec.TIKTOK -> 1420
            }
        )
    }

    val cleanAuthor = authorName.ifBlank { "Prof Eddie Creator" }
    val handle = "@" + cleanAuthor.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "creator" }
    val initials = cleanAuthor.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "PE" }

    val cleanDisplayText = remember(draftText) {
        draftText.replace("**", "").trim()
    }
    val hashtagColor = spec.accentColor
    val annotatedPost = remember(cleanDisplayText, hashtagColor) {
        buildAnnotatedString {
            val regex = Regex("(#\\w+|@\\w+|\\[[A-Z0-9\\s\\-/]+])")
            var lastIndex = 0
            for (match in regex.findAll(cleanDisplayText)) {
                if (match.range.first > lastIndex) {
                    append(cleanDisplayText.substring(lastIndex, match.range.first))
                }
                withStyle(
                    SpanStyle(
                        color = hashtagColor,
                        fontWeight = FontWeight.SemiBold
                    )
                ) {
                    append(match.value)
                }
                lastIndex = match.range.last + 1
            }
            if (lastIndex < cleanDisplayText.length) {
                append(cleanDisplayText.substring(lastIndex))
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("social_feed_preview_${spec.key.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, spec.accentColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Native Post Author Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!authorPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = authorPhotoUrl,
                            contentDescription = cleanAuthor,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, spec.accentColor, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(spec.accentColor, spec.secondaryColor)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = cleanAuthor,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(spec.accentColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = spec.badgeCode,
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Text(
                            text = "$handle • ${if (isIndonesian) "Baru saja" else "Just now"} • ${spec.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (bestTimeText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = bestTimeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Formatted Native Caption
            Text(
                text = annotatedPost,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Artwork Preview OR AI Art Direction Poster Card
            if (imageUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(spec.aspectRatio)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = "AI Artwork for ${spec.displayName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = spec.ratioBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                                )
                            )
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = imagePrompt,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSaveImage() },
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = if (isIndonesian) "Simpan" else "Save",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            } else {
                // Sleek AI Visual Concept Blueprint Card with 1-tap Real AI Image Render
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    spec.accentColor.copy(alpha = 0.16f),
                                    spec.secondaryColor.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .border(
                            1.dp,
                            spec.accentColor.copy(alpha = 0.30f),
                            RoundedCornerShape(14.dp)
                        )
                        .drawBehind {
                            drawCircle(
                                color = spec.accentColor.copy(alpha = 0.12f),
                                radius = size.minDimension * 0.45f,
                                center = Offset(size.width * 0.88f, size.height * 0.2f)
                            )
                            drawCircle(
                                color = spec.secondaryColor.copy(alpha = 0.12f),
                                radius = size.minDimension * 0.28f,
                                center = Offset(size.width * 0.12f, size.height * 0.85f),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = spec.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isIndonesian) "Konsep Visual AI" else "AI Visual Art Direction",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = spec.ratioBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = spec.accentColor,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = imagePrompt.ifBlank {
                                if (isIndonesian) "Arahan visual editorial siap dibuat dengan AI" else "Editorial artwork prompt ready for instant AI generation"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onGenerateAiImage,
                                enabled = !isGeneratingImage,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("social_generate_visual_${spec.key.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = spec.accentColor,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                if (isGeneratingImage) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isIndonesian) "Merender..." else "Rendering...",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isIndonesian) "Buat Visual AI (0.75 Credit)" else "Generate AI Visual (0.75 Credit)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onCopyPrompt,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (isIndonesian) "Salin Prompt" else "Prompt",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Interactive Simulated Engagement Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val activeTint by animateColorAsState(
                    targetValue = if (simulatedLiked) spec.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "like_tint"
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            simulatedLiked = !simulatedLiked
                            likeCount += if (simulatedLiked) 1 else -1
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (simulatedLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Like preview",
                        tint = activeTint,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "$likeCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = activeTint
                    )
                }

                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isIndonesian) "Pratinjau Feed" else "Live Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { simulatedBookmarked = !simulatedBookmarked },
                    color = if (simulatedBookmarked) spec.accentColor.copy(alpha = 0.14f) else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (simulatedBookmarked) Icons.Default.Check else Icons.Default.Add,
                            contentDescription = "Save bookmark preview",
                            tint = if (simulatedBookmarked) spec.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (simulatedBookmarked) (if (isIndonesian) "Tersimpan" else "Saved") else (if (isIndonesian) "Simpan" else "Save"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (simulatedBookmarked) spec.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
