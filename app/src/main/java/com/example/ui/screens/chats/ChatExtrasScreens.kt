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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminLogEntry
import com.example.data.model.BroadcastList
import com.example.data.model.Conversation
import com.example.data.model.JoinRequest
import com.example.data.model.ScheduledMessage
import com.example.data.model.StatusPost
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.TalqentAvatar
import com.example.ui.theme.AccentSage
import com.example.ui.theme.AccentSlate
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape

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
    onAdd: (String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var recipient by remember { mutableStateOf("Aarav Mehta") }
    var text by remember { mutableStateOf("") }
    var timeLabel by remember { mutableStateOf("Tomorrow · 9:00 AM") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Scheduled Messages", "${scheduled.size} queued", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel {
                        Text("Schedule a message", style = MaterialTheme.typography.titleMedium)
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
                                    onAdd(recipient, text, timeLabel)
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

/** Screen 49: Starred Messages */
@Composable
fun StarredMessagesScreen(onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    val starredSamples = listOf(
        Triple("mujhe", "Audio note attached with the sprint check-in. (0:42)", "11:02"),
        Triple("Saved Messages", "Obsidian: #0B0B0D · Pure White: #FFFFFF · Glass Frost: #F4F4F5", "09:15"),
        Triple("Gdg", "Shared the updated Figma tokens and asked to review Contact Info.", "10:08"),
        Triple("free", "New open-source typography guide is live.", "Yesterday")
    )
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Starred Messages", "${starredSamples.size} saved moments", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(starredSamples) { (who, body, time) ->
                    GlassPanel {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = g.warning, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(who, style = MaterialTheme.typography.titleSmall)
                            }
                            Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

/** Screen 39: New Group */
@Composable
fun NewGroupScreen(
    onCreateGroup: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val contacts = listOf("mujhe", "Aarav Mehta", "Priya Sen", "muse", "babu")
    var selected by remember { mutableStateOf(setOf("mujhe", "Aarav Mehta")) }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("New Group", "${selected.size} selected", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel {
                        OutlinedTextField(name, { name = it }, label = { Text("Group name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("new_group_name_input"), shape = RoundedCornerShape(14.dp))
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(description, { description = it }, label = { Text("Topic / description") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    }
                }
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        contacts.forEachIndexed { idx, person ->
                            val isSel = selected.contains(person)
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selected = if (isSel) selected - person else selected + person
                                }.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TalqentAvatar(person.take(2), if (idx % 2 == 0) "teal" else "terracotta", 42.dp)
                                Spacer(Modifier.width(12.dp))
                                Text(person, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier.size(26.dp).clip(CircleShape).background(if (isSel) g.brand else g.glassDivider),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSel) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = g.onBrand, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (idx < contacts.lastIndex) GlassDivider()
                        }
                    }
                }
                item {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                onCreateGroup(name.trim(), description.ifBlank { "${selected.size} members" })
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
                                        onAdd(newName, 12L)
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

/** Screen 21: Discover Channels */
@Composable
fun DiscoverChannelsScreen(
    onJoinChannel: (String, String) -> Unit,
    onOpenStats: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val catalog = listOf(
        Triple("Compose Craft", "18.4K subscribers · Material 3 motion studies", "CC"),
        Triple("Quiet Tech", "9.2K subscribers · Calm tools & minimal software", "QT"),
        Triple("Typography Daily", "14.1K subscribers · Inter & monospace pairings", "TD"),
        Triple("Bengaluru Builders", "5.8K subscribers · Meetups & weekend demos", "BB")
    )
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Discover Channels", "Curated calm feeds", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(catalog) { (title, sub, initials) ->
                    GlassPanel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TalqentAvatar(initials, "sage", 46.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleSmall)
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            GlassPill(onClick = { onJoinChannel(title, sub) }, testTag = "join_${initials.lowercase()}") {
                                Text("Join", style = MaterialTheme.typography.labelLarge, color = g.brand)
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(onClick = onOpenStats, modifier = Modifier.fillMaxWidth().height(48.dp), shape = PillShape) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = g.brand, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Channel Stats", color = g.brand)
                    }
                }
            }
        }
    }
}

/** Screen 13: Channel Stats */
@Composable
fun ChannelStatsScreen(title: String, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    val bars = listOf(0.45f, 0.58f, 0.52f, 0.72f, 0.68f, 0.88f, 0.94f)
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Channel Stats", title, onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniCard("Subscribers", "1,248", "+8.4%", Modifier.weight(1f))
                        StatMiniCard("Avg. Reach", "78%", "+3.1%", Modifier.weight(1f))
                    }
                }
                item {
                    GlassPanel {
                        Text("7-day view velocity", style = MaterialTheme.typography.titleMedium)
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
        Text(delta, style = MaterialTheme.typography.labelMedium, color = g.onlineGreen)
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

/** Screen 3: Admin Log */
@Composable
fun AdminLogScreen(logs: List<AdminLogEntry>, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Admin Log", "Append-only moderation trail", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

/** Screen 16: Connect Nearby */
@Composable
fun ConnectNearbyScreen(onConnect: (String) -> Unit, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    val pulse by rememberInfiniteTransition(label = "radar").animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val nearby = listOf(
        Triple("Devendra Rao", "@dev_r · 8m away", "DR"),
        Triple("Sana Kapoor", "@sana_k · 19m away", "SK")
    )
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Connect Nearby", "Local proximity discovery", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        drawCircle(color = g.brand.copy(alpha = 0.10f), radius = r)
                        drawCircle(color = g.brand.copy(alpha = (1f - pulse) * 0.45f), radius = r * pulse, style = Stroke(4f))
                        drawCircle(color = g.brand.copy(alpha = 0.25f), radius = r * 0.58f, style = Stroke(2f))
                    }
                    Box(modifier = Modifier.size(62.dp).clip(CircleShape).background(g.brand), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Radar, contentDescription = "Scanning", tint = g.onBrand, modifier = Modifier.size(30.dp))
                    }
                }
                Text("Scanning nearby Talqent peers...", style = MaterialTheme.typography.titleMedium)
                nearby.forEach { (name, meta, init) ->
                    GlassPanel(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TalqentAvatar(init, "teal", 44.dp, online = true)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleSmall)
                                Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            GlassPill(onClick = { onConnect(name) }, testTag = "connect_${init.lowercase()}") {
                                Text("Wave", style = MaterialTheme.typography.labelLarge, color = g.brand)
                            }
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

    if (activePost != null) {
        val post = activePost!!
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
