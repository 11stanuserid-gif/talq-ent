package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.PillShape
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class WakeSample(
    val point: Offset,
    val createdAtNanos: Long
)

/**
 * High-craft non-circular organic liquid-glass touch & slide wave:
 * - On tap/press: emits TWO layered harmonic fluid waves (body + lagging specular crest)
 *   expanding organically from the exact touch coordinate with zero hard circle edges.
 * - On slide/drag: tracks finger movement non-destructively (never blocks LazyColumn scroll
 *   or SwipeToReply) and paints a silky shimmering liquid-glass wake wave trailing the finger.
 * - Driven entirely on GPU graphicsLayer + Path reuse for smooth 120fps motion.
 */
fun Modifier.liquidTouch(
    enabled: Boolean = true,
    pressScale: Float = 0.97f,
    rippleColor: Color? = null,
    onClick: () -> Unit
): Modifier = composed {
    val g = LocalTalqentGlass.current
    val isLightInk = rippleColor == Color.White || g.isDark
    val bodyTint = rippleColor ?: if (g.isDark) Color.White else Color(0xFF141418)
    val crestTint = if (isLightInk) Color.White else Color(0xFFFFFFFF)
    val refractionTint = if (isLightInk) Color.White.copy(alpha = 0.85f) else Color(0xFF0B0B0D)

    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    var touchPoint by remember { mutableStateOf(Offset.Unspecified) }
    var dragVelocity by remember { mutableStateOf(Offset.Zero) }
    val wakePoints = remember { mutableStateListOf<WakeSample>() }

    val primaryProgress = remember { Animatable(0f) }
    val secondaryProgress = remember { Animatable(0f) }
    val waveAlpha = remember { Animatable(0f) }
    val primaryPath = remember { Path() }
    val secondaryPath = remember { Path() }

    val reduceMotion = g.reduceMotion
    // Viscous droplet squash-and-stretch with soft elastic spring recovery
    val squashDepth = if (reduceMotion) 0f else (1f - pressScale).coerceIn(0.014f, 0.065f)
    val scaleX by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 1f + squashDepth * 0.34f else 1f,
        animationSpec = if (reduceMotion) tween(60) else spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "liquid_scale_x"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (isPressed && !reduceMotion) 1f - squashDepth * 1.18f else 1f,
        animationSpec = if (reduceMotion) tween(60) else spring(dampingRatio = 0.52f, stiffness = 420f),
        label = "liquid_scale_y"
    )

    // Keep fallback PressInteraction sync for accessibility / TalkBack triggers
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collectLatest { interaction ->
            if (interaction is PressInteraction.Press && !isPressed) {
                isPressed = true
                touchPoint = interaction.pressPosition
                launch {
                    waveAlpha.snapTo(1f)
                }
                launch {
                    primaryProgress.snapTo(0.05f)
                    primaryProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    secondaryProgress.snapTo(0f)
                    kotlinx.coroutines.delay(75L)
                    secondaryProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                    )
                }
            } else if (interaction is PressInteraction.Release || interaction is PressInteraction.Cancel) {
                isPressed = false
                launch {
                    waveAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                // Observe on Initial pass WITHOUT consuming so scroll & swipe gestures stay effortless
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                isPressed = true
                touchPoint = down.position
                dragVelocity = Offset.Zero
                wakePoints.clear()
                wakePoints.add(WakeSample(down.position, System.nanoTime()))

                val primaryJob = scope.launch {
                    waveAlpha.snapTo(1f)
                    primaryProgress.snapTo(0.06f)
                    primaryProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
                    )
                }
                val secondaryJob = scope.launch {
                    secondaryProgress.snapTo(0f)
                    kotlinx.coroutines.delay(80L)
                    secondaryProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing)
                    )
                }

                var lastPos = down.position
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change != null) {
                        val pos = change.position
                        val dx = pos.x - lastPos.x
                        val dy = pos.y - lastPos.y
                        val dist = hypot(dx, dy)
                        if (dist > 2f) {
                            dragVelocity = Offset(dx, dy)
                            touchPoint = pos
                            lastPos = pos
                            val now = System.nanoTime()
                            wakePoints.add(WakeSample(pos, now))
                            // Keep trail crisp and bounded for zero GC spikes
                            while (wakePoints.size > 14) {
                                wakePoints.removeAt(0)
                            }
                            // Gently keep wave luminous while actively sliding
                            if (waveAlpha.value < 0.92f) {
                                scope.launch { waveAlpha.snapTo(0.95f) }
                            }
                        }
                        if (!change.pressed) break
                    } else {
                        break
                    }
                } while (true)

                isPressed = false
                scope.launch {
                    waveAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
                    )
                    wakePoints.clear()
                    primaryJob.cancel()
                    secondaryJob.cancel()
                }
            }
        }
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
        }
        .drawWithContent {
            drawContent()
            if (reduceMotion) return@drawWithContent
            val alpha = waveAlpha.value
            val p1 = primaryProgress.value
            val p2 = secondaryProgress.value
            if (alpha > 0.01f && (p1 > 0.01f || wakePoints.isNotEmpty())) {
                val center = if (touchPoint != Offset.Unspecified) {
                    touchPoint
                } else {
                    Offset(size.width * 0.5f, size.height * 0.5f)
                }

                fun buildOrganicWave(path: Path, progress: Float, phaseOffset: Float, scaleMult: Float) {
                    path.reset()
                    val baseRx = maxOf(size.width * 0.88f, size.height * 2.2f) * scaleMult
                    val baseRy = maxOf(size.height * 1.38f, size.width * 0.34f) * scaleMult
                    val rx = (baseRx * progress).coerceAtLeast(10f)
                    val ry = (baseRy * (0.48f + 0.52f * progress)).coerceAtLeast(10f)
                    val wobble = (1f - progress) * 0.26f + 0.08f
                    val phase = progress * 6.4f + phaseOffset
                    val steps = 20
                    val pts = Array(steps) { i ->
                        val angle = (i.toDouble() / steps * Math.PI * 2.0)
                        val wave = 1f +
                            wobble * sin(angle * 2.0 + phase).toFloat() +
                            (wobble * 0.58f) * cos(angle * 3.0 - phase * 0.85f).toFloat() +
                            (wobble * 0.24f) * sin(angle * 5.0 + phase * 1.3f).toFloat()
                        Offset(
                            x = center.x + (cos(angle) * rx * wave).toFloat() + dragVelocity.x * 0.25f,
                            y = center.y + (sin(angle) * ry * wave).toFloat() + dragVelocity.y * 0.12f
                        )
                    }
                    val startMid = Offset(
                        (pts.last().x + pts.first().x) / 2f,
                        (pts.last().y + pts.first().y) / 2f
                    )
                    path.moveTo(startMid.x, startMid.y)
                    for (i in pts.indices) {
                        val curr = pts[i]
                        val next = pts[(i + 1) % pts.size]
                        val mid = Offset((curr.x + next.x) / 2f, (curr.y + next.y) / 2f)
                        path.quadraticTo(curr.x, curr.y, mid.x, mid.y)
                    }
                    path.close()
                }

                // 1) Primary organic fluid body (richer optical contrast on both white and black glass)
                if (p1 > 0.01f) {
                    buildOrganicWave(primaryPath, p1, 0f, 1.0f)
                    val bodyAlpha = if (isLightInk) 0.22f else 0.15f
                    drawPath(
                        path = primaryPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                crestTint.copy(alpha = 0.28f * alpha * (1f - p1 * 0.3f)),
                                bodyTint.copy(alpha = bodyAlpha * alpha * (1f - p1 * 0.25f)),
                                bodyTint.copy(alpha = 0.02f * alpha)
                            ),
                            center = center,
                            radius = maxOf(size.width * 0.72f, 40f) * p1.coerceAtLeast(0.25f)
                        )
                    )
                    // Crisp refraction crest rim around the organic wave contour
                    drawPath(
                        path = primaryPath,
                        color = if (isLightInk) {
                            Color.White.copy(alpha = 0.42f * alpha * (1f - p1 * 0.65f))
                        } else {
                            refractionTint.copy(alpha = 0.18f * alpha * (1f - p1 * 0.60f))
                        },
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    // Inner bright specular liquid highlight rim
                    drawPath(
                        path = primaryPath,
                        color = Color.White.copy(alpha = (if (isLightInk) 0.32f else 0.56f) * alpha * (1f - p1 * 0.55f)),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // 2) Secondary lagging harmonic wave crest (creates real multi-ripple liquid depth!)
                if (p2 > 0.01f) {
                    buildOrganicWave(secondaryPath, p2, 1.65f, 0.86f)
                    drawPath(
                        path = secondaryPath,
                        color = if (isLightInk) {
                            Color.White.copy(alpha = 0.28f * alpha * (1f - p2 * 0.7f))
                        } else {
                            refractionTint.copy(alpha = 0.11f * alpha * (1f - p2 * 0.68f))
                        },
                        style = Stroke(width = 1.25.dp.toPx())
                    )
                }

                // 3) Trailing fluid wake ribbon when sliding across a row, chip, or dock tab
                if (wakePoints.size >= 2) {
                    for (i in 1 until wakePoints.size) {
                        val prev = wakePoints[i - 1].point
                        val curr = wakePoints[i].point
                        val t = i.toFloat() / wakePoints.size.toFloat()
                        drawLine(
                            color = bodyTint.copy(alpha = (if (isLightInk) 0.20f else 0.10f) * alpha * t),
                            start = prev,
                            end = curr,
                            strokeWidth = (10.dp.toPx() + 18.dp.toPx() * t),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = crestTint.copy(alpha = (if (isLightInk) 0.34f else 0.44f) * alpha * t),
                            start = prev,
                            end = curr,
                            strokeWidth = (3.dp.toPx() + 7.dp.toPx() * t),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // 4) Gliding diagonal glass caustic light sheen across the surface
                val sweepCenter = center.x + (p1 - 0.5f) * size.width * 1.25f
                val bandWidth = size.width * 0.38f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            crestTint.copy(alpha = (if (isLightInk) 0.22f else 0.34f) * alpha * (1f - p1 * 0.35f)),
                            Color.Transparent
                        ),
                        start = Offset(sweepCenter - bandWidth, 0f),
                        end = Offset(sweepCenter + bandWidth, size.height)
                    )
                )
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Passive optical liquid wave sheen overlay for glass docks/bars/headers.
 * Tracks touches and slides without consuming events so all child taps keep working normally.
 */
fun Modifier.liquidSurfaceWave(): Modifier = composed {
    val g = LocalTalqentGlass.current
    val scope = rememberCoroutineScope()
    var fingerPos by remember { mutableStateOf(Offset.Unspecified) }
    val glowAlpha = remember { Animatable(0f) }
    val rippleRadius = remember { Animatable(0f) }

    this
        .pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                fingerPos = down.position
                scope.launch {
                    glowAlpha.snapTo(1f)
                    rippleRadius.snapTo(0.18f)
                    rippleRadius.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                    )
                }
                do {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change != null) {
                        fingerPos = change.position
                        if (!change.pressed) break
                    } else {
                        break
                    }
                } while (true)
                scope.launch {
                    glowAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (g.reduceMotion) return@drawWithContent
            val alpha = glowAlpha.value
            val p = rippleRadius.value
            if (alpha > 0.01f && fingerPos != Offset.Unspecified) {
                val halfW = (size.width * 0.42f * (0.45f + 0.55f * p)).coerceAtLeast(32f)
                val bandShift = (p - 0.5f) * 28.dp.toPx()
                val startX = fingerPos.x - halfW + bandShift
                val endX = fingerPos.x + halfW + bandShift
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            (if (g.isDark) Color.White else Color(0xFF0B0B0D)).copy(alpha = (if (g.isDark) 0.14f else 0.09f) * alpha),
                            Color.White.copy(alpha = (if (g.isDark) 0.34f else 0.56f) * alpha),
                            (if (g.isDark) Color.White else Color(0xFF0B0B0D)).copy(alpha = (if (g.isDark) 0.10f else 0.06f) * alpha),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(endX, size.height)
                    )
                )
            }
        }
}

/**
 * Silky monochrome liquid-glass switch with spring thumb glide and elastic droplet stretch.
 * Visual capsule is 52x30dp inside a 48dp tall accessible touch target.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val g = LocalTalqentGlass.current
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    var pressed by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is PressInteraction.Press -> pressed = true
                is PressInteraction.Release, is PressInteraction.Cancel -> pressed = false
            }
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (g.reduceMotion) tween(90) else spring(
            dampingRatio = 0.70f,
            stiffness = 440f
        ),
        label = "liquid_switch_progress"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) g.brand else if (g.isDark) Color(0xFF28282E) else Color(0xFFDCDCE2),
        animationSpec = tween(durationMillis = if (g.reduceMotion) 80 else 190, easing = FastOutSlowInEasing),
        label = "liquid_switch_track"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) g.brand else if (g.isDark) Color(0xFF3E3E47) else Color(0xFFC4C4CD),
        animationSpec = tween(durationMillis = if (g.reduceMotion) 80 else 190, easing = FastOutSlowInEasing),
        label = "liquid_switch_border"
    )

    // Elastic liquid droplet stretch during glide or press
    val midTravel = if (g.reduceMotion) 0f else sin(progress.coerceIn(0f, 1f) * Math.PI).toFloat()
    val thumbHeight = 24.dp
    val thumbWidth = 24.dp + (8.dp * midTravel) + (if (pressed && !g.reduceMotion) 5.dp else 0.dp)
    val trackWidth = 52.dp
    val trackHeight = 30.dp
    val innerPadding = 3.dp
    val maxTravel = trackWidth - innerPadding * 2 - thumbWidth

    val thumbColor = if (checked) g.onBrand else Color.White
    val thumbShadowColor = if (g.isDark) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .height(48.dp)
            .width(56.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(PillShape)
                .background(trackColor)
                .border(BorderStroke(1.dp, borderColor), PillShape)
                .padding(innerPadding),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (maxTravel.toPx() * progress).roundToInt(),
                            y = 0
                        )
                    }
                    .width(thumbWidth)
                    .height(thumbHeight)
                    .shadow(
                        elevation = 3.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = thumbShadowColor,
                        spotColor = thumbShadowColor
                    )
                    .clip(PillShape)
                    .background(thumbColor)
            )
        }
    }
}
