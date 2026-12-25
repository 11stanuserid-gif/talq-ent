package com.example.ui.screens.ai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Drafts
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.ScheduleSend
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiMessage
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRowItem
import com.example.ui.components.GlassSubHeader
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.IncomingBubbleShape
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.OutgoingBubbleShape
import com.example.ui.theme.PillShape

/** Screen 4: Talqent AI Assistant (powered by live Firebase AI Logic Gemini streaming) */
@Composable
fun AiAssistantScreen(
    messages: List<AiMessage>,
    streamingText: String?,
    isBusy: Boolean,
    errorMessage: String?,
    onSendPrompt: (String) -> Unit,
    onNewThread: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingText?.length) {
        val total = messages.size + (if (streamingText != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total)
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("header_back_btn")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(g.brand),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = g.onBrand,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Talqent AI", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Private assistant",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onNewThread, modifier = Modifier.testTag("ai_new_thread_btn")) {
                    Icon(Icons.Rounded.EditNote, contentDescription = "New AI thread", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                GlassDivider()
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "Summarize unread" to "Summarize my unread Talqent chats concisely.",
                            "Draft reply" to "Draft a polite, warm reply to Aarav Mehta about the dock tokens.",
                            "Schedule message" to "Suggest a concise reminder message to send to Gdg before 5:30 PM."
                        ).forEach { (label, prompt) ->
                            GlassPill(onClick = { onSendPrompt(prompt) }, testTag = "ai_chip_${label.lowercase().replace(" ", "_")}") {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = g.brand)
                            }
                        }
                    }
                }

                items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                    val isUser = msg.role == "user"
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
                        Surface(
                            color = if (isUser) g.brand else g.glassPanel,
                            shape = if (isUser) OutgoingBubbleShape else IncomingBubbleShape,
                            border = if (isUser) null else BorderStroke(1.dp, g.glassBorder),
                            modifier = Modifier.widthIn(max = 316.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (!isUser) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = g.brand, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Talqent AI", style = MaterialTheme.typography.labelMedium, color = g.brand)
                                    }
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isUser) g.onBrand else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (streamingText != null) {
                    item {
                        Surface(
                            color = g.glassPanel,
                            shape = IncomingBubbleShape,
                            border = BorderStroke(1.dp, g.glassBorder),
                            modifier = Modifier.widthIn(max = 316.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = g.brand)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Thinking...", style = MaterialTheme.typography.labelMedium, color = g.brand)
                                }
                                if (streamingText.isNotBlank()) {
                                    Text(streamingText, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = PillShape,
                    color = g.glassDock,
                    border = BorderStroke(1.dp, g.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (input.isEmpty()) {
                                Text("Ask Talqent AI anything...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                singleLine = false,
                                maxLines = 3,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(g.brand),
                                modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input")
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                val p = input.trim()
                                if (p.isNotEmpty() && !isBusy) {
                                    input = ""
                                    onSendPrompt(p)
                                }
                            },
                            shape = CircleShape,
                            color = if (isBusy) g.glassDivider else g.brand,
                            modifier = Modifier.size(48.dp).testTag("ai_send_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isBusy) {
                                    CircularProgressIndicator(Modifier.size(18.dp), color = g.brand, strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Send prompt", tint = g.onBrand)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 54: Tools & Utilities — quick launcher reaching every Talqent screen */
@Composable
fun ToolsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Tools & Utilities", "All 58 Talqent views", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        Text("Messaging & Rooms", style = MaterialTheme.typography.labelLarge, color = g.brand, modifier = Modifier.padding(12.dp))
                        GlassRowItem(Icons.Rounded.AutoAwesome, "Talqent AI", "Live Gemini streaming assistant", onClick = { onNavigate(TalqentRoutes.AI_ASSISTANT) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.GroupAdd, "New Group", "Create a group chat", onClick = { onNavigate(TalqentRoutes.NEW_GROUP) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Campaign, "Broadcast Lists", "Message multiple contacts", onClick = { onNavigate(TalqentRoutes.BROADCAST_LISTS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Explore, "Discover Channels", "Find curated channels", onClick = { onNavigate(TalqentRoutes.DISCOVER_CHANNELS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.ScheduleSend, "Scheduled Messages", "Manage queued texts", onClick = { onNavigate(TalqentRoutes.SCHEDULED_MESSAGES) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Drafts, "Drafts", "Resume unsent replies", onClick = { onNavigate(TalqentRoutes.DRAFTS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Star, "Starred Messages", "Bookmarked highlights", onClick = { onNavigate(TalqentRoutes.STARRED_MESSAGES) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Archive, "Archived Chats", "Quiet threads", onClick = { onNavigate(TalqentRoutes.ARCHIVED_CHATS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.VisibilityOff, "Hidden Chats", "Vault-protected chats", onClick = { onNavigate(TalqentRoutes.HIDDEN_CHATS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Radar, "Connect Nearby", "Local proximity discovery", onClick = { onNavigate(TalqentRoutes.CONNECT_NEARBY) })
                    }
                }
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        Text("Calls, Media & Moderation", style = MaterialTheme.typography.labelLarge, color = g.brand, modifier = Modifier.padding(12.dp))
                        GlassRowItem(Icons.Rounded.Dialpad, "Dialpad", "Direct dial", onClick = { onNavigate(TalqentRoutes.DIALPAD) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Event, "Meetings", "Upcoming rooms", onClick = { onNavigate(TalqentRoutes.MEETINGS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.PhotoCamera, "Camera & Photo Editor", "Capture, crop, filter", onClick = { onNavigate(TalqentRoutes.camera()) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.AutoStories, "Memories", "Throwback highlights", onClick = { onNavigate(TalqentRoutes.MEMORIES) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.BarChart, "Wrapped Stats", "Your messaging snapshot", onClick = { onNavigate(TalqentRoutes.WRAPPED_STATS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.PersonAdd, "Join Requests", "Approve or decline members", onClick = { onNavigate(TalqentRoutes.JOIN_REQUESTS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.AdminPanelSettings, "Admin Log", "Append-only moderation trail", onClick = { onNavigate(TalqentRoutes.ADMIN_LOG) })
                    }
                }
                item {
                    GlassPanel(contentPadding = PaddingValues(8.dp)) {
                        Text("Appearance & Account", style = MaterialTheme.typography.labelLarge, color = g.brand, modifier = Modifier.padding(12.dp))
                        GlassRowItem(Icons.Rounded.ColorLens, "Theme & Colours", "Light, dark & accents", onClick = { onNavigate(TalqentRoutes.THEME_COLOURS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.FormatSize, "Font Size", "Comfortable reading scale", onClick = { onNavigate(TalqentRoutes.FONT_SIZE) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Wallpaper, "Chat Wallpaper", "Pure white, frost, smoke, dots", onClick = { onNavigate(TalqentRoutes.WALLPAPER) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.QrCode2, "My QR Code", "Share contact card", onClick = { onNavigate(TalqentRoutes.QR_CODE) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Devices, "Linked Devices", "Manage sessions", onClick = { onNavigate(TalqentRoutes.LINKED_DEVICES) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.SwitchAccount, "Accounts", "Active hash identity", onClick = { onNavigate(TalqentRoutes.ACCOUNTS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Lock, "Lock Setup", "Passcode & biometrics", onClick = { onNavigate(TalqentRoutes.LOCK_SETUP) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Security, "Privacy", "Visibility & receipts", onClick = { onNavigate(TalqentRoutes.PRIVACY) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Block, "Blocked Users", "Manage restricted peers", onClick = { onNavigate(TalqentRoutes.BLOCKED_USERS) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Backup, "Backup & Restore", "Local hash snapshot", onClick = { onNavigate(TalqentRoutes.BACKUP_RESTORE) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Storage, "Storage Usage", "Breakdown & cache", onClick = { onNavigate(TalqentRoutes.STORAGE_USAGE) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Email, "Email Recovery", "Account safety email", onClick = { onNavigate(TalqentRoutes.EMAIL_RECOVERY) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.BatteryChargingFull, "Battery Help", "Reliable background alerts", onClick = { onNavigate(TalqentRoutes.BATTERY_HELP) })
                        GlassDivider()
                        GlassRowItem(Icons.Rounded.Policy, "Privacy Policy", "Data handling overview", onClick = { onNavigate(TalqentRoutes.PRIVACY_POLICY) })
                    }
                }
            }
        }
    }
}
