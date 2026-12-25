package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Conversation
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import com.example.ui.viewmodel.TalqentViewModel
import com.example.util.LinkPreviewData
import kotlinx.coroutines.delay

/**
 * Monochrome frosted card rendered underneath a message bubble containing a URL.
 */
@Composable
fun LinkPreviewCard(
    preview: LinkPreviewData,
    outgoing: Boolean,
    onOpen: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val cardBg = if (outgoing) g.onBrand.copy(alpha = 0.14f) else g.avatarTint
    val fg = if (outgoing) g.onBrand else MaterialTheme.colorScheme.onSurface
    val subFg = if (outgoing) g.onBrand.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (outgoing) g.onBrand.copy(alpha = 0.18f) else g.glassPill),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Link, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preview.domain,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = subFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preview.pathTitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "Open link",
            tint = subFg,
            modifier = Modifier.size(15.dp)
        )
    }
}

/**
 * Frosted glass dialog for configuring per-chat disappearing message timers.
 */
@Composable
fun DisappearingTimerDialog(
    currentTimer: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val options = listOf(
        "Off" to "Keep messages permanently",
        "10s" to "Auto-delete 10 seconds after sending",
        "1m" to "Auto-delete after 1 minute",
        "1h" to "Auto-delete after 1 hour",
        "24h" to "Auto-delete after 24 hours"
    )
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("disappearing_timer_dialog")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Timer, contentDescription = null, tint = g.brand, modifier = Modifier.size(22.dp))
                Text("Disappearing messages", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Spacer(Modifier.height(10.dp))
            options.forEachIndexed { idx, (code, desc) ->
                val active = currentTimer.equals(code, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .liquidTouch(pressScale = 0.97f) {
                            onSelect(code)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(code, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (active) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = g.brand, modifier = Modifier.size(18.dp))
                    }
                }
                if (idx < options.lastIndex) GlassDivider()
            }
        }
    }
}

/**
 * Frosted glass dialog for forwarding selected messages to another conversation.
 */
@Composable
fun ForwardPickerDialog(
    conversations: List<Conversation>,
    count: Int,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).testTag("forward_picker_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Forward $count message${if (count > 1) "s" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(4.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(conversations, key = { it.id }) { conv ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .liquidTouch(pressScale = 0.97f) {
                                onPick(conv.id)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TalqentAvatar(conv.avatarInitials, conv.avatarTone, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(conv.kind.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    GlassDivider()
                }
            }
        }
    }
}

/**
 * In-chat Talqent AI frosted glass tools dialog:
 * Summarize thread, Smart quick-reply chips, and live message translation.
 */
@Composable
fun ChatAiToolsDialog(
    initialTranslateText: String,
    isBusy: Boolean,
    summaryText: String?,
    smartReplies: List<String>,
    translatedText: String?,
    errorMessage: String?,
    onSummarize: () -> Unit,
    onGenerateReplies: () -> Unit,
    onTranslate: (String, String) -> Unit,
    onUseReply: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var activeTab by remember(initialTranslateText) {
        mutableStateOf(if (initialTranslateText.isNotBlank()) "translate" else "summary")
    }
    var targetLang by remember { mutableStateOf("Hindi") }

    LaunchedEffect(activeTab, initialTranslateText) {
        if (activeTab == "summary" && summaryText == null && !isBusy) {
            onSummarize()
        } else if (activeTab == "replies" && smartReplies.isEmpty() && !isBusy) {
            onGenerateReplies()
        } else if (activeTab == "translate" && initialTranslateText.isNotBlank() && translatedText == null && !isBusy) {
            onTranslate(initialTranslateText, targetLang)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassPanel(
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp).testTag("chat_ai_tools_dialog")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = g.brand, modifier = Modifier.size(20.dp))
                    Text("Talqent AI", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close AI tools")
                }
            }

            // Tab pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("summary" to "Summary", "replies" to "Replies", "translate" to "Translate").forEach { (key, label) ->
                    TalqentFilterChip(
                        label = label,
                        selected = activeTab == key,
                        onClick = { activeTab = key },
                        testTag = "ai_tool_tab_$key"
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (activeTab == "translate") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Hindi", "Hinglish", "English", "Spanish").forEach { lang ->
                            Surface(
                                onClick = {
                                    targetLang = lang
                                    if (initialTranslateText.isNotBlank()) {
                                        onTranslate(initialTranslateText, lang)
                                    }
                                },
                                shape = PillShape,
                                color = if (targetLang == lang) g.brand else g.glassPill,
                                border = BorderStroke(1.dp, if (targetLang == lang) g.brand else g.glassBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Translate,
                                        contentDescription = null,
                                        tint = if (targetLang == lang) g.onBrand else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        lang,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (targetLang == lang) g.onBrand else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = g.danger.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, g.danger.copy(alpha = 0.3f))
                    ) {
                        Text(
                            errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = g.danger,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                when (activeTab) {
                    "summary" -> {
                        if (isBusy && summaryText.isNullOrBlank()) {
                            AiLoadingRow("Summarizing thread…")
                        } else {
                            Text(
                                text = summaryText?.takeIf { it.isNotBlank() } ?: "No summary yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    "replies" -> {
                        if (isBusy && smartReplies.isEmpty()) {
                            AiLoadingRow("Drafting quick replies…")
                        } else if (smartReplies.isEmpty()) {
                            Text(
                                "No replies generated yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            smartReplies.forEach { suggestion ->
                                Surface(
                                    onClick = {
                                        onUseReply(suggestion)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = g.glassPill,
                                    border = BorderStroke(1.dp, g.glassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                    "translate" -> {
                        if (initialTranslateText.isBlank()) {
                            Text(
                                "Long-press any message and tap Translate to translate it live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Original: ${initialTranslateText.take(160)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GlassDivider()
                            if (isBusy && translatedText.isNullOrBlank()) {
                                AiLoadingRow("Translating to $targetLang…")
                            } else {
                                Text(
                                    text = translatedText?.takeIf { it.isNotBlank() } ?: "Translating…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiLoadingRow(label: String) {
    val g = LocalTalqentGlass.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = g.brand
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Floating frosted in-app notification banner.
 * Automatically masks message content when App Lock is enabled for privacy.
 */
@Composable
fun InAppNotificationBanner(
    event: TalqentViewModel.InAppBannerEvent?,
    privacyMaskEnabled: Boolean,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current

    LaunchedEffect(event?.id) {
        if (event != null) {
            delay(4200L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        event?.let { b ->
            Surface(
                onClick = {
                    onDismiss()
                    onOpen(b.conversationId)
                },
                shape = RoundedCornerShape(20.dp),
                color = g.glassDock,
                border = BorderStroke(1.dp, g.glassBorder),
                shadowElevation = 10.dp,
                modifier = Modifier.fillMaxWidth().testTag("in_app_notification_banner")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (privacyMaskEnabled) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(g.avatarTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = g.brand, modifier = Modifier.size(18.dp))
                        }
                    } else {
                        TalqentAvatar(b.senderTitle.take(2), "teal", size = 38.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (privacyMaskEnabled) "Talqent" else b.senderTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (privacyMaskEnabled) "New encrypted message" else b.preview,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
