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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Debounces rapid search input so filters never thrash on every keystroke. */
@Composable
fun rememberDebouncedText(value: String, delayMillis: Long = 220L): String {
    var debounced by remember { mutableStateOf(value) }
    LaunchedEffect(value) {
        if (value.isEmpty()) {
            debounced = ""
        } else {
            delay(delayMillis)
            debounced = value
        }
    }
    return debounced
}

/** Adaptive centered container preventing stretched layouts on tablets and foldables. */
@Composable
fun ResponsiveGlassContainer(
    maxWidth: Dp = 640.dp,
    fillHeight: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
        propagateMinConstraints = fillHeight
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
        ) {
            content()
        }
    }
}

/** Highlights matching search substrings cleanly in real-time search lists. */
fun highlightSearchMatch(
    text: String,
    query: String,
    highlightColor: Color
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val startIdx = text.indexOf(cleanQuery, ignoreCase = true)
    if (startIdx < 0) return AnnotatedString(text)
    val endIdx = (startIdx + cleanQuery.length).coerceAtMost(text.length)
    return buildAnnotatedString {
        if (startIdx > 0) append(text.substring(0, startIdx))
        withStyle(
            SpanStyle(
                color = highlightColor,
                fontWeight = FontWeight.SemiBold,
                background = highlightColor.copy(alpha = 0.14f)
            )
        ) {
            append(text.substring(startIdx, endIdx))
        }
        if (endIdx < text.length) append(text.substring(endIdx))
    }
}

/** Shimmering monochrome skeleton matching exact conversation row height to prevent layout shifts. */
@Composable
fun ChatListSkeleton(rows: Int = 7) {
    val g = LocalTalqentGlass.current
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val base = if (g.isDark) Color(0xFF22222A) else Color(0xFFDCDCE4)
    val highlight = if (g.isDark) Color(0xFF33333E) else Color(0xFFF3F3F7)
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 120f)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        repeat(rows) { idx ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(brush)
                )
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.42f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(brush)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(11.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                }
            }
            if (idx < rows - 1) GlassDivider()
        }
    }
}

/** Clean frosted empty state with optional clear/reset action pill. */
@Composable
fun TalqentEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(g.avatarTint)
                .border(BorderStroke(1.dp, g.glassBorder), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(4.dp))
            GlassPill(
                onClick = onAction,
                testTag = "empty_state_action_btn"
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = g.brand
                )
            }
        }
    }
}

/** Clean character-led empty / error state without duplicate circular icon clutter. */
@Composable
fun TalqentMascotState(
    mood: MascotMood,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    mascotSize: androidx.compose.ui.unit.Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TalqentAnimatedMascot(
            size = mascotSize,
            mood = mood,
            showSpeedStreaks = false,
            enableFlightLoop = false,
            showGroundShadow = true,
            enableTapBounce = true,
            contentDescription = title
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(Modifier.height(4.dp))
            GlassPill(
                onClick = onAction,
                testTag = "empty_state_action_btn"
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = g.brand
                )
            }
        }
    }
}

/**
 * Horizontal swipe-to-reply gesture container for chat & group message bubbles.
 * Slides right with elastic resistance, reveals a frosted reply badge, fires haptic feedback
 * at the trigger threshold, and springs smoothly back to zero.
 */
@Composable
fun SwipeToReplyContainer(
    onReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val g = LocalTalqentGlass.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val triggerPx = with(density) { 48.dp.toPx() }
    val maxDragPx = with(density) { 78.dp.toPx() }
    val offsetX = remember { Animatable(0f) }
    var triggered by remember { mutableStateOf(false) }

    val progress = (offsetX.value / triggerPx).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxWidth()) {
        // Sweeping liquid wave glow trailing the slide-to-reply gesture
        if (offsetX.value > 2f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                (if (g.isDark) Color.White else g.brand).copy(alpha = 0.14f * progress),
                                Color.White.copy(alpha = 0.24f * progress),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = (offsetX.value * 3.2f).coerceAtLeast(120f)
                        )
                    )
            )
            // Revealed frosted reply icon badge on left
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        val s = 0.52f + 0.48f * progress
                        scaleX = s
                        scaleY = s
                        alpha = progress
                    }
                    .clip(CircleShape)
                    .background(if (progress >= 1f) g.brand else g.glassPill)
                    .border(BorderStroke(1.dp, if (progress >= 1f) g.brand else g.glassBorder), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = "Reply",
                    tint = if (progress >= 1f) g.onBrand else g.brand,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (delta > 0f || offsetX.value > 0f) {
                            val resisted = if (offsetX.value > triggerPx) delta * 0.42f else delta * 0.85f
                            val next = (offsetX.value + resisted).coerceIn(0f, maxDragPx)
                            scope.launch { offsetX.snapTo(next) }
                            if (next >= triggerPx && !triggered) {
                                triggered = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (next < triggerPx * 0.8f && triggered) {
                                triggered = false
                            }
                        }
                    },
                    onDragStopped = {
                        val shouldReply = offsetX.value >= triggerPx
                        triggered = false
                        if (shouldReply) {
                            onReply()
                        }
                        scope.launch {
                            offsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f)
                            )
                        }
                    }
                )
        ) {
            content()
        }
    }
}
