package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Expressive state-machine moods for the sleek, hand-free Talqent sender ghost logo. */
enum class MascotMood {
    /** Figure-8 Lissajous float, silk-rippling tails, autonomous blinks, subtle speed-ready lean. */
    IDLE,

    /** Curious orbit, faster tail flutter, eyes up-right, mini frosted chat bubble `...`. */
    THINKING,

    /** Anticipation crouch -> parabolic jump -> happy `^ ^` eyes -> sparkle ring burst. */
    HAPPY,

    /** Cozy low tuck, closed shy eyes `( ˘ ˘ )`, soft blush glow (masked hash / secret PIN). */
    SHY,

    /** Whip-lag recoil shake with secondary eye follow-through, wincing `> <` eyes, & alert badge. */
    ERROR,

    /** Curious side-tilt, scanning eyes, & subtle `?` glass pill for empty search / filter states. */
    CURIOUS,

    /** Calm resting float with peaceful curved eyes & subtle quiet dot/z accent for empty inboxes. */
    QUIET,

    /** High-speed message-sender dash with matched spline ribbon wake & curved return loop. */
    SEND_DASH
}

private data class SparkParticle(
    val angle: Float,
    val speed: Float,
    val radiusRatio: Float,
    val color: Color,
    var age: Float = 0f,
    val maxAge: Float = 0.72f
)

private data class GhostEcho(
    val offsetX: Float,
    val offsetY: Float,
    val tiltDeg: Float,
    val scaleX: Float,
    val scaleY: Float,
    var alpha: Float
)

/** World-space sample (normalized to `w, h`) of the 3 exact tail-scallop tips for seamless wake ribbons. */
private data class TailWakeSample(
    val lobe1: Offset, // Left-most long flowing tail
    val lobe2: Offset, // Middle tail scallop
    val lobe3: Offset, // Right trailing scallop
    val speed: Float,
    var age: Float = 0f
)

/**
 * Physically grounded dual-layer ground shadow shared by [TalqentAnimatedMascot] and [TalqentSplashScreen].
 *
 * Key light is consistently placed top-right, so the shadow biases slightly down-left:
 * - Layer 1: Wide feathered soft ambient penumbra (expands and softens with height, stretches on speed dash).
 * - Layer 2: Tight dark core AO contact ellipse tucked beneath the ghost's lowest tail mass.
 * - Layer 3: Faint translucent lavender caustic glow in the center (light refracting through frosted glass).
 */
@Composable
fun TalqentGroundShadow(
    modifier: Modifier = Modifier,
    width: Dp,
    height: Dp,
    liftNorm: Float = 0f,
    speedStretch: Float = 0f,
    alphaMultiplier: Float = 1f
) {
    val clampedLift = liftNorm.coerceIn(-0.4f, 2.2f)
    val clampedSpeed = speedStretch.coerceIn(0f, 1f)
    val penumbraScaleX = (1f + clampedLift * 0.14f + clampedSpeed * 0.30f).coerceIn(0.65f, 1.55f)
    val penumbraScaleY = (1f + clampedLift * 0.06f - clampedSpeed * 0.08f).coerceIn(0.60f, 1.25f)
    val coreScaleX = (1f - clampedLift * 0.34f + clampedSpeed * 0.16f).coerceIn(0.32f, 1.20f)
    val coreScaleY = (1f - clampedLift * 0.32f).coerceIn(0.32f, 1.18f)
    val penumbraAlpha = ((0.30f - clampedLift * 0.14f) * alphaMultiplier).coerceIn(0f, 0.36f)
    val coreAlpha = ((0.44f - clampedLift * 0.25f) * alphaMultiplier).coerceIn(0f, 0.50f)
    val causticAlpha = ((0.20f - clampedLift * 0.10f) * alphaMultiplier).coerceIn(0f, 0.26f)

    Canvas(
        modifier = modifier
            .width(width)
            .height(height)
    ) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 2f || h <= 2f || !w.isFinite() || !h.isFinite()) return@Canvas
        val lightBiasX = -w * 0.055f
        val cx = w * 0.5f + lightBiasX
        val cy = h * 0.52f

        if (penumbraAlpha > 0.008f) {
            val pw = w * penumbraScaleX
            val ph = h * penumbraScaleY * 1.12f
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFF42366E).copy(alpha = penumbraAlpha),
                    0.46f to Color(0xFF5D4F8E).copy(alpha = penumbraAlpha * 0.56f),
                    0.78f to Color(0xFF7B6DA8).copy(alpha = penumbraAlpha * 0.18f),
                    1.0f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = pw * 0.52f
                ),
                topLeft = Offset(cx - pw * 0.5f, cy - ph * 0.5f),
                size = Size(pw, ph)
            )
        }

        if (coreAlpha > 0.008f) {
            val cw = w * 0.56f * coreScaleX
            val ch = h * 0.58f * coreScaleY
            val coreCy = cy - h * 0.03f
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFF1F1640).copy(alpha = coreAlpha),
                    0.48f to Color(0xFF332663).copy(alpha = coreAlpha * 0.54f),
                    1.0f to Color.Transparent,
                    center = Offset(cx + w * 0.015f, coreCy),
                    radius = cw * 0.54f
                ),
                topLeft = Offset(cx + w * 0.015f - cw * 0.5f, coreCy - ch * 0.5f),
                size = Size(cw, ch)
            )
        }

        if (causticAlpha > 0.008f) {
            val bw = w * 0.30f * coreScaleX.coerceAtLeast(0.55f)
            val bh = h * 0.34f * coreScaleY.coerceAtLeast(0.55f)
            val bounceCx = cx + w * 0.04f
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to Color(0xFFD5C7FF).copy(alpha = causticAlpha),
                    0.65f to Color(0xFFB5A0FF).copy(alpha = causticAlpha * 0.42f),
                    1.0f to Color.Transparent,
                    center = Offset(bounceCx, cy - h * 0.02f),
                    radius = bw * 0.62f
                ),
                topLeft = Offset(bounceCx - bw * 0.5f, cy - h * 0.02f - bh * 0.5f),
                size = Size(bw, bh)
            )
        }
    }
}

/** Transforms a local point (relative to box size `w,h`) by the exact same pivot transform used to draw the ghost. */
private fun transformLocalPoint(
    localX: Float,
    localY: Float,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    scaleX: Float,
    scaleY: Float,
    tiltDeg: Float
): Offset {
    val px = (localX - w * 0.5f) * scaleX
    val py = (localY - h * 0.5f) * scaleY
    val rad = tiltDeg * (PI.toFloat() / 180f)
    val c = cos(rad)
    val s = sin(rad)
    return Offset(
        x = cx + px * c - py * s,
        y = cy + px * s + py * c
    )
}

/** Smooth closed round-loop flight curve (normalized to mascot size):
 * - 0.00..0.28: shoots cleanly right-upward off screen
 * - 0.28..0.66: sweeps a big graceful round arc high overhead to the far left
 * - 0.66..1.00: banks smoothly back down into exact center (0, 0)
 */
private fun evaluateRoundLoop(uRaw: Float): Triple<Float, Float, Float> {
    val u = uRaw.coerceIn(0f, 1f)
    // Returns (dxNorm, dyNorm, depthScale)
    return when {
        u < 0.28f -> {
            val p = u / 0.28f
            val e = p * p * (1.7f - 0.7f * p) // snappy accelerating launch
            val dx = e * 2.25f
            val dy = -sin(p * PI.toFloat() * 0.5f) * 0.62f - e * 0.14f
            val depth = 1f - e * 0.12f
            Triple(dx, dy, depth)
        }
        u < 0.68f -> {
            // Sweeping round arc across top-right -> high apex -> far left
            val p = (u - 0.28f) / 0.40f
            val theta = p * PI.toFloat() // 0..PI
            val dx = cos(theta) * 2.25f
            val dy = -0.76f - sin(theta) * 1.18f
            val depth = 0.88f - sin(theta) * 0.24f // gently smaller at far back apex for real 3D orbit feel
            Triple(dx, dy, depth)
        }
        else -> {
            // Graceful S-curve swoop back from far left to exact center (0, 0)
            val p = (u - 0.68f) / 0.32f
            val ease = 1f - (1f - p) * (1f - p) * (1f - p) // strong smooth brake landing
            val dx = -2.25f * (1f - ease)
            val dy = -0.76f * (1f - ease) + sin(p * PI.toFloat()) * 0.20f
            val depth = 0.88f + ease * 0.12f
            Triple(dx, dy, depth)
        }
    }
}

/**
 * Sleek, hand-free, studio-rendered Talqent sender ghost logo (120fps Compose Canvas):
 * - Pure minimalist teardrop ghost with harmonic travelling waves across all 3 flowing tails
 * - Clipped 3D volumetric porcelain/lavender shading: consistent top-right key light, core shadow arc,
 *   sculpted tail-scallop vertical creases, cool sky bounce rim, and wet-glass crown specular glint
 * - Dual-layered glossy indigo eyes with inner bottom iris bounce, crisp tilted catchlight, & socket AO
 * - **Velocity-matched curved ribbon wake**: sampled live from the 3 exact tail-lobe tips every frame
 *   so trailing waves ALWAYS curve smoothly along the ghost's exact flight path, turn, and tilt
 * - **Looping takeoff & round-return choreography** (when [enableFlightLoop] is true):
 *   2–3 rhythmic hover-boost wave pulses -> complete fly-off -> graceful sweeping round loop ->
 *   smooth spring landing back home -> repeats seamlessly!
 * - Physically grounded 3-layer shadow (soft penumbra + tight AO core + lavender translucent caustic)
 */
@Composable
fun TalqentAnimatedMascot(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    mood: MascotMood = MascotMood.IDLE,
    showGroundShadow: Boolean = true,
    showSpeedStreaks: Boolean = false,
    enableFlightLoop: Boolean = showSpeedStreaks,
    enableTapBounce: Boolean = true,
    enableDragPhysics: Boolean = false,
    bodyReveal: Float = 1f,
    flightSpeedOverride: Float = 0f,
    externalEyeLookX: Float = 0f,
    externalEyeLookY: Float = 0f,
    reduceMotion: Boolean = false,
    contentDescription: String? = "Talqent"
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    val glowBoost = if (isDark) 1.32f else 1.0f

    var timeSec by remember { mutableFloatStateOf(0f) }

    // Autonomous blink (0 = open, 1 = closed)
    val blink = remember { Animatable(0f) }

    // Choreography motion channels (normalized to mascot size)
    val dashX = remember { Animatable(0f) }
    val dashY = remember { Animatable(0f) }
    val jumpY = remember { Animatable(0f) }
    val squashX = remember { Animatable(1f) }
    val squashY = remember { Animatable(1f) }
    val shakeBodyX = remember { Animatable(0f) }
    val shakeEyesX = remember { Animatable(0f) }
    val extraTilt = remember { Animatable(0f) }
    val speedIntensity = remember { Animatable(0f) }
    val flightDepthScale = remember { Animatable(1f) }
    val flightAlpha = remember { Animatable(1f) }
    val trailEmitAmount = remember { Animatable(0f) } // controls silky spline wake visibility

    // Elastic slingshot drag physics
    val dragX = remember { Animatable(0f) }
    val dragY = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var manualActionTick by remember { mutableIntStateOf(0) }

    val sparks = remember { mutableStateListOf<SparkParticle>() }
    val echoes = remember { mutableStateListOf<GhostEcho>() }
    val wakeTrail = remember { mutableStateListOf<TailWakeSample>() }

    // Spring-smoothed external gaze (tracks typing like silk)
    val smoothExtX by animateFloatAsState(
        targetValue = externalEyeLookX,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "gaze_x"
    )
    val smoothExtY by animateFloatAsState(
        targetValue = externalEyeLookY,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "gaze_y"
    )

    val blushAlpha by animateFloatAsState(
        targetValue = when (mood) {
            MascotMood.HAPPY, MascotMood.SEND_DASH -> 0.42f
            MascotMood.SHY -> 0.46f
            else -> 0.14f
        },
        animationSpec = tween(280),
        label = "blush_alpha"
    )
    val shyTuck by animateFloatAsState(
        targetValue = if (mood == MascotMood.SHY) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 240f),
        label = "shy_tuck"
    )
    val thinkAmount by animateFloatAsState(
        targetValue = if (mood == MascotMood.THINKING) 1f else 0f,
        animationSpec = tween(240),
        label = "think_amount"
    )

    val effectiveSpeed = maxOf(
        speedIntensity.value,
        flightSpeedOverride.coerceIn(0f, 1f),
        if (showSpeedStreaks) 0.56f else 0f,
        if (mood == MascotMood.SEND_DASH) 0.72f else 0f
    )
    val speedMul = (when (mood) {
        MascotMood.THINKING -> 2.0f
        MascotMood.CURIOUS -> 1.15f
        MascotMood.SHY, MascotMood.QUIET -> 0.62f
        else -> 1.0f
    }) + effectiveSpeed * 2.1f
    val t = if (reduceMotion) 0f else timeSec * speedMul
    val lissajousX = if (reduceMotion) 0f else sin(t * 1.15f) * (if (mood == MascotMood.QUIET) 0.016f else 0.026f)
    val lissajousY = if (reduceMotion) 0f else sin(t * 2.30f + 0.5f) * (if (mood == MascotMood.QUIET) 0.022f else 0.032f)
    val swayDeg = if (reduceMotion) 0f else when (mood) {
        MascotMood.THINKING -> cos(t * 1.15f) * 7.2f
        MascotMood.CURIOUS -> -6.5f + cos(t * 1.05f) * 4.2f
        MascotMood.ERROR -> -5.5f + sin(t * 1.4f) * 2.0f
        MascotMood.QUIET -> cos(t * 0.9f) * 2.2f
        else -> cos(t * 1.15f) * 3.4f
    }

    val totalOffsetXNorm = lissajousX + shakeBodyX.value + dashX.value
    val totalOffsetYNorm = lissajousY + jumpY.value + dashY.value + shyTuck * 0.055f
    val breathScale = if (reduceMotion) 1f else 1f + sin(t * 2.30f) * 0.016f
    val speedStretchX = 1f + effectiveSpeed * 0.11f
    val speedSquashY = 1f - effectiveSpeed * 0.07f
    val finalScaleX = squashX.value * breathScale * speedStretchX * flightDepthScale.value * (1f - shyTuck * 0.06f)
    val finalScaleY = squashY.value * (2f - breathScale) * speedSquashY * flightDepthScale.value * (1f - shyTuck * 0.04f)
    val dragTiltDeg = (dragX.value / 18f).coerceIn(-18f, 18f)
    val totalTiltDeg = swayDeg + extraTilt.value + dragTiltDeg

    // Lift height drives dual-layer ground shadow realism (stays flat on ground plane)
    val liftNorm = (-(totalOffsetYNorm + dragY.value / 240f) * 2.4f + (1f - flightDepthScale.value) * 2.2f)
        .coerceIn(-0.4f, 2.2f)
    val shadowHorizontalFade = (1f - (abs(totalOffsetXNorm) - 0.55f).coerceAtLeast(0f) * 0.72f).coerceIn(0f, 1f)

    // Keep latest transform values readable by the 120fps wake sampler without restarting the coroutine
    val latestOffX = remember { mutableFloatStateOf(0f) }
    val latestOffY = remember { mutableFloatStateOf(0f) }
    val latestScaleX = remember { mutableFloatStateOf(1f) }
    val latestScaleY = remember { mutableFloatStateOf(1f) }
    val latestTilt = remember { mutableFloatStateOf(0f) }
    val latestSpeed = remember { mutableFloatStateOf(0f) }
    val latestDragLagX = remember { mutableFloatStateOf(0f) }
    val latestDragLagY = remember { mutableFloatStateOf(0f) }
    val latestWaveT = remember { mutableFloatStateOf(0f) }
    val latestTrailEmit = remember { mutableFloatStateOf(0f) }

    // Read current screen pixel drag normalized cleanly to mascot size
    val sizePxFactor = 1f / (size.value.coerceAtLeast(1f) * 2.5f)
    latestOffX.floatValue = totalOffsetXNorm + dragX.value * 0.65f * sizePxFactor
    latestOffY.floatValue = totalOffsetYNorm + dragY.value * 0.65f * sizePxFactor
    latestScaleX.floatValue = finalScaleX
    latestScaleY.floatValue = finalScaleY
    latestTilt.floatValue = totalTiltDeg
    latestSpeed.floatValue = effectiveSpeed
    latestDragLagX.floatValue = (-effectiveSpeed * 0.14f).coerceIn(-0.24f, 0.24f)
    latestDragLagY.floatValue = 0f
    latestWaveT.floatValue = t
    latestTrailEmit.floatValue = maxOf(trailEmitAmount.value, effectiveSpeed)

    // 120fps frame ticker: silk tail waves, exact tail-tip spline wake buffer, sparks, & echoes
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var lastNs = 0L
        var sampleAccum = 0f
        while (isActive) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeSec += dt

                    // Sample tail tips ONLY when streaks or dash/drag velocity are active (zero GC churn while resting)
                    if (latestTrailEmit.floatValue > 0.03f || showSpeedStreaks) {
                        sampleAccum += dt
                        if (sampleAccum >= 0.016f) {
                            sampleAccum = 0f
                            val wt = latestWaveT.floatValue
                            val lagX = latestDragLagX.floatValue * 0.45f
                        val wave1 = sin(wt * 3.1f) * 0.022f
                        val wave2 = sin(wt * 3.1f - 1.1f) * 0.026f
                        val wave3 = sin(wt * 3.1f - 2.2f) * 0.020f
                        val cxN = 0.5f + latestOffX.floatValue
                        val cyN = 0.5f + latestOffY.floatValue
                        val sx = latestScaleX.floatValue
                        val sy = latestScaleY.floatValue
                        val tilt = latestTilt.floatValue

                        val tip1 = transformLocalPoint(
                            localX = 0.26f + lagX * 0.85f,
                            localY = 0.80f + wave1 * 1.05f,
                            cx = cxN, cy = cyN, w = 1f, h = 1f,
                            scaleX = sx, scaleY = sy, tiltDeg = tilt
                        )
                        val tip2 = transformLocalPoint(
                            localX = 0.54f + lagX * 0.62f,
                            localY = 0.71f + wave2 * 0.90f,
                            cx = cxN, cy = cyN, w = 1f, h = 1f,
                            scaleX = sx, scaleY = sy, tiltDeg = tilt
                        )
                        val tip3 = transformLocalPoint(
                            localX = 0.73f + lagX * 0.45f,
                            localY = 0.61f + wave3 * 0.85f,
                            cx = cxN, cy = cyN, w = 1f, h = 1f,
                            scaleX = sx, scaleY = sy, tiltDeg = tilt
                        )
                            wakeTrail.add(0, TailWakeSample(tip1, tip2, tip3, latestTrailEmit.floatValue, age = 0f))
                            while (wakeTrail.size > 20) {
                                wakeTrail.removeAt(wakeTrail.lastIndex)
                            }
                        }
                    } else if (wakeTrail.isNotEmpty()) {
                        wakeTrail.clear()
                    }

                    // Age & cull wake samples
                    if (wakeTrail.isNotEmpty()) {
                        var i = wakeTrail.lastIndex
                        while (i >= 0) {
                            val s = wakeTrail[i]
                            val nextAge = s.age + dt
                            if (nextAge >= 0.40f) wakeTrail.removeAt(i)
                            else wakeTrail[i] = s.copy(age = nextAge)
                            i--
                        }
                    }

                    // Sparks
                    if (sparks.isNotEmpty()) {
                        var i = sparks.lastIndex
                        while (i >= 0) {
                            val p = sparks[i]
                            val nextAge = p.age + dt
                            if (nextAge >= p.maxAge) sparks.removeAt(i)
                            else sparks[i] = p.copy(age = nextAge)
                            i--
                        }
                    }

                    // Motion echoes
                    if (echoes.isNotEmpty()) {
                        var i = echoes.lastIndex
                        while (i >= 0) {
                            val e = echoes[i]
                            val nextA = e.alpha - dt * 3.1f
                            if (nextA <= 0.01f) echoes.removeAt(i)
                            else echoes[i] = e.copy(alpha = nextA)
                            i--
                        }
                    }
                }
                lastNs = ns
            }
        }
    }

    // Autonomous natural blinking
    LaunchedEffect(reduceMotion, mood) {
        if (reduceMotion || mood == MascotMood.HAPPY || mood == MascotMood.ERROR || mood == MascotMood.SHY || mood == MascotMood.QUIET) {
            blink.snapTo(0f)
            return@LaunchedEffect
        }
        var cycle = 0
        while (isActive) {
            delay(when (cycle % 4) { 0 -> 2500L; 1 -> 3800L; 2 -> 2000L; else -> 4300L })
            blink.animateTo(1f, tween(65, easing = FastOutSlowInEasing))
            blink.animateTo(0f, tween(95, easing = LinearOutSlowInEasing))
            if (cycle % 3 == 2) {
                delay(115L)
                blink.animateTo(1f, tween(58, easing = FastOutSlowInEasing))
                blink.animateTo(0f, tween(88, easing = LinearOutSlowInEasing))
            }
            cycle++
        }
    }

    fun emitBurstSparks(count: Int = 10, tint: Color = Color(0xFF7B5EFF)) {
        val palette = listOf(tint, Color(0xFFB5A3FF), Color(0xFFFFFFFF), Color(0xFF66E2FF))
        for (k in 0 until count) {
            val angle = (2f * PI.toFloat() * k) / count + ((k % 2) * 0.18f)
            sparks.add(
                SparkParticle(
                    angle = angle,
                    speed = 0.72f + (k % 3) * 0.24f,
                    radiusRatio = 0.016f + (k % 2) * 0.010f,
                    color = palette[k % palette.size],
                    maxAge = 0.56f + (k % 3) * 0.10f
                )
            )
        }
    }

    /** Executes one full continuous 360° round-loop flight with matched velocity-tangent bank & curved wake! */
    suspend fun performRoundLoopFlight() {
        val durationMs = 2350L
        val startNs = System.nanoTime()
        var lastEchoP = -0.1f

        val speedAnim = scope.launch { speedIntensity.animateTo(1f, tween(220)) }
        val trailAnim = scope.launch { trailEmitAmount.animateTo(1f, tween(160)) }

        emitBurstSparks(6, tint = if (isDark) Color(0xFF8BE5FF) else Color(0xFF7B5EFF))

        while (true) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000f
            val rawU = (elapsedMs / durationMs).coerceIn(0f, 1f)
            val (dx, dy, depth) = evaluateRoundLoop(rawU)
            val (nx, ny, _) = evaluateRoundLoop((rawU + 0.012f).coerceAtMost(1f))
            val vx = nx - dx
            val vy = ny - dy

            // Bank smoothly into real flight direction (never awkwardly upside-down)
            val tangentTilt = (vx * 22f + vy * 14f).coerceIn(-28f, 28f) *
                (if (rawU < 0.85f) 1f else (1f - (rawU - 0.85f) / 0.15f))

            // Gently fade only at farthest off-screen apex so the fly-off & round return look seamless
            val edgeAlpha = when {
                rawU in 0.34f..0.60f -> {
                    val mid = sin(((rawU - 0.34f) / 0.26f) * PI.toFloat())
                    (1f - mid * 0.72f).coerceIn(0.28f, 1f)
                }
                else -> 1f
            }

            dashX.snapTo(dx)
            dashY.snapTo(dy)
            flightDepthScale.snapTo(depth)
            flightAlpha.snapTo(edgeAlpha)
            extraTilt.snapTo(tangentTilt)

            val mag = hypot(vx, vy)
            val stretch = (1f + (mag * 5.2f).coerceIn(0f, 0.24f))
            squashX.snapTo(stretch)
            squashY.snapTo(1f / stretch.coerceAtLeast(1f))

            // Subtle trailing echo ghosts along the fast launch & return swoop
            if ((rawU < 0.30f || rawU in 0.65f..0.92f) && rawU - lastEchoP >= 0.048f) {
                lastEchoP = rawU
                echoes.add(
                    GhostEcho(
                        offsetX = dx,
                        offsetY = dy,
                        tiltDeg = tangentTilt,
                        scaleX = stretch * depth,
                        scaleY = (1f / stretch) * depth,
                        alpha = 0.20f * edgeAlpha
                    )
                )
            }

            if (rawU >= 1f) break
            withFrameNanos { }
        }

        speedAnim.cancel()
        trailAnim.cancel()
        // Crisp elastic landing brake right back at (0, 0)
        scope.launch { dashX.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 280f)) }
        scope.launch { dashY.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 280f)) }
        scope.launch { flightDepthScale.animateTo(1f, spring(dampingRatio = 0.60f, stiffness = 260f)) }
        scope.launch { flightAlpha.animateTo(1f, tween(160)) }
        scope.launch { extraTilt.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 220f)) }
        scope.launch { squashX.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 260f)) }
        scope.launch { squashY.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 260f)) }
        scope.launch { speedIntensity.animateTo(0f, tween(420, easing = LinearOutSlowInEasing)) }
        scope.launch { trailEmitAmount.animateTo(0f, tween(520, easing = LinearOutSlowInEasing)) }
        emitBurstSparks(6)
    }

    /** Crisp lightning-fast coil windup right before sudden supersonic takeoff! */
    suspend fun performSuddenCoilWindup() {
        val c1 = scope.launch { dashX.animateTo(-0.11f, tween(115, easing = FastOutSlowInEasing)) }
        val c2 = scope.launch { dashY.animateTo(0.03f, tween(115, easing = FastOutSlowInEasing)) }
        val c3 = scope.launch { extraTilt.animateTo(-12f, tween(115, easing = FastOutSlowInEasing)) }
        val c4 = scope.launch { squashX.animateTo(0.89f, tween(115, easing = FastOutSlowInEasing)) }
        val c5 = scope.launch { squashY.animateTo(1.11f, tween(115, easing = FastOutSlowInEasing)) }
        val c6 = scope.launch { trailEmitAmount.animateTo(0.45f, tween(100)) }
        c1.join(); c2.join(); c3.join(); c4.join(); c5.join(); c6.join()
    }

    /** Tap-triggered sudden coil -> explosive takeoff -> round loop return. */
    fun triggerFullDashSequence() {
        if (reduceMotion) return
        manualActionTick++
        scope.launch {
            performSuddenCoilWindup()
            performRoundLoopFlight()
        }
    }

    // Continuous choreography: calm hover continuously throwing silky thin waves (5.5s) -> sudden takeoff -> round loop return!
    LaunchedEffect(enableFlightLoop, mood, reduceMotion, isDragging, manualActionTick) {
        if (!enableFlightLoop || reduceMotion || isDragging || mood != MascotMood.IDLE) return@LaunchedEffect
        delay(if (manualActionTick == 0) 5500L else 6000L)
        while (isActive) {
            performSuddenCoilWindup()
            performRoundLoopFlight()
            delay(5500L)
        }
    }

    fun playHappyJump() {
        if (reduceMotion) return
        scope.launch {
            emitBurstSparks(10)

            squashX.animateTo(1.14f, tween(80, easing = FastOutSlowInEasing))
            launch { squashY.animateTo(0.84f, tween(80, easing = FastOutSlowInEasing)) }

            launch {
                jumpY.animateTo(-0.22f, spring(dampingRatio = 0.60f, stiffness = 360f))
                jumpY.animateTo(0f, spring(dampingRatio = 0.44f, stiffness = 230f))
            }
            launch {
                squashX.animateTo(0.88f, tween(110))
                squashX.animateTo(1.10f, tween(140))
                squashX.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 240f))
            }
            launch {
                squashY.animateTo(1.18f, tween(110))
                squashY.animateTo(0.90f, tween(140))
                squashY.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 240f))
            }
            launch {
                extraTilt.animateTo(12f, tween(115))
                extraTilt.animateTo(-9f, tween(140))
                extraTilt.animateTo(0f, spring(dampingRatio = 0.56f, stiffness = 260f))
            }
        }
    }

    LaunchedEffect(mood, reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        when (mood) {
            MascotMood.SEND_DASH -> performRoundLoopFlight()
            MascotMood.HAPPY -> playHappyJump()
            MascotMood.ERROR -> {
                val bodyPeaks = listOf(-0.11f, 0.10f, -0.075f, 0.055f, -0.028f, 0f)
                val eyePeaks = listOf(-0.15f, 0.13f, -0.095f, 0.07f, -0.035f, 0f)
                launch {
                    bodyPeaks.forEachIndexed { idx, target ->
                        shakeBodyX.animateTo(target, tween(if (idx == 0) 42 else 54, easing = FastOutSlowInEasing))
                    }
                }
                launch {
                    delay(26L)
                    eyePeaks.forEach { target ->
                        shakeEyesX.animateTo(target, tween(52, easing = FastOutSlowInEasing))
                    }
                }
                launch {
                    extraTilt.animateTo(-9f, tween(50))
                    extraTilt.animateTo(8f, tween(65))
                    extraTilt.animateTo(-5f, tween(60))
                    extraTilt.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 280f))
                }
            }
            else -> Unit
        }
    }

    val targetEyeX = when {
        isDragging -> (dragX.value / 140f).coerceIn(-0.10f, 0.10f)
        externalEyeLookX != 0f -> smoothExtX
        mood == MascotMood.SEND_DASH || effectiveSpeed > 0.30f -> 0.058f
        mood == MascotMood.THINKING -> 0.042f + sin(t * 1.6f) * 0.024f
        mood == MascotMood.CURIOUS -> sin(t * 1.35f) * 0.062f
        mood == MascotMood.SHY || mood == MascotMood.QUIET -> 0f
        reduceMotion -> 0f
        else -> sin(t * 0.85f) * 0.026f
    }
    val targetEyeY = when {
        isDragging -> (dragY.value / 140f).coerceIn(-0.08f, 0.08f)
        externalEyeLookY != 0f -> smoothExtY
        mood == MascotMood.SEND_DASH -> -0.012f
        mood == MascotMood.THINKING -> -0.036f + cos(t * 1.6f) * 0.014f
        mood == MascotMood.CURIOUS -> -0.022f + cos(t * 1.4f) * 0.014f
        mood == MascotMood.SHY || mood == MascotMood.QUIET -> 0.022f
        reduceMotion -> 0f
        else -> cos(t * 1.3f) * 0.013f
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (enableTapBounce) {
                        Modifier.pointerInput(reduceMotion) {
                            detectTapGestures(
                                onTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    triggerFullDashSequence()
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .then(
                    if (enableDragPhysics && !reduceMotion) {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        val nextX = (dragX.value + dragAmount.x * 0.72f).coerceIn(-130f, 130f)
                                        val nextY = (dragY.value + dragAmount.y * 0.72f).coerceIn(-96f, 96f)
                                        dragX.snapTo(nextX)
                                        dragY.snapTo(nextY)
                                        val mag = (abs(nextX) + abs(nextY)) / 180f
                                        speedIntensity.snapTo(mag.coerceIn(0f, 0.75f))
                                        trailEmitAmount.snapTo(mag.coerceIn(0f, 0.85f))
                                    }
                                },
                                onDragEnd = {
                                    isDragging = false
                                    scope.launch {
                                        val releaseX = dragX.value
                                        val releaseY = dragY.value
                                        if (abs(releaseX) > 25f || abs(releaseY) > 25f) {
                                            repeat(2) { i ->
                                                echoes.add(
                                                    GhostEcho(
                                                        offsetX = releaseX * (0.55f - i * 0.22f) / 180f,
                                                        offsetY = releaseY * (0.55f - i * 0.22f) / 180f,
                                                        tiltDeg = dragTiltDeg,
                                                        scaleX = 1.12f,
                                                        scaleY = 0.92f,
                                                        alpha = 0.28f - i * 0.08f
                                                    )
                                                )
                                            }
                                            launch { speedIntensity.animateTo(0.85f, tween(70)); speedIntensity.animateTo(0f, tween(340)) }
                                            launch { trailEmitAmount.animateTo(0.95f, tween(70)); trailEmitAmount.animateTo(0f, tween(420)) }
                                        }
                                        launch { dragX.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)) }
                                        launch { dragY.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)) }
                                        squashX.animateTo(1.12f, tween(80))
                                        squashX.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 260f))
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                    scope.launch {
                                        launch { dragX.animateTo(0f, spring(dampingRatio = 0.55f)) }
                                        launch { dragY.animateTo(0f, spring(dampingRatio = 0.55f)) }
                                        speedIntensity.animateTo(0f, tween(200))
                                        trailEmitAmount.animateTo(0f, tween(220))
                                    }
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
                .semantics {
                    if (contentDescription != null) {
                        this.contentDescription = contentDescription
                    }
                }
                .testTag("talqent_animated_mascot")
        ) {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                if (w <= 2f || h <= 2f || !w.isFinite() || !h.isFinite()) return@Canvas
                val cx = w * 0.5f + totalOffsetXNorm * w + dragX.value * 0.65f
                val cy = h * 0.5f + totalOffsetYNorm * h + dragY.value * 0.65f
                val renderAlpha = (bodyReveal * flightAlpha.value).coerceIn(0f, 1f)

                // Flight boost drives the sleek thin multiple curved waves (thick chunky ribbon removed!)
                val flightBoost = maxOf(
                    trailEmitAmount.value,
                    speedIntensity.value,
                    flightSpeedOverride.coerceIn(0f, 1f)
                ).coerceIn(0f, 1f)

                // 2) Subtle atmospheric back-glow halo (luminous boost in dark mode)
                if (renderAlpha > 0.02f) {
                    val haloColor = when (mood) {
                        MascotMood.ERROR -> Color(0x36FF5E7E)
                        MascotMood.SEND_DASH -> if (isDark) Color(0x6E8D72FF) else Color(0x427658F7)
                        MascotMood.HAPPY -> if (isDark) Color(0x66A185FF) else Color(0x3E8C6BFF)
                        MascotMood.THINKING -> if (isDark) Color(0x588269FF) else Color(0x346F54F0)
                        else -> if (isDark) Color(0x4EA388FF) else Color(0x289D7CFF)
                    }
                    val haloR = (w * (0.49f + sin(t * 2f) * 0.026f + if (isDark) 0.06f else 0f) * flightDepthScale.value)
                        .coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(haloColor, if (isDark) Color(0x2884E2FF) else Color(0x14D7F0FF), Color.Transparent),
                            center = Offset(cx + w * 0.02f, cy - h * 0.04f),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(cx + w * 0.02f, cy - h * 0.04f),
                        alpha = renderAlpha
                    )
                }

                // 3) Soft motion-blur afterimage echo ghosts
                echoes.forEach { echo ->
                    val ex = w * 0.5f + echo.offsetX * w
                    val ey = h * 0.5f + echo.offsetY * h
                    withTransform({
                        translate(left = ex - w * 0.5f, top = ey - h * 0.5f)
                        scale(scaleX = echo.scaleX, scaleY = echo.scaleY, pivot = Offset(w * 0.5f, h * 0.5f))
                        rotate(degrees = echo.tiltDeg, pivot = Offset(w * 0.5f, h * 0.5f))
                    }) {
                        drawTalqentGhostSilhouetteEcho(w = w, h = h, t = t, alpha = echo.alpha)
                    }
                }

                // 5) Studio-rendered 3D Ghost Logo Rig + matched LOCAL curved tail-wake waves (ZERO hands!)
                withTransform({
                    translate(left = cx - w * 0.5f, top = cy - h * 0.5f)
                    scale(scaleX = finalScaleX, scaleY = finalScaleY, pivot = Offset(w * 0.5f, h * 0.5f))
                    rotate(degrees = totalTiltDeg, pivot = Offset(w * 0.5f, h * 0.5f))
                }) {
                    // Multiple silky parallel curved waves BOTH when hovering AND when flying/looping!
                    if ((showSpeedStreaks || flightBoost > 0.06f) && renderAlpha > 0.04f) {
                        drawMultipleHoverWaves(
                            w = w,
                            h = h,
                            t = t,
                            speedBoost = flightBoost,
                            alpha = (renderAlpha * glowBoost).coerceIn(0f, 1f),
                            isDark = isDark
                        )
                    }

                    if (renderAlpha > 0.01f) {
                        val bodyScale = 0.65f + bodyReveal * 0.35f
                        withTransform({
                            scale(scaleX = bodyScale, scaleY = bodyScale, pivot = Offset(w * 0.55f, h * 0.42f))
                        }) {
                            drawTalqentGhostBody(
                                w = w,
                                h = h,
                                t = t,
                                dragLagX = (-dragX.value / w - effectiveSpeed * 0.14f).coerceIn(-0.24f, 0.24f),
                                dragLagY = (-dragY.value / h).coerceIn(-0.14f, 0.14f),
                                alpha = renderAlpha
                            )
                        }
                    }

                    // Soft subsurface cheek blush
                    if (renderAlpha > 0.2f && blushAlpha > 0.02f) {
                        val cheekColor = if (mood == MascotMood.SHY) Color(0xFFFFA3C7) else Color(0xFFC8B4FF)
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(cheekColor.copy(alpha = blushAlpha * renderAlpha), Color.Transparent),
                                center = Offset(w * 0.49f, h * 0.44f),
                                radius = w * 0.088f
                            ),
                            topLeft = Offset(w * 0.40f, h * 0.40f),
                            size = Size(w * 0.16f, h * 0.082f)
                        )
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(cheekColor.copy(alpha = blushAlpha * renderAlpha), Color.Transparent),
                                center = Offset(w * 0.75f, h * 0.40f),
                                radius = w * 0.078f
                            ),
                            topLeft = Offset(w * 0.675f, h * 0.36f),
                            size = Size(w * 0.135f, h * 0.072f)
                        )
                    }

                    // Dual-layered glossy living eyes
                    val eyeCenterShiftX = (targetEyeX + shakeEyesX.value) * w
                    val eyeCenterShiftY = targetEyeY * h
                    drawExpressiveEyes(
                        w = w,
                        h = h,
                        shiftX = eyeCenterShiftX,
                        shiftY = eyeCenterShiftY,
                        blinkAmount = blink.value,
                        mood = mood,
                        bodyReveal = bodyReveal,
                        alpha = renderAlpha
                    )
                }

                // 6) Expressive pose badges (THINKING `...`, CURIOUS `?`, ERROR `!`, QUIET `z`)
                if (size >= 34.dp) {
                    when {
                        thinkAmount > 0.02f -> drawThinkingSpeechBubble(cx = cx, cy = cy, w = w, h = h, t = t, alpha = thinkAmount)
                        mood == MascotMood.CURIOUS -> drawPoseStatusBadge(cx = cx, cy = cy, w = w, h = h, t = t, symbol = '?', tint = Color(0xFF6B53EC), alpha = renderAlpha)
                        mood == MascotMood.ERROR -> drawPoseStatusBadge(cx = cx, cy = cy, w = w, h = h, t = t, symbol = '!', tint = Color(0xFFE5486D), alpha = renderAlpha)
                        mood == MascotMood.QUIET -> drawPoseStatusBadge(cx = cx, cy = cy, w = w, h = h, t = t, symbol = 'z', tint = Color(0xFF7B64FF), alpha = renderAlpha * 0.85f)
                    }
                }

                // 7) Burst celebration sparks
                sparks.forEach { spark ->
                    val life = (spark.age / spark.maxAge).coerceIn(0f, 1f)
                    val eased = 1f - (1f - life) * (1f - life)
                    val dist = w * (0.20f + spark.speed * eased * 0.36f)
                    val sx = cx + cos(spark.angle) * dist
                    val sy = cy + sin(spark.angle) * dist - (eased * h * 0.05f)
                    val r = w * spark.radiusRatio * (1f - life * 0.75f)
                    drawCircle(
                        color = spark.color.copy(alpha = (1f - life) * 0.92f),
                        radius = r,
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        if (showGroundShadow) {
            Spacer(Modifier.height(2.dp))
            TalqentGroundShadow(
                width = size * 0.66f,
                height = (size * 0.105f).coerceIn(10.dp, 22.dp),
                liftNorm = liftNorm,
                speedStretch = effectiveSpeed,
                alphaMultiplier = (bodyReveal * shadowHorizontalFade).coerceIn(0f, 1f),
                modifier = Modifier.graphicsLayer {
                    // Only horizontal parallax tracks the ghost; shadow stays pinned to the floor plane
                    translationX = (totalOffsetXNorm * size.toPx() * 0.72f + dragX.value * 0.45f)
                        .coerceIn(-size.toPx() * 0.95f, size.toPx() * 0.95f)
                }
            )
        }
    }
}

/**
 * Multiple (5) silky parallel curved wind waves fanned behind the ghost BOTH while hovering AND flying!
 * Expands reach & speed smoothly with [speedBoost], locked inside `withTransform` so every wave tilts with the character.
 */
private fun DrawScope.drawMultipleHoverWaves(
    w: Float,
    h: Float,
    t: Float,
    speedBoost: Float,
    alpha: Float,
    isDark: Boolean
) {
    val specs = listOf(
        arrayOf(0.28f, 0.24f, 0.44f, 0.019f),
        arrayOf(0.41f, 0.19f, 0.56f, 0.025f),
        arrayOf(0.55f, 0.21f, 0.50f, 0.021f),
        arrayOf(0.68f, 0.18f, 0.62f, 0.026f),
        arrayOf(0.80f, 0.25f, 0.46f, 0.018f)
    )
    val colors = if (isDark) {
        listOf(
            Color(0xFFA78EFF),
            Color(0xFFFFFFFF),
            Color(0xFF7BE4FF),
            Color(0xFFB7A1FF),
            Color(0xFFFFFFFF)
        )
    } else {
        listOf(
            Color(0xFF8A6EFF),
            Color(0xFFFFFFFF),
            Color(0xFF6CC8FF),
            Color(0xFF9C82FF),
            Color(0xFFFFFFFF)
        )
    }

    val reachMul = 1f + speedBoost * 0.42f
    val speedRate = 1.32f + speedBoost * 1.45f

    specs.forEachIndexed { idx, s ->
        val baseY = s[0] * h
        val anchorOffX = s[1] * w
        val maxLen = s[2] * w * reachMul
        val strokeW = s[3] * w * (1f + speedBoost * 0.20f)
        val tint = colors[idx]

        val scroll = ((t * speedRate + idx * 0.23f) % 1f)
        val travelX = scroll * w * (0.46f + speedBoost * 0.26f)
        val headX = anchorOffX - travelX
        val len = maxLen * (0.68f + sin(scroll * PI.toFloat()) * 0.36f)
        val tailX = headX - len
        val waveAmp = h * (0.022f + speedBoost * 0.008f)
        val phase = t * (4.2f + speedBoost * 2.0f) + idx * 1.15f
        val driftY = h * (scroll * 0.032f)

        val baseAlpha = if (isDark) 0.90f else 0.80f
        val waveAlpha = (sin(scroll * PI.toFloat()) * alpha * baseAlpha).coerceIn(0f, 0.94f)
        if (waveAlpha > 0.02f) {
            val path = Path().apply {
                moveTo(headX, baseY + driftY + sin(phase) * waveAmp * 0.5f)
                cubicTo(
                    headX - len * 0.33f, baseY + driftY - waveAmp * cos(phase),
                    headX - len * 0.66f, baseY + driftY + waveAmp * sin(phase + 0.8f) + h * 0.012f,
                    tailX, baseY + driftY + h * 0.022f
                )
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, tint.copy(alpha = waveAlpha), Color.Transparent),
                    startX = tailX,
                    endX = headX
                ),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
    }
}

private fun DrawScope.buildGhostPath(
    w: Float,
    h: Float,
    t: Float,
    dragLagX: Float,
    dragLagY: Float
): Path {
    val wave1 = sin(t * 3.1f) * 0.022f
    val wave2 = sin(t * 3.1f - 1.1f) * 0.026f
    val wave3 = sin(t * 3.1f - 2.2f) * 0.020f
    val lagX = dragLagX * w * 0.45f
    val lagY = dragLagY * h * 0.35f

    return Path().apply {
        moveTo(w * 0.58f, h * 0.14f)
        cubicTo(
            w * 0.84f, h * 0.13f,
            w * 0.90f, h * 0.42f,
            w * 0.81f + lagX * 0.25f, h * 0.58f + wave3 * h * 0.4f + lagY * 0.3f
        )
        cubicTo(
            w * 0.77f + lagX * 0.5f, h * 0.67f + wave3 * h,
            w * 0.68f + lagX * 0.6f, h * 0.67f + wave3 * h,
            w * 0.66f + lagX * 0.4f, h * 0.59f + wave2 * h * 0.3f
        )
        cubicTo(
            w * 0.64f + lagX * 0.65f, h * 0.74f + wave2 * h,
            w * 0.47f + lagX * 0.75f, h * 0.79f + wave2 * h,
            w * 0.46f + lagX * 0.55f, h * 0.66f + wave1 * h * 0.35f
        )
        cubicTo(
            w * 0.38f + lagX * 0.9f, h * 0.88f + wave1 * h * 1.15f,
            w * 0.16f + lagX * 1.0f, h * 0.92f + wave1 * h * 1.25f,
            w * 0.18f + lagX * 0.7f, h * 0.68f + wave1 * h * 0.6f
        )
        cubicTo(
            w * 0.19f + lagX * 0.35f, h * 0.42f,
            w * 0.35f, h * 0.15f,
            w * 0.58f, h * 0.14f
        )
        close()
    }
}

internal fun DrawScope.drawTalqentGhostSilhouetteEcho(w: Float, h: Float, t: Float, alpha: Float) {
    val path = buildGhostPath(w, h, t, dragLagX = -0.16f, dragLagY = 0f)
    drawPath(
        path = path,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0x008A6EFF), Color(0x7A997FFF), Color(0xC2FFFFFF))
        ),
        alpha = alpha.coerceIn(0f, 1f)
    )
}

/**
 * Studio-rendered 3D porcelain-lavender ghost body with consistent top-right key light:
 * - Soft feathered outer edge cushion
 * - Clipped volumetric dome gradient, left-bottom terminator core shadow, sculpted tail-scallop creases,
 *   individual lobe belly highlights, subsurface lavender glow, cool sky bounce rim, & wet-glass crown glint
 */
internal fun DrawScope.drawTalqentGhostBody(
    w: Float,
    h: Float,
    t: Float,
    dragLagX: Float,
    dragLagY: Float,
    alpha: Float
) {
    if (w <= 2f || h <= 2f || !w.isFinite() || !h.isFinite()) return
    val path = buildGhostPath(w, h, t, dragLagX, dragLagY)
    val wave1 = sin(t * 3.1f) * 0.022f
    val wave2 = sin(t * 3.1f - 1.1f) * 0.026f
    val lagX = dragLagX * w * 0.45f

    drawPath(
        path = path,
        color = Color(0x165F48B8),
        style = Stroke(width = w * 0.024f, join = StrokeJoin.Round),
        alpha = alpha
    )

    drawPath(
        path = path,
        brush = Brush.radialGradient(
            0.0f to Color(0xFFFFFFFF),
            0.34f to Color(0xFFFAF9FF),
            0.68f to Color(0xFFE9E2FF),
            0.90f to Color(0xFFD2C5FA),
            1.0f to Color(0xFFBBA8F2),
            center = Offset(w * 0.63f, h * 0.25f),
            radius = w * 0.72f
        ),
        alpha = alpha
    )

    clipPath(path) {
        drawOval(
            brush = Brush.radialGradient(
                0.0f to Color(0x467960D9),
                0.55f to Color(0x289079E6),
                1.0f to Color.Transparent,
                center = Offset(w * 0.22f + lagX * 0.45f, h * 0.72f),
                radius = w * 0.56f
            ),
            topLeft = Offset(w * -0.18f + lagX * 0.45f, h * 0.28f),
            size = Size(w * 0.88f, h * 0.82f),
            alpha = alpha
        )

        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.52f to Color.Transparent,
                0.80f to Color(0x206750C9),
                1.0f to Color(0x3D583FB8),
                startY = h * 0.14f,
                endY = h * 0.94f
            ),
            alpha = alpha
        )

        val crease1X = w * 0.46f + lagX * 0.55f
        val crease2X = w * 0.66f + lagX * 0.40f
        listOf(
            Triple(crease1X, h * 0.50f + wave1 * h * 0.2f, w * 0.085f),
            Triple(crease2X, h * 0.48f + wave2 * h * 0.2f, w * 0.072f)
        ).forEach { (cx, topY, cw) ->
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to Color(0x3B5E47BA),
                    0.60f to Color(0x187E68D4),
                    1.0f to Color.Transparent,
                    center = Offset(cx, topY + h * 0.18f),
                    radius = cw * 1.45f
                ),
                topLeft = Offset(cx - cw * 0.78f, topY),
                size = Size(cw * 1.56f, h * 0.34f),
                alpha = alpha
            )
        }

        listOf(
            Triple(w * 0.31f + lagX * 0.72f, h * 0.70f, w * 0.14f),
            Triple(w * 0.55f + lagX * 0.55f, h * 0.64f, w * 0.12f),
            Triple(w * 0.75f + lagX * 0.35f, h * 0.57f, w * 0.10f)
        ).forEach { (lx, ly, lr) ->
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to Color(0x96FFFFFF),
                    0.55f to Color(0x42F4EFFF),
                    1.0f to Color.Transparent,
                    center = Offset(lx + lr * 0.18f, ly - lr * 0.20f),
                    radius = lr * 1.1f
                ),
                topLeft = Offset(lx - lr * 0.85f, ly - lr * 0.90f),
                size = Size(lr * 1.70f, lr * 1.65f),
                alpha = alpha
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color(0x42D8C8FF),
                0.60f to Color(0x20EAE1FF),
                1.0f to Color.Transparent,
                center = Offset(w * 0.27f + lagX * 0.70f, h * 0.80f),
                radius = w * 0.22f
            ),
            radius = w * 0.22f,
            center = Offset(w * 0.27f + lagX * 0.70f, h * 0.80f),
            alpha = alpha
        )

        val leftBounce = Path().apply {
            moveTo(w * 0.22f + lagX * 0.50f, h * 0.68f)
            cubicTo(w * 0.20f + lagX * 0.28f, h * 0.44f, w * 0.32f, h * 0.22f, w * 0.49f, h * 0.17f)
        }
        drawPath(
            path = leftBounce,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xBBFFFFFF), Color(0x88DFF4FF), Color.Transparent),
                startY = h * 0.16f,
                endY = h * 0.70f
            ),
            style = Stroke(width = w * 0.032f, cap = StrokeCap.Round),
            alpha = alpha
        )

        withTransform({ rotate(degrees = 26f, pivot = Offset(w * 0.62f, h * 0.23f)) }) {
            drawOval(
                brush = Brush.radialGradient(
                    0.0f to Color(0xE8FFFFFF),
                    0.55f to Color(0x66FFFFFF),
                    1.0f to Color.Transparent,
                    center = Offset(w * 0.62f, h * 0.23f),
                    radius = w * 0.135f
                ),
                topLeft = Offset(w * 0.50f, h * 0.175f),
                size = Size(w * 0.24f, h * 0.11f),
                alpha = alpha
            )
        }
    }

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(Color(0x2EFFFFFF), Color(0x305340AD), Color(0x3E3B2A8F)),
            start = Offset(w * 0.78f, h * 0.14f),
            end = Offset(w * 0.20f, h * 0.88f)
        ),
        style = Stroke(width = w * 0.010f, join = StrokeJoin.Round),
        alpha = alpha
    )

    val rim = Path().apply {
        moveTo(w * 0.37f, h * 0.29f)
        cubicTo(w * 0.44f, h * 0.19f, w * 0.59f, h * 0.155f, w * 0.72f, h * 0.21f)
    }
    drawPath(
        path = rim,
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color(0xF5FFFFFF), Color(0xAAE2F8FF), Color.Transparent)
        ),
        style = Stroke(width = w * 0.020f, cap = StrokeCap.Round),
        alpha = alpha
    )

    withTransform({ rotate(degrees = 24f, pivot = Offset(w * 0.655f, h * 0.215f)) }) {
        drawOval(
            color = Color.White.copy(alpha = 0.94f * alpha),
            topLeft = Offset(w * 0.625f, h * 0.200f),
            size = Size(w * 0.060f, h * 0.028f)
        )
    }
    drawCircle(
        color = Color.White.copy(alpha = 0.85f * alpha),
        radius = w * 0.011f,
        center = Offset(w * 0.708f, h * 0.236f)
    )
}

/** Dual-layered glossy indigo eyes with socket AO, bottom iris bounce, and crisp catchlights. */
internal fun DrawScope.drawExpressiveEyes(
    w: Float,
    h: Float,
    shiftX: Float,
    shiftY: Float,
    blinkAmount: Float,
    mood: MascotMood,
    bodyReveal: Float,
    alpha: Float,
    eyeScaleX: Float = 1f,
    eyeScaleY: Float = 1f
) {
    if (alpha <= 0.02f || w <= 2f || h <= 2f || !w.isFinite() || !h.isFinite()) return
    val leftBaseX = w * (0.40f + 0.16f * bodyReveal) + shiftX
    val leftBaseY = h * (0.48f - 0.12f * bodyReveal) + shiftY
    val rightBaseX = w * (0.60f + 0.10f * bodyReveal) + shiftX
    val rightBaseY = h * (0.48f - 0.16f * bodyReveal) + shiftY
    val eyeInk = Color(0xFF1E105E).copy(alpha = alpha)

    when (mood) {
        MascotMood.HAPPY -> {
            listOf(Offset(leftBaseX, leftBaseY), Offset(rightBaseX, rightBaseY)).forEachIndexed { idx, c ->
                val rot = if (idx == 0) -10f else -8f
                withTransform({ rotate(rot, pivot = c) }) {
                    val arcPath = Path().apply {
                        moveTo(c.x - w * 0.044f, c.y + h * 0.015f)
                        quadraticTo(c.x, c.y - h * 0.056f, c.x + w * 0.044f, c.y + h * 0.015f)
                    }
                    drawPath(arcPath, color = eyeInk, style = Stroke(width = w * 0.026f, cap = StrokeCap.Round))
                }
            }
        }
        MascotMood.SHY, MascotMood.QUIET -> {
            listOf(Offset(leftBaseX, leftBaseY), Offset(rightBaseX, rightBaseY)).forEach { c ->
                withTransform({ rotate(-9f, pivot = c) }) {
                    val lidPath = Path().apply {
                        moveTo(c.x - w * 0.044f, c.y - h * 0.010f)
                        quadraticTo(c.x, c.y + h * 0.042f, c.x + w * 0.044f, c.y - h * 0.010f)
                    }
                    drawPath(lidPath, color = eyeInk, style = Stroke(width = w * 0.024f, cap = StrokeCap.Round))
                }
            }
        }
        MascotMood.ERROR -> {
            val halfW = w * 0.036f
            val halfH = h * 0.030f
            val leftWince = Path().apply {
                moveTo(leftBaseX - halfW, leftBaseY - halfH)
                lineTo(leftBaseX + halfW * 0.7f, leftBaseY)
                lineTo(leftBaseX - halfW, leftBaseY + halfH)
            }
            val rightWince = Path().apply {
                moveTo(rightBaseX + halfW, rightBaseY - halfH)
                lineTo(rightBaseX - halfW * 0.7f, rightBaseY)
                lineTo(rightBaseX + halfW, rightBaseY + halfH)
            }
            val stroke = Stroke(width = w * 0.025f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(leftWince, color = eyeInk, style = stroke)
            drawPath(rightWince, color = eyeInk, style = stroke)
        }
        else -> {
            val openScale = (1f - blinkAmount * 0.90f).coerceAtLeast(0.10f)
            val eyeW = w * 0.088f * eyeScaleX
            val eyeH = h * 0.120f * openScale * eyeScaleY

            listOf(Offset(leftBaseX, leftBaseY), Offset(rightBaseX, rightBaseY)).forEachIndexed { idx, c ->
                val sizeMul = if (idx == 0) 1.0f else 0.91f
                val ew = eyeW * sizeMul
                val eh = eyeH * sizeMul
                withTransform({ rotate(-10f, pivot = c) }) {
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x364E3BA6).copy(alpha = 0.22f * alpha), Color.Transparent),
                            center = Offset(c.x - ew * 0.08f, c.y + eh * 0.10f),
                            radius = ew * 0.78f
                        ),
                        topLeft = Offset(c.x - ew * 0.68f, c.y - eh * 0.56f),
                        size = Size(ew * 1.36f, eh * 1.24f)
                    )

                    drawOval(
                        brush = Brush.verticalGradient(
                            0.0f to Color(0xFF10073A).copy(alpha = alpha),
                            0.55f to Color(0xFF211268).copy(alpha = alpha),
                            1.0f to Color(0xFF3E299E).copy(alpha = alpha),
                            startY = c.y - eh * 0.5f,
                            endY = c.y + eh * 0.5f
                        ),
                        topLeft = Offset(c.x - ew * 0.5f, c.y - eh * 0.5f),
                        size = Size(ew, eh)
                    )

                    if (openScale > 0.35f) {
                        val glintAlpha = (((openScale - 0.35f) / 0.65f) * alpha).coerceIn(0f, 1f)
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xAA7B64FF), Color(0x336C54F0), Color.Transparent),
                                center = Offset(c.x - ew * 0.05f, c.y + eh * 0.28f),
                                radius = ew * 0.38f
                            ),
                            topLeft = Offset(c.x - ew * 0.36f, c.y + eh * 0.04f),
                            size = Size(ew * 0.72f, eh * 0.38f),
                            alpha = glintAlpha * 0.85f
                        )

                        val glintCenter = Offset(
                            c.x + ew * 0.14f + shiftX * 0.12f,
                            c.y - eh * 0.21f + shiftY * 0.09f
                        )
                        withTransform({ rotate(degrees = 18f, pivot = glintCenter) }) {
                            drawOval(
                                color = Color.White.copy(alpha = glintAlpha),
                                topLeft = Offset(glintCenter.x - ew * 0.21f, glintCenter.y - eh * 0.17f),
                                size = Size(ew * 0.42f, eh * 0.34f)
                            )
                        }

                        drawCircle(
                            color = Color(0xE0E6F6FF),
                            radius = ew * 0.088f,
                            center = Offset(c.x - ew * 0.17f, c.y + eh * 0.20f),
                            alpha = ((((openScale - 0.45f) / 0.55f) * alpha)).coerceIn(0f, 0.82f)
                        )
                    }
                }
            }
        }
    }
}

/** Frosted mini chat bubble with animated typing dots. */
private fun DrawScope.drawThinkingSpeechBubble(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    t: Float,
    alpha: Float
) {
    val bw = w * 0.25f
    val bh = h * 0.135f
    val bx = cx + w * 0.24f
    val by = cy - h * 0.43f + sin(t * 2.4f) * h * 0.015f

    drawRoundRect(
        color = Color.White.copy(alpha = 0.88f * alpha),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(bh * 0.5f, bh * 0.5f)
    )
    drawRoundRect(
        color = Color(0x304B39A8).copy(alpha = 0.5f * alpha),
        topLeft = Offset(bx, by),
        size = Size(bw, bh),
        cornerRadius = CornerRadius(bh * 0.5f, bh * 0.5f),
        style = Stroke(width = 1.dp.toPx())
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.82f * alpha),
        radius = bh * 0.18f,
        center = Offset(bx + bw * 0.14f, by + bh * 1.18f)
    )
    for (i in 0 until 3) {
        val wave = sin(t * 6.0f - i * 0.9f)
        val dotC = Offset(
            bx + bw * (0.28f + i * 0.22f),
            by + bh * 0.5f - wave * bh * 0.12f
        )
        drawCircle(
            color = Color(0xFF5D46DB).copy(alpha = alpha * (0.45f + (wave * 0.5f + 0.5f) * 0.50f)),
            radius = bh * (0.12f + (wave * 0.5f + 0.5f) * 0.04f),
            center = dotC
        )
    }
}

/** Floating frosted glass status badge for ERROR (`!`), CURIOUS (`?`), and QUIET (`z`) character poses. */
private fun DrawScope.drawPoseStatusBadge(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    t: Float,
    symbol: Char,
    tint: Color,
    alpha: Float
) {
    if (alpha <= 0.04f) return
    val br = w * 0.105f
    val bx = cx + w * 0.31f
    val by = cy - h * 0.34f + sin(t * 2.2f) * h * 0.016f
    val c = Offset(bx, by)

    drawCircle(color = Color.White.copy(alpha = 0.92f * alpha), radius = br, center = c)
    drawCircle(color = tint.copy(alpha = 0.32f * alpha), radius = br, center = c, style = Stroke(width = 1.2.dp.toPx()))

    val strokeW = (br * 0.24f).coerceAtLeast(1.5f)
    val ink = tint.copy(alpha = alpha)
    when (symbol) {
        '!' -> {
            drawLine(ink, Offset(bx, by - br * 0.44f), Offset(bx, by + br * 0.12f), strokeWidth = strokeW, cap = StrokeCap.Round)
            drawCircle(ink, radius = strokeW * 0.58f, center = Offset(bx, by + br * 0.40f))
        }
        '?' -> {
            val q = Path().apply {
                moveTo(bx - br * 0.22f, by - br * 0.24f)
                cubicTo(bx - br * 0.22f, by - br * 0.54f, bx + br * 0.28f, by - br * 0.52f, bx + br * 0.22f, by - br * 0.18f)
                cubicTo(bx + br * 0.18f, by + br * 0.02f, bx, by + br * 0.02f, bx, by + br * 0.16f)
            }
            drawPath(q, color = ink, style = Stroke(width = strokeW, cap = StrokeCap.Round))
            drawCircle(ink, radius = strokeW * 0.56f, center = Offset(bx, by + br * 0.42f))
        }
        else -> {
            val z = Path().apply {
                moveTo(bx - br * 0.28f, by - br * 0.28f)
                lineTo(bx + br * 0.28f, by - br * 0.28f)
                lineTo(bx - br * 0.28f, by + br * 0.28f)
                lineTo(bx + br * 0.28f, by + br * 0.28f)
            }
            drawPath(z, color = ink, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
