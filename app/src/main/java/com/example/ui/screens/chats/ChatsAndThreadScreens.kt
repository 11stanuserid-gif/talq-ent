package com.example.ui.screens.chats

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.UiState
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forward
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalUriHandler
import com.example.data.remote.BackendAppVersion
import com.example.ui.components.AppUpdateBanner
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.ChatAiToolsDialog
import com.example.ui.components.isUpdateAvailable
import com.example.ui.components.launchAppUpdate
import com.example.ui.components.rememberInstalledAppVersion
import com.example.ui.components.DisappearingTimerDialog
import com.example.ui.components.ForwardPickerDialog
import com.example.ui.components.LinkPreviewCard
import com.example.util.extractFirstLinkPreview
import com.example.util.formatRemainingTimer
import com.example.util.formatRichMessageText
import com.example.ui.components.ChatListSkeleton
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRowItem
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.MascotMood
import com.example.ui.components.MentionSuggestionsCard
import com.example.ui.components.MessageContextMenuDialog
import com.example.ui.components.PhotoLightboxDialog
import com.example.ui.components.PinnedMessageStrip
import com.example.ui.components.ResponsiveGlassContainer
import com.example.ui.components.SwipeToReplyContainer
import com.example.ui.components.SwipeableConversationRow
import com.example.ui.components.TalqentAnimatedMascot
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.TalqentFilterChip
import com.example.ui.components.VoiceRecorderBar
import com.example.ui.components.liquidTouch
import com.example.ui.components.rememberDebouncedText
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import com.example.util.WebpPhotoHelper
import com.example.util.rememberAsyncWebpImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Screen 15: Talqent — Chats (Glass) — exact layout parity */
@Composable
fun ChatsScreen(
    conversationsState: UiState<List<Conversation>>,
    activeFilter: String,
    onFilterChange: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenAi: () -> Unit,
    onNavigate: (String) -> Unit,
    onTogglePin: (String, Boolean) -> Unit = { _, _ -> },
    onToggleMute: (String, Boolean) -> Unit = { _, _ -> },
    onArchive: (String) -> Unit = {},
    onToggleRead: (String, Boolean) -> Unit = { _, _ -> },
    backendVersion: BackendAppVersion? = null,
    checkingUpdate: Boolean = false,
    onCheckUpdate: () -> Unit = {}
) {
    val g = LocalTalqentGlass.current
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var bannerDismissedForCode by remember { mutableIntStateOf(-1) }
    val installedVersion = rememberInstalledAppVersion()
    val hasUpdate = isUpdateAvailable(installedVersion, backendVersion)
    val showBanner = hasUpdate && backendVersion != null && bannerDismissedForCode != backendVersion.code

    if (showUpdateDialog) {
        AppUpdateDialog(
            installed = installedVersion,
            remote = backendVersion,
            checking = checkingUpdate,
            onCheckAgain = onCheckUpdate,
            onUpdateNow = { remote -> launchAppUpdate(context, remote) },
            onDismiss = { showUpdateDialog = false }
        )
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Glass Header + Search + Filters (bottom hairline only — exact HTML)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Talqent",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (backendVersion == null && !checkingUpdate) {
                                        onCheckUpdate()
                                    }
                                    showUpdateDialog = true
                                },
                                modifier = Modifier.testTag("header_update_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.SystemUpdate,
                                        contentDescription = if (hasUpdate) "App update available" else "Check for app updates",
                                        tint = if (hasUpdate) g.brand else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    if (hasUpdate) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(g.brand)
                                                .border(1.dp, g.glassHeader, CircleShape)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onNavigate(TalqentRoutes.SEARCH) },
                                modifier = Modifier.testTag("header_search_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Search chats",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("header_more_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "More options",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Talqent AI") },
                                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = g.brand) },
                                        onClick = {
                                            menuExpanded = false
                                            onOpenAi()
                                        }
                                    )
                                    listOf(
                                        Triple("Status", Icons.Rounded.Circle, TalqentRoutes.STATUS),
                                        Triple("New Group", Icons.Rounded.GroupAdd, TalqentRoutes.NEW_GROUP),
                                        Triple("Broadcast Lists", Icons.Rounded.Campaign, TalqentRoutes.BROADCAST_LISTS),
                                        Triple("Discover Channels", Icons.Rounded.Explore, TalqentRoutes.DISCOVER_CHANNELS),
                                        Triple("Archived Chats", Icons.Rounded.Archive, TalqentRoutes.ARCHIVED_CHATS),
                                        Triple("Hidden Chats", Icons.Rounded.VisibilityOff, TalqentRoutes.HIDDEN_CHATS),
                                        Triple("Drafts", Icons.Rounded.Drafts, TalqentRoutes.DRAFTS),
                                        Triple("Scheduled", Icons.Rounded.ScheduleSend, TalqentRoutes.SCHEDULED_MESSAGES),
                                        Triple("Starred Messages", Icons.Rounded.Star, TalqentRoutes.STARRED_MESSAGES),
                                        Triple("Connect Nearby", Icons.Rounded.Radar, TalqentRoutes.CONNECT_NEARBY),
                                        Triple("Tools", Icons.Rounded.Widgets, TalqentRoutes.TOOLS),
                                        Triple("Settings", Icons.Rounded.Settings, TalqentRoutes.SETTINGS)
                                    ).forEach { (label, icon, route) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            leadingIcon = { Icon(icon, contentDescription = null, tint = g.brand) },
                                            onClick = {
                                                menuExpanded = false
                                                onNavigate(route)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (hasUpdate) "Update Available" else "Check for Updates") },
                                        leadingIcon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = g.brand) },
                                        onClick = {
                                            menuExpanded = false
                                            showUpdateDialog = true
                                            onCheckUpdate()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Filter Chips Row (All / Groups / Channels / Unread)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "all" to "All",
                            "groups" to "Groups",
                            "channels" to "Channels",
                            "unread" to "Unread"
                        ).forEach { (key, label) ->
                            TalqentFilterChip(
                                label = label,
                                selected = activeFilter == key,
                                onClick = { onFilterChange(key) },
                                testTag = "filter_chip_$key"
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(g.glassDivider)
                )
            }

            // In-app update banner (shown automatically whenever backend has a newer release)
            AnimatedVisibility(visible = showBanner) {
                if (backendVersion != null) {
                    ResponsiveGlassContainer(
                        maxWidth = 640.dp,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp)
                    ) {
                        AppUpdateBanner(
                            remote = backendVersion,
                            onOpenDetails = { showUpdateDialog = true },
                            onUpdateClick = { launchAppUpdate(context, backendVersion) },
                            onDismiss = { bannerDismissedForCode = backendVersion.code }
                        )
                    }
                }
            }

            // Full-Height Frosted Glass Conversation Card (responsive width + skeleton + stable keys)
            when (conversationsState) {
                is UiState.Loading -> {
                    ResponsiveGlassContainer(
                        maxWidth = 640.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        GlassPanel(
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 14.dp)
                        ) {
                            ChatListSkeleton(rows = 7)
                        }
                    }
                }
                is UiState.Error -> {
                    ResponsiveGlassContainer(
                        maxWidth = 640.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GlassPanel {
                                Text("Unable to load chats", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    conversationsState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val visible = remember(conversationsState.data, activeFilter) {
                        conversationsState.data.filter { c ->
                            !c.archived && !c.hidden &&
                                c.kind != "saved" &&
                                !c.title.equals("Saved Messages", ignoreCase = true) &&
                                when (activeFilter) {
                                    "groups" -> c.kind == "group"
                                    "channels" -> c.kind == "channel"
                                    "unread" -> c.unreadCount > 0L
                                    else -> true
                                }
                        }
                    }
                    ResponsiveGlassContainer(
                        maxWidth = 640.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        GlassPanel(
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 14.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 8.dp,
                                    end = 8.dp,
                                    top = 6.dp,
                                    bottom = 112.dp
                                )
                            ) {
                                if (visible.isEmpty()) {
                                    item(key = "chats_empty_state") {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            TalqentAnimatedMascot(
                                                size = 112.dp,
                                                mood = MascotMood.IDLE,
                                                showSpeedStreaks = true,
                                                enableFlightLoop = false,
                                                showGroundShadow = true,
                                                enableTapBounce = true,
                                                contentDescription = "Talqent"
                                            )
                                            TalqentEmptyState(
                                                icon = Icons.Outlined.ChatBubbleOutline,
                                                title = "No chats yet",
                                                subtitle = if (activeFilter != "all") {
                                                    "Clear your filter to see all conversations."
                                                } else {
                                                    "Connect with an agent code, @username, or join a group to start messaging."
                                                },
                                                actionLabel = if (activeFilter != "all") "Reset filter" else "Connect by Code",
                                                onAction = {
                                                    if (activeFilter != "all") onFilterChange("all")
                                                    else onNavigate(TalqentRoutes.CONNECT_NEARBY)
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = visible,
                                        key = { it.id }
                                    ) { conv ->
                                        Column {
                                            SwipeableConversationRow(
                                                pinned = conv.pinned,
                                                muted = conv.muted,
                                                hasUnread = conv.unreadCount > 0L,
                                                onTogglePin = { onTogglePin(conv.id, !conv.pinned) },
                                                onToggleRead = { onToggleRead(conv.id, conv.unreadCount > 0L) },
                                                onToggleMute = { onToggleMute(conv.id, !conv.muted) },
                                                onArchive = { onArchive(conv.id) }
                                            ) {
                                                ConversationRow(
                                                    conv = conv,
                                                    onClick = { onOpenChat(conv.id) }
                                                )
                                            }
                                            if (conv.id != visible.last().id) GlassDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ConversationRow(conv: Conversation, onClick: () -> Unit) {
    val g = LocalTalqentGlass.current
    val isSaved = conv.title.equals("Saved Messages", ignoreCase = true)
    val showDoneTick = !isSaved &&
        conv.unreadCount == 0L &&
        !conv.online &&
        conv.draftText.isBlank() &&
        conv.lastMessage.isNotBlank() &&
        conv.lastMessage != "No messages yet" &&
        conv.lastMessage != "Sent a photo" &&
        conv.lastMessage != "Hi there! How can I help you today?"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_row_${conv.id}")
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.982f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TalqentAvatar(
            initials = conv.avatarInitials.ifBlank { conv.title.take(1) },
            tone = conv.avatarTone,
            size = 48.dp,
            online = conv.online
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = conv.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (conv.pinned) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = g.brand,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (conv.muted) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.NotificationsOff,
                            contentDescription = "Muted",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (conv.lastTimeLabel.isNotBlank() && !isSaved) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = conv.lastTimeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (conv.unreadCount > 0L) g.brand else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (showDoneTick) {
                        Icon(
                            Icons.Rounded.Done,
                            contentDescription = "Sent",
                            tint = g.brand,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = if (conv.draftText.isNotBlank()) "Draft: ${conv.draftText}"
                        else conv.lastMessage.ifBlank { "No messages yet" },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (conv.draftText.isNotBlank()) g.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (conv.unreadCount > 0L) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .height(20.dp)
                            .widthIn(min = 20.dp)
                            .clip(CircleShape)
                            .background(g.brand)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = conv.unreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = g.onBrand
                        )
                    }
                }
            }
        }
    }
}

/** Screen 14: Talqent — Chat (Glass) — exact bubble/waveform/reaction/composer parity */
@Composable
fun ChatScreen(
    conversation: Conversation?,
    conversationId: String,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSendMessage: (String, String, String, String) -> Unit,
    onSaveDraft: (String) -> Unit,
    onToggleStar: (String, Boolean) -> Unit,
    onReact: (String, String) -> Unit,
    onOpenContactInfo: () -> Unit,
    onOpenAttach: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenVideoNote: () -> Unit,
    onStartCall: (String, String) -> Unit,
    initialUnreadCount: Int = 0,
    onEditMessage: (String, String) -> Unit = { _, _ -> },
    onDeleteMessage: (String) -> Unit = {},
    onTogglePinMessage: (String) -> Unit = {},
    allConversations: List<Conversation> = emptyList(),
    onSetTimer: (String) -> Unit = {},
    onBulkDelete: (Set<String>) -> Unit = {},
    onBulkStar: (Set<String>, Boolean) -> Unit = { _, _ -> },
    onForwardMessages: (String, List<ChatMessage>) -> Unit = { _, _ -> },
    aiBusy: Boolean = false,
    aiSummary: String? = null,
    aiSmartReplies: List<String> = emptyList(),
    aiTranslation: String? = null,
    aiError: String? = null,
    onSummarizeChat: () -> Unit = {},
    onGenerateSmartReplies: () -> Unit = {},
    onTranslateText: (String, String) -> Unit = { _, _ -> },
    onClearAiTools: () -> Unit = {},
    showBackButton: Boolean = true
) {
    val g = LocalTalqentGlass.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var inputText by remember(conversationId) { mutableStateOf(conversation?.draftText ?: "") }
    var replySender by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf<String?>(null) }
    var editingMessageId by remember { mutableStateOf<String?>(null) }
    var showEmojiStrip by remember { mutableStateOf(false) }
    var menuMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var lightboxMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchMatchCursor by remember { mutableIntStateOf(0) }
    val debouncedSearch = rememberDebouncedText(searchQuery, 200L)
    var recordingVoice by remember { mutableStateOf(false) }
    var selectedIds by remember(conversationId) { mutableStateOf(setOf<String>()) }
    var showForwardDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var aiTranslateSeed by remember { mutableStateOf("") }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val sendSwooshProgress = remember { Animatable(1f) }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micGranted = granted
        recordingVoice = true
    }

    // Auto-save draft smoothly (debounced + on exit)
    val latestInputText = androidx.compose.runtime.rememberUpdatedState(inputText)
    LaunchedEffect(conversationId, inputText) {
        delay(350L)
        if (editingMessageId == null) {
            onSaveDraft(inputText)
        }
    }
    DisposableEffect(conversationId) {
        onDispose {
            onSaveDraft(latestInputText.value)
        }
    }

    // Tick every second only when there is at least one disappearing message in this chat
    val hasExpiring = remember(messages) { messages.any { it.expiresAtMs > 0L } }
    LaunchedEffect(hasExpiring) {
        while (hasExpiring) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val listState = rememberLazyListState()
    val peerTitle = conversation?.title ?: "Chat"
    val peerShort = peerTitle.split(" ").firstOrNull() ?: peerTitle
    val isGroup = conversation?.kind == "group"
    val pinnedMessage = remember(messages) { messages.firstOrNull { it.pinned } }
    val firstUnreadIdx = remember(messages.size, initialUnreadCount) {
        if (initialUnreadCount > 0 && initialUnreadCount <= messages.size) {
            (messages.size - initialUnreadCount).coerceAtLeast(0)
        } else -1
    }
    val searchMatches = remember(messages, debouncedSearch) {
        if (debouncedSearch.isBlank()) emptyList()
        else messages.mapIndexedNotNull { idx, m ->
            if (m.text.contains(debouncedSearch, ignoreCase = true)) idx else null
        }
    }
    val showScrollToBottom by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            messages.size > 4 && lastVisible < messages.lastIndex
        }
    }
    val groupMembers = remember(isGroup, messages) {
        if (!isGroup) emptyList()
        else (messages.mapNotNull { it.senderName.takeIf { n -> n.isNotBlank() } } + "everyone").distinct()
    }
    val mentionQuery = remember(inputText, isGroup) {
        if (!isGroup) null
        else {
            val idx = inputText.lastIndexOf('@')
            if (idx >= 0 && (idx == 0 || inputText[idx - 1].isWhitespace())) {
                val tail = inputText.substring(idx + 1)
                if (!tail.contains(' ')) tail else null
            } else null
        }
    }
    val mentionSuggestions = remember(mentionQuery, groupMembers) {
        if (mentionQuery == null) emptyList()
        else groupMembers.filter { it.startsWith(mentionQuery, ignoreCase = true) }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && !searchOpen) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    LaunchedEffect(searchMatches, searchMatchCursor) {
        val target = searchMatches.getOrNull(searchMatchCursor.coerceIn(0, (searchMatches.size - 1).coerceAtLeast(0)))
        if (target != null) {
            listState.animateScrollToItem(target)
        }
    }

    // Long-press frosted glass context menu
    menuMessage?.let { target ->
        val senderLabel = if (target.outgoing) "You" else target.senderName.ifBlank { peerShort }
        MessageContextMenuDialog(
            msg = target,
            onDismiss = { menuMessage = null },
            onReact = { emoji -> onReact(target.id, emoji) },
            onReply = {
                editingMessageId = null
                replySender = senderLabel
                replyText = target.text.take(90)
            },
            onCopy = {
                clipboard.setText(AnnotatedString(target.text))
            },
            onToggleStar = { onToggleStar(target.id, !target.starred) },
            onTogglePin = { onTogglePinMessage(target.id) },
            onEdit = if (target.outgoing && target.kind == "text") {
                {
                    replySender = null
                    replyText = null
                    editingMessageId = target.id
                    inputText = target.text
                }
            } else null,
            onDelete = { onDeleteMessage(target.id) },
            onSelect = { selectedIds = setOf(target.id) },
            onTranslate = if (target.kind == "text") {
                {
                    onClearAiTools()
                    aiTranslateSeed = target.text
                    showAiDialog = true
                }
            } else null
        )
    }

    if (showTimerDialog) {
        DisappearingTimerDialog(
            currentTimer = conversation?.disappearingTimer ?: "Off",
            onSelect = onSetTimer,
            onDismiss = { showTimerDialog = false }
        )
    }

    if (showForwardDialog && selectedIds.isNotEmpty()) {
        val pickedMsgs = messages.filter { it.id in selectedIds }
        val targets = allConversations.filter { it.id != conversationId }
        ForwardPickerDialog(
            conversations = targets,
            count = pickedMsgs.size,
            onPick = { targetId ->
                onForwardMessages(targetId, pickedMsgs)
                selectedIds = emptySet()
            },
            onDismiss = { showForwardDialog = false }
        )
    }

    if (showAiDialog) {
        ChatAiToolsDialog(
            initialTranslateText = aiTranslateSeed,
            isBusy = aiBusy,
            summaryText = aiSummary,
            smartReplies = aiSmartReplies,
            translatedText = aiTranslation,
            errorMessage = aiError,
            onSummarize = onSummarizeChat,
            onGenerateReplies = onGenerateSmartReplies,
            onTranslate = onTranslateText,
            onUseReply = { reply -> inputText = reply },
            onDismiss = {
                showAiDialog = false
                aiTranslateSeed = ""
            }
        )
    }

    // Full-screen pinch-to-zoom WebP photo lightbox
    lightboxMessage?.let { photo ->
        PhotoLightboxDialog(
            caption = photo.text,
            timeLabel = photo.timeLabel,
            onDismiss = { lightboxMessage = null }
        )
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            // Sticky Frosted Glass Conversation Header (bottom hairline only)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                if (selectedIds.isNotEmpty()) {
                    // Multi-Select Contextual Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel selection", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(
                            "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val combined = messages.filter { it.id in selectedIds }.joinToString("\n") { it.text }
                            clipboard.setText(AnnotatedString(combined))
                            selectedIds = emptySet()
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy selected", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = {
                            onBulkStar(selectedIds, true)
                            selectedIds = emptySet()
                        }) {
                            Icon(Icons.Rounded.Star, contentDescription = "Star selected", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = { showForwardDialog = true }) {
                            Icon(Icons.Rounded.Forward, contentDescription = "Forward selected", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(onClick = {
                            onBulkDelete(selectedIds)
                            selectedIds = emptySet()
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete selected", tint = g.danger)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (showBackButton) {
                            IconButton(
                                onClick = {
                                    onSaveDraft(inputText)
                                    onBack()
                                },
                                modifier = Modifier.testTag("chat_back_btn")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to chats",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Spacer(Modifier.width(10.dp))
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .liquidTouch(pressScale = 0.975f, onClick = onOpenContactInfo)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("chat_header_info_btn"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TalqentAvatar(
                                initials = conversation?.avatarInitials ?: peerTitle.take(2).uppercase(),
                                tone = conversation?.avatarTone ?: "teal",
                                size = 40.dp,
                                online = conversation?.online == true
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peerTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val activeTimer = conversation?.disappearingTimer ?: "Off"
                                Text(
                                    text = when {
                                        activeTimer != "Off" -> "Disappearing · $activeTimer"
                                        conversation?.online == false -> conversation.subtitle.ifBlank { "last seen recently" }
                                        else -> "online"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (activeTimer != "Off" || conversation?.online == true) g.brand else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                onClearAiTools()
                                aiTranslateSeed = messages.lastOrNull { !it.outgoing && it.kind == "text" }?.text.orEmpty()
                                showAiDialog = true
                            },
                            modifier = Modifier.testTag("chat_ai_tools_btn")
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = "Talqent AI tools",
                                tint = g.brand,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { showTimerDialog = true },
                            modifier = Modifier.testTag("chat_timer_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = "Disappearing messages timer",
                                tint = if ((conversation?.disappearingTimer ?: "Off") != "Off") g.brand else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                searchOpen = !searchOpen
                                if (!searchOpen) {
                                    searchQuery = ""
                                    searchMatchCursor = 0
                                }
                            },
                            modifier = Modifier.testTag("chat_search_btn")
                        ) {
                            Icon(
                                imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search in chat",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onStartCall(peerTitle, "voice") },
                            modifier = Modifier.testTag("chat_voice_call_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Call,
                                contentDescription = "Start voice call",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = searchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = g.glassPill,
                            shape = PillShape,
                            border = BorderStroke(1.dp, g.glassBorder),
                            modifier = Modifier.weight(1f).height(42.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text("Search messages", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = {
                                            searchQuery = it
                                            searchMatchCursor = 0
                                        },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                        cursorBrush = SolidColor(g.brand),
                                        modifier = Modifier.fillMaxWidth().testTag("in_chat_search_input")
                                    )
                                }
                                if (searchMatches.isNotEmpty()) {
                                    Text(
                                        "${searchMatchCursor + 1}/${searchMatches.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = g.brand
                                    )
                                }
                            }
                        }
                        if (searchMatches.size > 1) {
                            IconButton(onClick = { searchMatchCursor = (searchMatchCursor - 1 + searchMatches.size) % searchMatches.size }) {
                                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
                            }
                            IconButton(onClick = { searchMatchCursor = (searchMatchCursor + 1) % searchMatches.size }) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(g.glassDivider)
                )
            }

            // Collapsible Pinned Message Strip
            AnimatedVisibility(visible = pinnedMessage != null) {
                pinnedMessage?.let { pm ->
                    PinnedMessageStrip(
                        message = pm,
                        onJump = {
                            val idx = messages.indexOfFirst { it.id == pm.id }
                            if (idx >= 0) {
                                scope.launch { listState.animateScrollToItem(idx) }
                            }
                        },
                        onUnpin = { onTogglePinMessage(pm.id) }
                    )
                }
            }

            // Message Stream (responsive width + swipe-to-reply + unread divider + scroll-to-bottom pill)
            ResponsiveGlassContainer(
                maxWidth = 680.dp,
                modifier = Modifier.weight(1f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (messages.isEmpty()) {
                            item(key = "chat_empty_state") {
                                TalqentEmptyState(
                                    icon = Icons.Outlined.ChatBubbleOutline,
                                    title = "No messages yet",
                                    subtitle = if (isGroup) {
                                        "Send a message or swipe any reply to start talking."
                                    } else {
                                        "Say hi to start this conversation."
                                    }
                                )
                            }
                        } else {
                            item(key = "date_chip_today") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = g.glassPill,
                                        shape = PillShape,
                                        border = BorderStroke(1.dp, g.glassBorder)
                                    ) {
                                        Text(
                                            text = "Today",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            items(messages.size, key = { idx -> messages[idx].id.ifBlank { idx.toString() } }) { idx ->
                                val msg = messages[idx]
                                val isMatched = debouncedSearch.isNotBlank() &&
                                    msg.text.contains(debouncedSearch, ignoreCase = true)
                                val msgSender = if (msg.outgoing) {
                                    "You"
                                } else {
                                    msg.senderName.ifBlank { peerShort }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (idx == firstUnreadIdx) {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                color = g.avatarTint,
                                                shape = PillShape,
                                                border = BorderStroke(1.dp, g.glassBorder)
                                            ) {
                                                Text(
                                                    "New messages",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = g.brand,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    SwipeToReplyContainer(
                                        onReply = {
                                            editingMessageId = null
                                            replySender = msgSender
                                            replyText = msg.text.take(90)
                                        }
                                    ) {
                                        ChatBubbleItem(
                                            msg = msg,
                                            peerShort = peerShort,
                                            isGroup = isGroup,
                                            highlighted = isMatched,
                                            selected = msg.id in selectedIds,
                                            inSelectMode = selectedIds.isNotEmpty(),
                                            nowMs = nowMs,
                                            onToggleStar = { onToggleStar(msg.id, !msg.starred) },
                                            onToggleThumbs = {
                                                onReact(msg.id, if (msg.reaction.isBlank()) "👍" else "")
                                            },
                                            onTapReply = {
                                                if (selectedIds.isNotEmpty()) {
                                                    selectedIds = if (msg.id in selectedIds) selectedIds - msg.id else selectedIds + msg.id
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } else if (msg.kind == "image") {
                                                    lightboxMessage = msg
                                                } else {
                                                    editingMessageId = null
                                                    replySender = msgSender
                                                    replyText = msg.text.take(90)
                                                }
                                            },
                                            onLongPress = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                if (selectedIds.isNotEmpty()) {
                                                    selectedIds = if (msg.id in selectedIds) selectedIds - msg.id else selectedIds + msg.id
                                                } else {
                                                    menuMessage = msg
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating Scroll-to-Bottom frosted pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollToBottom,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 14.dp, bottom = 10.dp)
                    ) {
                        Surface(
                            onClick = {
                                scope.launch {
                                    if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
                                }
                            },
                            shape = CircleShape,
                            color = g.glassDock,
                            border = BorderStroke(1.dp, g.glassBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(48.dp).testTag("scroll_to_bottom_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Scroll to latest", tint = g.brand)
                            }
                        }
                    }
                }
            }

            // Quick Emoji Strip when toggled
            AnimatedVisibility(visible = showEmojiStrip) {
                Surface(
                    color = g.glassPanel,
                    shape = PillShape,
                    border = BorderStroke(1.dp, g.glassBorder),
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        listOf("👍", "❤️", "😂", "👏", "🔥", "✨", "🙏").forEach { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        inputText += emoji
                                        showEmojiStrip = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }

            // Sticky Floating Frosted Composer Footer
            ResponsiveGlassContainer(maxWidth = 680.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                // Collapsible Reply Banner (border-l-2 exact match)
                AnimatedVisibility(visible = replyText != null) {
                    GlassPanel(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(34.dp)
                                    .clip(PillShape)
                                    .background(g.brand)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = replySender ?: peerShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = g.brand
                                )
                                Text(
                                    text = replyText ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    replySender = null
                                    replyText = null
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Cancel reply",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Group @mention popup suggestions
                AnimatedVisibility(visible = mentionSuggestions.isNotEmpty()) {
                    MentionSuggestionsCard(
                        members = mentionSuggestions,
                        onPick = { picked ->
                            val idx = inputText.lastIndexOf('@')
                            if (idx >= 0) {
                                inputText = inputText.substring(0, idx) + "@$picked "
                            }
                        }
                    )
                }

                // Active Editing Banner
                AnimatedVisibility(visible = editingMessageId != null) {
                    GlassPanel(
                        cornerRadius = 16.dp,
                        contentPadding = PaddingValues(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.width(2.5.dp).height(26.dp).clip(PillShape).background(g.brand))
                            Spacer(Modifier.width(10.dp))
                            Text("Editing message", style = MaterialTheme.typography.labelMedium, color = g.brand, modifier = Modifier.weight(1f))
                            IconButton(onClick = { editingMessageId = null; inputText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel edit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Switch between Live Voice Recorder Bar and Text Composer
                if (recordingVoice) {
                    VoiceRecorderBar(
                        hasMicPermission = micGranted,
                        onCancel = { recordingVoice = false },
                        onSend = { dur ->
                            recordingVoice = false
                            onSendMessage("Voice note", "voice", dur, replyText ?: "")
                            replySender = null
                            replyText = null
                        }
                    )
                } else {
                // Exact Frosted Pill Composer: + | Message... | Emoji | Mic/Send orb
                Surface(
                    shape = PillShape,
                    color = g.glassDock,
                    border = BorderStroke(1.dp, g.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onOpenAttach,
                            modifier = Modifier.testTag("chat_attach_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Attach file",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    if (isGroup) "Message... (@ to mention)" else "Message...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(g.brand),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_input")
                            )
                        }
                        IconButton(
                            onClick = { showEmojiStrip = !showEmojiStrip },
                            modifier = Modifier.testTag("chat_emoji_btn")
                        ) {
                            Icon(
                                Icons.Rounded.SentimentSatisfied,
                                contentDescription = "Insert emoji",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        val hasText = inputText.isNotBlank()
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (hasText) {
                                        val outgoing = inputText.trim()
                                        val editId = editingMessageId
                                        val quote = replyText ?: ""
                                        inputText = ""
                                        editingMessageId = null
                                        replySender = null
                                        replyText = null
                                        if (editId != null) {
                                            onEditMessage(editId, outgoing)
                                        } else {
                                            onSendMessage(outgoing, "text", "", quote)
                                            scope.launch {
                                                sendSwooshProgress.snapTo(0f)
                                                sendSwooshProgress.animateTo(1f, tween(540, easing = FastOutSlowInEasing))
                                            }
                                        }
                                    } else {
                                        if (micGranted) {
                                            recordingVoice = true
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = g.brand,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag(if (hasText) "chat_send_btn" else "chat_mic_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (hasText) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                                        contentDescription = if (hasText) "Send message" else "Record voice note",
                                        tint = g.onBrand,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            // Playful mini Talqent ghost zooming freely out of the Send button with multiple tiny waves!
                            if (sendSwooshProgress.value < 0.99f) {
                                val p = sendSwooshProgress.value
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        translationX = (p * 34f).dp.toPx()
                                        translationY = (-p * 56f).dp.toPx()
                                        rotationZ = 16f + p * 14f
                                        scaleX = 0.72f + (1f - p) * 0.36f
                                        scaleY = 0.72f + (1f - p) * 0.36f
                                        alpha = (1f - p * p).coerceIn(0f, 1f)
                                    }
                                ) {
                                    TalqentAnimatedMascot(
                                        size = 34.dp,
                                        mood = MascotMood.IDLE,
                                        showGroundShadow = false,
                                        showSpeedStreaks = true,
                                        enableFlightLoop = false,
                                        enableTapBounce = false,
                                        flightSpeedOverride = 0.85f,
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
            }
        }
    }
}

private val voiceWaveHeights = listOf(8, 16, 24, 12, 20, 24, 16, 8, 20, 12, 16, 8)

@Composable
private fun VoiceNoteBubble(
    durationLabel: String,
    outgoing: Boolean
) {
    val g = LocalTalqentGlass.current
    val haptics = LocalHapticFeedback.current
    var playing by remember { mutableStateOf(false) }
    var progressIdx by remember { mutableIntStateOf(0) }
    var speedIdx by remember { mutableIntStateOf(0) }
    val speeds = listOf(1.0f to "1x", 1.5f to "1.5x", 2.0f to "2x")
    val currentSpeed = speeds[speedIdx]
    val totalBars = voiceWaveHeights.size

    LaunchedEffect(playing, speedIdx) {
        while (playing) {
            delay((420f / currentSpeed.first).toLong().coerceAtLeast(160L))
            progressIdx += 1
            if (progressIdx >= totalBars) {
                playing = false
                progressIdx = 0
            }
        }
    }

    val remainPct = ((totalBars - progressIdx).toFloat() / totalBars.toFloat()).coerceIn(0f, 1f)
    val baseSeconds = remember(durationLabel) {
        val parts = durationLabel.split(":")
        if (parts.size == 2) (parts[0].toIntOrNull() ?: 0) * 60 + (parts[1].toIntOrNull() ?: 14) else 14
    }
    val shownSec = (baseSeconds * remainPct).toInt().coerceAtLeast(0)
    val displayDuration = if (progressIdx == 0 && durationLabel.isNotBlank()) {
        durationLabel
    } else {
        "${shownSec / 60}:${(shownSec % 60).toString().padStart(2, '0')}"
    }
    val bubbleShape = if (outgoing) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
    }

    Surface(
        color = g.glassPanel,
        shape = bubbleShape,
        border = BorderStroke(1.dp, g.glassBorder),
        modifier = Modifier.width(276.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        playing = !playing
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(g.brand),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playing) "Pause voice message" else "Play voice message",
                        tint = g.onBrand,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Interactive scrubbable waveform bars
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                voiceWaveHeights.forEachIndexed { idx, h ->
                    val filled = idx <= progressIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                progressIdx = idx
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.2.dp)
                                .height(h.dp)
                                .clip(PillShape)
                                .background(
                                    if (filled) g.brand
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayDuration,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        speedIdx = (speedIdx + 1) % speeds.size
                    },
                    shape = PillShape,
                    color = g.glassPill,
                    border = BorderStroke(1.dp, g.glassBorder)
                ) {
                    Text(
                        text = currentSpeed.second,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = g.brand,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatBubbleItem(
    msg: ChatMessage,
    peerShort: String,
    isGroup: Boolean = false,
    highlighted: Boolean = false,
    selected: Boolean = false,
    inSelectMode: Boolean = false,
    nowMs: Long = System.currentTimeMillis(),
    onToggleStar: () -> Unit,
    onToggleThumbs: () -> Unit,
    onTapReply: () -> Unit,
    onLongPress: () -> Unit = {}
) {
    val g = LocalTalqentGlass.current
    val uriHandler = LocalUriHandler.current
    val align = if (msg.outgoing) Alignment.End else Alignment.Start
    val bubbleColor = if (msg.outgoing) g.brand else g.glassPanel
    val textColor = if (msg.outgoing) g.onBrand else MaterialTheme.colorScheme.onSurface
    val linkColor = if (msg.outgoing) g.onBrand.copy(alpha = 0.92f) else g.brand
    val codeBg = if (msg.outgoing) g.onBrand.copy(alpha = 0.16f) else g.avatarTint
    val formattedText = remember(msg.text, textColor) {
        formatRichMessageText(msg.text, textColor, codeBg, linkColor)
    }
    val linkPreview = remember(msg.text) { extractFirstLinkPreview(msg.text) }
    val remainingTimer = formatRemainingTimer(msg.expiresAtMs, nowMs)
    val bubbleShape = if (msg.outgoing) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(g.brand.copy(alpha = if (g.isDark) 0.18f else 0.08f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                else Modifier
            ),
        horizontalAlignment = align,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (msg.kind == "voice") {
            VoiceNoteBubble(
                durationLabel = msg.durationLabel.ifBlank { "0:14" },
                outgoing = msg.outgoing
            )
        }

        val borderStroke = when {
            selected -> BorderStroke(2.dp, g.brand)
            highlighted -> BorderStroke(2.dp, if (msg.outgoing) g.onBrand else g.brand)
            msg.outgoing -> null
            else -> BorderStroke(1.dp, g.glassBorder)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (inSelectMode && !msg.outgoing) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Circle,
                    contentDescription = if (selected) "Selected" else "Not selected",
                    tint = if (selected) g.brand else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Surface(
                color = bubbleColor,
                shape = bubbleShape,
                border = borderStroke,
                modifier = Modifier
                    .widthIn(max = 304.dp)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = onTapReply,
                        onLongClick = onLongPress
                    )
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (!msg.outgoing && isGroup && msg.senderName.isNotBlank()) {
                        Text(
                            text = msg.senderName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = g.brand,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    if (msg.replyToText.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (msg.outgoing) g.onBrand.copy(alpha = 0.14f)
                                    else g.avatarTint
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(28.dp)
                                    .clip(PillShape)
                                    .background(if (msg.outgoing) g.onBrand else g.brand)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGroup && msg.senderName.isNotBlank() && !msg.outgoing) msg.senderName else peerShort,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = textColor
                                )
                                Text(
                                    text = msg.replyToText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    @Suppress("DEPRECATION")
                    ClickableText(
                        text = formattedText,
                        style = MaterialTheme.typography.bodyMedium.copy(color = textColor),
                        onClick = { offset ->
                            val urlHit = formattedText.getStringAnnotations("URL", offset, offset).firstOrNull()
                            if (urlHit != null && !inSelectMode) {
                                runCatching { uriHandler.openUri(urlHit.item) }
                            } else {
                                onTapReply()
                            }
                        }
                    )
                    if (linkPreview != null) {
                        LinkPreviewCard(
                            preview = linkPreview,
                            outgoing = msg.outgoing,
                            onOpen = { runCatching { uriHandler.openUri(linkPreview.url) } }
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        if (remainingTimer != null) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = "Disappearing",
                                tint = textColor.copy(alpha = 0.75f),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "$remainingTimer · ",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = textColor.copy(alpha = 0.75f)
                            )
                        }
                        if (msg.starred) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = "Starred",
                                tint = if (msg.outgoing) g.onBrand else g.warning,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        if (msg.edited) {
                            Text(
                                text = "edited · ",
                                style = MaterialTheme.typography.labelSmall,
                                color = textColor.copy(alpha = 0.65f)
                            )
                        }
                        Text(
                            text = msg.timeLabel.ifBlank { "Now" },
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = textColor.copy(alpha = 0.78f)
                        )
                        if (msg.outgoing) {
                            Spacer(Modifier.width(4.dp))
                            val statusIcon = when (msg.status) {
                                "sending" -> Icons.Rounded.Schedule
                                "read" -> Icons.Rounded.DoneAll
                                else -> Icons.Rounded.Done
                            }
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = msg.status,
                                tint = textColor.copy(alpha = if (msg.status == "sending") 0.6f else 0.9f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
            if (inSelectMode && msg.outgoing) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.Circle,
                    contentDescription = if (selected) "Selected" else "Not selected",
                    tint = if (selected) g.brand else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Reaction Pill + Star affordance underneath bubble
        if (msg.reaction.isNotBlank() || msg.starred) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                if (msg.reaction.isNotBlank()) {
                    Surface(
                        onClick = onToggleThumbs,
                        color = g.glassPill,
                        shape = PillShape,
                        border = BorderStroke(1.dp, g.glassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ThumbUp,
                                contentDescription = "Reaction",
                                tint = g.brand,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "1",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (msg.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Star message",
                    tint = if (msg.starred) g.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onToggleStar)
                )
            }
        }
    }
}

/** Screen 17: Contact Info */
@Composable
fun ContactInfoScreen(
    conversation: Conversation?,
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onOpenMedia: () -> Unit,
    onOpenStarred: () -> Unit,
    onOpenChannelStats: () -> Unit,
    onToggleFlag: (String, Boolean) -> Unit,
    onOpenBlocked: () -> Unit,
    onReport: (() -> Unit)? = null
) {
    val g = LocalTalqentGlass.current
    val name = conversation?.title ?: "Contact"
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Contact Info", conversation?.kind?.replaceFirstChar { it.uppercase() } ?: "Direct", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            TalqentAvatar(
                                conversation?.avatarInitials ?: name.take(1).uppercase(),
                                conversation?.avatarTone ?: "teal",
                                82.dp,
                                online = conversation?.online == true,
                                frameStyle = "obsidian_ring"
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(name, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                conversation?.subtitle?.ifBlank { if (conversation.online) "Online" else "Direct chat" } ?: "Direct chat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                GlassPill(
                                    onClick = { onCall("voice") },
                                    testTag = "contact_audio_btn",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Audio", tint = g.brand, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Audio", style = MaterialTheme.typography.labelLarge)
                                }
                                GlassPill(
                                    onClick = { onCall("video") },
                                    testTag = "contact_video_btn",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = "Video", tint = g.brand, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Video", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        GlassRowItem(Icons.Rounded.PhotoLibrary, "Media, Links & Docs", "Shared photos, notes, and clips", onClick = onOpenMedia, testTag = "contact_media_row")
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Star, "Starred Messages", "Saved moments in this thread", onClick = onOpenStarred, testTag = "contact_starred_row")
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.BarChart, "Channel & Activity Stats", "Growth, views, and reach", onClick = onOpenChannelStats, testTag = "contact_stats_row")
                    }
                }
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        GlassToggleRow(Icons.Rounded.PushPin, "Pin Conversation", checked = conversation?.pinned == true, onCheckedChange = { onToggleFlag("pinned", it) }, testTag = "contact_pin_toggle")
                        GlassDivider()
                        GlassToggleRow(Icons.Rounded.NotificationsOff, "Mute Notifications", checked = conversation?.muted == true, onCheckedChange = { onToggleFlag("muted", it) }, testTag = "contact_mute_toggle")
                        GlassDivider()
                        GlassToggleRow(Icons.Rounded.Archive, "Archive Chat", checked = conversation?.archived == true, onCheckedChange = { onToggleFlag("archived", it) }, testTag = "contact_archive_toggle")
                        GlassDivider()
                        GlassToggleRow(Icons.Rounded.Lock, "Hide Behind Vault", checked = conversation?.hidden == true, onCheckedChange = { onToggleFlag("hidden", it) }, testTag = "contact_hide_toggle")
                    }
                }
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        GlassRowItem(Icons.Rounded.Block, "Block or Manage Access", "Review blocked accounts", iconTint = g.danger, onClick = onOpenBlocked, testTag = "contact_block_row")
                        if (onReport != null) {
                            GlassDivider()
                            GlassRowItem(Icons.Rounded.Block, "Report Conversation", "Submit abuse report to moderation", iconTint = g.danger, onClick = onReport, testTag = "contact_report_row")
                        }
                    }
                }
            }
        }
    }
}

/** Screen 6: Attach Sheet (zero-permission Android Photo Picker, Document picker & real Poll composer) */
@Composable
fun AttachSheetScreen(
    conversationTitle: String,
    onBack: () -> Unit,
    onSendAttachment: (String, String) -> Unit,
    onSendFile: ((dataUrl: String, fileName: String, fileSize: Long, caption: String, kind: String) -> Unit)? = null,
    onCreatePoll: ((question: String, options: List<String>) -> Unit)? = null,
    onOpenCamera: () -> Unit,
    onOpenVideoNote: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var compressedWebpBytes by remember { mutableStateOf<ByteArray?>(null) }
    val lazyPreview by rememberAsyncWebpImage(pickedPhotoUri, maxDimension = 720)
    var showPollDialog by remember { mutableStateOf(false) }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOpt1 by remember { mutableStateOf("") }
    var pollOpt2 by remember { mutableStateOf("") }
    var pollOpt3 by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
            compressedWebpBytes = null
            scope.launch {
                val webp = WebpPhotoHelper.loadDownsampledWebp(context, uri, maxDimension = 1080, quality = 82)
                compressedWebpBytes = webp?.second
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val resolver = context.contentResolver
                var displayName = "attachment"
                resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) displayName = cursor.getString(idx).orEmpty().ifBlank { "attachment" }
                    }
                }
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                if (onSendFile != null && bytes.isNotEmpty() && bytes.size <= 3_500_000) {
                    val dataUrl = "data:$mime;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    onSendFile(dataUrl, displayName, bytes.size.toLong(), "File: $displayName", "file")
                } else {
                    onSendAttachment("File: $displayName", "file")
                }
                onBack()
            }
        }
    }

    if (showPollDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text("Create Poll") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.OutlinedTextField(
                        value = pollQuestion,
                        onValueChange = { pollQuestion = it },
                        label = { Text("Question") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = pollOpt1,
                        onValueChange = { pollOpt1 = it },
                        label = { Text("Option 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = pollOpt2,
                        onValueChange = { pollOpt2 = it },
                        label = { Text("Option 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = pollOpt3,
                        onValueChange = { pollOpt3 = it },
                        label = { Text("Option 3 (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        val opts = listOf(pollOpt1, pollOpt2, pollOpt3).map { it.trim() }.filter { it.isNotEmpty() }
                        if (pollQuestion.isNotBlank() && opts.size >= 2) {
                            onCreatePoll?.invoke(pollQuestion.trim(), opts)
                                ?: onSendAttachment("Poll: ${pollQuestion.trim()} (${opts.joinToString(" / ")})", "poll")
                            showPollDialog = false
                            onBack()
                        }
                    },
                    enabled = pollQuestion.isNotBlank() && listOf(pollOpt1, pollOpt2, pollOpt3).count { it.isNotBlank() } >= 2
                ) { Text("Send Poll") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showPollDialog = false }) { Text("Cancel") }
            }
        )
    }

    val actions: List<Triple<String, ImageVector, () -> Unit>> = listOf(
        Triple("Gallery", Icons.Rounded.PhotoLibrary) {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        Triple("Camera", Icons.Rounded.CameraAlt, onOpenCamera),
        Triple("Video Note", Icons.Rounded.Videocam, onOpenVideoNote),
        Triple("Document", Icons.Rounded.Description) {
            documentPicker.launch(arrayOf("*/*"))
        },
        Triple("Quick Poll", Icons.Rounded.Poll) {
            showPollDialog = true
        },
        Triple("Schedule", Icons.Rounded.ScheduleSend, onOpenSchedule)
    )

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Attach to $conversationTitle", "Select item to share", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .animateContentSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pickedPhotoUri != null) {
                    val kb = compressedWebpBytes?.size?.div(1024)?.coerceAtLeast(1)
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(g.avatarTint),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = lazyPreview
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = "Selected WebP photo preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = g.brand)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Ready to send (WebP)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (kb != null) "Optimized · $kb KB" else "Compressing...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            GlassPill(
                                selected = true,
                                onClick = {
                                    val bytes = compressedWebpBytes
                                    val sizeLabel = kb?.let { " · WebP $it KB" } ?: " · WebP"
                                    if (onSendFile != null && bytes != null) {
                                        val dataUrl = "data:image/webp;base64," + android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                                        onSendFile(dataUrl, "photo.webp", bytes.size.toLong(), "Photo$sizeLabel", "image")
                                    } else {
                                        onSendAttachment("Photo$sizeLabel", "image")
                                    }
                                    onBack()
                                },
                                testTag = "attach_send_webp_btn"
                            ) {
                                Text("Send", style = MaterialTheme.typography.labelLarge, color = g.onBrand)
                            }
                        }
                    }
                }
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Text("Share privately", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(14.dp))
                    actions.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (label, icon, action) ->
                                Surface(
                                    onClick = action,
                                    color = g.glassPill,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, g.glassBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(84.dp)
                                        .testTag("attach_${label.lowercase().replace(" ", "_")}")
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(g.avatarTint),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = label, tint = g.brand, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(label, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
