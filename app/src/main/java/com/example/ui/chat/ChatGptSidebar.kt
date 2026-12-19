package com.example.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import com.example.ui.theme.ThemedDropdownDefaults
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChatGptSidebar(
    uiState: ChatUiState,
    activeTab: String,
    historyPage: Int,
    onHistoryPageChange: (Int) -> Unit,
    onSelectTab: (String) -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onTogglePinSession: (String) -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onOpenInstructions: () -> Unit,
    onOpenMemories: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenTopUp: () -> Unit,
    onCancelSubscription: () -> Unit,
    onOpenThemeDialog: () -> Unit,
    onOpenLanguageDialog: () -> Unit = {},
    onOpenHelp: () -> Unit,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: () -> Unit,
    isDrawerOpen: Boolean = true
) {
    val strings = LocalAppStrings.current
    val activeLanguage = LocalAppLanguage.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var searchQuery by remember { mutableStateOf("") }
    var showMoreTools by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }
    val menuScope = rememberCoroutineScope()

    fun dismissAccountMenuThen(closeDrawer: Boolean = true, action: () -> Unit) {
        showAccountMenu = false
        menuScope.launch {
            delay(ThemedDropdownDefaults.POPUP_EXIT_SETTLE_MS)
            if (closeDrawer) {
                onCloseDrawer()
            }
            action()
        }
    }

    LaunchedEffect(isDrawerOpen) {
        if (!isDrawerOpen && showAccountMenu) {
            showAccountMenu = false
        }
    }

    DisposableEffect(Unit) {
        onDispose { showAccountMenu = false }
    }

    ModalDrawerSheet(
        modifier = Modifier
            .fillMaxHeight()
            .width(316.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerTonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // 0. Compact Prof Eddie Brand Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.prof_eddie_icon),
                            contentDescription = "Prof Eddie",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Text(
                        text = "Prof Eddie",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = (-0.25).sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            onOpenLanguageDialog()
                            onCloseDrawer()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.testTag("sidebar_language_chip")
                    ) {
                        Text(
                            text = activeLanguage.shortBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        onClick = {
                            onOpenTopUp()
                            onCloseDrawer()
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.testTag("sidebar_token_badge")
                    ) {
                        Text(
                            text = "${uiState.getFormattedTokens()} ${strings.tokensUnit}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.sp
                            ),
                            color = Color(0xFFD48200),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 1. Sticky Search + New Chat Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF262626) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ChatGptSearchIcon(
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 17.dp
                        )
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = strings.search,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { next ->
                                    searchQuery = next
                                    onSearchQueryChange(next)
                                },
                                singleLine = true,
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sidebar_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    onSearchQueryChange("")
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Compose New Chat squircle button
                Surface(
                    onClick = {
                        onNewChat()
                        onCloseDrawer()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF262626) else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("sidebar_new_chat_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ChatGptNewChatComposeIcon(
                            tint = MaterialTheme.colorScheme.onSurface,
                            size = 19.dp
                        )
                    }
                }
            }

            // 2. Scrollable Middle Section: Primary Spaces + More Tools + Paginated Chat History
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SidebarNavRow(
                    icon = { tint -> Icon(Icons.Default.Star, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                    title = strings.sidebarTextGenStudio,
                    selected = activeTab == "chat",
                    modifier = Modifier.testTag("sidebar_nav_text_generation_studio"),
                    onClick = {
                        onSelectTab("chat")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> ChatGptImageGalleryIcon(tint = tint, size = 17.dp) },
                    title = strings.sidebarImageGenStudio,
                    selected = activeTab == "image_gen",
                    modifier = Modifier.testTag("sidebar_nav_image_generation_studio"),
                    onClick = {
                        onSelectTab("image_gen")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> GraphicsEditorCropSlidersIcon(tint = tint, size = 17.dp) },
                    title = strings.graphicsStudio,
                    selected = activeTab == "graphics_studio",
                    modifier = Modifier.testTag("sidebar_nav_graphics_studio"),
                    onClick = {
                        onSelectTab("graphics_studio")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> Icon(Icons.Default.Star, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                    title = strings.aiGraphicsStudio,
                    selected = activeTab == "ai_graphics",
                    modifier = Modifier.testTag("sidebar_nav_ai_graphics_studio"),
                    onClick = {
                        onSelectTab("ai_graphics")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> Icon(Icons.Default.PlayArrow, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                    title = strings.sidebarVideoGenStudio,
                    selected = activeTab == "video_gen",
                    modifier = Modifier.testTag("sidebar_nav_video_generation_studio"),
                    onClick = {
                        onSelectTab("video_gen")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> Icon(Icons.Default.Edit, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                    title = strings.videoEditorStudio,
                    selected = activeTab == "ai_video_editor",
                    modifier = Modifier.testTag("sidebar_nav_ai_video_editor_studio"),
                    onClick = {
                        onSelectTab("ai_video_editor")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> Icon(Icons.Default.Notifications, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                    title = strings.musicStudio,
                    selected = activeTab == "music_gen",
                    onClick = {
                        onSelectTab("music_gen")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> TtsSpeakerWaveIcon(tint = tint, size = 17.dp) },
                    title = strings.ttsStudio,
                    selected = activeTab == "tts_studio",
                    modifier = Modifier.testTag("sidebar_nav_tts_studio"),
                    onClick = {
                        onSelectTab("tts_studio")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> SttMicGlyphIcon(tint = tint, size = 17.dp) },
                    title = strings.sttStudio,
                    selected = activeTab == "stt_studio",
                    modifier = Modifier.testTag("sidebar_nav_stt_studio"),
                    onClick = {
                        onSelectTab("stt_studio")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> ChatGptVoiceWaveIcon(tint = tint, size = 17.dp) },
                    title = strings.voiceAssistant,
                    selected = activeTab == "voice_ai",
                    onClick = {
                        onSelectTab("voice_ai")
                        onCloseDrawer()
                    }
                )

                SidebarNavRow(
                    icon = { tint -> Icon(Icons.Default.Build, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                    title = strings.codeStudio,
                    selected = activeTab == "ai_code",
                    onClick = {
                        onSelectTab("ai_code")
                        onCloseDrawer()
                    }
                )

                // Expandable Explore GPTs / More AI Labs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showMoreTools = !showMoreTools }
                        .defaultMinSize(minHeight = 44.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.List,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = strings.exploreAiLabs,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showMoreTools) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = strings.exploreAiLabs,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                AnimatedVisibility(visible = showMoreTools) {
                    Column(
                        modifier = Modifier.padding(start = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SidebarNavRow(
                            icon = { tint -> ChatGptCameraIcon(tint = tint, size = 17.dp) },
                            title = strings.visionAnalyzer,
                            selected = activeTab == "ai_vision"
                        ) {
                            onSelectTab("ai_vision"); onCloseDrawer()
                        }
                        SidebarNavRow(
                            icon = { tint -> ChatGptFileIcon(tint = tint, size = 17.dp) },
                            title = strings.docPdfSummary,
                            selected = activeTab == "doc_intelligence"
                        ) {
                            onSelectTab("doc_intelligence"); onCloseDrawer()
                        }
                        SidebarNavRow(
                            icon = { tint -> Icon(Icons.Default.Edit, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                            title = strings.mathScienceSolver,
                            selected = activeTab == "math_tutor"
                        ) {
                            onSelectTab("math_tutor"); onCloseDrawer()
                        }
                        SidebarNavRow(
                            icon = { tint -> ChatGptSearchIcon(tint = tint, size = 17.dp) },
                            title = strings.deepWebResearcher,
                            selected = activeTab == "web_researcher"
                        ) {
                            onSelectTab("web_researcher"); onCloseDrawer()
                        }
                        SidebarNavRow(
                            icon = { tint -> ChatGptPencilEditIcon(tint = tint, size = 17.dp) },
                            title = strings.copywriterTextGen,
                            selected = activeTab == "ai_writer"
                        ) {
                            onSelectTab("ai_writer"); onCloseDrawer()
                        }
                        SidebarNavRow(
                            icon = { tint -> Icon(Icons.Default.Share, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp)) },
                            title = strings.socialStudio,
                            selected = activeTab == "social_gen"
                        ) {
                            onSelectTab("social_gen"); onCloseDrawer()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 3. Chat History Section with Pinning, Full-Text Content Search & 10-item Pagination
                val filteredSessions = remember(uiState.sessions, searchQuery, uiState.messageSearchSnippets) {
                    val trimmed = searchQuery.trim()
                    if (trimmed.isBlank()) {
                        uiState.sessions
                    } else {
                        uiState.sessions.filter { session ->
                            session.title.contains(trimmed, ignoreCase = true) ||
                                uiState.messageSearchSnippets.containsKey(session.id)
                        }
                    }
                }

                val historyPageSize = 10
                val totalHistoryCount = filteredSessions.size
                val totalHistoryPages = ((totalHistoryCount + historyPageSize - 1) / historyPageSize).coerceAtLeast(1)
                val currentHistoryPage = historyPage.coerceIn(0, totalHistoryPages - 1)

                LaunchedEffect(totalHistoryPages) {
                    if (historyPage >= totalHistoryPages) {
                        onHistoryPageChange((totalHistoryPages - 1).coerceAtLeast(0))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchQuery.isBlank()) strings.chats else strings.searchResults,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (totalHistoryCount > 0) {
                        val startIdx = currentHistoryPage * historyPageSize + 1
                        val endIdx = ((currentHistoryPage + 1) * historyPageSize).coerceAtMost(totalHistoryCount)
                        Text(
                            text = "$startIdx–$endIdx / $totalHistoryCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                if (filteredSessions.isEmpty()) {
                    Text(
                        text = if (searchQuery.isBlank()) strings.noConversationsYet else strings.noMatchingChats,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                } else {
                    val startIndex = currentHistoryPage * historyPageSize
                    val endIndex = (startIndex + historyPageSize).coerceAtMost(totalHistoryCount)
                    val pagedSessions = filteredSessions.subList(startIndex, endIndex)

                    pagedSessions.forEach { session ->
                        val isSelected = session.id == uiState.currentSessionId && activeTab == "chat"
                        val matchedSnippet = if (searchQuery.isNotBlank()) {
                            uiState.messageSearchSnippets[session.id]
                        } else {
                            null
                        }
                        Surface(
                            onClick = {
                                onSelectTab("chat")
                                onSelectSession(session.id)
                                onCloseDrawer()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                Color.Transparent
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_session_item_${session.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 42.dp)
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected || session.isPinned) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!matchedSnippet.isNullOrBlank()) {
                                        Text(
                                            text = "${strings.messageMatchLabel}: $matchedSnippet",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onTogglePinSession(session.id) },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("pin_session_${session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = if (session.isPinned) strings.unpinChat else strings.pinChat,
                                            tint = if (session.isPinned) {
                                                Color(0xFFF59E0B)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSession(session.id) },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("delete_session_${session.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete conversation",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pagination controls (10 items per page)
                    if (totalHistoryPages > 1) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (currentHistoryPage > 0) {
                                            onHistoryPageChange(currentHistoryPage - 1)
                                        }
                                    },
                                    enabled = currentHistoryPage > 0,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("history_prev_page_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Previous Page",
                                        tint = if (currentHistoryPage > 0) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "${strings.pageLabel} ${currentHistoryPage + 1} / $totalHistoryPages",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.itemsPerPageLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        if (currentHistoryPage < totalHistoryPages - 1) {
                                            onHistoryPageChange(currentHistoryPage + 1)
                                        }
                                    },
                                    enabled = currentHistoryPage < totalHistoryPages - 1,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("history_next_page_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Next Page",
                                        tint = if (currentHistoryPage < totalHistoryPages - 1) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // 4. Sticky Bottom Utility & Account Footer (ChatGPT style)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // Quick utility pills row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QuickDrawerChip(Icons.Default.AddCircle, strings.topUp, weight = 1f) {
                    showAccountMenu = false
                    onOpenTopUp(); onCloseDrawer()
                }
                QuickDrawerChip(
                    icon = Icons.AutoMirrored.Filled.List,
                    label = strings.tokenHistory,
                    weight = 1.45f,
                    selected = activeTab == "token_history",
                    modifier = Modifier.testTag("sidebar_token_history_chip")
                ) {
                    showAccountMenu = false
                    onSelectTab("token_history"); onCloseDrawer()
                }
                QuickDrawerChip(Icons.Default.Star, strings.skin, weight = 0.85f) {
                    showAccountMenu = false
                    onOpenThemeDialog(); onCloseDrawer()
                }
                QuickDrawerChip(Icons.Default.Info, strings.memory, weight = 1f) {
                    showAccountMenu = false
                    onOpenMemories(); onCloseDrawer()
                }
                QuickDrawerChip(Icons.Default.FavoriteBorder, strings.savedTab, weight = 0.9f) {
                    showAccountMenu = false
                    onOpenBookmarks(); onCloseDrawer()
                }
            }

            // Profile & Account menu bar
            val user = uiState.currentUserProfile
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
            ) {
                Surface(
                    onClick = {
                        if (user == null) {
                            showAccountMenu = false
                            onOpenAuth()
                            onCloseDrawer()
                        } else {
                            showAccountMenu = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (user != null) {
                                Text(
                                    text = user.username.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Account",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = user?.username ?: strings.signInSignUp,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    color = if (uiState.isSubscribed) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (uiState.isSubscribed) "PRO" else "FREE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (uiState.isSubscribed) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = user?.email ?: "${strings.tapToSignIn} • ${uiState.getFormattedConsumedTokens()} ${strings.spentLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { showAccountMenu = true },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("drawer_more_options_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = showAccountMenu,
                    onDismissRequest = { showAccountMenu = false },
                    shape = ThemedDropdownDefaults.MenuShape,
                    containerColor = ThemedDropdownDefaults.containerColor(),
                    tonalElevation = 0.dp,
                    shadowElevation = ThemedDropdownDefaults.shadowElevation(),
                    border = ThemedDropdownDefaults.border()
                ) {
                    DropdownMenuItem(
                        text = { Text("${strings.languageMenuLabel}: ${activeLanguage.nativeName}") },
                        onClick = {
                            dismissAccountMenuThen { onOpenLanguageDialog() }
                        },
                        modifier = Modifier.testTag("drawer_language_menu_item")
                    )
                    DropdownMenuItem(
                        text = { Text(strings.customInstructions) },
                        onClick = {
                            dismissAccountMenuThen { onOpenInstructions() }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.topUpToken) },
                        onClick = {
                            dismissAccountMenuThen { onOpenTopUp() }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (uiState.isSubscribed) strings.managePremium else strings.subscribePremium) },
                        onClick = {
                            dismissAccountMenuThen { onOpenSubscription() }
                        }
                    )
                    if (uiState.isSubscribed) {
                        DropdownMenuItem(
                            text = { Text(strings.cancelSubscription, color = MaterialTheme.colorScheme.error) },
                            onClick = {
                                dismissAccountMenuThen { onCancelSubscription() }
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(strings.helpAndInfo) },
                        onClick = {
                            dismissAccountMenuThen { onOpenHelp() }
                        }
                    )
                    if (user != null) {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(strings.signOut, color = MaterialTheme.colorScheme.error)
                                }
                            },
                            onClick = {
                                dismissAccountMenuThen { onSignOut() }
                            }
                        )
                    } else {
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.signInSignUp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            },
                            onClick = {
                                dismissAccountMenuThen { onOpenAuth() }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    icon: @Composable (Color) -> Unit,
    title: String,
    selected: Boolean,
    badgeText: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 44.dp)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (selected) Color(0xFF0F766E) else Color.Transparent
                    )
            )
            icon(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFFFB100).copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color(0xFFFFB100).copy(alpha = 0.6f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(0xFFD48200),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.QuickDrawerChip(
    icon: ImageVector,
    label: String,
    weight: Float = 1f,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        },
        modifier = modifier
            .weight(weight)
            .defaultMinSize(minHeight = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
