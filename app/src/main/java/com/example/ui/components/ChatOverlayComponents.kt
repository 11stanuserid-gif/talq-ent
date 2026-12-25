package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MarkChatRead
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.ChatMessage
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Floating monochrome frosted glass context menu triggered on message long-press.
 */
@Composable
fun MessageContextMenuDialog(
    msg: ChatMessage,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onToggleStar: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    onSelect: (() -> Unit)? = null,
    onTranslate: (() -> Unit)? = null
) {
    val g = LocalTalqentGlass.current
    val haptics = LocalHapticFeedback.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Emoji Reaction Pill
            Surface(
                color = g.glassPanel,
                shape = PillShape,
                border = BorderStroke(1.dp, g.glassBorder),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf("👍", "❤️", "😂", "👏", "🔥", "✨").forEach { emoji ->
                        val active = msg.reaction == emoji
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (active) g.avatarTint else Color.Transparent)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onReact(if (active) "" else emoji)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            // Frosted Context Actions Card
            GlassPanel(
                cornerRadius = 24.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 6.dp, horizontal = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ContextMenuRow(Icons.AutoMirrored.Rounded.Reply, "Reply") { onReply(); onDismiss() }
                GlassDivider()
                ContextMenuRow(Icons.Rounded.ContentCopy, "Copy") { onCopy(); onDismiss() }
                GlassDivider()
                ContextMenuRow(
                    if (msg.starred) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (msg.starred) "Unstar" else "Star"
                ) { onToggleStar(); onDismiss() }
                GlassDivider()
                ContextMenuRow(
                    Icons.Rounded.PushPin,
                    if (msg.pinned) "Unpin" else "Pin"
                ) { onTogglePin(); onDismiss() }
                if (onTranslate != null) {
                    GlassDivider()
                    ContextMenuRow(Icons.Rounded.Translate, "Translate") { onTranslate(); onDismiss() }
                }
                if (onSelect != null) {
                    GlassDivider()
                    ContextMenuRow(Icons.Rounded.SelectAll, "Select") { onSelect(); onDismiss() }
                }
                if (onEdit != null) {
                    GlassDivider()
                    ContextMenuRow(Icons.Rounded.Edit, "Edit") { onEdit(); onDismiss() }
                }
                GlassDivider()
                ContextMenuRow(Icons.Rounded.Delete, "Delete", tint = g.danger) {
                    onDelete()
                    onDismiss()
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    icon: ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    val resolvedTint = tint ?: g.brand
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .liquidTouch(pressScale = 0.97f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = label, tint = resolvedTint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * Collapsible frosted pinned message banner below the chat header.
 */
@Composable
fun PinnedMessageStrip(
    message: ChatMessage,
    onJump: () -> Unit,
    onUnpin: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(g.glassHeader)
            .clickable(onClick = onJump)
            .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("pinned_message_strip"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .height(32.dp)
                .clip(PillShape)
                .background(g.brand)
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = g.brand, modifier = Modifier.size(13.dp))
                Text("Pinned message", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = g.brand)
            }
            Text(
                text = message.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onUnpin) {
            Icon(Icons.Rounded.Close, contentDescription = "Unpin message", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
    GlassDivider()
}

/**
 * Frosted floating @mention suggestions card for group chats.
 */
@Composable
fun MentionSuggestionsCard(
    members: List<String>,
    onPick: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    GlassPanel(
        cornerRadius = 20.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .testTag("mention_suggestions_card")
    ) {
        members.forEachIndexed { idx, name ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onPick(name) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TalqentAvatar(name.take(2), "teal", size = 30.dp)
                Text(
                    text = "@$name",
                    style = MaterialTheme.typography.titleSmall,
                    color = g.brand
                )
            }
            if (idx < members.lastIndex) GlassDivider()
        }
    }
}

/**
 * Live animated voice recorder bar with timer, waveform bars, lock toggle, cancel & send.
 */
@Composable
fun VoiceRecorderBar(
    hasMicPermission: Boolean,
    onCancel: () -> Unit,
    onSend: (String) -> Unit
) {
    val g = LocalTalqentGlass.current
    val haptics = LocalHapticFeedback.current
    var seconds by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            seconds += 1
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "voice_wave_pulse")
    val phase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_phase"
    )
    val durationLabel = "%d:%02d".format(seconds / 60, seconds % 60)

    Surface(
        shape = PillShape,
        color = g.glassDock,
        border = BorderStroke(1.dp, g.glassBorder),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_recorder_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCancel()
                },
                modifier = Modifier.testTag("voice_cancel_btn")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Cancel recording", tint = g.danger)
            }

            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(g.brand)
            )
            Text(
                text = durationLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )

            // Live waveform bars
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(12) { idx ->
                    val wave = ((sin(phase + idx * 0.72f) + 1f) / 2f).coerceIn(0.2f, 1f)
                    val barH = if (hasMicPermission) (6f + wave * 18f).dp else (6f + wave * 12f).dp
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(barH)
                            .clip(PillShape)
                            .background(g.brand.copy(alpha = 0.45f + 0.55f * wave))
                    )
                }
            }

            IconButton(
                onClick = {
                    locked = !locked
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                modifier = Modifier.testTag("voice_lock_btn")
            ) {
                Icon(
                    imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    contentDescription = if (locked) "Recording locked" else "Lock recording",
                    tint = if (locked) g.brand else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Surface(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSend(durationLabel.ifBlank { "0:03" })
                },
                shape = CircleShape,
                color = g.brand,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("voice_send_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send voice note", tint = g.onBrand, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/**
 * Full-screen monochrome glass photo lightbox with pinch-to-zoom and double-tap reset.
 */
@Composable
fun PhotoLightboxDialog(
    caption: String,
    timeLabel: String,
    onDismiss: () -> Unit
) {
    val g = LocalTalqentGlass.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF008080A))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = nextScale
                        if (nextScale > 1f) {
                            offsetX += pan.x
                            offsetY += pan.y
                        } else {
                            offsetX = 0f
                            offsetY = 0f
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                scale = 2.2f
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(20.dp)
                    .height(340.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2B2B33), Color(0xFF141418))))
                    .border(BorderStroke(1.dp, Color(0x38FFFFFF)), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Image, contentDescription = caption, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(64.dp))
                    Text("WebP Preview · Pinch to zoom", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(caption.ifBlank { "Photo" }, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(timeLabel.ifBlank { "Today" }, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("lightbox_close_btn")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close viewer", tint = Color.White)
                }
            }

            if (scale > 1.05f) {
                Surface(
                    color = g.glassPanel,
                    shape = PillShape,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 36.dp)
                ) {
                    Text(
                        text = "${(scale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

/**
 * Bidirectional swipe action wrapper for Chats list rows:
 * Swipe RIGHT → Pin / Unpin & Toggle Read
 * Swipe LEFT → Mute / Unmute & Archive
 */
@Composable
fun SwipeableConversationRow(
    pinned: Boolean,
    muted: Boolean,
    hasUnread: Boolean,
    onTogglePin: () -> Unit,
    onToggleRead: () -> Unit,
    onToggleMute: () -> Unit,
    onArchive: () -> Unit,
    content: @Composable () -> Unit
) {
    val g = LocalTalqentGlass.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val maxOpenPx = with(density) { 116.dp.toPx() }
    val offsetX = remember { Animatable(0f) }

    fun close() {
        scope.launch {
            offsetX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
        }
    }

    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))) {
        // Right swipe actions (revealed on left)
        if (offsetX.value > 2f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SwipeActionBadge(
                    icon = Icons.Rounded.PushPin,
                    label = if (pinned) "Unpin" else "Pin",
                    inverted = true
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePin()
                    close()
                }
                SwipeActionBadge(
                    icon = if (hasUnread) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread,
                    label = if (hasUnread) "Read" else "Unread",
                    inverted = false
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleRead()
                    close()
                }
            }
        }

        // Left swipe actions (revealed on right)
        if (offsetX.value < -2f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SwipeActionBadge(
                    icon = if (muted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    label = if (muted) "Unmute" else "Mute",
                    inverted = false
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleMute()
                    close()
                }
                SwipeActionBadge(
                    icon = Icons.Rounded.Archive,
                    label = "Archive",
                    inverted = true
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onArchive()
                    close()
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .background(if (offsetX.value != 0f) g.glassPanel else Color.Transparent)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        val next = (offsetX.value + delta * 0.9f).coerceIn(-maxOpenPx, maxOpenPx)
                        scope.launch { offsetX.snapTo(next) }
                    },
                    onDragStopped = {
                        val target = when {
                            offsetX.value > maxOpenPx * 0.45f -> maxOpenPx
                            offsetX.value < -maxOpenPx * 0.45f -> -maxOpenPx
                            else -> 0f
                        }
                        if (target != 0f) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            offsetX.animateTo(target, spring(dampingRatio = 0.78f, stiffness = 420f))
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeActionBadge(
    icon: ImageVector,
    label: String,
    inverted: Boolean,
    onClick: () -> Unit
) {
    val g = LocalTalqentGlass.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (inverted) g.brand else g.glassPill,
        border = BorderStroke(1.dp, if (inverted) g.brand else g.glassBorder),
        modifier = Modifier
            .size(50.dp)
            .testTag("swipe_action_${label.lowercase()}")
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (inverted) g.onBrand else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (inverted) g.onBrand else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
