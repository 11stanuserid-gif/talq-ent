package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.components.TalqentAnimatedMascot
import com.example.ui.components.TalqentGroundShadow
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TalqentTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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

/**
 * High-speed message-sender splash screen:
 * 1) The sleek Talqent ghost rockets in from left-bottom at high speed with wind streaks & aerodynamic tilt
 *    — just like a sent message shooting across the screen!
 * 2) Brakes sharply into hero center with elastic overshoot snap & subtle speed trail fade.
 * 3) "Talqent" wordmark glides cleanly into view right out of the ghost's slipstream.
 */
@Composable
fun TalqentSplashScreen(
    reduceMotion: Boolean = false,
    onFinished: () -> Unit
) {
    val flyX = remember { Animatable(if (reduceMotion) 0f else -360f) }
    val flyY = remember { Animatable(if (reduceMotion) 0f else 90f) }
    val flyTilt = remember { Animatable(if (reduceMotion) 0f else 24f) }
    val flyScaleX = remember { Animatable(if (reduceMotion) 1f else 1.28f) }
    val flyScaleY = remember { Animatable(if (reduceMotion) 1f else 0.78f) }
    val flightSpeed = remember { Animatable(if (reduceMotion) 0f else 1f) }
    val wholeAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textOffsetX = remember { Animatable(if (reduceMotion) 0f else -28f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(600L)
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: High-speed rocket entry from off-screen left like a sent message!
        launch { wholeAlpha.animateTo(1f, tween(140, easing = LinearOutSlowInEasing)) }
        launch {
            flyX.animateTo(22f, tween(430, easing = FastOutSlowInEasing))
            flyX.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 260f))
        }
        launch {
            flyY.animateTo(-14f, tween(430, easing = FastOutSlowInEasing))
            flyY.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 240f))
        }
        launch {
            delay(280L)
            flyTilt.animateTo(-8f, tween(160, easing = FastOutSlowInEasing))
            flyTilt.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 220f))
        }
        launch {
            delay(280L)
            flyScaleX.animateTo(0.92f, tween(150, easing = FastOutSlowInEasing))
            flyScaleX.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 240f))
        }
        launch {
            delay(280L)
            flyScaleY.animateTo(1.10f, tween(150, easing = FastOutSlowInEasing))
            flyScaleY.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 240f))
        }
        launch {
            delay(360L)
            flightSpeed.animateTo(0.18f, tween(520, easing = LinearOutSlowInEasing))
        }

        // Phase 2: "Talqent" glides in right behind the sender's slipstream
        delay(380L)
        launch { textAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch { textOffsetX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 240f)) }

        delay(1250L)
        onFinished()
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
                        .statusBarsPadding()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier.graphicsLayer {
                            alpha = wholeAlpha.value
                            translationX = flyX.value.dp.toPx()
                            translationY = flyY.value.dp.toPx()
                            scaleX = flyScaleX.value
                            scaleY = flyScaleY.value
                            rotationZ = flyTilt.value
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        TalqentAnimatedMascot(
                            size = 192.dp,
                            mood = MascotMood.IDLE,
                            showGroundShadow = false,
                            enableTapBounce = false,
                            flightSpeedOverride = flightSpeed.value,
                            reduceMotion = reduceMotion,
                            contentDescription = "Talqent"
                        )
                    }

                    // Shadow stays pinned flat to the floor plane — never tilts or climbs with the flying ghost
                    TalqentGroundShadow(
                        width = 128.dp,
                        height = 20.dp,
                        liftNorm = (-flyY.value / 72f + flightSpeed.value * 0.45f).coerceIn(-0.35f, 1.1f),
                        speedStretch = flightSpeed.value,
                        alphaMultiplier = wholeAlpha.value,
                        modifier = Modifier.graphicsLayer {
                            translationX = (flyX.value * 0.90f).dp.toPx()
                        }
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Talqent",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.9).sp
                        ),
                        color = ObsidianBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            alpha = textAlpha.value
                            translationX = textOffsetX.value.dp.toPx()
                        }
                    )
                }
            }
        }
    }
}
