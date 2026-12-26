package com.example.ui.screens.chats

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminLogEntry
import com.example.data.model.BroadcastList
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.JoinRequest
import com.example.data.model.ScheduledMessage
import com.example.data.model.StatusPost
import com.example.data.model.UiState
import com.example.data.remote.RemoteSearchAgent
import com.example.data.remote.RemoteSearchChat
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.highlightSearchMatch
import com.example.ui.theme.AccentSage
import com.example.ui.theme.AccentSlate
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.viewmodel.LiveSearchUiState
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape
import com.example.ui.viewmodel.TalqentValidation

/** Screen 5: Archived Chats */
@Composable
fun ArchivedChatsScreen(
    conversations: List<Conversation>,
    onOpenChat: (String) -> Unit,
    onUnarchive: (String) -> Unit,
    onBack: () -> Unit
) {
    val archived = conversations.filter { it.archived }
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Archived Chats", "${archived.size} quiet threads", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        if (archived.isEmpty()) {
                            Text("No archived conversations.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            archived.forEachIndexed { i, c ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenChat(c.id) }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TalqentAvatar(c.avatarInitials, c.avatarTone, 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(c.title, style = MaterialTheme.typography.titleSmall)
                                        Text(c.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onUnarchive(c.id) }, modifier = Modifier.testTag("unarchive_${c.id}")) {
                                        Icon(Icons.Rounded.Unarchive, contentDescription = "Unarchive", tint = g.brand)
                                    }
                                }
                                if (i < archived.lastIndex) GlassDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 30: Hidden Chats */
@Composable
fun HiddenChatsScreen(
    conversations: List<Conversation>,
    onOpenChat: (String) -> Unit,
    onUnhide: (String) -> Unit,
    onBack: () -> Unit
) {
    val hidden = conversations.filter { it.hidden }
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Hidden Chats", "Vault-protected conversations", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        if (hidden.isEmpty()) {
                            Text("No hidden conversations yet.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            hidden.forEachIndexed { i, c ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenChat(c.id) }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TalqentAvatar(c.avatarInitials, c.avatarTone, 44.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(c.title, style = MaterialTheme.typography.titleSmall)
                                        Text(c.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onUnhide(c.id) }, modifier = Modifier.testTag("unhide_${c.id}")) {
                                        Icon(Icons.Rounded.Visibility, contentDescription = "Restore", tint = g.brand)
                                    }
                                }
                                if (i < hidden.lastIndex) GlassDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 22: Drafts */
@Composable
fun DraftsScreen(
    conversations: List<Conversation>,
    onOpenChat: (String) -> Unit,
    onClearDraft: (String) -> Unit,
    onBack: () -> Unit
) {
    val drafts = conversations.filter { it.draftText.isNotBlank() }
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Drafts", "${drafts.size} unsent replies", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        if (drafts.isEmpty()) {
                            Text("All caught up — no unsent drafts.", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            drafts.forEachIndexed { i, c ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenChat(c.id) }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Drafts, contentDescription = null, tint = g.warning)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(c.title, style = MaterialTheme.typography.titleSmall)
                                        Text(c.draftText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                    IconButton(onClick = { onClearDraft(c.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Discard draft", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (i < drafts.lastIndex) GlassDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 47: Scheduled Messages */
@Composable
fun ScheduledMessagesScreen(
    scheduled: List<ScheduledMessage>,
    conversations: List<Conversation> = emptyList(),
    onAdd: (String, String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val availableChats = remember(conversations) {
        conversations.filter { !it.archived && !it.hidden && it.kind != "saved" }
    }
    var selectedConvId by remember(availableChats) { mutableStateOf(availableChats.firstOrNull()?.id ?: "") }
    var recipient by remember(availableChats) { mutableStateOf(availableChats.firstOrNull()?.title ?: "") }
    var text by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("Tomorrow · 9:00 AM") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Scheduled Messages", "${scheduled.size} queued", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel {
                        Text("Schedule a message", style = MaterialTheme.typography.titleMedium)
                        if (availableChats.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableChats.take(8).forEach { c ->
                                    GlassPill(
                                        selected = selectedConvId == c.id,
                                        onClick = {
                                            selectedConvId = c.id
                                            recipient = c.title
                                        }
                                    ) {
                                        Text(
                                            c.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selectedConvId == c.id) g.onBrand else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(recipient, { recipient = it }, label = { Text("Recipient") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(text, { text = it }, label = { Text("Message text") }, modifier = Modifier.fillMaxWidth().testTag("schedule_msg_input"), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(timeLabel, { timeLabel = it }, label = { Text("Send time") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (text.isNotBlank()) {
                                    onAdd(selectedConvId, recipient.ifBlank { "Chat" }, text, timeLabel)
                                    text = ""
                                }
                            },
                            enabled = text.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_scheduled_btn"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                        ) {
                            Icon(Icons.Rounded.ScheduleSend, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Queue Message")
                        }
                    }
                }
                if (scheduled.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.ScheduleSend,
                                title = "No scheduled messages",
                                subtitle = "Queue a message above to remind yourself to send it later."
                            )
                        }
                    }
                } else {
                    items(scheduled, key = { it.id.ifBlank { it.hashCode().toString() } }) { item ->
                        GlassPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(item.recipientName, style = MaterialTheme.typography.titleSmall)
                                    Text(item.scheduledLabel, style = MaterialTheme.typography.labelSmall, color = g.brand)
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDelete(item.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = g.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 49: Starred Messages */
@Composable
fun StarredMessagesScreen(
    starredMessages: List<ChatMessage>,
    conversations: List<Conversation> = emptyList(),
    onOpenChat: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val titleByConv = remember(conversations) { conversations.associateBy({ it.id }, { it.title }) }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Starred Messages", "${starredMessages.size} saved moments", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (starredMessages.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Star,
                                title = "No starred messages",
                                subtitle = "Long-press any message in a chat and tap Star to keep it here."
                            )
                        }
                    }
                } else {
                    items(
                        starredMessages.distinctBy { "${it.conversationId}_${it.id}" },
                        key = { "${it.conversationId}_${it.id}" }
                    ) { msg ->
                        val who = titleByConv[msg.conversationId]
                            ?: msg.senderName.ifBlank { "Chat" }
                        GlassPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (msg.conversationId.isNotBlank()) onOpenChat(msg.conversationId) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, tint = g.warning, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(who, style = MaterialTheme.typography.titleSmall)
                                }
                                Text(msg.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

/** Screen 39: New Group */
@Composable
fun NewGroupScreen(
    conversations: List<Conversation> = emptyList(),
    onCreateGroup: (String, String, List<String>) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var memberCodesInput by remember { mutableStateOf("") }
    val directPeers = remember(conversations) {
        conversations.filter { it.kind == "direct" && !it.archived && !it.hidden }
    }
    var selected by remember { mutableStateOf(emptySet<String>()) }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("New Group", "${selected.size} selected", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel {
                        OutlinedTextField(name, { name = it }, label = { Text("Group name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("new_group_name_input"), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(description, { description = it }, label = { Text("Topic / description") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = memberCodesInput,
                            onValueChange = { memberCodesInput = it },
                            label = { Text("Invite @usernames (optional, comma-separated)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
                if (directPeers.isNotEmpty()) {
                    item {
                        GlassPanel(contentPadding = PaddingValues(8.dp)) {
                            directPeers.forEachIndexed { idx, peer ->
                                val isSel = selected.contains(peer.id)
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        selected = if (isSel) selected - peer.id else selected + peer.id
                                    }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TalqentAvatar(peer.avatarInitials.ifBlank { peer.title.take(2) }, peer.avatarTone, 42.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(peer.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Box(
                                        modifier = Modifier.size(26.dp).clip(CircleShape).background(if (isSel) g.brand else g.glassDivider),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSel) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = g.onBrand, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < directPeers.lastIndex) GlassDivider()
                            }
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                val parsedCodes = memberCodesInput
                                    .split(",", " ")
                                    .map { it.trim() }
                                    .filter { it.isNotEmpty() }
                                onCreateGroup(
                                    name.trim(),
                                    description.ifBlank { "${(selected.size + parsedCodes.size).coerceAtLeast(1)} members" },
                                    parsedCodes
                                )
                                onBack()
                            }
                        },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_group_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create Group")
                    }
                }
            }
        }
    }
}

/** Screen 10: Broadcast Lists */
@Composable
fun BroadcastListsScreen(
    broadcasts: List<BroadcastList>,
    onAdd: (String, Long) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var newName by remember { mutableStateOf("") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Broadcast Lists", "${broadcasts.size} active lists", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(newName, { newName = it }, label = { Text("New list name") }, singleLine = true, modifier = Modifier.weight(1f).testTag("broadcast_name_input"), shape = RoundedCornerShape(14.dp))
                            Button(
                                onClick = {
                                    if (newName.isNotBlank()) {
                                        onAdd(newName, 0L)
                                        newName = ""
                                    }
                                },
                                modifier = Modifier.height(50.dp).testTag("add_broadcast_btn"),
                                shape = PillShape,
                                colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                            ) { Text("Add") }
                        }
                    }
                }
                if (broadcasts.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Campaign,
                                title = "No broadcast lists",
                                subtitle = "Create a list above to organize announcements for your contacts."
                            )
                        }
                    }
                } else {
                    items(broadcasts, key = { it.id.ifBlank { it.hashCode().toString() } }) { list ->
                        GlassPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(g.brand.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, tint = g.brand)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(list.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${list.recipientCount} recipients · ${list.lastMessage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 21: Channels */
@Composable
fun DiscoverChannelsScreen(
    channels: List<Conversation> = emptyList(),
    discoveredChannels: UiState<List<RemoteSearchChat>> = UiState.Success(emptyList()),
    onRefreshDiscover: () -> Unit = {},
    onJoinByCode: (String) -> Unit,
    onJoinByCodeAsync: ((String, (Boolean, String?, String?) -> Unit) -> Unit)? = null,
    onJoinDiscoveredAsync: ((String, (Boolean, String?, String?) -> Unit) -> Unit)? = null,
    onCreateChannel: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenStats: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var channelUrl by remember { mutableStateOf("") }
    var joinBusy by remember { mutableStateOf(false) }
    var joinError by remember { mutableStateOf<String?>(null) }
    var joiningDiscoveredCode by remember { mutableStateOf<String?>(null) }
    var newTitle by remember { mutableStateOf("") }
    var newAbout by remember { mutableStateOf("") }
    var createError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onRefreshDiscover()
    }

    val extractedToken = remember(channelUrl) {
        TalqentValidation.extractInviteCodeFromUrl(channelUrl)
    }
    val urlError = remember(channelUrl, extractedToken) {
        val t = channelUrl.trim()
        if (t.isNotEmpty() && extractedToken == null) "Paste a valid invite link (https://chat.coinivo.bond/join/...)." else null
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Channels", "${channels.size} joined", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel {
                        Text("Join Channel by Invite Link", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = channelUrl,
                                onValueChange = {
                                    channelUrl = it
                                    joinError = null
                                },
                                placeholder = { Text("https://chat.coinivo.bond/join/...") },
                                isError = urlError != null || joinError != null,
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("channel_join_url_input"),
                                shape = RoundedCornerShape(14.dp)
                            )
                            Button(
                                onClick = {
                                    val clean = channelUrl.trim()
                                    if (TalqentValidation.extractInviteCodeFromUrl(clean) == null) {
                                        joinError = "Paste a valid invite link (https://chat.coinivo.bond/join/...)."
                                        return@Button
                                    }
                                    if (onJoinByCodeAsync != null) {
                                        joinBusy = true
                                        joinError = null
                                        onJoinByCodeAsync(clean) { ok, chatId, err ->
                                            joinBusy = false
                                            if (ok) {
                                                channelUrl = ""
                                                if (!chatId.isNullOrBlank()) onOpenChat(chatId)
                                            } else {
                                                joinError = err ?: "Could not join channel."
                                            }
                                        }
                                    } else {
                                        onJoinByCode(clean)
                                        channelUrl = ""
                                    }
                                },
                                enabled = extractedToken != null && !joinBusy,
                                modifier = Modifier.height(50.dp).testTag("join_channel_url_btn"),
                                shape = PillShape,
                                colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                            ) {
                                if (joinBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = g.onBrand)
                                } else {
                                    Text("Join")
                                }
                            }
                        }
                        val errTxt = joinError ?: urlError
                        if (!errTxt.isNullOrBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(errTxt, style = MaterialTheme.typography.bodySmall, color = g.danger)
                        }
                    }
                }
                item {
                    GlassPanel {
                        Text("Create Broadcast Channel", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = {
                                newTitle = it
                                createError = null
                            },
                            label = { Text("Channel name") },
                            isError = createError != null,
                            supportingText = createError?.let { msg ->
                                { Text(msg, color = g.danger, style = MaterialTheme.typography.bodySmall) }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = newAbout,
                            onValueChange = { newAbout = it },
                            label = { Text("Description (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val cleanTitle = newTitle.trim()
                                if (cleanTitle.length < 2) {
                                    createError = "Channel name must be at least 2 characters."
                                    return@Button
                                }
                                onCreateChannel(cleanTitle, newAbout.trim())
                                newTitle = ""
                                newAbout = ""
                                createError = null
                            },
                            enabled = newTitle.trim().length >= 2,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_channel_btn"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                        ) { Text("Create Channel") }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Discover Directory", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = onRefreshDiscover) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh channels", tint = g.brand, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                when (discoveredChannels) {
                    is UiState.Loading -> {
                        item {
                            GlassPanel {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = g.brand)
                                    Text("Loading public channels...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            GlassPanel {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Couldn't load directory", style = MaterialTheme.typography.titleSmall, color = g.danger)
                                        Text(discoveredChannels.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    GlassPill(onClick = onRefreshDiscover) {
                                        Text("Retry", style = MaterialTheme.typography.labelMedium, color = g.brand)
                                    }
                                }
                            }
                        }
                    }
                    is UiState.Success -> {
                        val existingIds = channels.map { it.id }.toSet()
                        val remoteList = discoveredChannels.data.filterNot { it.id in existingIds }
                        if (remoteList.isNotEmpty()) {
                            items(
                                remoteList.distinctBy { "disc_${it.id}_${it.code}" },
                                key = { "disc_${it.id}_${it.code}" }
                            ) { rc ->
                                val codeOrId = rc.code.ifBlank { rc.id }
                                GlassPanel {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TalqentAvatar(rc.title.take(2), "teal", 44.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(rc.title, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                rc.about.ifBlank { "${rc.memberCount} members" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        GlassPill(
                                            selected = true,
                                            onClick = {
                                                val joiner = onJoinDiscoveredAsync ?: onJoinByCodeAsync
                                                if (joiner != null) {
                                                    joiningDiscoveredCode = codeOrId
                                                    joiner(codeOrId) { ok, chatId, err ->
                                                        joiningDiscoveredCode = null
                                                        if (ok && !chatId.isNullOrBlank()) {
                                                            onOpenChat(chatId)
                                                        } else if (!ok) {
                                                            joinError = err ?: "Could not join ${rc.title}"
                                                        }
                                                    }
                                                } else {
                                                    onJoinByCode(codeOrId)
                                                }
                                            }
                                        ) {
                                            if (joiningDiscoveredCode == codeOrId) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = g.onBrand)
                                            } else {
                                                Text("Join", style = MaterialTheme.typography.labelMedium, color = g.onBrand)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (channels.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Explore,
                                title = "No joined channels yet",
                                subtitle = "Join a channel using an invite link or create a broadcast channel above."
                            )
                        }
                    }
                } else {
                    items(channels.distinctBy { it.id }, key = { it.id }) { ch ->
                        GlassPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TalqentAvatar(ch.avatarInitials.ifBlank { ch.title.take(2) }, ch.avatarTone, 46.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(ch.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        ch.subtitle.ifBlank { "${ch.memberCount} members" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                GlassPill(onClick = { onOpenStats(ch.id) }) {
                                    Text("Stats", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                                Spacer(Modifier.width(6.dp))
                                GlassPill(selected = true, onClick = { onOpenChat(ch.id) }) {
                                    Text("Open", style = MaterialTheme.typography.labelMedium, color = g.onBrand)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 13: Channel Stats */
@Composable
fun ChannelStatsScreen(
    conversation: Conversation? = null,
    messages: List<ChatMessage> = emptyList(),
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val title = conversation?.title ?: "Channel"
    val memberCount = conversation?.memberCount ?: 0L
    val days = remember { listOf("6d", "5d", "4d", "3d", "2d", "1d", "Today") }
    val bars = remember(messages) {
        val now = System.currentTimeMillis()
        val dayMs = 86_400_000L
        val counts = (6 downTo 0).map { offset ->
            val start = now - (offset + 1) * dayMs
            val end = now - offset * dayMs
            messages.count { it.createdAtMs in start..end }
        }
        val peak = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
        counts.map { c -> if (c == 0) 0.08f else (c.toFloat() / peak.toFloat()).coerceIn(0.12f, 1f) }
    }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Channel Stats", title, onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniCard("Members", memberCount.toString(), if (conversation?.kind == "channel") "Channel" else "Chat", Modifier.weight(1f))
                        StatMiniCard("Messages", messages.size.toString(), "Synced history", Modifier.weight(1f))
                    }
                }
                item {
                    GlassPanel {
                        Text("7-day message activity", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(16.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            val bw = size.width / (bars.size * 1.9f)
                            val gap = (size.width - bw * bars.size) / (bars.size + 1)
                            bars.forEachIndexed { idx, frac ->
                                val h = size.height * frac
                                val x = gap + idx * (bw + gap)
                                drawRoundRect(
                                    color = if (idx == bars.lastIndex) g.brand else g.brand.copy(alpha = 0.42f),
                                    topLeft = Offset(x, size.height - h),
                                    size = Size(bw, h),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            days.forEach { d -> Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCard(label: String, value: String, delta: String, modifier: Modifier = Modifier) {
    val g = LocalTalqentGlass.current
    GlassPanel(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"))
        Text(delta, style = MaterialTheme.typography.labelMedium, color = g.brand)
    }
}

/** Screen 33: Join Requests */
@Composable
fun JoinRequestsScreen(
    requests: List<JoinRequest>,
    onDecision: (String, String, String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Join Requests", "${requests.count { it.status == "pending" }} pending", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (requests.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.GroupAdd,
                                title = "No pending join requests",
                                subtitle = "Requests for approval-gated groups will appear here."
                            )
                        }
                    }
                } else {
                    items(requests, key = { it.id.ifBlank { it.hashCode().toString() } }) { req ->
                        GlassPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TalqentAvatar(req.applicantName.take(2), "teal", 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(req.applicantName, style = MaterialTheme.typography.titleSmall)
                                    Text("${req.handle} · ${req.channelName}", style = MaterialTheme.typography.labelSmall, color = g.brand)
                                }
                                if (req.status != "pending") {
                                    Text(req.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (req.status == "approved") g.onlineGreen else g.danger)
                                }
                            }
                            if (req.note.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(req.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (req.status == "pending") {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = { onDecision(req.id, req.applicantName, "approved") },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("approve_${req.id}"),
                                        shape = PillShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Approve")
                                    }
                                    OutlinedButton(
                                        onClick = { onDecision(req.id, req.applicantName, "declined") },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("decline_${req.id}"),
                                        shape = PillShape
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Decline")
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

/** Screen 3: Admin Log */
@Composable
fun AdminLogScreen(logs: List<AdminLogEntry>, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Admin Log", "Append-only moderation trail", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (logs.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Security,
                                title = "No moderation events",
                                subtitle = "Group approvals, removals, and role updates appear here."
                            )
                        }
                    }
                } else {
                    items(logs, key = { it.id.ifBlank { it.hashCode().toString() } }) { entry ->
                        val tint = when (entry.severity) {
                            "security" -> g.brand
                            "warning" -> g.warning
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        GlassPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(entry.action, style = MaterialTheme.typography.titleSmall)
                                    Text("${entry.actor} · ${entry.target}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(entry.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 16: Find & Connect by @username */
@Composable
fun ConnectNearbyScreen(
    myAgentCode: String = "",
    myHandle: String = "",
    liveSearchState: LiveSearchUiState = LiveSearchUiState(),
    onSearchQueryChanged: (String) -> Unit = {},
    onConnectByCode: (String) -> Unit,
    onJoinGroupByCode: (String) -> Unit = {},
    onConnectByCodeAsync: ((String, (Boolean, String?, String?) -> Unit) -> Unit)? = null,
    onJoinGroupByCodeAsync: ((String, (Boolean, String?, String?) -> Unit) -> Unit)? = null,
    onOpenChat: (String) -> Unit = {},
    onCopyNotice: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val clipboard = LocalClipboardManager.current
    var targetUsername by remember { mutableStateOf("") }
    var connectingTarget by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cleanUsername = remember(targetUsername) {
        TalqentValidation.normalizeUsername(targetUsername)
    }
    val formatError = remember(cleanUsername, targetUsername) {
        if (targetUsername.isBlank()) null
        else TalqentValidation.validateUsernameFormat(cleanUsername, allowEmpty = false)
    }

    LaunchedEffect(targetUsername) {
        onSearchQueryChanged(targetUsername)
    }

    val liveMatches = remember(liveSearchState.results.agents, targetUsername) {
        if (targetUsername.isBlank()) emptyList()
        else liveSearchState.results.agents.filter { it.username.isNotBlank() }
    }

    val pulse by rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )

    fun startChatWith(handle: String) {
        val norm = TalqentValidation.normalizeUsername(handle)
        val err = TalqentValidation.validateUsernameFormat(norm, allowEmpty = false)
        if (err != null) {
            errorMsg = err
            return
        }
        val formatted = "@$norm"
        if (onConnectByCodeAsync != null) {
            connectingTarget = formatted
            errorMsg = null
            onConnectByCodeAsync(formatted) { ok, chatId, serverErr ->
                connectingTarget = null
                if (ok) {
                    targetUsername = ""
                    if (!chatId.isNullOrBlank()) onOpenChat(chatId)
                } else {
                    errorMsg = serverErr ?: "No user found for $formatted."
                }
            }
        } else {
            onConnectByCode(formatted)
            targetUsername = ""
        }
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Find People", "Search & connect by @username", onBack = onBack)
            if (liveSearchState.isSearching && targetUsername.isNotBlank()) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = g.brand,
                    trackColor = g.glassDivider
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text("Connect by @username", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = targetUsername,
                            onValueChange = {
                                targetUsername = it
                                errorMsg = null
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.AlternateEmail,
                                    contentDescription = null,
                                    tint = g.brand
                                )
                            },
                            placeholder = { Text("Enter @username (e.g. alex)") },
                            isError = formatError != null || !errorMsg.isNullOrBlank(),
                            supportingText = (errorMsg ?: formatError)?.let { msg ->
                                { Text(msg, color = g.danger, style = MaterialTheme.typography.bodySmall) }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("connect_code_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { startChatWith(targetUsername) },
                            enabled = targetUsername.isNotBlank() && formatError == null && connectingTarget == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("connect_direct_code_btn"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                        ) {
                            if (connectingTarget != null) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = g.onBrand)
                            } else {
                                Text("Open Chat")
                            }
                        }
                    }
                }

                if (liveMatches.isNotEmpty()) {
                    item {
                        GlassPanel(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Live Matches (${liveMatches.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = g.brand
                            )
                            Spacer(Modifier.height(8.dp))
                            liveMatches.forEachIndexed { idx, agent ->
                                val agentHandle = "@${TalqentValidation.normalizeUsername(agent.username)}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { startChatWith(agentHandle) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TalqentAvatar(
                                        initials = agent.name.take(2).ifBlank { "TQ" },
                                        tone = "teal",
                                        size = 42.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = highlightSearchMatch(agent.name.ifBlank { agentHandle }, cleanUsername, g.brand),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = highlightSearchMatch(agentHandle, cleanUsername, g.brand),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    GlassPill(selected = true, onClick = { startChatWith(agentHandle) }) {
                                        if (connectingTarget == agentHandle) {
                                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = g.onBrand)
                                        } else {
                                            Text("Message", style = MaterialTheme.typography.labelMedium, color = g.onBrand)
                                        }
                                    }
                                }
                                if (idx < liveMatches.lastIndex) GlassDivider()
                            }
                        }
                    }
                }

                item {
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Text("Your @username", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        val displayHandle = TalqentValidation.normalizeUsername(myHandle)
                        if (displayHandle.isNotBlank()) {
                            val fullHandle = "@$displayHandle"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        fullHandle,
                                        style = MonoLabelStyle,
                                        color = g.brand
                                    )
                                    Text(
                                        "Share this handle so anyone can find and message you",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(fullHandle))
                                    onCopyNotice("$fullHandle copied")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy @username", tint = g.brand)
                                }
                            }
                        } else {
                            Text(
                                text = "Set your @username in Profile -> Edit profile so people can find you by handle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Box(modifier = Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            drawCircle(color = g.brand.copy(alpha = 0.10f), radius = r)
                            drawCircle(color = g.brand.copy(alpha = (1f - pulse) * 0.45f), radius = r * pulse, style = Stroke(4f))
                            drawCircle(color = g.brand.copy(alpha = 0.25f), radius = r * 0.58f, style = Stroke(2f))
                        }
                        Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(g.brand), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AlternateEmail, contentDescription = "Live Talqent directory", tint = g.onBrand, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Screen 50: Status / Stories */
@Composable
fun StatusScreen(
    statuses: List<StatusPost>,
    onPostStatus: (String, String) -> Unit,
    onMarkViewed: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var showComposer by remember { mutableStateOf(false) }
    var activePost by remember { mutableStateOf<StatusPost?>(null) }
    var caption by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("teal") }

    activePost?.let { post ->
        val bg = when (post.accentTone) {
            "terracotta" -> AccentTerracotta
            "sage" -> AccentSage
            "slate" -> AccentSlate
            else -> g.brand
        }
        val textOnBg = if (post.accentTone == "teal" || post.accentTone.isBlank()) g.onBrand else Color.White
        AlertDialog(
            onDismissRequest = { activePost = null },
            containerColor = bg,
            titleContentColor = textOnBg,
            textContentColor = textOnBg,
            title = { Text("${post.authorName} · ${post.timeLabel}") },
            text = { Text(post.caption, style = MaterialTheme.typography.headlineSmall) },
            confirmButton = {
                TextButton(onClick = { activePost = null }) { Text("Close", color = textOnBg) }
            }
        )
    }

    if (showComposer) {
        AlertDialog(
            onDismissRequest = { showComposer = false },
            title = { Text("New Status Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(caption, { caption = it }, label = { Text("What's on your mind?") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("teal", "terracotta", "sage", "slate").forEach { t ->
                            val c = when (t) {
                                "terracotta" -> AccentTerracotta
                                "sage" -> AccentSage
                                "slate" -> AccentSlate
                                else -> g.brand
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (tone == t) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    .clickable { tone = t }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (caption.isNotBlank()) {
                        onPostStatus(caption, tone)
                        caption = ""
                        showComposer = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showComposer = false }) { Text("Cancel") } }
        )
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Status", "24-hour calm moments", onBack = onBack) {
                IconButton(onClick = { showComposer = true }, modifier = Modifier.testTag("add_status_btn")) {
                    Icon(Icons.Rounded.Add, contentDescription = "Post status", tint = g.brand)
                }
            }
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { showComposer = true }) {
                            Box(modifier = Modifier.size(62.dp).clip(CircleShape).background(g.brand.copy(alpha = 0.14f)).border(2.dp, g.brand, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "My status", tint = g.brand)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("My Status", style = MaterialTheme.typography.labelSmall)
                        }
                        statuses.forEach { st ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onMarkViewed(st.id)
                                    activePost = st
                                }
                            ) {
                                TalqentAvatar(st.avatarInitials, st.avatarTone, 62.dp, frameStyle = if (st.viewed) "none" else "teal_ring")
                                Spacer(Modifier.height(4.dp))
                                Text(st.authorName.substringBefore(" "), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                if (statuses.isEmpty()) {
                    item {
                        GlassPanel {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Add,
                                title = "No status notes yet",
                                subtitle = "Tap + to publish a short note."
                            )
                        }
                    }
                } else {
                    items(statuses, key = { it.id.ifBlank { it.hashCode().toString() } }) { st ->
                        GlassPanel(modifier = Modifier.fillMaxWidth().clickable {
                            onMarkViewed(st.id)
                            activePost = st
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TalqentAvatar(st.avatarInitials, st.avatarTone, 46.dp, frameStyle = if (st.viewed) "none" else "teal_ring")
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(st.authorName, style = MaterialTheme.typography.titleSmall)
                                    Text(st.timeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(st.caption, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
