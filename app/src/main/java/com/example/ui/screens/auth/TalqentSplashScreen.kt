package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlassCanvas
import com.example.ui.components.MascotMood
import com.example.ui.components.TalqentGroundShadow
import com.example.ui.components.drawExpressiveEyes
import com.example.ui.components.drawTalqentGhostBody
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TalqentTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Character-only Talqent mascot renderer (kept for lightweight static previews).
 */
@Composable
fun TalqentMascotImage(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    contentDescription: String? = "Talqent"
) {
    val isPreview = LocalInspectionMode.current
    if (isPreview) {
        Box(
            modifier = modifier.size(size),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.16f)
                    .offset(x = -size * 0.10f)
                    .background(Color(0xFF23136B), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(size * 0.16f)
                    .offset(x = size * 0.10f)
                    .background(Color(0xFF23136B), CircleShape)
            )
        }
    } else {
        AsyncImage(
            model = R.drawable.img_talqent_mascot,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    }
}

private data class LoopTrailSample(
    val xDp: Float,
    val yDp: Float,
    val alpha: Float
)

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun easeOutCubic(t: Float): Float {
    val u = 1f - t.coerceIn(0f, 1f)
    return 1f - u * u * u
}

private fun easeInOutCubic(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return if (x < 0.5f) 4f * x * x * x else 1f - ((-2f * x + 2f) * (-2f * x + 2f) * (-2f * x + 2f)) / 2f
}

private fun easeInOutSine(t: Float): Float {
    return -(cos(PI.toFloat() * t.coerceIn(0f, 1f)) - 1f) / 2f
}

private fun rotateAround(point: Offset, pivot: Offset, degrees: Float): Offset {
    val rad = degrees * (PI.toFloat() / 180f)
    val c = cos(rad)
    val s = sin(rad)
    val dx = point.x - pivot.x
    val dy = point.y - pivot.y
    return Offset(
        x = pivot.x + dx * c - dy * s,
        y = pivot.y + dx * s + dy * c
    )
}

/**
 * Unified single-canvas hero artwork:
 * Large Talqent character seated on a Telegram-style origami paper airplane, with speed waves
 * streaming strictly from behind the plane's tail.
 *
 * Choreography:
 * 1) Recoil windup -> explosive "jhatka" takeoff!
 * 2) Character slips off the back edge, smoothly reaches out with sculpted seamless porcelain arms
 *    and curled fingers, grabbing tightly onto the trailing wing edge.
 * 3) Plane performs a FULL 360° aerobatic round loop across the sky (leaving a faint silky loop wake)
 *    while the character stays HANGING ON tightly the entire way around!
 * 4) Right as the plane finishes the loop and levels out at home, the character lets go, jumps
 *    high up ("uchal kar") with a joyful 360° flip, and lands cleanly seated back on top of the plane!
 */
@Composable
fun TalqentPaperPlaneHero(
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    alpha: Float = 1f,
    enableTakeoffLoop: Boolean = true,
    initialDelayMs: Long = 650L,
    repeatPauseMs: Long = 2200L,
    onSingleFlightFinished: (() -> Unit)? = null,
    showGroundShadow: Boolean = true
) {
    val haptic = LocalHapticFeedback.current
    var timeSec by remember { mutableFloatStateOf(0f) }
    var tapLaunchTick by remember { mutableIntStateOf(0) }
    var isFlying by remember { mutableStateOf(false) }

    // Continuous natural blink (0 = open, 1 = closed)
    val blink = remember { Animatable(0f) }

    // Plane flight channels (dp / degrees; negative pitch = nose UP / CCW aerobatic loop!)
    val planeX = remember { Animatable(0f) }
    val planeY = remember { Animatable(0f) }
    val planePitch = remember { Animatable(0f) }
    val planeZoom = remember { Animatable(1f) }
    val waveBoost = remember { Animatable(0.88f) }

    // Faint silky sky ribbon tracking the plane's 360° aerobatic loop
    val loopTrail = remember { mutableStateListOf<LoopTrailSample>() }

    // Character choreography channels
    val slipBlend = remember { Animatable(0f) }         // 0 = seated on deck, 1 = hanging beneath tail
    val flipArcLift = remember { Animatable(0f) }       // upward parabolic jump ("uchal") in dp
    val hangSwingX = remember { Animatable(0f) }        // natural pendulum swing X (dp)
    val hangSwingY = remember { Animatable(0f) }        // natural pendulum swing Y (dp)
    val charTiltDeg = remember { Animatable(3f) }       // resting lean / hang tilt
    val charFlipSpinDeg = remember { Animatable(0f) }   // clean 0 -> 360° front flip on landing vault
    val armReach = remember { Animatable(0f) }          // 0 = tucked, 1 = sculpted grip locked on edge
    val armBendFlex = remember { Animatable(0f) }       // subtle organic elbow flex while pulling G-force
    val charScaleX = remember { Animatable(1f) }
    val charScaleY = remember { Animatable(1f) }
    val surpriseFactor = remember { Animatable(0f) }    // wide excited eyes while hanging around the loop
    val happyEyesFactor = remember { Animatable(0f) }   // joyful `^ ^` arc eyes during jump & touchdown
    val flipSparkAlpha = remember { Animatable(0f) }
    var flipSparkProgress by remember { mutableFloatStateOf(0f) }
    var eyeLookX by remember { mutableFloatStateOf(0.048f) }
    var eyeLookY by remember { mutableFloatStateOf(-0.012f) }
    var windTailLag by remember { mutableFloatStateOf(0f) }

    // 120fps ticker for tail ripple, trailing waves, and smooth idle hover bob
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var lastNs = 0L
        while (isActive) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeSec += dt

                    // Fade out sky loop ribbon softly each frame
                    if (loopTrail.isNotEmpty()) {
                        var i = loopTrail.lastIndex
                        while (i >= 0) {
                            val s = loopTrail[i]
                            val nextA = s.alpha - dt * 1.15f
                            if (nextA <= 0.01f) loopTrail.removeAt(i)
                            else loopTrail[i] = s.copy(alpha = nextA)
                            i--
                        }
                    }
                }
                lastNs = ns
            }
        }
    }

    // Autonomous natural blinking while calm/seated
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        var cycle = 0
        while (isActive) {
            delay(when (cycle % 4) { 0 -> 2600L; 1 -> 3900L; 2 -> 2100L; else -> 4400L })
            if (happyEyesFactor.value < 0.2f && surpriseFactor.value < 0.2f) {
                blink.animateTo(1f, tween(62, easing = FastOutSlowInEasing))
                blink.animateTo(0f, tween(92, easing = LinearOutSlowInEasing))
            }
            cycle++
        }
    }

    suspend fun performFullLoopHangAndJump() {
        if (isFlying) return
        isFlying = true
        loopTrail.clear()
        try {
            val durationMs = 4200L
            val startNs = System.nanoTime()
            var lastTrailU = -1f

            // Compact, dramatic loop center & radii so the ENTIRE plane + hanging character stay
            // comfortably inside even narrow 360dp phone screens upside-down at the top apex!
            val loopCenterY = -14f
            val loopRx = 66f
            val loopRy = 38f
            val loopBottomY = loopCenterY + loopRy // +24f

            while (true) {
                val elapsed = (System.nanoTime() - startNs) / 1_000_000f
                val u = (elapsed / durationMs).coerceIn(0f, 1f)

                // ---------------------------------------------------------
                // 1) Plane trajectory: recoil -> jhatka launch -> FULL 360° ROUND LOOP -> level out -> dip
                // ---------------------------------------------------------
                val px: Float
                val py: Float
                val pp: Float
                val zoom: Float
                val wBoost: Float

                when {
                    // Phase 1 (0.00..0.10): Crisp coil windup back-left
                    u < 0.10f -> {
                        val p = easeInOutCubic(u / 0.10f)
                        px = -24f * p
                        py = 8f * p
                        pp = 7f * p
                        zoom = 1f
                        wBoost = 0.88f + 0.65f * p
                    }
                    // Phase 2 (0.10..0.22): Explosive "jhatka" launch right into the bottom of the loop!
                    u < 0.22f -> {
                        val p = easeOutCubic((u - 0.10f) / 0.12f)
                        px = lerpF(-24f, 0f, p)
                        py = lerpF(8f, loopBottomY, p)
                        pp = lerpF(7f, 0f, p)
                        zoom = lerpF(1f, 0.72f, easeInOutSine(p))
                        wBoost = lerpF(1.53f, 2.35f, p)
                    }
                    // Phase 3 (0.22..0.72): FULL 360° COUNTER-CLOCKWISE AEROBATIC ROUND LOOP!
                    // Character stays gripping & hanging tightly all the way around (even upside down!)
                    u < 0.72f -> {
                        val p = (u - 0.22f) / 0.50f
                        val e = easeInOutSine(p)
                        val phi = e * 2f * PI.toFloat() // 0 -> 2π (bottom -> right -> top upside-down -> left -> bottom)
                        px = loopRx * sin(phi)
                        py = loopCenterY + loopRy * cos(phi)
                        pp = -e * 360f // Smooth full 360° CCW rotation keeping nose pointing along loop tangent!
                        zoom = 0.72f + sin(p * PI.toFloat()) * (-0.02f)
                        wBoost = 2.40f + sin(p * PI.toFloat()) * 0.25f

                        // Record silky translucent loop arc points
                        if (u - lastTrailU >= 0.014f) {
                            lastTrailU = u
                            loopTrail.add(LoopTrailSample(xDp = px, yDp = py, alpha = 0.68f))
                            if (loopTrail.size > 46) {
                                loopTrail.removeAt(0)
                            }
                        }
                    }
                    // Phase 4 (0.72..0.88): Loop finished! Plane smoothly zooms back & levels out at home
                    u < 0.88f -> {
                        val p = easeInOutCubic((u - 0.72f) / 0.16f)
                        px = 0f
                        py = lerpF(loopBottomY, -3f, p)
                        pp = lerpF(-360f, -363f, sin(p * PI.toFloat()))
                        zoom = lerpF(0.72f, 1f, easeOutCubic(p))
                        wBoost = lerpF(2.15f, 1.05f, p)
                    }
                    // Phase 5 (0.88..1.00): Tactile suspension bounce right when character lands on top!
                    else -> {
                        val p = (u - 0.88f) / 0.12f
                        val impact = sin(p * PI.toFloat()) * (1f - p * 0.38f)
                        px = 0f
                        py = lerpF(-3f, 0f, smoothStep(0f, 0.32f, p)) + impact * 9.5f
                        pp = -360f + impact * 4.5f
                        zoom = 1f
                        wBoost = lerpF(1.05f, 0.88f, p)
                    }
                }

                // ---------------------------------------------------------
                // 2) Character: seated -> jhatka slip & grab -> HANG FULL 360° LOOP -> jump/flip up -> land!
                // ---------------------------------------------------------
                val slip: Float
                val arcLift: Float
                val swX: Float
                val swY: Float
                val tilt: Float
                val flipSpin: Float
                val reach: Float
                val flex: Float
                val sx: Float
                val sy: Float
                val surprise: Float
                val happy: Float
                val sparkA: Float
                val sparkP: Float
                val gazeX: Float
                val gazeY: Float
                val tailLag: Float

                when {
                    // Anticipation lean before jhatka launch
                    u < 0.10f -> {
                        val p = easeInOutCubic(u / 0.10f)
                        slip = 0f
                        arcLift = 0f
                        swX = 0f
                        swY = 0f
                        tilt = lerpF(3f, 9f, p)
                        flipSpin = 0f
                        reach = 0f
                        flex = 0f
                        sx = lerpF(1f, 0.93f, p)
                        sy = lerpF(1f, 1.08f, p)
                        surprise = 0f
                        happy = 0f
                        sparkA = 0f
                        sparkP = 0f
                        gazeX = lerpF(0.048f, 0.068f, p)
                        gazeY = lerpF(-0.012f, -0.020f, p)
                        tailLag = 0.03f * p
                    }
                    // Jhatka launch! Character slides off back edge & smooth arms dart out to grab the wing!
                    u < 0.22f -> {
                        val p = easeOutCubic((u - 0.10f) / 0.12f)
                        slip = p
                        arcLift = 0f
                        swX = -sin(p * PI.toFloat()) * 7f
                        swY = sin(p * PI.toFloat()) * 5f
                        tilt = lerpF(9f, -15f, p)
                        flipSpin = 0f
                        // Slight natural overshoot on arm reach so the grab snaps organically!
                        val rawReach = smoothStep(0.11f, 0.18f, u)
                        reach = rawReach
                        flex = sin(p * PI.toFloat()) * 0.65f
                        sx = lerpF(0.93f, 1.06f, p)
                        sy = lerpF(1.08f, 0.95f, p)
                        surprise = smoothStep(0.10f, 0.16f, u)
                        happy = 0f
                        sparkA = 0f
                        sparkP = 0f
                        gazeX = lerpF(0.068f, 0.064f, p)
                        gazeY = lerpF(-0.020f, -0.058f, p)
                        tailLag = lerpF(0.03f, 0.22f, p)
                    }
                    // HANGING ON tightly through the ENTIRE 360° aerobatic round loop!
                    u < 0.72f -> {
                        val p = (u - 0.22f) / 0.50f
                        val gPull = sin(p * PI.toFloat()) // stronger centrifugal lag across top & sides
                        val flutter = sin(p * PI.toFloat() * 5.0f)
                        val sway = sin(p * PI.toFloat() * 3.0f)
                        slip = 1f
                        arcLift = 0f
                        // Slight outward trailing stretch under real G-force while hands stay locked on wing!
                        swX = sway * 6.5f - gPull * 4.5f
                        swY = gPull * 6.5f + flutter * 2.0f
                        tilt = -15f + sway * 7.5f - gPull * 6f
                        flipSpin = 0f
                        reach = 1f
                        flex = -gPull * 0.35f + sway * 0.25f // arms pull slightly taut at high G!
                        sx = 1.03f + gPull * 0.04f
                        sy = 0.97f - gPull * 0.03f
                        surprise = 1f
                        happy = 0f
                        sparkA = 0f
                        sparkP = 0f
                        gazeX = 0.064f
                        gazeY = -0.058f + sway * 0.008f
                        tailLag = 0.21f + flutter * 0.04f
                    }
                    // Plane has completed the round loop! Character lets go, JUMPS HIGH ("uchal kar"),
                    // performs a joyful silky 360° front-flip, and drops cleanly onto the seat!
                    u < 0.88f -> {
                        val p = (u - 0.72f) / 0.16f
                        val arc = sin(p * PI.toFloat())
                        val ease = easeInOutCubic(p)
                        slip = 1f - ease
                        arcLift = arc * 96f
                        swX = 0f
                        swY = 0f
                        tilt = lerpF(-15f, 3f, ease)
                        flipSpin = 360f * easeInOutCubic(((p - 0.03f) / 0.92f).coerceIn(0f, 1f))
                        reach = 1f - smoothStep(0.72f, 0.77f, u)
                        flex = smoothStep(0.72f, 0.77f, u) * 0.4f
                        sx = lerpF(1.03f, 0.93f, arc)
                        sy = lerpF(0.97f, 1.09f, arc)
                        surprise = 0f
                        happy = smoothStep(0.73f, 0.79f, u)
                        sparkA = sin(p * PI.toFloat()) * 0.95f
                        sparkP = p
                        gazeX = 0.045f
                        gazeY = -0.010f
                        tailLag = lerpF(0.20f, 0.04f, ease)
                    }
                    // Cushioned squash-and-stretch touchdown right back on the wing seat!
                    else -> {
                        val p = (u - 0.88f) / 0.12f
                        val bounce = sin(p * PI.toFloat()) * (1f - p * 0.35f)
                        slip = 0f
                        arcLift = 0f
                        swX = 0f
                        swY = 0f
                        tilt = 3f + bounce * 2.5f
                        flipSpin = 360f
                        reach = 0f
                        flex = 0f
                        sx = 1f + bounce * 0.14f
                        sy = 1f - bounce * 0.13f
                        surprise = 0f
                        happy = 1f - smoothStep(0.93f, 1f, u)
                        sparkA = (1f - p) * 0.45f
                        sparkP = 1f
                        gazeX = 0.048f
                        gazeY = -0.012f
                        tailLag = lerpF(0.04f, 0f, p)
                    }
                }

                planeX.snapTo(px)
                planeY.snapTo(py)
                planePitch.snapTo(pp)
                planeZoom.snapTo(zoom)
                waveBoost.snapTo(wBoost)

                slipBlend.snapTo(slip)
                flipArcLift.snapTo(arcLift)
                hangSwingX.snapTo(swX)
                hangSwingY.snapTo(swY)
                charTiltDeg.snapTo(tilt)
                charFlipSpinDeg.snapTo(flipSpin)
                armReach.snapTo(reach)
                armBendFlex.snapTo(flex)
                charScaleX.snapTo(sx)
                charScaleY.snapTo(sy)
                surpriseFactor.snapTo(surprise)
                happyEyesFactor.snapTo(happy)
                flipSparkAlpha.snapTo(sparkA)
                flipSparkProgress = sparkP
                eyeLookX = gazeX
                eyeLookY = gazeY
                windTailLag = tailLag

                if (u >= 1f) break
                withFrameNanos { }
            }

            // Reset cleanly back to 0° mod 360° resting hover
            planePitch.snapTo(0f)
            charFlipSpinDeg.snapTo(0f)
            armReach.snapTo(0f)
            armBendFlex.snapTo(0f)
            slipBlend.snapTo(0f)
            flipArcLift.snapTo(0f)
            hangSwingX.snapTo(0f)
            hangSwingY.snapTo(0f)
            surpriseFactor.snapTo(0f)
            happyEyesFactor.snapTo(0f)
            flipSparkAlpha.snapTo(0f)
            windTailLag = 0f
            eyeLookX = 0.048f
            eyeLookY = -0.012f
            planeZoom.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 220f))
            charScaleX.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 260f))
            charScaleY.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 260f))
            charTiltDeg.animateTo(3f, spring(dampingRatio = 0.72f, stiffness = 220f))
            planeX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 210f))
            planeY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 210f))
            waveBoost.animateTo(0.88f, tween(320))
        } finally {
            isFlying = false
        }
    }

    LaunchedEffect(enableTakeoffLoop, reduceMotion, tapLaunchTick) {
        if (reduceMotion) return@LaunchedEffect
        if (!enableTakeoffLoop) {
            if (onSingleFlightFinished != null) {
                delay(initialDelayMs)
                performFullLoopHangAndJump()
                delay(280L)
                onSingleFlightFinished()
            }
            return@LaunchedEffect
        }

        delay(if (tapLaunchTick == 0) initialDelayMs else 40L)
        while (isActive) {
            performFullLoopHangAndJump()
            delay(repeatPauseMs)
        }
    }

    val hoverBobY = if (reduceMotion) 0f else sin(timeSec * 2.35f) * 4.5f
    val hoverTilt = if (reduceMotion) 0f else sin(timeSec * 1.70f) * 1.4f
    val idleTailRipple = if (reduceMotion) 0f else timeSec * (1.25f + waveBoost.value * 0.55f)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(296.dp)
                .pointerInput(reduceMotion) {
                    detectTapGestures(
                        onTap = {
                            if (!reduceMotion && !isFlying) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tapLaunchTick++
                            }
                        }
                    )
                }
                .semantics { contentDescription = "Talqent sitting on paper plane" },
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("splash_paper_plane_canvas")
            ) {
                val cw = size.width
                val ch = size.height
                if (cw <= 2f || ch <= 2f || !cw.isFinite() || !ch.isFinite()) return@Canvas
                val dpScale = density.coerceAtLeast(0.5f)

                val stageCx = cw * 0.50f
                val stageCy = ch * 0.56f

                // 0) Faint silky sky-loop wake trail tracing the plane's full 360° round path
                if (loopTrail.size >= 2) {
                    for (i in 1 until loopTrail.size) {
                        val a = loopTrail[i - 1]
                        val b = loopTrail[i]
                        val frac = i.toFloat() / loopTrail.size.toFloat()
                        val segAlpha = (min(a.alpha, b.alpha) * frac * alpha).coerceIn(0f, 0.55f)
                        if (segAlpha > 0.015f) {
                            drawLine(
                                color = Color(0xFF4FB8FF).copy(alpha = segAlpha),
                                start = Offset(stageCx + a.xDp * dpScale, stageCy + a.yDp * dpScale),
                                end = Offset(stageCx + b.xDp * dpScale, stageCy + b.yDp * dpScale),
                                strokeWidth = (2.2f + frac * 4.0f) * dpScale,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                // Responsive hero scale (cinematically zooms out slightly during the 360° stunt loop)
                val pwBase = min(cw * 0.65f, 232f * dpScale).coerceAtLeast(16f)
                val pw = (pwBase * planeZoom.value).coerceAtLeast(12f)
                val ph = (pw * 0.74f).coerceAtLeast(9f)
                val gs = (pw * 0.59f).coerceAtLeast(8f) // Large expressive ghost (~137dp resting on 360dp phones)

                val planeCenterX = stageCx + planeX.value * dpScale
                val planeCenterY = stageCy + (planeY.value + hoverBobY) * dpScale
                val totalPlanePitch = planePitch.value + hoverTilt

                // Local plane geometry (centered at 0,0)
                val nose = Offset(pw * 0.48f, -ph * 0.34f)
                val upperTip = Offset(-pw * 0.46f, -ph * 0.02f)
                val upperFold = Offset(-pw * 0.18f, ph * 0.10f)
                val bottomCrease = Offset(-pw * 0.08f, ph * 0.44f)
                val keelApex = Offset(pw * 0.06f, ph * 0.24f)
                val lowerWingTip = Offset(pw * 0.28f, ph * 0.39f)

                // Exact grip anchor points along the plane's straight trailing wing edge
                val backGripLocal = Offset(
                    x = lerpF(upperTip.x, upperFold.x, 0.20f),
                    y = lerpF(upperTip.y, upperFold.y, 0.20f)
                )
                val frontGripLocal = Offset(
                    x = lerpF(upperTip.x, upperFold.x, 0.78f),
                    y = lerpF(upperTip.y, upperFold.y, 0.78f)
                )

                // Seated & hanging ghost center positions in plane-local space
                val seatCenter = Offset(pw * 0.03f, -ph * 0.26f)
                val hangCenter = Offset(
                    x = -pw * 0.44f + hangSwingX.value * dpScale * planeZoom.value,
                    y = ph * 0.39f + hangSwingY.value * dpScale * planeZoom.value
                )

                val ghostCenterLocal = Offset(
                    x = lerpF(seatCenter.x, hangCenter.x, slipBlend.value),
                    y = lerpF(seatCenter.y, hangCenter.y, slipBlend.value) - flipArcLift.value * dpScale * planeZoom.value
                )
                val totalGhostRot = charTiltDeg.value + charFlipSpinDeg.value
                val gScaleX = charScaleX.value
                val gScaleY = charScaleY.value

                // Exact same matrix as the rendered ghost body so shoulders are 100% locked
                fun ghostToPlane(localXNorm: Float, localYNorm: Float): Offset {
                    val sx = (localXNorm - 0.5f) * gs * gScaleX
                    val sy = (localYNorm - 0.5f) * gs * gScaleY
                    return rotateAround(
                        point = Offset(ghostCenterLocal.x + sx, ghostCenterLocal.y + sy),
                        pivot = ghostCenterLocal,
                        degrees = totalGhostRot
                    )
                }

                // Tucked slightly INSIDE the ghost body silhouette so shoulder seams melt smoothly
                val backShoulder = ghostToPlane(localXNorm = 0.37f, localYNorm = 0.38f)
                val frontShoulder = ghostToPlane(localXNorm = 0.70f, localYNorm = 0.50f)
                val reach = armReach.value

                val backHandPos = Offset(
                    x = lerpF(backShoulder.x, backGripLocal.x, reach),
                    y = lerpF(backShoulder.y, backGripLocal.y, reach)
                )
                val frontHandPos = Offset(
                    x = lerpF(frontShoulder.x, frontGripLocal.x, reach),
                    y = lerpF(frontShoulder.y, frontGripLocal.y, reach)
                )

                val contactShadowAlpha = ((1f - slipBlend.value * 2.4f) * (1f - (flipArcLift.value / 24f)))
                    .coerceIn(0f, 1f) * alpha

                // Single synchronized transform frame for the ENTIRE plane + hanging character rig
                withTransform({
                    translate(left = planeCenterX, top = planeCenterY)
                    rotate(degrees = totalPlanePitch, pivot = Offset.Zero)
                }) {
                    // 1) Soft sky halo behind the plane
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x282FA8EE), Color.Transparent),
                            center = Offset(pw * 0.08f, ph * 0.02f),
                            radius = pw * 0.58f
                        ),
                        radius = pw * 0.58f,
                        center = Offset(pw * 0.08f, ph * 0.02f),
                        alpha = alpha
                    )

                    // 2) Trailing wind/speed waves strictly BEHIND the paper plane's tail
                    drawPlaneTrailingWaves(
                        pw = pw,
                        ph = ph,
                        t = timeSec,
                        intensity = waveBoost.value,
                        alpha = alpha
                    )

                    // 3) Sculpted seamless back arm curving smoothly up behind the wing edge
                    if (reach > 0.02f) {
                        drawSeamlessMascotArm(
                            shoulder = backShoulder,
                            hand = backHandPos,
                            shoulderRadius = gs * 0.068f,
                            wristRadius = gs * 0.044f,
                            bendSign = -1f,
                            bendFlex = armBendFlex.value,
                            isBackArm = true,
                            alpha = alpha * reach.coerceIn(0f, 1f)
                        )
                    }

                    // 4) Iconic Telegram multi-faceted blue origami paper airplane
                    drawTelegramPaperPlane(
                        pw = pw,
                        nose = nose,
                        upperTip = upperTip,
                        upperFold = upperFold,
                        bottomCrease = bottomCrease,
                        keelApex = keelApex,
                        lowerWingTip = lowerWingTip,
                        alpha = alpha
                    )

                    // 5) Back hand fingers curled plushly over the top edge of the rear wing
                    val backFingersAlpha = smoothStep(0.32f, 0.92f, reach)
                    if (backFingersAlpha > 0.02f) {
                        drawCurledGrippingFingers(
                            center = backHandPos,
                            palmRadius = gs * 0.056f,
                            edgeAngleDeg = -18f,
                            isBackArm = true,
                            alpha = alpha * backFingersAlpha
                        )
                    }

                    // 6) Contact shadow on upper wing deck underneath the seated ghost
                    if (contactShadowAlpha > 0.02f) {
                        withTransform({
                            rotate(degrees = -17f, pivot = Offset(pw * 0.02f, -ph * 0.06f))
                        }) {
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x4C0F4A78), Color(0x18156199), Color.Transparent),
                                    center = Offset(pw * 0.02f, -ph * 0.055f),
                                    radius = pw * 0.22f
                                ),
                                topLeft = Offset(-pw * 0.20f, -ph * 0.12f),
                                size = Size(pw * 0.44f, ph * 0.13f),
                                alpha = contactShadowAlpha
                            )
                        }
                    }

                    // 7) Studio-rendered 3D Talqent Ghost Body + Blush + Living Eyes
                    withTransform({
                        translate(
                            left = ghostCenterLocal.x - gs * 0.5f,
                            top = ghostCenterLocal.y - gs * 0.5f
                        )
                        scale(scaleX = gScaleX, scaleY = gScaleY, pivot = Offset(gs * 0.5f, gs * 0.5f))
                        rotate(degrees = totalGhostRot, pivot = Offset(gs * 0.5f, gs * 0.5f))
                    }) {
                        drawTalqentGhostBody(
                            w = gs,
                            h = gs,
                            t = idleTailRipple,
                            dragLagX = -windTailLag,
                            dragLagY = if (slipBlend.value > 0.1f) 0.04f else 0f,
                            alpha = alpha
                        )

                        // Soft rosy blush during effort / joyful landing
                        val blushA = (0.14f + slipBlend.value * 0.28f + happyEyesFactor.value * 0.24f)
                            .coerceIn(0f, 0.52f)
                        if (blushA > 0.02f) {
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFCBB5FF).copy(alpha = blushA * alpha), Color.Transparent),
                                    center = Offset(gs * 0.49f, gs * 0.44f),
                                    radius = gs * 0.088f
                                ),
                                topLeft = Offset(gs * 0.40f, gs * 0.40f),
                                size = Size(gs * 0.16f, gs * 0.082f)
                            )
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0xFFCBB5FF).copy(alpha = blushA * alpha), Color.Transparent),
                                    center = Offset(gs * 0.75f, gs * 0.40f),
                                    radius = gs * 0.078f
                                ),
                                topLeft = Offset(gs * 0.675f, gs * 0.36f),
                                size = Size(gs * 0.135f, gs * 0.072f)
                            )
                        }

                        val eyeMood = if (happyEyesFactor.value > 0.45f) MascotMood.HAPPY else MascotMood.IDLE
                        val eyeScaleX = 1f + surpriseFactor.value * 0.10f
                        val eyeScaleY = 1f + surpriseFactor.value * 0.18f
                        drawExpressiveEyes(
                            w = gs,
                            h = gs,
                            shiftX = eyeLookX * gs,
                            shiftY = eyeLookY * gs,
                            blinkAmount = if (surpriseFactor.value > 0.25f) 0f else blink.value,
                            mood = eyeMood,
                            bodyReveal = 1f,
                            alpha = alpha,
                            eyeScaleX = eyeScaleX,
                            eyeScaleY = eyeScaleY
                        )
                    }

                    // 8) Sculpted seamless front arm + plush fingers gripping tightly over the trailing fold!
                    if (reach > 0.02f) {
                        drawSeamlessMascotArm(
                            shoulder = frontShoulder,
                            hand = frontHandPos,
                            shoulderRadius = gs * 0.076f,
                            wristRadius = gs * 0.047f,
                            bendSign = 1f,
                            bendFlex = armBendFlex.value,
                            isBackArm = false,
                            alpha = alpha * reach.coerceIn(0f, 1f)
                        )
                        // Subtle soft shoulder melt highlight so arm blends seamlessly into ghost chest
                        val meltR = gs * 0.095f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFF6F3FF).copy(alpha = 0.85f * alpha * reach), Color.Transparent),
                                center = frontShoulder,
                                radius = meltR
                            ),
                            radius = meltR,
                            center = frontShoulder
                        )
                        val frontFingersAlpha = smoothStep(0.18f, 0.85f, reach)
                        if (frontFingersAlpha > 0.02f) {
                            drawCurledGrippingFingers(
                                center = frontHandPos,
                                palmRadius = gs * 0.058f,
                                edgeAngleDeg = -18f,
                                isBackArm = false,
                                alpha = alpha * frontFingersAlpha
                            )
                        }
                    }

                    // 9) Clean 4-point sparkles shimmering around the joyful jump-flip & landing
                    if (flipSparkAlpha.value > 0.03f) {
                        drawFlipSparkles(
                            center = ghostCenterLocal,
                            radius = gs * 0.62f,
                            progress = flipSparkProgress,
                            alpha = flipSparkAlpha.value * alpha
                        )
                    }
                }
            }
        }

        if (showGroundShadow) {
            Spacer(Modifier.height(2.dp))
            TalqentGroundShadow(
                width = 156.dp,
                height = 18.dp,
                liftNorm = ((-planeY.value - hoverBobY) / 90f + 0.30f + slipBlend.value * 0.18f + (1f - planeZoom.value) * 0.6f)
                    .coerceIn(0f, 1.25f),
                speedStretch = (waveBoost.value * 0.36f).coerceIn(0.2f, 0.88f),
                alphaMultiplier = alpha * (0.82f - (1f - planeZoom.value) * 0.45f).coerceIn(0.25f, 0.85f),
                modifier = Modifier.graphicsLayer {
                    translationX = (planeX.value * 0.68f).dp.toPx()
                }
            )
        }
    }
}

/**
 * Evaluates a point & unit tangent on a quadratic Bézier curve at [t].
 */
private fun evalQuadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

/**
 * Builds and renders a single continuous, organically tapered porcelain-lavender arm mesh
 * (wide rounded shoulder blending into torso -> gentle curved elbow -> slim tapered wrist),
 * completely eliminating clunky "stick + circle" seams.
 */
private fun DrawScope.drawSeamlessMascotArm(
    shoulder: Offset,
    hand: Offset,
    shoulderRadius: Float,
    wristRadius: Float,
    bendSign: Float,
    bendFlex: Float,
    isBackArm: Boolean,
    alpha: Float
) {
    val dx = hand.x - shoulder.x
    val dy = hand.y - shoulder.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / dist
    val ny = dx / dist

    val curveStrength = (dist * 0.18f * (1f + bendFlex * 0.65f)).coerceIn(shoulderRadius * 0.3f, dist * 0.38f)
    val ctrl = Offset(
        x = (shoulder.x + hand.x) * 0.5f + nx * curveStrength * bendSign,
        y = (shoulder.y + hand.y) * 0.5f + ny * curveStrength * bendSign
    )

    val steps = 14
    val leftEdge = ArrayList<Offset>(steps + 1)
    val rightEdge = ArrayList<Offset>(steps + 1)
    val highlightPts = ArrayList<Offset>(steps + 1)

    for (i in 0..steps) {
        val t = i.toFloat() / steps.toFloat()
        val p = evalQuadBezier(shoulder, ctrl, hand, t)
        val pPrev = evalQuadBezier(shoulder, ctrl, hand, (t - 0.02f).coerceAtLeast(0f))
        val pNext = evalQuadBezier(shoulder, ctrl, hand, (t + 0.02f).coerceAtMost(1f))
        val tx = pNext.x - pPrev.x
        val ty = pNext.y - pPrev.y
        val tLen = hypot(tx, ty).coerceAtLeast(0.001f)
        val pnx = -ty / tLen
        val pny = tx / tLen

        // Natural soft anatomical taper: wide plush shoulder -> gentle elbow -> sleek wrist -> slight flare to palm
        val r = when {
            t < 0.72f -> lerpF(shoulderRadius, wristRadius, smoothStep(0f, 0.72f, t))
            else -> lerpF(wristRadius, wristRadius * 1.12f, smoothStep(0.72f, 1f, t))
        }
        leftEdge.add(Offset(p.x + pnx * r, p.y + pny * r))
        rightEdge.add(Offset(p.x - pnx * r, p.y - pny * r))
        // Specular streak shifted smoothly toward the lit upper-right side
        highlightPts.add(Offset(p.x + pnx * r * 0.42f * bendSign, p.y + pny * r * 0.42f * bendSign))
    }

    val armMesh = Path().apply {
        moveTo(leftEdge[0].x, leftEdge[0].y)
        for (i in 1..steps) {
            lineTo(leftEdge[i].x, leftEdge[i].y)
        }
        // Rounded hand end cap
        val handTipDirX = (hand.x - evalQuadBezier(shoulder, ctrl, hand, 0.9f).x)
        val handTipDirY = (hand.y - evalQuadBezier(shoulder, ctrl, hand, 0.9f).y)
        val hLen = hypot(handTipDirX, handTipDirY).coerceAtLeast(0.001f)
        val capPt = Offset(
            x = hand.x + (handTipDirX / hLen) * wristRadius * 0.85f,
            y = hand.y + (handTipDirY / hLen) * wristRadius * 0.85f
        )
        quadraticTo(capPt.x, capPt.y, rightEdge[steps].x, rightEdge[steps].y)
        for (i in (steps - 1) downTo 0) {
            lineTo(rightEdge[i].x, rightEdge[i].y)
        }
        close()
    }

    val highlightPath = Path().apply {
        moveTo(highlightPts[1].x, highlightPts[1].y)
        for (i in 2 until steps) {
            lineTo(highlightPts[i].x, highlightPts[i].y)
        }
    }

    val coreBright = if (isBackArm) Color(0xFFE0D7FC) else Color(0xFFFCF9FF)
    val coreMid = if (isBackArm) Color(0xFFC8B8F4) else Color(0xFFEAE2FF)
    val coreShade = if (isBackArm) Color(0xFFA996E6) else Color(0xFFCEC0F8)
    val outlineColor = if (isBackArm) Color(0x363A2788) else Color(0x2E4B36A6)

    // Soft feathered outer shadow / cushion for depth
    drawPath(
        path = armMesh,
        color = Color(0x1E3D2A94),
        style = Stroke(width = wristRadius * 0.55f, join = StrokeJoin.Round, cap = StrokeCap.Round),
        alpha = alpha
    )
    // Main sculpted 3D porcelain-lavender gradient fill
    drawPath(
        path = armMesh,
        brush = Brush.linearGradient(
            colors = listOf(coreShade, coreMid, coreBright),
            start = Offset(shoulder.x - nx * shoulderRadius, shoulder.y - ny * shoulderRadius),
            end = Offset(hand.x + nx * wristRadius, hand.y + ny * wristRadius)
        ),
        alpha = alpha
    )
    // Subtle satin rim contour matching the ghost body outline
    drawPath(
        path = armMesh,
        color = outlineColor,
        style = Stroke(width = (wristRadius * 0.16f).coerceAtLeast(1f), join = StrokeJoin.Round),
        alpha = alpha
    )
    // Smooth glossy highlight gliding down the outer arm curve
    drawPath(
        path = highlightPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (if (isBackArm) 0.25f else 0.58f) * alpha),
                Color.White.copy(alpha = (if (isBackArm) 0.12f else 0.36f) * alpha)
            )
        ),
        style = Stroke(width = (wristRadius * 0.42f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
    )
}

/**
 * Draws plush rounded curled-over fingers hugging tightly over the blue paper wing edge,
 * with a soft ambient drop shadow cast onto the paper beneath them.
 */
private fun DrawScope.drawCurledGrippingFingers(
    center: Offset,
    palmRadius: Float,
    edgeAngleDeg: Float,
    isBackArm: Boolean,
    alpha: Float
) {
    if (palmRadius <= 0.5f || !palmRadius.isFinite()) return
    val core = if (isBackArm) Color(0xFFDBD2FC) else Color(0xFFFAF8FF)
    val shade = if (isBackArm) Color(0xFFB7A5F0) else Color(0xFFD5C7FA)
    val strokeColor = Color(0x3446329B)
    val outlineW = (palmRadius * 0.14f).coerceAtLeast(0.9f)

    withTransform({
        rotate(degrees = edgeAngleDeg, pivot = center)
    }) {
        // Soft contact AO cast onto the blue paper wing directly under the fingers
        drawOval(
            color = Color(0x3A0B395E),
            topLeft = Offset(center.x - palmRadius * 1.24f, center.y - palmRadius * 0.45f),
            size = Size(palmRadius * 2.48f, palmRadius * 1.45f),
            alpha = alpha
        )

        // 3 plush side-by-side rounded curled fingers wrapping over the edge
        val fingerOffsets = floatArrayOf(-0.62f, 0f, 0.62f)
        val fingerWidths = floatArrayOf(0.68f, 0.74f, 0.68f)
        val fingerHeights = floatArrayOf(1.18f, 1.32f, 1.14f)

        fingerOffsets.forEachIndexed { idx, ox ->
            val fw = palmRadius * fingerWidths[idx]
            val fh = palmRadius * fingerHeights[idx]
            val fx = center.x + ox * palmRadius - fw * 0.5f
            val fy = center.y - fh * 0.52f + (if (idx == 1) -palmRadius * 0.06f else 0f)
            val fCenter = Offset(fx + fw * 0.5f, fy + fh * 0.32f)

            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, core, shade),
                    center = fCenter,
                    radius = (fh * 0.95f).coerceAtLeast(1f)
                ),
                topLeft = Offset(fx, fy),
                size = Size(fw, fh),
                alpha = alpha
            )
            drawOval(
                color = strokeColor,
                topLeft = Offset(fx, fy),
                size = Size(fw, fh),
                style = Stroke(width = outlineW),
                alpha = alpha
            )
            // Tiny wet-glass knuckle glint
            drawOval(
                color = Color.White.copy(alpha = 0.72f * alpha),
                topLeft = Offset(fx + fw * 0.24f, fy + fh * 0.16f),
                size = Size(fw * 0.42f, fh * 0.22f)
            )
        }
    }
}

/**
 * Clean 4-point star sparkles that shimmer around the ghost during the joyful jump-flip & landing.
 */
private fun DrawScope.drawFlipSparkles(
    center: Offset,
    radius: Float,
    progress: Float,
    alpha: Float
) {
    val palette = listOf(Color(0xFF7B61FF), Color(0xFF42B8FF), Color(0xFFFFFFFF), Color(0xFFA78BFF))
    val angles = floatArrayOf(-2.2f, -1.2f, -0.3f, 0.8f, 2.5f)
    angles.forEachIndexed { idx, angle ->
        val dist = radius * (0.72f + progress * 0.34f + (idx % 2) * 0.14f)
        val sc = Offset(
            x = center.x + cos(angle) * dist,
            y = center.y + sin(angle) * dist
        )
        val s = (radius * (0.095f + (idx % 2) * 0.045f)) * (0.7f + sin(progress * PI.toFloat()) * 0.45f)
        val star = Path().apply {
            moveTo(sc.x, sc.y - s)
            quadraticTo(sc.x + s * 0.14f, sc.y - s * 0.14f, sc.x + s, sc.y)
            quadraticTo(sc.x + s * 0.14f, sc.y + s * 0.14f, sc.x, sc.y + s)
            quadraticTo(sc.x - s * 0.14f, sc.y + s * 0.14f, sc.x - s, sc.y)
            quadraticTo(sc.x - s * 0.14f, sc.y - s * 0.14f, sc.x, sc.y - s)
            close()
        }
        drawPath(star, color = palette[idx % palette.size], alpha = alpha)
    }
}

/**
 * Draws the sleek Telegram-style multi-faceted origami paper airplane pointing upper-right.
 */
private fun DrawScope.drawTelegramPaperPlane(
    pw: Float,
    nose: Offset,
    upperTip: Offset,
    upperFold: Offset,
    bottomCrease: Offset,
    keelApex: Offset,
    lowerWingTip: Offset,
    alpha: Float
) {
    // Soft underside ambient shadow for crisp 3D volume
    val shadowWing = Path().apply {
        moveTo(nose.x, nose.y + 4f)
        lineTo(upperFold.x, upperFold.y + 6f)
        lineTo(bottomCrease.x, bottomCrease.y + 8f)
        lineTo(keelApex.x, keelApex.y + 7f)
        lineTo(lowerWingTip.x, lowerWingTip.y + 6f)
        close()
    }
    drawPath(shadowWing, color = Color(0x140E3E66), alpha = alpha)

    // Left / top main wing (iconic bright Telegram sky blue)
    val mainWingPath = Path().apply {
        moveTo(nose.x, nose.y)
        lineTo(upperTip.x, upperTip.y)
        lineTo(upperFold.x, upperFold.y)
        close()
    }
    drawPath(
        path = mainWingPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF63CBFF), Color(0xFF2FA4EA)),
            start = upperTip,
            end = nose
        ),
        alpha = alpha
    )

    // Lower right wing facet
    val rightWingPath = Path().apply {
        moveTo(nose.x, nose.y)
        lineTo(keelApex.x, keelApex.y)
        lineTo(lowerWingTip.x, lowerWingTip.y)
        close()
    }
    drawPath(
        path = rightWingPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF43BAFC), Color(0xFF2391D8)),
            start = lowerWingTip,
            end = nose
        ),
        alpha = alpha
    )

    // Inner recessed center fold channel
    val innerFoldPath = Path().apply {
        moveTo(nose.x, nose.y)
        lineTo(upperFold.x, upperFold.y)
        lineTo(bottomCrease.x, bottomCrease.y)
        lineTo(keelApex.x, keelApex.y)
        close()
    }
    drawPath(
        path = innerFoldPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF1978BC), Color(0xFF2592DA)),
            start = bottomCrease,
            end = nose
        ),
        alpha = alpha
    )

    // Deep bottom origami fold shadow triangle
    val bottomFoldPath = Path().apply {
        moveTo(upperFold.x, upperFold.y)
        lineTo(bottomCrease.x, bottomCrease.y)
        lineTo(keelApex.x, keelApex.y)
        close()
    }
    drawPath(
        path = bottomFoldPath,
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF115488), Color(0xFF186AA8)),
            start = bottomCrease,
            end = keelApex
        ),
        alpha = alpha
    )

    // Crisp leading edge white paper highlights
    drawLine(
        color = Color.White.copy(alpha = 0.72f * alpha),
        start = upperTip,
        end = nose,
        strokeWidth = pw * 0.011f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.48f * alpha),
        start = nose,
        end = lowerWingTip,
        strokeWidth = pw * 0.009f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0x45FFFFFF),
        start = upperFold,
        end = nose,
        strokeWidth = pw * 0.006f,
        cap = StrokeCap.Round
    )
    // Subtle crisp paper perimeter
    drawPath(
        path = Path().apply {
            moveTo(nose.x, nose.y)
            lineTo(upperTip.x, upperTip.y)
            lineTo(upperFold.x, upperFold.y)
            lineTo(bottomCrease.x, bottomCrease.y)
            lineTo(keelApex.x, keelApex.y)
            lineTo(lowerWingTip.x, lowerWingTip.y)
            close()
        },
        color = Color(0x280B3B61),
        style = Stroke(width = pw * 0.006f, join = StrokeJoin.Round),
        alpha = alpha
    )
}

/**
 * Draws sleek curved speed waves streaming strictly FROM BEHIND the paper plane's rear edges.
 * Zero waves are emitted behind the character itself.
 */
private fun DrawScope.drawPlaneTrailingWaves(
    pw: Float,
    ph: Float,
    t: Float,
    intensity: Float,
    alpha: Float
) {
    val specs = listOf(
        floatArrayOf(-0.43f, -0.02f, 0.40f, 0.014f, 0.00f),
        floatArrayOf(-0.32f, 0.08f, 0.48f, 0.018f, 0.21f),
        floatArrayOf(-0.21f, 0.17f, 0.42f, 0.015f, 0.43f),
        floatArrayOf(-0.10f, 0.30f, 0.50f, 0.019f, 0.65f),
        floatArrayOf(0.08f, 0.38f, 0.38f, 0.013f, 0.84f)
    )
    val colors = listOf(
        Color(0xFF42B8FF),
        Color(0xFF8B72FF),
        Color(0xFFFFFFFF),
        Color(0xFF33A8F0),
        Color(0xFF7B9EFF)
    )

    val stretch = intensity.coerceIn(0.6f, 2.5f)
    withTransform({
        rotate(degrees = -21f, pivot = Offset(-pw * 0.22f, ph * 0.16f))
    }) {
        specs.forEachIndexed { idx, s ->
            val anchorX = s[0] * pw
            val baseY = s[1] * ph
            val maxLen = s[2] * pw * (0.72f + stretch * 0.28f)
            val strokeW = s[3] * pw * (0.85f + stretch * 0.14f)
            val scroll = ((t * (1.28f + stretch * 0.62f) + s[4]) % 1f)
            val travel = scroll * pw * (0.22f + stretch * 0.09f)
            val headX = anchorX - travel
            val len = maxLen * (0.64f + sin(scroll * PI.toFloat()) * 0.36f)
            val tailX = headX - len
            val waveAmp = ph * (0.022f + stretch * 0.005f)
            val phase = t * (4.4f + stretch * 1.4f) + idx * 1.35f

            val waveAlpha = (sin(scroll * PI.toFloat()) * alpha * (0.74f + stretch * 0.10f))
                .coerceIn(0f, 0.92f)
            if (waveAlpha > 0.02f) {
                val path = Path().apply {
                    moveTo(headX, baseY + sin(phase) * waveAmp * 0.42f)
                    cubicTo(
                        headX - len * 0.35f, baseY - waveAmp * cos(phase),
                        headX - len * 0.70f, baseY + waveAmp * sin(phase + 0.9f),
                        tailX, baseY
                    )
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, colors[idx].copy(alpha = waveAlpha), Color.Transparent),
                        startX = tailX,
                        endX = headX
                    ),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }
    }
}

/**
 * Splash screen featuring the big Talqent character on the Telegram-style paper plane:
 * launches with a jhatka takeoff, performs a full 360° round loop while the character hangs on,
 * then the character jumps up & flips cleanly onto the top of the plane right before transitioning in.
 */
@Composable
fun TalqentSplashScreen(
    reduceMotion: Boolean = false,
    onFinished: () -> Unit
) {
    val wholeAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textOffsetY = remember { Animatable(if (reduceMotion) 0f else 14f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(500L)
            onFinished()
            return@LaunchedEffect
        }
        launch { wholeAlpha.animateTo(1f, tween(220, easing = LinearOutSlowInEasing)) }
        delay(220L)
        launch { textAlpha.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
        textOffsetY.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = 210f))
    }

    TalqentTheme(themeMode = "light", wallpaperId = "smoke") {
        GlassCanvas(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                )
                .semantics { contentDescription = "Talqent splash screen" }
                .testTag("talqent_splash_screen")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TalqentPaperPlaneHero(
                        reduceMotion = reduceMotion,
                        alpha = wholeAlpha.value,
                        enableTakeoffLoop = false,
                        initialDelayMs = 220L,
                        onSingleFlightFinished = onFinished,
                        showGroundShadow = true
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Talqent",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.9).sp
                        ),
                        color = ObsidianBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                alpha = textAlpha.value
                                translationY = textOffsetY.value.dp.toPx()
                            }
                    )
                }
            }
        }
    }
}
