package com.example.ui.screens.calls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CallLog
import com.example.data.model.Meeting
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.MascotMood
import com.example.ui.components.ResponsiveGlassContainer
import com.example.ui.components.TalqentAnimatedMascot
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.TalqentFilterChip
import com.example.ui.components.TalqentMascotState
import com.example.ui.components.liquidTouch
import com.example.ui.components.rememberDebouncedText
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape
import kotlinx.coroutines.delay

private data class QuickCallPeer(
    val name: String,
    val fullName: String,
    val initials: String,
    val tone: String,
    val media: String
)

/** Screen 11: Talqent — Calls (Glass) — exact layout parity */
@Composable
fun CallsScreen(
    calls: List<CallLog>,
    conversations: List<com.example.data.model.Conversation> = emptyList(),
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
    val debouncedQuery = rememberDebouncedText(searchQuery, 220L)

    val filtered = remember(calls, filter, debouncedQuery) {
        calls.filter { call ->
            val matchFilter = when (filter) {
                "missed" -> call.direction == "missed"
                "incoming" -> call.direction == "incoming"
                "outgoing" -> call.direction == "outgoing"
                else -> true
            }
            val matchSearch = debouncedQuery.isBlank() ||
                call.peerName.contains(debouncedQuery, ignoreCase = true)
            matchFilter && matchSearch
        }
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
                        .animateContentSize()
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

                    // Collapsible Search Bar (hidden by default for cleaner Calls header)
                    AnimatedVisibility(visible = searchOpen) {
                        Surface(
                            color = g.glassPill,
                            shape = PillShape,
                            border = BorderStroke(1.dp, g.glassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search calls",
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

                    // Filter Chips: All / Missed / Incoming / Outgoing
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(g.glassDivider)
                )
            }

            // Grouped Frosted Glass Call History Card (Today + Earlier)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 112.dp)
            ) {
                item {
                    ResponsiveGlassContainer(maxWidth = 640.dp) {
                    GlassPanel(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            val isFiltering = searchQuery.isNotBlank() || filter != "all"
                            TalqentMascotState(
                                mood = if (isFiltering) MascotMood.CURIOUS else MascotMood.QUIET,
                                title = if (isFiltering) "No matching calls" else "No calls yet",
                                subtitle = if (isFiltering) {
                                    "Try another name or clear your call filter."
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
                                },
                                mascotSize = 88.dp
                            )
                        } else {
                            if (todayCalls.isNotEmpty()) {
                                Text(
                                    text = "Today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                                todayCalls.forEachIndexed { idx, call ->
                                    CallHistoryRow(call = call, onStartCall = onStartCall)
                                    if (idx < todayCalls.lastIndex) GlassDivider()
                                }
                            }
                            if (earlierCalls.isNotEmpty()) {
                                if (todayCalls.isNotEmpty()) Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Earlier",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                                earlierCalls.forEachIndexed { idx, call ->
                                    CallHistoryRow(call = call, onStartCall = onStartCall)
                                    if (idx < earlierCalls.lastIndex) GlassDivider()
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
                text = call.peerName,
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
    onEndCall: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(mediaType == "video") }
    var videoOn by remember { mutableStateOf(mediaType == "video") }
    var seconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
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
                Text(if (videoOn) "Encrypted Video Call" else "Encrypted Voice Call", style = MaterialTheme.typography.labelMedium, color = g.brand)
                Spacer(Modifier.height(6.dp))
                Text(peerName, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(4.dp))
                Text(durationText, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Box(
                modifier = Modifier
                    .size(180.dp)
                    .clip(CircleShape)
                    .background(g.brand.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                TalqentAvatar(peerName.take(2), "teal", 128.dp, online = true, frameStyle = "obsidian_ring")
            }

            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 32.dp, contentPadding = PaddingValues(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    CallControlOrb(if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, "Mute", active = muted) { muted = !muted }
                    CallControlOrb(Icons.Rounded.VolumeUp, "Speaker", active = speaker) { speaker = !speaker }
                    CallControlOrb(if (videoOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff, "Video", active = videoOn) { videoOn = !videoOn }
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
    onLeave: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var muted by remember { mutableStateOf(false) }
    var handRaised by remember { mutableStateOf(false) }
    val localInit = localDisplayName.split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .take(2)
        .joinToString("")
        .ifBlank { "YO" }
    val members = listOf(
        Triple(localDisplayName.ifBlank { "You" }, localInit, "teal")
    )
    GlassCanvas {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(roomTitle, style = MaterialTheme.typography.headlineSmall)
                    Text("${members.size} participants · Live", style = MaterialTheme.typography.bodySmall, color = g.onlineGreen)
                }
                if (handRaised) {
                    GlassPill { Text("Hand Raised", style = MaterialTheme.typography.labelSmall, color = g.warning) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                members.chunked(2).forEach { pair ->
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

            GlassPanel(modifier = Modifier.fillMaxWidth(), cornerRadius = 30.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    CallControlOrb(if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, "Mute", muted) { muted = !muted }
                    CallControlOrb(Icons.Rounded.PanTool, "Raise", handRaised) { handRaised = !handRaised }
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

/** Screen 55: Talqent — Video (Glass) — exact layout parity */
@Composable
fun VideoScreen(
    meetings: List<Meeting>,
    videoCalls: List<CallLog> = emptyList(),
    onJoinRoom: (String) -> Unit,
    onOpenMeetings: () -> Unit,
    onOpenScheduleMeeting: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var filter by remember { mutableStateOf("all") }
    var showCodeDialog by remember { mutableStateOf(false) }
    var roomCode by remember { mutableStateOf("") }

    if (showCodeDialog) {
        AlertDialog(
            onDismissRequest = { showCodeDialog = false },
            title = { Text("Join with code") },
            text = {
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = { roomCode = it },
                    placeholder = { Text("tlq-room-42") },
                    singleLine = true,
                    textStyle = MonoLabelStyle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_code_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCodeDialog = false
                        onJoinRoom(roomCode.ifBlank { "Talqent Room" })
                    },
                    shape = PillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand),
                    modifier = Modifier.testTag("video_join_btn")
                ) { Text("Join") }
            },
            dismissButton = {
                TextButton(onClick = { showCodeDialog = false }) { Text("Cancel") }
            }
        )
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Glass Header + Instant Meeting Card + Filter Chips (bottom hairline only)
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
                            "Video",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showCodeDialog = true },
                                modifier = Modifier.testTag("video_qr_code_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Join with code",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onOpenScheduleMeeting,
                                modifier = Modifier.testTag("video_schedule_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.VideoCall,
                                    contentDescription = "Schedule video room",
                                    tint = g.brand
                                )
                            }
                        }
                    }

                    // Instant Meeting Action Card (exact HTML anatomy)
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
                                    "Start a video room",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Create an instant link or join by code",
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
                                onClick = { onJoinRoom("Instant Room") },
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
                                Text("New room", style = MaterialTheme.typography.labelLarge)
                            }
                            GlassPill(
                                onClick = { showCodeDialog = true },
                                testTag = "video_open_code_btn",
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Join code",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Filter Chips: All / Scheduled / Recent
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(g.glassDivider)
                )
            }

            // Frosted Glass Video Rooms & Recent List (unified layout without dock overlap or icon clipping)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 124.dp)
            ) {
                item {
                    ResponsiveGlassContainer(maxWidth = 640.dp) {
                    GlassPanel(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        val bothEmptyInAll = filter == "all" && meetings.isEmpty() && videoCalls.isEmpty()
                        if (bothEmptyInAll) {
                            TalqentMascotState(
                                mood = MascotMood.QUIET,
                                title = "No rooms or video calls yet",
                                subtitle = "Start a new room above or schedule one for later.",
                                actionLabel = "Schedule room",
                                onAction = onOpenScheduleMeeting,
                                mascotSize = 86.dp
                            )
                        } else {
                        if (filter != "recent") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Upcoming",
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
                            if (meetings.isEmpty()) {
                                TalqentMascotState(
                                    mood = MascotMood.CURIOUS,
                                    title = "No scheduled rooms",
                                    subtitle = "Create a room or schedule one for later.",
                                    actionLabel = "Schedule room",
                                    onAction = onOpenScheduleMeeting,
                                    mascotSize = 82.dp
                                )
                            } else {
                                meetings.forEachIndexed { idx, m ->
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
                                                m.title,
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
                                    if (idx < meetings.lastIndex) GlassDivider()
                                }
                            }
                        }

                        if (filter != "upcoming") {
                            if (filter == "all") Spacer(Modifier.height(10.dp))
                            Text(
                                "Recent",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            if (videoCalls.isEmpty()) {
                                TalqentMascotState(
                                    mood = MascotMood.QUIET,
                                    title = "No recent video calls",
                                    subtitle = "Start a new room or video call from a chat to see history here.",
                                    mascotSize = 80.dp
                                )
                            } else {
                                videoCalls.forEachIndexed { idx, r ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { onJoinRoom(r.peerName) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TalqentAvatar(r.avatarInitials, r.avatarTone, 44.dp)
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                r.peerName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${r.timeLabel} · ${r.durationLabel}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { onJoinRoom(r.peerName) }) {
                                            Icon(
                                                Icons.Rounded.Videocam,
                                                contentDescription = "Video call ${r.peerName}",
                                                tint = g.brand,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                    if (idx < videoCalls.lastIndex) GlassDivider()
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

/** Screen 37: Meetings Directory */
@Composable
fun MeetingsScreen(
    meetings: List<Meeting>,
    onJoinRoom: (String) -> Unit,
    onOpenSchedule: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Meetings", "${meetings.size} rooms scheduled", onBack = onBack) {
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
                                subtitle = "Tap + to schedule a calm Talqent room.",
                                actionLabel = "Schedule room",
                                onAction = onOpenSchedule
                            )
                        }
                    }
                } else {
                    items(meetings, key = { it.id.ifBlank { it.hashCode().toString() } }) { m ->
                        GlassPanel {
                            Text(m.title, style = MaterialTheme.typography.titleMedium)
                            Text("Host: ${m.hostName} · ${m.scheduleLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(m.code, style = MonoLabelStyle, color = g.brand)
                                GlassPill(onClick = { onJoinRoom(m.title) }) {
                                    Text("Enter Room", style = MaterialTheme.typography.labelLarge, color = g.brand)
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
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var title by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("Tomorrow · 4:00 PM") }
    var notes by remember { mutableStateOf("") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Schedule Meeting", "Create a calm video room", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel {
                    OutlinedTextField(title, { title = it }, label = { Text("Meeting title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("meeting_title_input"), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(schedule, { schedule = it }, label = { Text("Date & time") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(notes, { notes = it }, label = { Text("Agenda or notes") }, modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onCreate(title.ifBlank { "Talqent Sync" }, schedule, notes)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_meeting_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) { Text("Create Meeting Room") }
                }
            }
        }
    }
}
