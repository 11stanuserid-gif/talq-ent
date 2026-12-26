package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import androidx.compose.ui.unit.dp
import com.example.data.model.AppPreferences
import com.example.data.model.BlockedUser
import com.example.data.model.UserProfile
import com.example.data.remote.TwoFactorSetup
import com.example.ui.components.GlassCanvas
import com.example.ui.components.GlassDivider
import com.example.ui.components.GlassPanel
import com.example.ui.components.GlassPill
import com.example.ui.components.GlassRowItem
import com.example.ui.components.GlassSubHeader
import com.example.ui.components.GlassToggleRow
import com.example.ui.components.ResponsiveGlassContainer
import com.example.ui.components.TalqentAvatar
import com.example.ui.components.TalqentEmptyState
import com.example.ui.components.rememberDebouncedText
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.AccentSage
import com.example.ui.theme.AccentSlate
import com.example.ui.theme.AccentTerracotta
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.OutgoingBubbleShape
import com.example.ui.theme.PillShape

/** Screen 48: Talqent — Settings (Glass) — exact HTML layout parity */
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    onUpdatePrefs: (Map<String, Any>, String?) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    profile: UserProfile? = null,
    backendStatusLabel: String? = null,
    wsConnected: Boolean = false,
    remoteAgentCode: String? = null,
    backendVersionName: String? = null,
    onRefreshBackend: (() -> Unit)? = null
) {
    val g = LocalTalqentGlass.current
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    val q = searchQuery.trim().lowercase()

    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            kotlinx.coroutines.delay(170L)
            runCatching { searchFocus.requestFocus() }
        }
    }

    fun matches(text: String) = q.isEmpty() || text.lowercase().contains(q)

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize().animateContentSize()) {
            GlassSubHeader("Settings", null, onBack = onBack) {
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("settings_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchOpen) "Close search" else "Search settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            AnimatedVisibility(
                visible = searchOpen,
                enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search privacy, lock, theme, storage...") },
                    singleLine = true,
                    shape = PillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .focusRequester(searchFocus)
                        .testTag("settings_search_input")
                )
            }

            val anyMatch = matches("privacy last seen status app lock pin biometric security blocked users contacts theme colours liquid glass light dark font size text chat chat wallpaper background backup restore chat history storage usage data cache media email verification recovery battery optimization background help privacy policy notifications alerts media auto download")

            ResponsiveGlassContainer(maxWidth = 640.dp, fillHeight = true, modifier = Modifier.weight(1f)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!anyMatch && q.isNotEmpty()) {
                    item(key = "settings_empty_state") {
                        GlassPanel(cornerRadius = 24.dp) {
                            TalqentEmptyState(
                                icon = Icons.Rounded.Search,
                                title = "No matching settings",
                                subtitle = "Try searching for privacy, lock, theme, or storage.",
                                actionLabel = "Clear search",
                                onAction = { searchQuery = "" }
                            )
                        }
                    }
                }
                // Top Account Card
                if (profile != null && q.isEmpty()) {
                    item {
                        GlassPanel(
                            cornerRadius = 24.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate(TalqentRoutes.EDIT_PROFILE) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TalqentAvatar(profile.avatarInitials, "teal", 48.dp, online = true, frameStyle = profile.frameStyle)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(profile.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text("${profile.handle} · Available", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // PRIVACY & SECURITY
                item {
                    val showPrivacy = matches("privacy last seen status")
                    val showLock = matches("app lock pin biometric security")
                    val showBlocked = matches("blocked users contacts")
                    if (showPrivacy || showLock || showBlocked) {
                        GlassPanel(cornerRadius = 24.dp, contentPadding = PaddingValues(8.dp)) {
                            Text(
                                "PRIVACY & SECURITY",
                                style = MaterialTheme.typography.labelMedium,
                                color = g.brand,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            if (showPrivacy) {
                                GlassRowItem(Icons.Rounded.Security, "Privacy", onClick = { onNavigate(TalqentRoutes.PRIVACY) }, testTag = "settings_privacy_row")
                            }
                            if (showLock) {
                                if (showPrivacy) GlassDivider()
                                GlassRowItem(
                                    Icons.Rounded.Lock,
                                    "App Lock",
                                    trailingLabel = if (preferences.appLockEnabled) "On" else "Off",
                                    onClick = { onNavigate(TalqentRoutes.LOCK_SETUP) },
                                    testTag = "settings_lock_row"
                                )
                            }
                            if (showBlocked) {
                                if (showPrivacy || showLock) GlassDivider()
                                GlassRowItem(Icons.Rounded.Block, "Blocked users", iconTint = g.danger, onClick = { onNavigate(TalqentRoutes.BLOCKED_USERS) }, testTag = "settings_blocked_row")
                            }
                        }
                    }
                }

                // APPEARANCE & CHATS
                item {
                    val showTheme = matches("theme colours liquid glass light dark")
                    val showFont = matches("font size text chat")
                    val showWall = matches("chat wallpaper background")
                    val showBackup = matches("backup restore chat history")
                    if (showTheme || showFont || showWall || showBackup) {
                        GlassPanel(cornerRadius = 24.dp, contentPadding = PaddingValues(8.dp)) {
                            Text(
                                "APPEARANCE & CHATS",
                                style = MaterialTheme.typography.labelMedium,
                                color = g.brand,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            if (showTheme) {
                                GlassRowItem(Icons.Rounded.ColorLens, "Theme & colours", onClick = { onNavigate(TalqentRoutes.THEME_COLOURS) }, testTag = "settings_theme_row")
                            }
                            if (showFont) {
                                if (showTheme) GlassDivider()
                                GlassRowItem(Icons.Rounded.FormatSize, "Font size", onClick = { onNavigate(TalqentRoutes.FONT_SIZE) }, testTag = "settings_font_row")
                            }
                            if (showWall) {
                                if (showTheme || showFont) GlassDivider()
                                GlassRowItem(Icons.Rounded.Wallpaper, "Chat wallpaper", onClick = { onNavigate(TalqentRoutes.WALLPAPER) }, testTag = "settings_wallpaper_row")
                            }
                            if (showBackup) {
                                if (showTheme || showFont || showWall) GlassDivider()
                                GlassRowItem(Icons.Rounded.Backup, "Backup & restore", onClick = { onNavigate(TalqentRoutes.BACKUP_RESTORE) }, testTag = "settings_backup_row")
                            }
                        }
                    }
                }

                // STORAGE & SYSTEM
                item {
                    val showStorage = matches("storage usage data cache media")
                    val showEmail = matches("email verification recovery")
                    val showBattery = matches("battery optimization background help")
                    val showPolicy = matches("privacy policy")
                    val showNotif = matches("notifications alerts")
                    val showAuto = matches("media auto download")
                    val showMotion = matches("reduce motion accessibility animation")
                    if (showStorage || showEmail || showBattery || showPolicy || showNotif || showAuto || showMotion) {
                        GlassPanel(cornerRadius = 24.dp, contentPadding = PaddingValues(8.dp)) {
                            Text(
                                "STORAGE & SYSTEM",
                                style = MaterialTheme.typography.labelMedium,
                                color = g.brand,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            if (showNotif) {
                                GlassToggleRow(Icons.Rounded.Notifications, "Notifications", checked = preferences.notificationsEnabled, onCheckedChange = { onUpdatePrefs(mapOf("notificationsEnabled" to it), "Notifications updated") })
                                GlassDivider()
                            }
                            if (showAuto) {
                                GlassToggleRow(Icons.Rounded.Download, "Media Auto-Download", checked = preferences.mediaAutoDownload, onCheckedChange = { onUpdatePrefs(mapOf("mediaAutoDownload" to it), "Auto-download updated") })
                                GlassDivider()
                            }
                            if (showMotion) {
                                GlassToggleRow(Icons.Rounded.SlowMotionVideo, "Reduce Motion", checked = preferences.reduceMotion, onCheckedChange = { onUpdatePrefs(mapOf("reduceMotion" to it), "Motion preference updated") }, testTag = "settings_reduce_motion_toggle")
                                GlassDivider()
                            }
                            if (showStorage) {
                                GlassRowItem(Icons.Rounded.Storage, "Storage usage", onClick = { onNavigate(TalqentRoutes.STORAGE_USAGE) }, testTag = "settings_storage_row")
                            }
                            if (showEmail) {
                                GlassDivider()
                                GlassRowItem(Icons.Rounded.Email, "Email verification", onClick = { onNavigate(TalqentRoutes.EMAIL_RECOVERY) }, testTag = "settings_email_row")
                            }
                            if (showBattery) {
                                GlassDivider()
                                GlassRowItem(Icons.Rounded.BatteryChargingFull, "Battery optimization", onClick = { onNavigate(TalqentRoutes.BATTERY_HELP) }, testTag = "settings_battery_row")
                            }
                            if (showPolicy) {
                                GlassDivider()
                                GlassRowItem(Icons.Rounded.Policy, "Privacy Policy", onClick = { onNavigate(TalqentRoutes.PRIVACY_POLICY) }, testTag = "settings_policy_row")
                            }
                        }
                    }
                }

                // LIVE BACKEND & SYNC
                if (q.isEmpty() && (backendStatusLabel != null || onRefreshBackend != null)) {
                    item {
                        GlassPanel(cornerRadius = 24.dp, contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "LIVE CLOUD SYNC",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = g.brand
                                    )
                                    Text(
                                        "chat.coinivo.bond · ${backendStatusLabel ?: "Checking..."}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        buildString {
                                            append(if (wsConnected) "WebSocket Live" else "WebSocket Standby")
                                            profile?.handle?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                            if (!backendVersionName.isNullOrBlank()) append(" · v$backendVersionName")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (onRefreshBackend != null) {
                                    IconButton(
                                        onClick = onRefreshBackend,
                                        modifier = Modifier.testTag("settings_refresh_backend_btn")
                                    ) {
                                        Icon(
                                            Icons.Rounded.Search,
                                            contentDescription = "Check backend status",
                                            tint = g.brand
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Talqent · ${backendVersionName ?: "v2.4.0"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            }
        }
    }
}

/** Screen 41: Privacy Overview */
@Composable
fun PrivacyScreen(
    preferences: AppPreferences,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Privacy", "Calm, transparent defaults", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel(contentPadding = PaddingValues(8.dp)) {
                    GlassRowItem(Icons.Rounded.Visibility, "Privacy Settings", onClick = { onNavigate(TalqentRoutes.PRIVACY_SETTINGS) }, testTag = "privacy_settings_row")
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Lock, "App Lock", onClick = { onNavigate(TalqentRoutes.LOCK_SETUP) })
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Block, "Blocked Users", onClick = { onNavigate(TalqentRoutes.BLOCKED_USERS) })
                    GlassDivider()
                    GlassRowItem(Icons.Rounded.Policy, "Privacy Policy", onClick = { onNavigate(TalqentRoutes.PRIVACY_POLICY) })
                }
            }
        }
    }
}

/** Screen 43: Privacy Settings */
@Composable
fun PrivacySettingsScreen(
    preferences: AppPreferences,
    onUpdatePrefs: (Map<String, Any>, String) -> Unit,
    showTwoFactor: Boolean = true,
    twoFactorEnabled: Boolean = false,
    twoFactorSetup: TwoFactorSetup? = null,
    twoFactorBackupCodes: List<String> = emptyList(),
    twoFactorBusy: Boolean = false,
    twoFactorError: String? = null,
    onStartTwoFactorSetup: () -> Unit = {},
    onConfirmEnableTwoFactor: (String) -> Unit = {},
    onDisableTwoFactor: (String) -> Unit = {},
    onClearTwoFactorSecrets: () -> Unit = {},
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val clipboard = LocalClipboardManager.current
    var codeInput by remember { mutableStateOf("") }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Privacy Settings", "Saved instantly on device", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassPanel(contentPadding = PaddingValues(8.dp)) {
                    GlassToggleRow(Icons.Rounded.Visibility, "Read Receipts", checked = preferences.readReceipts, onCheckedChange = { onUpdatePrefs(mapOf("readReceipts" to it), "Read receipts updated") })
                    GlassDivider()
                    GlassToggleRow(Icons.Rounded.Timer, "Typing Indicators", checked = preferences.typingIndicators, onCheckedChange = { onUpdatePrefs(mapOf("typingIndicators" to it), "Typing indicators updated") })
                }
                GlassPanel {
                    Text("Last seen visibility", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("everyone" to "Everyone", "contacts" to "Contacts", "nobody" to "Nobody").forEach { (k, label) ->
                            val sel = preferences.lastSeenVisibility == k
                            GlassPill(selected = sel, onClick = { onUpdatePrefs(mapOf("lastSeenVisibility" to k), "Last seen set to $label") }, modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = if (sel) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Disappearing messages default", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Off", "24h", "7d", "90d").forEach { t ->
                            val sel = preferences.disappearingTimer == t
                            GlassPill(selected = sel, onClick = { onUpdatePrefs(mapOf("disappearingTimer" to t), "Timer set to $t") }, modifier = Modifier.weight(1f)) {
                                Text(t, style = MaterialTheme.typography.labelMedium, color = if (sel) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                if (showTwoFactor) {
                    GlassPanel {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = g.brand)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Two-Factor Authentication (TOTP)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (twoFactorEnabled) "Enabled · Code required on new logins" else "Protect your login hash with an authenticator app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (twoFactorError != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(twoFactorError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(Modifier.height(12.dp))
                        when {
                            twoFactorBackupCodes.isNotEmpty() -> {
                                Text("Save these 8 backup codes now — shown only once.", style = MaterialTheme.typography.labelMedium, color = g.brand)
                                Spacer(Modifier.height(6.dp))
                                val joined = twoFactorBackupCodes.joinToString("\n")
                                Text(joined, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { clipboard.setText(AnnotatedString(joined)) },
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("copy_backup_codes_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy codes")
                                    }
                                    Button(
                                        onClick = onClearTwoFactorSecrets,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("done_backup_codes_button")
                                    ) {
                                        Text("Done")
                                    }
                                }
                            }
                            twoFactorSetup != null -> {
                                Text("Add this secret key in Google Authenticator (shown once):", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(twoFactorSetup.secret, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(twoFactorSetup.secret)) },
                                        modifier = Modifier.testTag("copy_totp_secret_button")
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy secret")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = { codeInput = it.filter(Char::isDigit).take(6) },
                                    label = { Text("6-digit verification code") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("enable_2fa_code_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            codeInput = ""
                                            onClearTwoFactorSecrets()
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Cancel") }
                                    Button(
                                        onClick = {
                                            val c = codeInput
                                            codeInput = ""
                                            onConfirmEnableTwoFactor(c)
                                        },
                                        enabled = !twoFactorBusy && codeInput.length == 6,
                                        modifier = Modifier.weight(1f).height(48.dp).testTag("enable_2fa_confirm_button")
                                    ) { Text("Enable 2FA") }
                                }
                            }
                            twoFactorEnabled -> {
                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = { codeInput = it.take(32) },
                                    label = { Text("Authenticator or backup code to disable") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("disable_2fa_code_input")
                                )
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(
                                    onClick = {
                                        val c = codeInput
                                        codeInput = ""
                                        onDisableTwoFactor(c)
                                    },
                                    enabled = !twoFactorBusy && codeInput.length >= 6,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("disable_2fa_button")
                                ) {
                                    Text("Disable 2FA", color = MaterialTheme.colorScheme.error)
                                }
                            }
                            else -> {
                                Button(
                                    onClick = onStartTwoFactorSetup,
                                    enabled = !twoFactorBusy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("setup_2fa_button")
                                ) {
                                    Text("Set up 2FA")
                                }
                            }
                        }
                    }
                }
                Text("Changes apply cleanly to your active hash account on this device.", style = MaterialTheme.typography.bodySmall, color = g.brand)
            }
        }
    }
}

/** Screen 42: Privacy Policy */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Privacy Policy", "Updated December 2026", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel {
                    Text("1. Account Isolation", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Your Talqent conversations, drafts, statuses, call logs, and preferences are stored strictly under your private hash ID on this device — no Google account or phone signup required.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassPanel {
                    Text("2. Real-Time Cloud Sync", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Messages and @username directory lookups sync over encrypted HTTPS and WebSocket connections so your chats stay consistent across devices.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                GlassPanel {
                    Text("3. Minimal Permissions", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Media selection uses the zero-permission Android Photo Picker. Camera and microphone are requested only when you open those features.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** Screen 9: Blocked Users */
@Composable
fun BlockedUsersScreen(
    blocked: List<BlockedUser>,
    onUnblock: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Blocked Users", "${blocked.size} restricted accounts", onBack = onBack)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (blocked.isEmpty()) {
                    item {
                        GlassPanel { Text("No blocked users.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                } else {
                    items(blocked, key = { it.id.ifBlank { it.hashCode().toString() } }) { u ->
                        GlassPanel {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TalqentAvatar(u.displayName.take(2), "terracotta", 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("${u.handle} · ${u.reason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                GlassPill(onClick = { onUnblock(u.id) }, testTag = "unblock_${u.id}") {
                                    Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Unblock", tint = g.brand, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Unblock", style = MaterialTheme.typography.labelMedium, color = g.brand)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Screen 53: Theme & Colours */
@Composable
fun ThemeColoursScreen(
    preferences: AppPreferences,
    onUpdatePrefs: (Map<String, Any>, String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val accents = listOf(
        Triple("obsidian", "Obsidian Black", BrandTeal),
        Triple("graphite", "Graphite", AccentSlate),
        Triple("charcoal", "Charcoal", AccentSage),
        Triple("zinc", "Architectural Zinc", AccentTerracotta)
    )
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Theme & Colours", "Live Liquid-Glass styling", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = g.brand)
                        Spacer(Modifier.width(8.dp))
                        Text("Surface Mode", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (k, label) ->
                            val sel = preferences.themeMode == k
                            GlassPill(selected = sel, onClick = { onUpdatePrefs(mapOf("themeMode" to k), "Theme set to $label") }, testTag = "theme_mode_$k", modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = if (sel) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                GlassPanel {
                    Text("Brand Accent", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    accents.forEachIndexed { i, (id, label, color) ->
                        val active = preferences.accentId == id || (id == "obsidian" && preferences.accentId == "teal")
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                onUpdatePrefs(mapOf("accentId" to id), "Accent switched to $label")
                            }.padding(10.dp).testTag("accent_$id"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(color).border(2.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                                if (active) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (active) Text("Selected", style = MaterialTheme.typography.labelMedium, color = g.brand)
                        }
                        if (i < accents.lastIndex) GlassDivider()
                    }
                }
            }
        }
    }
}

/** Screen 25: Font Size */
@Composable
fun FontSizeScreen(
    preferences: AppPreferences,
    onUpdatePrefs: (Map<String, Any>, String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Font Size", "Scales Inter across Talqent", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassPanel {
                    Text("Live preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Surface(color = g.brand, shape = OutgoingBubbleShape, modifier = Modifier.align(Alignment.End)) {
                        Text("Calm typography makes long chats effortless to read.", color = g.onBrand, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                    }
                }
                GlassPanel(contentPadding = PaddingValues(10.dp)) {
                    listOf("small" to "Compact (90%)", "normal" to "Default (100%)", "large" to "Large (112%)", "xl" to "Extra Large (124%)").forEachIndexed { idx, (k, label) ->
                        val sel = preferences.fontScale == k
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onUpdatePrefs(mapOf("fontScale" to k), "Font scale: $label") }.padding(12.dp).testTag("font_$k"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (sel) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = g.brand)
                        }
                        if (idx < 3) GlassDivider()
                    }
                }
            }
        }
    }
}

/** Screen 57: Chat Wallpaper */
@Composable
fun WallpaperScreen(
    preferences: AppPreferences,
    onUpdatePrefs: (Map<String, Any>, String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val presets = listOf(
        "white" to "Pure White Glass",
        "frost" to "Frosted Mist",
        "smoke" to "Smoked Glass",
        "dots" to "Architectural Dots",
        "grid" to "Fine Glass Grid",
        "grain" to "Optical Grain"
    )
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Chat Wallpaper", "Live preview", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Live optical preview of bubbles over selected wallpaper
                GlassPanel(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = g.glassPanel,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 6.dp),
                            border = BorderStroke(1.dp, g.glassBorder)
                        ) {
                            Text(
                                "Optical frost looks calm here",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            color = g.brand,
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 6.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text(
                                "Clean & monochrome",
                                style = MaterialTheme.typography.bodySmall,
                                color = g.onBrand,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                GlassPanel(contentPadding = PaddingValues(10.dp)) {
                    presets.forEachIndexed { idx, (id, label) ->
                        val active = preferences.wallpaperId == id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onUpdatePrefs(mapOf("wallpaperId" to id), "Wallpaper: $label") }
                                .padding(14.dp)
                                .testTag("wallpaper_$id"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Wallpaper,
                                contentDescription = null,
                                tint = if (active) g.brand else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            if (active) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = g.brand)
                        }
                        if (idx < presets.lastIndex) GlassDivider()
                    }
                }
            }
        }
    }
}

/** Screen 7: Backup & Restore */
@Composable
fun BackupRestoreScreen(
    onBackupNow: () -> Unit,
    onExportEncrypted: (() -> String?)? = null,
    onImportEncrypted: ((String) -> Result<String>)? = null,
    onNotify: (String) -> Unit = {},
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val context = androidx.compose.ui.platform.LocalContext.current

    val exportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && onExportEncrypted != null) {
            val payload = onExportEncrypted()
            if (payload != null) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onNotify("Encrypted backup exported")
                }.onFailure { err ->
                    onNotify(err.localizedMessage ?: "Export failed")
                }
            }
        }
    }

    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && onImportEncrypted != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: throw IllegalStateException("Could not read file")
            }.onSuccess { raw ->
                onImportEncrypted(raw)
                    .onSuccess { msg -> onNotify(msg) }
                    .onFailure { err -> onNotify(err.localizedMessage ?: "Wrong hash key or invalid file") }
            }.onFailure { err ->
                onNotify(err.localizedMessage ?: "Could not open backup")
            }
        }
    }

    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Backup & Restore", "Encrypted local snapshot", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GlassPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = g.onlineGreen, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("AES-256 Encrypted Backup", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Locked with your private Talqent hash ID. Stored locally with zero cloud uploads.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (onExportEncrypted != null) {
                                exportLauncher.launch("talqent-backup.tqb")
                            } else {
                                onBackupNow()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("backup_export_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) { Text("Export Encrypted Backup") }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            if (onImportEncrypted != null) {
                                importLauncher.launch(arrayOf("*/*"))
                            } else {
                                onBackupNow()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("backup_import_btn"),
                        shape = PillShape
                    ) { Text("Restore From Backup File", color = g.brand) }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onBackupNow,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("backup_now_btn"),
                        shape = PillShape
                    ) { Text("Verify Local Snapshot", color = MaterialTheme.colorScheme.onSurface) }
                }
            }
        }
    }
}

/** Screen 51: Storage Usage */
@Composable
fun StorageUsageScreen(
    totalBytes: Long = 0L,
    messageCount: Int = 0,
    mediaCount: Int = 0,
    onClearCache: () -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val totalKb = (totalBytes / 1024L).coerceAtLeast(0L)
    val sizeLabel = if (totalKb >= 1024L) "${"%.1f".format(totalKb / 1024f)} MB" else "$totalKb KB"
    val totalItems = (messageCount + mediaCount).coerceAtLeast(1)
    val mediaFrac = (mediaCount.toFloat() / totalItems.toFloat()).coerceIn(0.05f, 0.85f)
    val msgFrac = (1f - mediaFrac).coerceAtLeast(0.15f)
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Storage Usage", "$sizeLabel stored on device", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                GlassPanel {
                    Text("Breakdown", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                        val w = size.width
                        drawRoundRect(g.brand, Offset.Zero, Size(w * msgFrac, size.height), CornerRadius(12f, 12f))
                        drawRect(AccentTerracotta, Offset((w * msgFrac + 4f).coerceAtMost(w), 0f), Size((w * mediaFrac - 4f).coerceAtLeast(0f), size.height))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("• Messages & History — $messageCount items", style = MaterialTheme.typography.bodySmall)
                    Text("• Photos, Files & Voice Notes — $mediaCount items", style = MaterialTheme.typography.bodySmall)
                    Text("• Local Store & Cache — $sizeLabel", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(16.dp))
                    OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth().height(48.dp).testTag("clear_cache_btn"), shape = PillShape) {
                        Text("Clear Temporary Cache", color = g.brand)
                    }
                }
            }
        }
    }
}

/** Screen 24: Email Recovery */
@Composable
fun EmailRecoveryScreen(
    profile: UserProfile,
    onSaveEmail: (String) -> Unit,
    onBack: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var email by remember(profile.recoveryEmail) { mutableStateOf(profile.recoveryEmail.ifBlank { profile.email }) }
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Email Recovery", "Protect account access", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel {
                    Text("Recovery Email", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Used only to confirm identity changes and hash rotation alerts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(email, { email = it }, label = { Text("Email address") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("recovery_email_input"), shape = RoundedCornerShape(14.dp))
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { onSaveEmail(email.trim()); onBack() },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_recovery_email_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) { Text("Save Recovery Email") }
                }
            }
        }
    }
}

/** Screen 8: Battery & Background Help */
@Composable
fun BatteryHelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val g = LocalTalqentGlass.current
    GlassCanvas {
        Column(modifier = Modifier.fillMaxSize()) {
            GlassSubHeader("Battery & Background Help", "Reliable calls & alerts", onBack = onBack)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassPanel {
                    Text("Keep Talqent responsive", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("If messages or incoming calls arrive late on battery-saving devices, set Talqent's battery mode to Unrestricted inside Android App Info.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                            }
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_app_info_btn"),
                        shape = PillShape,
                        colors = ButtonDefaults.buttonColors(containerColor = g.brand, contentColor = g.onBrand)
                    ) { Text("Open Android App Settings") }
                }
            }
        }
    }
}
