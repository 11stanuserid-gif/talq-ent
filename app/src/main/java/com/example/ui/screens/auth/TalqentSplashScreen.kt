package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared Coil 2 renderer for the user's official Talqent purple-indigo ghost icon.
 * Rendered as a crisp rounded squircle on auth/splash screens.
 */
@Composable
fun TalqentMascotImage(
    modifier: Modifier = Modifier,
    size: Dp = 128.dp,
    contentDescription: String? = "Talqent"
) {
    val shape = RoundedCornerShape(size * 0.24f)
    val isPreview = LocalInspectionMode.current
    if (isPreview) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF9D7CFF), Color(0xFF4A25D6))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(size * 0.14f)
                    .offset(x = -size * 0.08f)
                    .background(Color.White, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(size * 0.14f)
                    .offset(x = size * 0.08f)
                    .background(Color.White, CircleShape)
            )
        }
    } else {
        AsyncImage(
            model = R.drawable.img_talqent_mascot,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .shadow(
                    elevation = if (size >= 72.dp) 18.dp else 4.dp,
                    shape = shape,
                    ambientColor = Color(0x405E3CE8),
                    spotColor = Color(0x555E3CE8)
                )
                .clip(shape)
        )
    }
}

/**
 * Native animated Talqent splash screen featuring the user's official purple-indigo ghost icon:
 * 1) Two playful glossy dark-indigo oval eyes appear and glance left-to-right.
 * 2) Soft lavender atmospheric glow blooms as the Talqent icon rises smoothly into view.
 * 3) Clean "Talqent" wordmark + concise tagline fade/slide in underneath.
 */
@Composable
fun TalqentSplashScreen(
    reduceMotion: Boolean = false,
    onFinished: () -> Unit
) {
    val eyesAlpha = remember { Animatable(0f) }
    val eyesScale = remember { Animatable(if (reduceMotion) 1f else 0.72f) }
    val eyeLookX = remember { Animatable(0f) }

    val mascotAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val mascotScale = remember { Animatable(if (reduceMotion) 1f else 0.78f) }
    val mascotOffsetY = remember { Animatable(if (reduceMotion) 0f else 34f) }

    val glowAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val shadowAlpha = remember { Animatable(if (reduceMotion) 0.55f else 0f) }

    val textAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
    val textOffsetY = remember { Animatable(if (reduceMotion) 0f else 18f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_float")
    val bobOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_y"
    )
    val shadowPulse by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shadow_scale"
    )

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            delay(650L)
            onFinished()
            return@LaunchedEffect
        }

        // Phase 1: Playful glancing eyes beat
        launch { eyesAlpha.animateTo(1f, tween(210, easing = FastOutSlowInEasing)) }
        launch { eyesScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 360f)) }
        delay(230L)
        eyeLookX.animateTo(6.5f, tween(160, easing = FastOutSlowInEasing))
        delay(60L)
        eyeLookX.animateTo(-4.5f, tween(180, easing = FastOutSlowInEasing))
        delay(60L)
        eyeLookX.animateTo(0f, tween(140, easing = FastOutSlowInEasing))

        // Phase 2: Eyes hand off into official purple-indigo Talqent icon
        launch { eyesAlpha.animateTo(0f, tween(240, easing = LinearEasing)) }
        launch { glowAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch { mascotAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
        launch { mascotScale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 210f)) }
        launch { mascotOffsetY.animateTo(0f, tween(600, easing = FastOutSlowInEasing)) }
        launch { shadowAlpha.animateTo(0.55f, tween(600, easing = FastOutSlowInEasing)) }

        delay(400L)

        // Phase 3: Clean Talqent wordmark + tagline
        launch { textAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }
        launch { textOffsetY.animateTo(0f, tween(450, easing = FastOutSlowInEasing)) }

        delay(1050L)
        onFinished()
    }

    val effectiveBob = if (reduceMotion) 0f else bobOffset
    val effectiveShadowScale = if (reduceMotion) 1f else shadowPulse

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFAFE))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .semantics { contentDescription = "Talqent splash screen" }
            .testTag("talqent_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle lavender-indigo atmospheric glow matching the official Talqent icon
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(glowAlpha.value)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x409D7CFF),
                        Color(0x16C7B8FF),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.16f, size.height * 0.18f),
                    radius = size.width * 0.92f
                ),
                center = Offset(size.width * 0.16f, size.height * 0.18f),
                radius = size.width * 0.92f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x366B52EE),
                        Color(0x14DFDAFF),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.86f, size.height * 0.24f),
                    radius = size.width * 0.96f
                ),
                center = Offset(size.width * 0.86f, size.height * 0.24f),
                radius = size.width * 0.96f
            )
        }

        Column(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(164.dp),
                contentAlignment = Alignment.Center
            ) {
                if (eyesAlpha.value > 0.01f) {
                    Canvas(
                        modifier = Modifier
                            .size(width = 112.dp, height = 64.dp)
                            .alpha(eyesAlpha.value)
                            .scale(eyesScale.value)
                    ) {
                        val eyeW = size.width * 0.30f
                        val eyeH = size.height * 0.72f
                        val gap = size.width * 0.12f
                        val leftX = (size.width - (eyeW * 2 + gap)) / 2f
                        val topY = (size.height - eyeH) / 2f
                        val r = eyeW / 2f

                        drawRoundRect(
                            color = Color(0xFF23136B),
                            topLeft = Offset(leftX, topY),
                            size = Size(eyeW, eyeH),
                            cornerRadius = CornerRadius(r, r)
                        )
                        drawRoundRect(
                            color = Color(0xFF23136B),
                            topLeft = Offset(leftX + eyeW + gap, topY),
                            size = Size(eyeW, eyeH),
                            cornerRadius = CornerRadius(r, r)
                        )
                        val glintDx = eyeLookX.value.dp.toPx() * 0.65f
                        val glintY = topY + eyeH * 0.28f
                        drawCircle(
                            color = Color.White,
                            radius = eyeW * 0.16f,
                            center = Offset(leftX + eyeW * 0.56f + glintDx, glintY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = eyeW * 0.16f,
                            center = Offset(leftX + eyeW + gap + eyeW * 0.56f + glintDx, glintY)
                        )
                    }
                }

                TalqentMascotImage(
                    size = 136.dp,
                    contentDescription = "Talqent",
                    modifier = Modifier.graphicsLayer {
                        alpha = mascotAlpha.value
                        scaleX = mascotScale.value
                        scaleY = mascotScale.value
                        translationY = (mascotOffsetY.value + effectiveBob).dp.toPx()
                    }
                )
            }

            Spacer(Modifier.height(14.dp))

            Canvas(
                modifier = Modifier
                    .width(92.dp)
                    .height(16.dp)
                    .graphicsLayer {
                        alpha = shadowAlpha.value
                        scaleX = effectiveShadowScale
                        scaleY = effectiveShadowScale
                    }
            ) {
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x557560EA),
                            Color(0x20B4A9F5),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.52f
                    ),
                    size = size
                )
            }

            Spacer(Modifier.height(28.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value.dp.toPx()
                }
            ) {
                Text(
                    text = "Talqent",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = Color(0xFF141418),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Calm, private messaging.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.1.sp
                    ),
                    color = Color(0xFF6B6B76),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
