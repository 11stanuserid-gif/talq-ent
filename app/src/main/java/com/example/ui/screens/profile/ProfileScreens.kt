package com.example.ui.screens.profile

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Tablet
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LinkedDevice
import com.example.data.model.UserProfile
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRowItem
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.liquidTouch
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.MonoLabelStyle
import com.example.ui.theme.PillShape

/** Screen 44: Talqent — Profile (Glass) — exact HTML layout parity */
@Composable
fun ProfileScreen(
    profile: UserProfile,
    notificationsEnabled: Boolean = true,
    onToggleNotifications: (Boolean) -> Unit = {},
    onOpenSavedChat: () -> Unit = {},
    onSignOut: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    val availabilityOptions = remember { listOf("Available", "Busy", "In a meeting") }
    var availabilityIdx by remember { mutableIntStateOf(0) }
    val currentStatus = availabilityOptions[availabilityIdx]
    val statusDotColor = when (availabilityIdx) {
        0 -> g.onlineGreen
        1 -> g.danger
        else -> g.brand
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Translucent Glass Header (bottom hairline only)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(g.glassHeader)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Profile",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { onNavigate(TalqentRoutes.QR_CODE) },
                        modifier = Modifier.testTag("profile_qr_btn")
                    ) {
                        Icon(
                            Icons.Rounded.QrCode2,
                            contentDescription = "My QR code",
                            tint = g.brand
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(g.glassDivider)
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact Horizontal Glass Profile Hero Card
                item {
                    GlassPanel(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TalqentAvatar(
                                initials = profile.avatarInitials,
                                tone = "teal",
                                size = 64.dp,
                                online = availabilityIdx == 0,
                                frameStyle = profile.frameStyle
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    // Interactive cycling availability pill (liquid touch)
                                    Box(
                                        modifier = Modifier
                                            .testTag("profile_status_cycle_btn")
                                            .clip(PillShape)
                                            .background(g.glassPill)
                                            .border(BorderStroke(1.dp, g.glassBorder), PillShape)
                                            .liquidTouch(pressScale = 0.94f) {
                                                availabilityIdx = (availabilityIdx + 1) % availabilityOptions.size
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(statusDotColor)
                                            )
                                            Text(
                                                text = currentStatus,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = g.brand,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = listOfNotNull(
                                        profile.handle.takeIf { it.isNotBlank() },
                                        profile.phone.ifBlank { profile.hashCodeId.take(12) }.takeIf { it.isNotBlank() }
                                    ).joinToString(" · ").ifBlank { "Private hash identity" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile.bio.ifBlank { "Tap Edit profile to add a bio" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // 2-column Quick Actions Row: Edit profile & Saved
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GlassPill(
                                onClick = { onNavigate(TalqentRoutes.EDIT_PROFILE) },
                                testTag = "edit_profile_btn",
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = g.brand, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit profile", style = MaterialTheme.typography.labelMedium)
                            }
                            GlassPill(
                                onClick = onOpenSavedChat,
                                testTag = "profile_saved_btn",
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = g.brand, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Saved", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Preferences Card (clean primary labels only)
                item {
                    GlassPanel(cornerRadius = 24.dp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
                        GlassToggleRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Notifications",
                            checked = notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            testTag = "profile_notif_toggle"
                        )
                        GlassDivider()
                        GlassRowItem(
                            Icons.Rounded.Lock,
                            "Privacy & Security",
                            onClick = { onNavigate(TalqentRoutes.PRIVACY) },
                            testTag = "profile_privacy_row"
                        )
                        GlassDivider()
                        GlassRowItem(
                            Icons.Rounded.DataUsage,
                            "Storage & Media",
                            onClick = { onNavigate(TalqentRoutes.STORAGE_USAGE) },
                            testTag = "profile_storage_row"
                        )
                    }
                }

                // Account, Settings & Session Card (clean primary labels only)
                item {
                    GlassPanel(cornerRadius = 24.dp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
                        GlassRowItem(
                            Icons.Rounded.Devices,
                            "Linked Devices",
                            onClick = { onNavigate(TalqentRoutes.LINKED_DEVICES) },
                            testTag = "profile_devices_row"
                        )
                        GlassDivider()
                        GlassRowItem(
                            Icons.Rounded.Settings,
                            "Settings",
                            onClick = { onNavigate(TalqentRoutes.SETTINGS) },
                            testTag = "profile_settings_row"
                        )
                        GlassDivider()
                        GlassRowItem(
                            Icons.AutoMirrored.Rounded.Logout,
                            "Sign out",
                            iconTint = g.danger,
                            onClick = onSignOut,
                            testTag = "profile_sign_out_row"
                        )
                    }
                }
            }
        }
    }
}

/** Screen 23: Edit Profile */
@Composable
fun EditProfileScreen(
    profile: UserProfile,
    onSave: (Map<String, Any>) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var name by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var handle by remember(profile.handle) { mutableStateOf(profile.handle) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var statusText by remember(profile.statusText) { mutableStateOf(profile.statusText) }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Edit Profile", "Saved under your hash ID", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel {
                    OutlinedTextField(name, { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_name_input"), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(handle, { handle = it }, label = { Text("Handle") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(bio, { bio = it }, label = { Text("Bio") }, modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(statusText, { statusText = it }, label = { Text("Status line") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val initials = name.trim().split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar() }.take(2).joinToString("").ifBlank { "TQ" }
                            onSave(
                                mapOf(
                                    "displayName" to name.trim().take(80).ifBlank { "Talqent User" },
                                    "handle" to handle.trim().take(60),
                                    "bio" to bio.trim().take(300),
                                    "statusText" to statusText.trim().take(120),
                                    "phone" to phone.trim().take(40),
                                    "avatarInitials" to initials
                                )
                            )
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_profile_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) { Text("Save Profile") }
                }
            }
        }
    }
}

/** Screen 26: Profile Frame */
@Composable
fun ProfileFrameScreen(
    profile: UserProfile,
    onSelectFrame: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val frames = listOf(
        "none" to "Minimal Glass",
        "obsidian_ring" to "Obsidian Ring",
        "silver_ring" to "Silver Hairline",
        "graphite_ring" to "Graphite Edge"
    )
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Profile Frame", "Live avatar ring", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        TalqentAvatar(profile.avatarInitials, "teal", 112.dp, online = true, frameStyle = profile.frameStyle)
                        Spacer(Modifier.height(10.dp))
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                    }
                }
                GlassPanel(contentPadding = PaddingValues(12.dp)) {
                    frames.forEachIndexed { idx, (key, label) ->
                        val active = profile.frameStyle == key
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onSelectFrame(key) }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TalqentAvatar(profile.avatarInitials, "teal", 42.dp, frameStyle = key)
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (active) Text("Active", style = MaterialTheme.typography.labelLarge, color = g.brand)
                        }
                        if (idx < frames.lastIndex) GlassDivider()
                    }
                }
            }
        }
    }
}

/** Screen 45: My QR Code */
@Composable
fun QrCodeScreen(profile: UserProfile, onBack: () -> Unit) {
    val g = LocalTalqentGlass.current
    val clipboard = LocalClipboardManager.current
    val matrix = remember(profile.handle) {
        val seed = profile.handle.hashCode()
        Array(13) { r -> BooleanArray(13) { c ->
            val corner = (r < 4 && c < 4) || (r < 4 && c > 8) || (r > 8 && c < 4)
            if (corner) (r == 0 || r == 3 || r == 9 || r == 12 || c == 0 || c == 3 || c == 9 || c == 12)
            else ((seed xor (r * 31 + c * 17)) and 1) == 0
        } }
    }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("My QR Code", "Scan to start a chat", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                GlassPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        TalqentAvatar(profile.avatarInitials, "teal", 58.dp, frameStyle = profile.frameStyle)
                        Spacer(Modifier.height(8.dp))
                        Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(profile.handle, style = MaterialTheme.typography.bodySmall, color = g.brand)
                        Spacer(Modifier.height(18.dp))
                        Surface(color = Color.White, shape = RoundedCornerShape(22.dp), modifier = Modifier.size(216.dp)) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                                val cell = size.width / 13f
                                for (r in 0 until 13) {
                                    for (c in 0 until 13) {
                                        if (matrix[r][c]) {
                                            drawRoundRect(
                                                color = Color(0xFF0B0B0D),
                                                topLeft = Offset(c * cell + 1f, r * cell + 1f),
                                                size = Size(cell - 2f, cell - 2f),
                                                cornerRadius = CornerRadius(4f, 4f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(profile.hashCodeId, style = MonoLabelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        GlassPill(onClick = { clipboard.setText(AnnotatedString(profile.handle)) }, testTag = "copy_qr_handle_btn") {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = g.brand, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Handle", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

/** Screen 32: Invite Friends */
@Composable
fun InviteFriendsScreen(profile: UserProfile, onBack: () -> Unit) {
    val context = LocalContext.current
    val g = LocalTalqentGlass.current
    val clipboard = LocalClipboardManager.current
    val inviteText = "Join me on Talqent! My handle is ${profile.handle} (${profile.hashCodeId})."
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Invite Friends", "Share calm conversations", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassPanel {
                    Text("Invite with your link", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(inviteText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, inviteText)
                                }
                                context.startActivity(Intent.createChooser(intent, "Invite to Talqent"))
                            },
                            modifier = Modifier.weight(1f).height(50.dp).testTag("share_invite_btn"),
                            shape = PillShape,
                            colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                        GlassPill(onClick = { clipboard.setText(AnnotatedString(inviteText)) }, testTag = "copy_invite_btn", modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = g.brand, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

/** Screen 19: Linked Devices */
@Composable
fun LinkedDevicesScreen(
    devices: List<LinkedDevice>,
    onRemove: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Linked Devices", "${devices.size} active sessions", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(devices, key = { it.id.ifBlank { it.hashCode().toString() } }) { d ->
                    val icon = when {
                        d.name.contains("Mac", true) -> Icons.Rounded.Laptop
                        d.name.contains("iPad", true) -> Icons.Rounded.Tablet
                        else -> Icons.Rounded.PhoneAndroid
                    }
                    GlassPanel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(g.brand.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = d.name, tint = g.brand)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.name, style = MaterialTheme.typography.titleSmall)
                                Text("${d.platform} · ${d.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(d.lastActiveLabel, style = MaterialTheme.typography.labelSmall, color = if (d.currentDevice) g.onlineGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!d.currentDevice) {
                                IconButton(onClick = { onRemove(d.id) }, modifier = Modifier.testTag("unlink_${d.id}")) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Unlink", tint = g.danger)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 58: Wrapped Stats */
@Composable
fun WrappedStatsScreen(
    chatCount: Int,
    callCount: Int,
    topThreadTitle: String = "",
    totalMessagesCount: Int = 0,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Wrapped Stats", "Your activity snapshot", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Surface(color = g.brand, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = g.onBrand, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (chatCount == 0 && callCount == 0) "Ready to connect." else "You kept things calm.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = g.onBrand
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "$chatCount active conversations and $callCount voice/video calls recorded in your workspace.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = g.onBrand.copy(alpha = 0.82f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassPanel(modifier = Modifier.weight(1f)) {
                        Text("Messages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            totalMessagesCount.toString(),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    GlassPanel(modifier = Modifier.weight(1f)) {
                        Text("Top Thread", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            topThreadTitle.ifBlank { "—" },
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = AccentTerracotta,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
