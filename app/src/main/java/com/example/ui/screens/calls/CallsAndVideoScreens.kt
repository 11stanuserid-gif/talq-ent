package com.example.ui.screens.calls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CallLog
import com.example.data.model.Meeting
import com.example.data.remote.TalqentBackendConfig
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.ResponsiveGlassContainer
import com.example.ui.components.SeamlessGlassSheet
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.TalqentFilterChip
import com.example.ui.components.highlightSearchMatch
import com.example.ui.components.liquidTouch
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape
import com.example.ui.viewmodel.ActiveCallSession
import com.example.ui.viewmodel.LiveSearchUiState
import com.example.ui.viewmodel.TalqentValidation
import kotlinx.coroutines.delay

private data class QuickCallPeer(
    val name: String,
    val fullName: String,
    val initials: String,
    val tone: String,
    val media: String
)

/** Screen 11: Talqent — Calls (Glass) — exact layout parity */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsScreen(
    calls: List<CallLog>,
    conversations: List<com.example.data.model.Conversation> = emptyList(),
    liveSearchState: LiveSearchUiState = LiveSearchUiState(),
    onSearchQueryChanged: (String) -> Unit = {},
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onStartCall: (String, String) -> Unit,
    onOpenDialpad: () -> Unit,
    onOpenGroupCall: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    val quickCallPeers = remember(conversations) {
        conversations
            .filter { !it.hidden && !it.archived && it.kind != "saved" }
            .take(5)
            .map { c ->
                QuickCallPeer(
                    name = c.title.split(" ").firstOrNull().orEmpty().ifBlank { c.title },
                    fullName = c.title,
                    initials = c.avatarInitials.ifBlank { c.title.take(2).uppercase() },
                    tone = c.avatarTone,
                    media = "voice"
                )
            }
    }
    var filter by remember { mutableStateOf("all") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val trimmedQuery = searchQuery.trim()

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            delay(180L)
            runCatching { searchFocus.requestFocus() }
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchOpen) onSearchQueryChanged(searchQuery)
    }

    val filtered = remember(calls, filter, trimmedQuery) {
        calls.filter { call ->
            val matchFilter = when (filter) {
                "missed" -> call.direction == "missed"
                "incoming" -> call.direction == "incoming"
                "outgoing" -> call.direction == "outgoing"
                else -> true
            }
            val matchSearch = trimmedQuery.isBlank() ||
                call.peerName.contains(trimmedQuery, ignoreCase = true) ||
                call.timeLabel.contains(trimmedQuery, ignoreCase = true)
            matchFilter && matchSearch
        }
    }

    val remoteDirectoryPeers = remember(liveSearchState.results.agents, trimmedQuery, searchOpen) {
        if (!searchOpen || trimmedQuery.isEmpty()) emptyList()
        else liveSearchState.results.agents.filter { it.username.isNotBlank() || it.name.isNotBlank() }.take(8)
    }

    val (todayCalls, earlierCalls) = remember(filtered) {
        filtered.partition { call ->
            val label = call.timeLabel.lowercase()
            !label.contains("yesterday") &&
                !label.contains("dec") &&
                !label.contains("nov") &&
                !label.contains("earlier")
        }
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean Sticky Glass Header (bottom hairline only)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Calls",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) searchQuery = ""
                                },
                                modifier = Modifier.testTag("calls_search_toggle")
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Search calls",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onOpenDialpad,
                                modifier = Modifier.testTag("calls_dialpad_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Dialpad,
                                    contentDescription = "Open dialpad",
                                    tint = g.brand
                                )
                            }
                        }
                    }

                    // Collapsible Search Bar (smooth expand + fade + auto-focus)
                    AnimatedVisibility(
                        visible = searchOpen,
                        enter = expandVertically(tween(if (g.reduceMotion) 140 else 250, easing = FastOutSlowInEasing)) +
                            fadeIn(tween(if (g.reduceMotion) 120 else 200)),
                        exit = shrinkVertically(tween(if (g.reduceMotion) 120 else 190, easing = FastOutSlowInEasing)) +
                            fadeOut(tween(140))
                    ) {
                        Surface(
                            color = g.glassPill,
                            shape = PillShape,
                            border = BorderStroke(1.dp, g.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 14.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = if (trimmedQuery.isNotEmpty()) g.brand else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search calls or @username",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(g.brand),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocus)
                                            .testTag("calls_search_input")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        searchOpen = false
                                        searchQuery = ""
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Close search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Quick Call Favorites Strip (derived from real active contacts)
                    if (quickCallPeers.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Quick call",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                quickCallPeers.forEach { peer ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onStartCall(peer.fullName, peer.media) }
                                            .padding(vertical = 4.dp)
                                            .testTag("quick_call_${peer.name.lowercase()}")
                                    ) {
                                        Box(modifier = Modifier.size(48.dp)) {
                                            TalqentAvatar(
                                                initials = peer.initials,
                                                tone = peer.tone,
                                                size = 48.dp
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(g.brand)
                                                    .border(2.dp, g.canvas, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (peer.media == "video") Icons.Rounded.Videocam else Icons.Rounded.Call,
                                                    contentDescription = null,
                                                    tint = g.onBrand,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = peer.name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Filter Chips: All / Missed / Incoming / Outgoing (hidden cleanly when search is open)
                    AnimatedVisibility(
                        visible = !searchOpen,
                        enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(110))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "all" to "All",
                                "missed" to "Missed",
                                "incoming" to "Incoming",
                                "outgoing" to "Outgoing"
                            ).forEach { (key, label) ->
                                TalqentFilterChip(
                                    label = label,
                                    selected = filter == key,
                                    onClick = { filter = key },
                                    testTag = "calls_filter_$key"
                                )
                            }
                        }
                    }
                }
                if (isRefreshing || (searchOpen && liveSearchState.isSearching)) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = g.brand,
                        trackColor = g.glassDivider
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(g.glassDivider)
                    )
                }
            }

            // Seamless Full-Height Frosted Glass Call History Sheet (flush to bottom edge)
            ResponsiveGlassContainer(
                maxWidth = 640.dp,
                fillHeight = true,
                modifier = Modifier.weight(1f)
            ) {
                SeamlessGlassSheet(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, top = 10.dp)
                ) {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 112.dp)
                        ) {
                        if (filtered.isEmpty() && remoteDirectoryPeers.isEmpty()) {
                            item(key = "calls_empty_state") {
                                val isFiltering = searchQuery.isNotBlank() || filter != "all"
                                Box(
                                    modifier = Modifier
                                        .fillParentMaxSize()
                                        .padding(bottom = 84.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TalqentEmptyState(
                                        icon = Icons.Rounded.Call,
                                        title = if (isFiltering) "No matching calls" else "No calls yet",
                                        subtitle = if (isFiltering) {
                                            "Try another name, @username, or reset your call filter."
                                        } else {
                                            "Your voice and video calls will appear cleanly here."
                                        },
                                        actionLabel = if (isFiltering) "Reset filters" else "Open dialpad",
                                        onAction = {
                                            if (isFiltering) {
                                                searchQuery = ""
                                                filter = "all"
                                            } else {
                                                onOpenDialpad()
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            if (todayCalls.isNotEmpty()) {
                                item(key = "calls_today_hdr") {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                items(todayCalls.distinctBy { it.id }, key = { "today_${it.id}" }) { call ->
                                    CallHistoryRow(call = call, query = trimmedQuery, onStartCall = onStartCall)
                                    if (call.id != todayCalls.last().id) GlassDivider()
                                }
                            }
                            if (earlierCalls.isNotEmpty()) {
                                item(key = "calls_earlier_hdr") {
                                    if (todayCalls.isNotEmpty()) Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Earlier",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                items(earlierCalls.distinctBy { it.id }, key = { "earlier_${it.id}" }) { call ->
                                    CallHistoryRow(call = call, query = trimmedQuery, onStartCall = onStartCall)
                                    if (call.id != earlierCalls.last().id) GlassDivider()
                                }
                            }
                            if (remoteDirectoryPeers.isNotEmpty()) {
                                item(key = "calls_directory_hdr") {
                                    if (filtered.isNotEmpty()) Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "People & @usernames",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                                items(remoteDirectoryPeers.distinctBy { "${it.code}_${it.username}" }, key = { "dir_${it.code}_${it.username}" }) { agent ->
                                    val label = agent.name.ifBlank { "@${TalqentValidation.normalizeUsername(agent.username)}" }
                                    val handleSub = agent.username.takeIf { it.isNotBlank() }?.let { "@${TalqentValidation.normalizeUsername(it)}" }.orEmpty()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .liquidTouch(pressScale = 0.982f, onClick = { onStartCall(label, "voice") })
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TalqentAvatar(
                                            initials = label.take(2).uppercase(),
                                            tone = "teal",
                                            size = 44.dp
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = highlightSearchMatch(label, trimmedQuery, g.brand),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (handleSub.isNotBlank()) {
                                                Text(
                                                    text = highlightSearchMatch(handleSub, trimmedQuery.removePrefix("@"), g.brand),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(onClick = { onStartCall(label, "voice") }) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Voice call $label", tint = g.brand, modifier = Modifier.size(20.dp))
                                        }
                                        IconButton(onClick = { onStartCall(label, "video") }) {
                                            Icon(Icons.Rounded.Videocam, contentDescription = "Video call $label", tint = g.brand, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    GlassDivider()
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
private fun CallHistoryRow(
    call: CallLog,
    query: String = "",
    onStartCall: (String, String) -> Unit
) {
    val g = LocalTalqentGlass.current
    val isMissed = call.direction == "missed"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .liquidTouch(pressScale = 0.982f, onClick = { onStartCall(call.peerName, call.mediaType) })
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TalqentAvatar(
            initials = call.avatarInitials,
            tone = call.avatarTone,
            size = 44.dp,
            online = false
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = if (query.isNotBlank() && !isMissed) highlightSearchMatch(call.peerName, query, g.brand) else AnnotatedString(call.peerName),
                style = MaterialTheme.typography.titleMedium,
                color = if (isMissed) g.danger else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = when (call.direction) {
                        "missed" -> Icons.AutoMirrored.Rounded.CallMissed
                        "incoming" -> Icons.AutoMirrored.Rounded.CallReceived
                        else -> Icons.AutoMirrored.Rounded.CallMade
                    },
                    contentDescription = call.direction,
                    tint = if (isMissed) g.danger else g.brand,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isMissed) "Missed · ${call.timeLabel}"
                    else "${call.timeLabel} · ${call.durationLabel}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = if (isMissed) g.danger else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = { onStartCall(call.peerName, call.mediaType) }) {
            Icon(
                imageVector = if (call.mediaType == "video") Icons.Rounded.Videocam else Icons.Rounded.Call,
                contentDescription = "Call ${call.peerName}",
                tint = g.brand,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

/** Screen 2: Active Call */
@Composable
fun ActiveCallScreen(
    peerName: String,
    mediaType: String,
    callSession: ActiveCallSession = ActiveCallSession(),
    onToggleMute: (Boolean) -> Unit = {},
    onToggleVideo: (Boolean) -> Unit = {},
    onEndCall: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    var muted by remember(callSession.muted) { mutableStateOf(callSession.muted) }
    var speaker by remember { mutableStateOf(mediaType == "video") }
    var videoOn by remember(callSession.video) { mutableStateOf(callSession.video || mediaType == "video") }
    var seconds by remember { mutableIntStateOf(0) }

    val statusText = when (callSession.status) {
        "error" -> callSession.detail.ifBlank { "Unable to reach call server" }
        "starting" -> "Contacting call server…"
        "ringing" -> if (callSession.turnAvailable) "Ringing · TURN ready" else "Ringing · STUN"
        "signaled" -> callSession.detail.ifBlank { "Signaling live" }
        "live" -> "Connected"
        "ended" -> callSession.detail.ifBlank { "Call ended" }
        else -> if (videoOn) "Video call" else "Voice call"
    }

    LaunchedEffect(callSession.status) {
        while (callSession.status != "error" && callSession.status != "ended") {
            delay(1000L)
            seconds += 1
        }
    }

    val durationText = "%02d:%02d".format(seconds / 60, seconds % 60)

    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 12.dp)) {
                Text(
                    text = if (callSession.status == "error") "Call Failed" else if (videoOn) "Video Call" else "Voice Call",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (callSession.status == "error") g.danger else g.brand
                )
                Spacer(Modifier.height(6.dp))
                Text(peerName, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (callSession.status == "ringing" || callSession.status == "live" || callSession.status == "signaled") "$statusText · $durationText" else statusText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (callSession.status == "error") g.danger else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (callSession.turnAvailable || callSession.sfuConfigured) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = buildList {
                            if (callSession.turnAvailable) add("TURN active")
                            if (callSession.sfuConfigured) add("SFU ready")
                        }.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = g.onlineGreen
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background((if (callSession.status == "error") g.danger else g.brand).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                TalqentAvatar(
                    peerName.take(2),
                    if (callSession.status == "error") "terracotta" else "teal",
                    128.dp,
                    online = callSession.status == "ringing" || callSession.status == "live" || callSession.status == "signaled",
                    frameStyle = "obsidian_ring"
                )
            }

            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 32.dp, contentPadding = PaddingValues(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CallControlOrb(if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, "Mute", active = muted) {
                        val next = !muted
                        muted = next
                        onToggleMute(next)
                    }
                    CallControlOrb(Icons.Rounded.VolumeUp, "Speaker", active = speaker) { speaker = !speaker }
                    CallControlOrb(if (videoOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff, "Video", active = videoOn) {
                        val next = !videoOn
                        videoOn = next
                        onToggleVideo(next)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onEndCall(durationText) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("end_call_btn"),
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = g.danger, contentColor = g.onBrand)
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "End call")
                    Spacer(Modifier.width(8.dp))
                    Text("End Call")
                }
            }
        }
    }
}

@Composable
private fun CallControlOrb(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) g.brand else g.glassPill,
            modifier = Modifier.size(58.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = if (active) g.onBrand else MaterialTheme.colorScheme.onSurface)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

/** Screen 20: Dialpad */
@Composable
fun DialpadScreen(onCallNumber: (String, String) -> Unit, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    var number by remember { mutableStateOf("") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Dialpad", "Direct Talqent voice & video", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = number.ifBlank { "Enter number or handle" },
                    style = if (number.isBlank()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                    color = if (number.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("*", "0", "#")).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            row.forEach { d ->
                                Surface(
                                    onClick = { if (number.length < 18) number += d },
                                    shape = CircleShape,
                                    color = g.glassPill,
                                    border = BorderStroke(1.dp, g.glassBorder),
                                    modifier = Modifier
                                        .size(72.dp)
                                        .testTag("dial_$d")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(d, style = MaterialTheme.typography.headlineMedium)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                        val canDial = number.isNotBlank()
                        Surface(
                            onClick = { if (canDial) onCallNumber(number.trim(), "video") },
                            shape = CircleShape,
                            color = g.glassPill,
                            modifier = Modifier
                                .size(64.dp)
                                .testTag("dial_video_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Videocam, contentDescription = "Video call", tint = if (canDial) g.brand else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            onClick = { if (canDial) onCallNumber(number.trim(), "voice") },
                            shape = CircleShape,
                            color = if (canDial) g.brand else g.glassDivider,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("dial_voice_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Call, contentDescription = "Call", tint = if (canDial) g.onBrand else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
                            }
                        }
                        IconButton(onClick = { if (number.isNotEmpty()) number = number.dropLast(1) }, modifier = Modifier.size(64.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                        }
                    }
                }
            }
        }
    }
}

/** Screen 27: Group Call */
@Composable
fun GroupCallScreen(
    roomTitle: String,
    localDisplayName: String = "You",
    callSession: ActiveCallSession = ActiveCallSession(),
    onToggleMute: (Boolean) -> Unit = {},
    onToggleHand: (Boolean) -> Unit = {},
    onHostControl: (action: String, code: String?, flag: Boolean?) -> Unit = { _, _, _ -> },
    onDecideWaitlist: (code: String, admit: Boolean) -> Unit = { _, _ -> },
    onToggleRecording: (Boolean) -> Unit = {},
    onEndForAll: () -> Unit = {},
    onLeave: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val muted = callSession.muted
    val handRaised = callSession.handRaised
    val localInit = localDisplayName.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifBlank { "YO" }
    val remoteParticipants = callSession.participants
    val displayMembers = remember(remoteParticipants, localDisplayName, localInit) {
        if (remoteParticipants.isNotEmpty()) {
            remoteParticipants.map { Triple(it.name, it.name.take(2).uppercase(), if (it.isHost) "teal" else "slate") }
        } else {
            listOf(Triple(localDisplayName.ifBlank { "You" }, localInit, "teal"))
        }
    }
    val subStatus = when {
        callSession.waitingInRoom -> "Waiting for host to admit you…"
        callSession.status == "ended" -> callSession.detail.ifBlank { "Meeting ended" }
        callSession.sfuSessionId.isNotBlank() -> "${displayMembers.size} connected · SFU live"
        callSession.turnAvailable -> "${displayMembers.size} in room · TURN ready"
        else -> callSession.detail.ifBlank { "${displayMembers.size} in room" }
    }
    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(roomTitle, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (callSession.recordingActive) {
                        GlassPill { Text("REC notice", style = MaterialTheme.typography.labelSmall, color = g.danger) }
                    } else if (handRaised) {
                        GlassPill { Text("Hand Raised", style = MaterialTheme.typography.labelSmall, color = g.warning) }
                    }
                }
                if (callSession.isHost && callSession.waitlist.isNotEmpty()) {
                    GlassPanel(contentPadding = PaddingValues(12.dp)) {
                        Text("Waiting room (${callSession.waitlist.size})", style = MaterialTheme.typography.labelMedium, color = g.brand)
                        Spacer(Modifier.height(6.dp))
                        callSession.waitlist.forEach { guest ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(guest.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onDecideWaitlist(guest.code, false) }) {
                                    Text("Reject", color = g.danger)
                                }
                                Button(
                                    onClick = { onDecideWaitlist(guest.code, true) },
                                    shape = PillShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Admit", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                displayMembers.take(6).chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { (name, init, tone) ->
                            GlassPanel(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f),
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        TalqentAvatar(init, tone, 64.dp, online = true)
                                        Spacer(Modifier.height(10.dp))
                                        Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (callSession.isHost) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassPill(onClick = { onHostControl(if (callSession.locked) "unlock" else "lock", null, null) }) {
                            Text(if (callSession.locked) "Unlock" else "Lock", style = MaterialTheme.typography.labelMedium)
                        }
                        GlassPill(onClick = { onHostControl("mute-all", null, null) }) {
                            Text("Mute all", style = MaterialTheme.typography.labelMedium)
                        }
                        GlassPill(onClick = { onToggleRecording(!callSession.recordingActive) }) {
                            Text(if (callSession.recordingActive) "Stop notice" else "REC notice", style = MaterialTheme.typography.labelMedium)
                        }
                        GlassPill(onClick = onEndForAll) {
                            Text("End all", style = MaterialTheme.typography.labelMedium, color = g.danger)
                        }
                    }
                }
                GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 30.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        CallControlOrb(if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, "Mute", muted) { onToggleMute(!muted) }
                        CallControlOrb(Icons.Rounded.PanTool, "Raise", handRaised) { onToggleHand(!handRaised) }
                        Surface(
                            onClick = onLeave,
                            shape = CircleShape,
                            color = g.danger,
                            modifier = Modifier
                                .size(58.dp)
                                .testTag("leave_group_call_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CallEnd, contentDescription = "Leave", tint = g.onBrand)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 55: Talqent — Video (Glass) — exact layout parity */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoScreen(
    meetings: List<Meeting>,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onJoinRoom: (String) -> Unit,
    onOpenMeetings: () -> Unit,
    onOpenScheduleMeeting: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var filter by remember { mutableStateOf("all") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val trimmedQuery = searchQuery.trim()
    var showLinkDialog by remember { mutableStateOf(false) }
    var meetingLink by remember { mutableStateOf("") }
    var linkError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            delay(if (g.reduceMotion) 100L else 220L)
            runCatching { searchFocus.requestFocus() }
        }
    }

    val filteredMeetings = remember(meetings, trimmedQuery) {
        if (trimmedQuery.isEmpty()) meetings
        else meetings.filter {
            it.title.contains(trimmedQuery, ignoreCase = true) ||
                it.hostName.contains(trimmedQuery, ignoreCase = true) ||
                it.scheduleLabel.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val scheduledMeetings = remember(filteredMeetings) {
        filteredMeetings.filter {
            val s = it.status.lowercase()
            s != "completed" && s != "ended" && s != "past" && s != "recent"
        }
    }
    val pastMeetings = remember(filteredMeetings) {
        filteredMeetings.filter {
            val s = it.status.lowercase()
            s == "completed" || s == "ended" || s == "past" || s == "recent"
        }
    }

    if (showLinkDialog) {
        val parsed = TalqentValidation.extractMeetingCodeFromUrl(meetingLink)
        AlertDialog(
            onDismissRequest = {
                showLinkDialog = false
                linkError = null
            },
            title = { Text("Join meeting by link") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = meetingLink,
                        onValueChange = {
                            meetingLink = it
                            linkError = null
                        },
                        placeholder = { Text("https://chat.coinivo.bond/join/...") },
                        isError = linkError != null || (meetingLink.isNotBlank() && parsed == null),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_link_input")
                    )
                    val errText = linkError ?: if (meetingLink.isNotBlank() && parsed == null) {
                        "Paste a valid meeting URL (https://chat.coinivo.bond/join/...)."
                    } else null
                    if (!errText.isNullOrBlank()) {
                        Text(errText, style = MaterialTheme.typography.bodySmall, color = g.danger)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = TalqentValidation.extractMeetingCodeFromUrl(meetingLink)
                        if (code == null) {
                            linkError = "Paste a valid meeting URL."
                            return@Button
                        }
                        showLinkDialog = false
                        meetingLink = ""
                        linkError = null
                        onJoinRoom(code)
                    },
                    enabled = parsed != null,
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand),
                    modifier = Modifier.testTag("video_join_btn")
                ) { Text("Join") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showLinkDialog = false
                    linkError = null
                }) { Text("Cancel") }
            }
        )
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Glass Header + Search + Instant Meeting Card + Filter Chips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Meet",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    searchOpen = !searchOpen
                                    if (!searchOpen) searchQuery = ""
                                },
                                modifier = Modifier.testTag("video_search_toggle")
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = "Search meetings",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { showLinkDialog = true },
                                modifier = Modifier.testTag("video_link_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.Link,
                                    contentDescription = "Join meeting by link",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onOpenScheduleMeeting,
                                modifier = Modifier.testTag("video_schedule_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.VideoCall,
                                    contentDescription = "Schedule meeting",
                                    tint = g.brand
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = searchOpen,
                        enter = expandVertically(tween(if (g.reduceMotion) 140 else 250, easing = FastOutSlowInEasing)) +
                            fadeIn(tween(if (g.reduceMotion) 120 else 200)),
                        exit = shrinkVertically(tween(if (g.reduceMotion) 120 else 190, easing = FastOutSlowInEasing)) +
                            fadeOut(tween(140))
                    ) {
                        Surface(
                            color = g.glassPill,
                            shape = PillShape,
                            border = BorderStroke(1.dp, g.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 14.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = if (trimmedQuery.isNotEmpty()) g.brand else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search meetings",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(g.brand),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(searchFocus)
                                            .testTag("video_search_input")
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        searchOpen = false
                                        searchQuery = ""
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Close search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Instant Meeting Action Card (URL link join, no raw room IDs)
                    GlassPanel(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Start a meeting",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Create a room or join with a meeting link",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(g.avatarTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = g.avatarInk,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onOpenScheduleMeeting,
                                shape = PillShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("start_instant_room_btn"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = g.brand,
                                    contentColor = g.onBrand
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("New meeting", style = MaterialTheme.typography.labelLarge)
                            }
                            GlassPill(
                                onClick = { showLinkDialog = true },
                                testTag = "video_open_link_btn",
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Join with link",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Filter Chips: All / Scheduled / Recent (hidden cleanly when search is open)
                    AnimatedVisibility(
                        visible = !searchOpen,
                        enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
                        exit = shrinkVertically(tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(110))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "all" to "All",
                                "upcoming" to "Scheduled",
                                "recent" to "Recent"
                            ).forEach { (key, label) ->
                                TalqentFilterChip(
                                    label = label,
                                    selected = filter == key,
                                    onClick = { filter = key },
                                    testTag = "video_filter_$key"
                                )
                            }
                        }
                    }
                }
                if (isRefreshing) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = g.brand,
                        trackColor = g.glassDivider
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(g.glassDivider)
                    )
                }
            }

            // Seamless Full-Height Frosted Glass Meetings Sheet (flush to bottom edge, meetings ONLY)
            ResponsiveGlassContainer(
                maxWidth = 640.dp,
                fillHeight = true,
                modifier = Modifier.weight(1f)
            ) {
                SeamlessGlassSheet(
                    cornerRadius = 26.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp, top = 10.dp)
                ) {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val shownMeetings = when (filter) {
                            "upcoming" -> scheduledMeetings
                            "recent" -> pastMeetings
                            else -> filteredMeetings
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 112.dp)
                        ) {
                            if (shownMeetings.isEmpty()) {
                                item(key = "meet_empty") {
                                    val isSearching = trimmedQuery.isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .fillParentMaxSize()
                                            .padding(bottom = 84.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        TalqentEmptyState(
                                            icon = Icons.Rounded.Videocam,
                                            title = when {
                                                isSearching -> "No matching meetings"
                                                filter == "recent" -> "No past meetings"
                                                else -> "No meetings yet"
                                            },
                                            subtitle = when {
                                                isSearching -> "Try another meeting title or clear your search."
                                                filter == "recent" -> "Completed meetings will appear here."
                                                else -> "Create a meeting above or join with a link."
                                            },
                                            actionLabel = if (isSearching) "Clear search" else if (filter == "recent") null else "Schedule meeting",
                                            onAction = when {
                                                isSearching -> { { searchQuery = "" } }
                                                filter == "recent" -> null
                                                else -> onOpenScheduleMeeting
                                            }
                                        )
                                    }
                                }
                            } else {
                                item(key = "meet_section_hdr") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            when (filter) {
                                                "upcoming" -> "Scheduled meetings"
                                                "recent" -> "Past meetings"
                                                else -> "Meetings"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "View all",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = g.brand,
                                            modifier = Modifier
                                                .clickable(onClick = onOpenMeetings)
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                items(
                                    items = shownMeetings.distinctBy { it.id.ifBlank { it.title } },
                                    key = { "meet_${it.id.ifBlank { it.title }}" }
                                ) { m ->
                                    val idx = shownMeetings.indexOf(m)
                                    val primaryJoin = idx == 0 || m.status == "live"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onJoinRoom(m.title) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TalqentAvatar(
                                            initials = m.title.take(1).uppercase(),
                                            tone = if (primaryJoin) "teal" else "silver",
                                            size = 44.dp,
                                            online = m.status == "live"
                                        )
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = if (trimmedQuery.isNotEmpty()) highlightSearchMatch(m.title, trimmedQuery, g.brand) else AnnotatedString(m.title),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${m.scheduleLabel} · ${m.participantsCount} people",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(PillShape)
                                                .clickable { onJoinRoom(m.title) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                color = if (primaryJoin) g.brand else g.glassPill,
                                                shape = PillShape,
                                                border = if (primaryJoin) null else BorderStroke(1.dp, g.glassBorder)
                                            ) {
                                                Text(
                                                    "Join",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (primaryJoin) g.onBrand else g.brand,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (idx < shownMeetings.lastIndex) GlassDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 37: Meetings Directory */
@Composable
fun MeetingsScreen(
    meetings: List<Meeting>,
    onJoinRoom: (String) -> Unit,
    onCopyNotice: (String) -> Unit = {},
    onOpenSchedule: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val clipboard = LocalClipboardManager.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Meetings", "${meetings.size} meetings", onBack = onBack) {
                IconButton(onClick = onOpenSchedule, modifier = Modifier.testTag("meetings_add_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Schedule meeting", tint = g.brand)
                }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (meetings.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Videocam,
                                title = "No scheduled meetings",
                                subtitle = "Tap + to schedule a meeting and generate an invite link.",
                                actionLabel = "Schedule meeting",
                                onAction = onOpenSchedule
                            )
                        }
                    }
                } else {
                    items(
                        meetings.distinctBy { it.id.ifBlank { it.hashCode().toString() } },
                        key = { it.id.ifBlank { it.hashCode().toString() } }
                    ) { m ->
                        val meetUrl = TalqentBackendConfig.meetingUrl(m.code.ifBlank { m.id })
                        GlassPanel {
                            Text(m.title, style = MaterialTheme.typography.titleMedium)
                            Text("Host: ${m.hostName} · ${m.scheduleLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = meetUrl,
                                    style = MonoLabelStyle,
                                    color = g.brand,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(meetUrl))
                                    onCopyNotice("Meeting link copied")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy meeting link", tint = g.brand, modifier = Modifier.size(18.dp))
                                }
                                GlassPill(onClick = { onJoinRoom(m.title) }) {
                                    Text("Join", style = MaterialTheme.typography.labelLarge, color = g.brand)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 46: Schedule Meeting */
@Composable
fun ScheduleMeetingScreen(
    onCreate: (String, String, String) -> Unit,
    onCreateAsync: ((String, String, String, (Boolean, Meeting?, String?) -> Unit) -> Unit)? = null,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var title by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("Tomorrow · 4:00 PM") }
    var notes by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Schedule Meeting", "Creates a server-backed meeting link", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel {
                    OutlinedTextField(
                        title,
                        {
                            title = it
                            errorMsg = null
                        },
                        label = { Text("Meeting title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("meeting_title_input"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(schedule, { schedule = it }, label = { Text("Date & time") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(notes, { notes = it }, label = { Text("Agenda or notes") }, modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(14.dp))
                    if (!errorMsg.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = g.danger)
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val cleanTitle = title.trim().ifBlank { "Talqent Sync" }
                            if (onCreateAsync != null) {
                                busy = true
                                errorMsg = null
                                onCreateAsync(cleanTitle, schedule, notes) { ok, _, err ->
                                    busy = false
                                    if (ok) onBack() else errorMsg = err ?: "Could not create meeting."
                                }
                            } else {
                                onCreate(cleanTitle, schedule, notes)
                                onBack()
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_meeting_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = g.onBrand)
                        } else {
                            Text("Create Meeting")
                        }
                    }
                }
            }
        }
    }
}
