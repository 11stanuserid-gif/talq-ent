package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.navigation.TalqentRoutes
import com.example.ui.theme.LocalTalqentGlass
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PillShape
import com.example.ui.theme.PureWhite

private val LocalInsideGlassCanvas = staticCompositionLocalOf { false }

/**
 * Full-bleed monochrome glass canvas.
 * Draws the backdrop once at the root and skips nested overdraw during screen transitions.
 */
@Composable
fun GlassCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (LocalInsideGlassCanvas.current) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
        }
        return
    }
    val g = LocalTalqentGlass.current
    val baseGradient = remember(g.isDark) {
        if (g.isDark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF191920), Color(0xFF0A0A0D), Color(0xFF14141A))
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFFECECF2), Color(0xFFDADAE3), Color(0xFFE7E7EE), Color(0xFFD1D1DC))
            )
        }
    }

    val canvasBgModifier = remember(g.isDark, g.wallpaperId) {
        if (g.wallpaperId == "pure") {
            Modifier.background(brush = baseGradient)
        } else {
            Modifier
                .background(brush = baseGradient)
                .drawWithCache {
                    if (size.width <= 1f || size.height <= 1f || !size.width.isFinite() || !size.height.isFinite()) {
                        return@drawWithCache onDrawBehind {}
                    }
                    val orbWhite = if (g.isDark) Color(0x24FFFFFF) else Color(0xB8FFFFFF)
                    val orbSilver = if (g.isDark) Color(0x1EA1A1AA) else Color(0x668C8C9E)
                    val orbSmoke = if (g.isDark) Color(0x16FFFFFF) else Color(0x47646474)
                    val orbPearl = if (g.isDark) Color(0x14D4D4DC) else Color(0x9EFFFFFF)

                    val c1 = Offset(size.width * 0.90f, size.height * 0.09f)
                    val r1 = (size.width * 0.72f).coerceAtLeast(1f)
                    val b1 = Brush.radialGradient(listOf(orbSilver, Color.Transparent), center = c1, radius = r1)

                    val c2 = Offset(size.width * 0.14f, size.height * 0.34f)
                    val r2 = (size.width * 0.76f).coerceAtLeast(1f)
                    val b2 = Brush.radialGradient(listOf(orbWhite, Color.Transparent), center = c2, radius = r2)

                    val c3 = Offset(size.width * 0.86f, size.height * 0.74f)
                    val r3 = (size.width * 0.80f).coerceAtLeast(1f)
                    val b3 = Brush.radialGradient(listOf(orbSmoke, Color.Transparent), center = c3, radius = r3)

                    val c4 = Offset(size.width * 0.18f, size.height * 0.92f)
                    val r4 = (size.width * 0.68f).coerceAtLeast(1f)
                    val b4 = Brush.radialGradient(listOf(orbPearl, Color.Transparent), center = c4, radius = r4)

                    onDrawBehind {
                        drawCircle(brush = b1, center = c1, radius = r1)
                        drawCircle(brush = b2, center = c2, radius = r2)
                        drawCircle(brush = b3, center = c3, radius = r3)
                        drawCircle(brush = b4, center = c4, radius = r4)
                        if (g.wallpaperId == "dots") {
                            val step = 28.dp.toPx()
                            val dotColor = if (g.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
                            var x = step / 2f
                            while (x < size.width) {
                                var y = step / 2f
                                while (y < size.height) {
                                    drawCircle(color = dotColor, radius = 1.4.dp.toPx(), center = Offset(x, y))
                                    y += step
                                }
                                x += step
                            }
                        } else if (g.wallpaperId == "grid") {
                            val step = 32.dp.toPx()
                            val lineColor = if (g.isDark) Color.White.copy(alpha = 0.055f) else Color.Black.copy(alpha = 0.05f)
                            var x = 0f
                            while (x < size.width) {
                                drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                                y += step
                            }
                        } else if (g.wallpaperId == "grain") {
                            val step = 18.dp.toPx()
                            val speckColor = if (g.isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.045f)
                            var row = 0
                            var y = 6f
                            while (y < size.height) {
                                var col = 0
                                var x = if (row % 2 == 0) 6f else 15f
                                while (x < size.width) {
                                    val jitterX = ((row * 31 + col * 17) % 7) - 3
                                    val jitterY = ((row * 13 + col * 29) % 7) - 3
                                    val radius = if ((row + col) % 3 == 0) 1.1.dp.toPx() else 0.7.dp.toPx()
                                    drawCircle(speckColor, radius, Offset(x + jitterX, y + jitterY))
                                    x += step
                                    col++
                                }
                                y += step
                                row++
                            }
                        }
                    }
                }
        }
    }

    CompositionLocalProvider(LocalInsideGlassCanvas provides true) {
        Box(modifier = modifier.fillMaxSize().then(canvasBgModifier)) {
            content()
        }
    }
}

/**
 * True optical monochrome Liquid-Glass card:
 * translucent frost gradient + diagonal specular sheen + top inner bevel highlight + dual rim edge.
 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val g = LocalTalqentGlass.current
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val sheen = remember(g.glassPanel, g.glassPanelBottom) {
        Brush.verticalGradient(listOf(g.glassPanel, g.glassPanelBottom))
    }
    val diagonalGlare = remember(g.isDark) {
        if (g.isDark) {
            Brush.linearGradient(colors = listOf(Color(0x1EFFFFFF), Color.Transparent, Color(0x08FFFFFF)))
        } else {
            Brush.linearGradient(colors = listOf(Color(0x70FFFFFF), Color(0x18FFFFFF), Color.Transparent))
        }
    }
    val innerRim = remember(g.isDark) {
        if (g.isDark) {
            Brush.verticalGradient(listOf(Color(0x45FFFFFF), Color(0x12FFFFFF)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x66FFFFFF), Color(0x209090A0)))
        }
    }
    val outerHairline = if (g.isDark) Color(0x28FFFFFF) else Color(0x220B0B0D)
    val shadowColor = if (g.isDark) Color.Black.copy(alpha = 0.60f) else Color.Black.copy(alpha = 0.28f)
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
            .clip(shape)
            .background(brush = sheen)
            .background(brush = diagonalGlare)
            .drawWithCache {
                val r = cornerRadius.toPx()
                val strokePx = 1.dp.toPx()
                val insetPx = 1.2.dp.toPx()
                val innerR = (r - strokePx).coerceAtLeast(1f)
                onDrawWithContent {
                    drawContent()
                    if (size.width <= insetPx * 2f + 1f || size.height <= insetPx * 2f + 1f) return@onDrawWithContent
                    val clampedR = r.coerceIn(0f, minOf(size.width, size.height) * 0.5f)
                    val clampedInnerR = innerR.coerceIn(0f, minOf(size.width - insetPx * 2f, size.height - insetPx * 2f) * 0.5f)
                    drawRoundRect(
                        color = outerHairline,
                        topLeft = Offset(0.5f, 0.5f),
                        size = Size((size.width - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(clampedR, clampedR),
                        style = Stroke(width = strokePx)
                    )
                    drawRoundRect(
                        brush = innerRim,
                        topLeft = Offset(insetPx, insetPx),
                        size = Size((size.width - insetPx * 2f).coerceAtLeast(0f), (size.height - insetPx * 2f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(clampedInnerR, clampedInnerR),
                        style = Stroke(width = strokePx)
                    )
                }
            }
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Full-height frosted glass sheet with rounded top corners only,
 * flowing seamlessly flush to the bottom edge behind the floating dock
 * (no floating bottom cutoff or rounded bottom border).
 */
@Composable
fun SeamlessGlassSheet(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val g = LocalTalqentGlass.current
    val shape = remember(cornerRadius) {
        RoundedCornerShape(topStart = cornerRadius, topEnd = cornerRadius)
    }
    val sheen = remember(g.glassPanel, g.glassPanelBottom) {
        Brush.verticalGradient(listOf(g.glassPanel, g.glassPanelBottom))
    }
    val diagonalGlare = remember(g.isDark) {
        if (g.isDark) {
            Brush.linearGradient(colors = listOf(Color(0x16FFFFFF), Color.Transparent, Color(0x06FFFFFF)))
        } else {
            Brush.linearGradient(colors = listOf(Color(0x60FFFFFF), Color(0x14FFFFFF), Color.Transparent))
        }
    }
    val topBevel = if (g.isDark) Color(0x42FFFFFF) else Color(0xFFFFFFFF)
    val sideHairline = if (g.isDark) Color(0x22FFFFFF) else Color(0x1C0B0B0D)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush = sheen)
            .background(brush = diagonalGlare)
            .drawWithCache {
                val r = cornerRadius.toPx()
                val strokePx = 1.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    if (size.width <= 2f || size.height <= 2f) return@onDrawWithContent
                    val safeR = r.coerceIn(0f, minOf(size.width * 0.5f, size.height))
                    // Side edges stopping flush at the bottom (no bottom border)
                    drawLine(
                        color = sideHairline,
                        start = Offset(strokePx / 2f, safeR),
                        end = Offset(strokePx / 2f, size.height),
                        strokeWidth = strokePx
                    )
                    drawLine(
                        color = sideHairline,
                        start = Offset(size.width - strokePx / 2f, safeR),
                        end = Offset(size.width - strokePx / 2f, size.height),
                        strokeWidth = strokePx
                    )
                    if (size.width > safeR * 2f + 1f) {
                        // Subtle top curved glass highlight
                        drawLine(
                            color = topBevel,
                            start = Offset(safeR, strokePx / 2f),
                            end = Offset(size.width - safeR, strokePx / 2f),
                            strokeWidth = strokePx
                        )
                    }
                }
            }
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(contentPadding), content = content)
    }
}

@Composable
fun GlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val g = LocalTalqentGlass.current
    val bg by animateColorAsState(
        targetValue = if (selected) g.brand else g.glassPill,
        animationSpec = tween(110),
        label = "pill_bg"
    )
    val borderColor = if (selected) g.brand else g.glassBorder
    val baseMod = modifier.let { if (testTag != null) it.testTag(testTag) else it }
    if (onClick != null) {
        Box(
            modifier = baseMod
                .height(48.dp)
                .clip(PillShape)
                .background(bg)
                .border(BorderStroke(1.dp, borderColor), PillShape)
                .liquidTouch(pressScale = 0.96f, onClick = onClick)
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    } else {
        Surface(
            modifier = baseMod,
            shape = PillShape,
            color = bg,
            border = BorderStroke(1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content
            )
        }
    }
}

/**
 * Exact HTML filter chip: compact 32dp visual pill inside a 48dp accessible touch area.
 * Active state is solid inverted (onSurface bg + surface text), inactive is frosted glass pill.
 */
@Composable
fun TalqentFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else g.glassPill,
        animationSpec = tween(110),
        label = "chip_bg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(110),
        label = "chip_fg"
    )
    val borderColor = if (selected) MaterialTheme.colorScheme.onSurface else g.glassBorder
    val chipShadow = if (selected) {
        if (g.isDark) Color.Black.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.34f)
    } else {
        if (g.isDark) Color.Black.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.22f)
    }
    val chipBorder = if (selected) {
        Brush.verticalGradient(listOf(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurface))
    } else {
        if (g.isDark) Brush.verticalGradient(listOf(Color(0x35FFFFFF), g.glassBorder))
        else Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFBFC0C9)))
    }
    Box(
        modifier = modifier
            .height(48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
            .liquidTouch(
                pressScale = 0.93f,
                rippleColor = if (selected) Color.White else null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .height(32.dp)
                .shadow(
                    elevation = if (selected) 4.dp else 2.5.dp,
                    shape = PillShape,
                    clip = false,
                    ambientColor = chipShadow,
                    spotColor = chipShadow
                )
                .clip(PillShape)
                .background(bg)
                .border(BorderStroke(1.dp, chipBorder), PillShape)
                .padding(horizontal = if (selected) 16.dp else 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun TalqentAvatar(
    initials: String,
    tone: String = "teal",
    size: Dp = 48.dp,
    online: Boolean = false,
    frameStyle: String = "none",
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    val (bg, fg) = when (tone) {
        "terracotta", "graphite" -> if (g.isDark) Color(0xFF2B2B30) to PureWhite else Color(0xFFDCDBE0) to ObsidianBlack
        "sage", "charcoal" -> if (g.isDark) Color(0xFF232328) to Color(0xFFE4E4E7) else Color(0xFFEBEBEF) to ObsidianBlack
        "error" -> if (g.isDark) Color(0xFF313136) to PureWhite else Color(0xFFD6D6DC) to Color(0xFF18181B)
        "slate", "silver" -> if (g.isDark) Color(0xFF1C1C20) to Color(0xFFD4D4D8) else Color(0xFFE6E6EA) to Color(0xFF27272A)
        else -> g.avatarTint to g.avatarInk
    }
    val ringColor = when (frameStyle) {
        "teal_ring", "obsidian_ring" -> g.brand
        "gold_ring", "silver_ring" -> if (g.isDark) Color(0xFFA1A1AA) else Color(0xFF52525B)
        "terracotta_ring", "graphite_ring" -> if (g.isDark) PureWhite else ObsidianBlack
        else -> if (g.isDark) Color(0x3DFFFFFF) else Color(0xFFCFCFD5)
    }
    val ringWidth = if (frameStyle == "none") 1.dp else 2.dp
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bg)
                .border(ringWidth, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.34f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = fg
            )
        }
        if (online) {
            Box(
                modifier = Modifier
                    .size((size * 0.29f).coerceAtLeast(10.dp))
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(g.onlineGreen)
                    .border(2.dp, PureWhite, CircleShape)
            )
        }
    }
}

@Composable
fun GlassSubHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val g = LocalTalqentGlass.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(g.glassHeader)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            trailing()
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(g.glassDivider)
        )
    }
}

@Composable
fun GlassRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingLabel: String? = null,
    iconTint: Color? = null,
    onClick: () -> Unit,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    val resolvedTint = iconTint ?: g.brand
    Row(
        modifier = modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(RoundedCornerShape(14.dp))
            .liquidTouch(pressScale = 0.985f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(g.avatarTint)
                .border(0.8.dp, g.glassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = resolvedTint,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!trailingLabel.isNullOrBlank()) {
            Text(
                text = trailingLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        )
    }
}

@Composable
fun GlassToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null
) {
    val g = LocalTalqentGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (testTag != null) it.testTag(testTag) else it }
            .clip(RoundedCornerShape(14.dp))
            .liquidTouch(pressScale = 0.985f, onClick = { onCheckedChange(!checked) })
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(g.avatarTint)
                .border(0.8.dp, g.glassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = g.brand, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private data class DockTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val primaryTabs = listOf(
    DockTab(TalqentRoutes.CHATS, "Chats", Icons.Outlined.ChatBubbleOutline, Icons.Rounded.ChatBubble),
    DockTab(TalqentRoutes.CALLS, "Calls", Icons.Outlined.Call, Icons.Rounded.Call),
    DockTab(TalqentRoutes.VIDEO, "Video", Icons.Outlined.Videocam, Icons.Rounded.Videocam),
    DockTab(TalqentRoutes.PROFILE, "Profile", Icons.Outlined.PersonOutline, Icons.Rounded.Person)
)

/**
 * Exact HTML floating Liquid-Glass pill bottom navigation:
 * narrow centered capsule (max 306dp), icon-only tabs, solid filled active pill.
 */
@Composable
fun FloatingGlassDock(
    currentRoute: String,
    unreadBadgeCount: Int = 0,
    onNavigateTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalTalqentGlass.current
    val dockShadow = if (g.isDark) Color.Black.copy(alpha = 0.72f) else Color.Black.copy(alpha = 0.42f)
    val dockFill = if (g.isDark) {
        Brush.verticalGradient(listOf(Color(0xCC22222A), Color(0xB8111116)))
    } else {
        Brush.verticalGradient(listOf(Color(0xDCFFFFFF), Color(0xBAEBEBF1)))
    }
    val dockInnerRim = if (g.isDark) {
        Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x18FFFFFF)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0x88FFFFFF), Color(0x30888898)))
    }
    val dockOuterHairline = if (g.isDark) Color(0x33FFFFFF) else Color(0x2E0B0B0D)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 36.dp, end = 36.dp, bottom = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        val selectedIndex = primaryTabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
        Box(
            modifier = Modifier
                .widthIn(max = 306.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = PillShape,
                    clip = false,
                    ambientColor = dockShadow,
                    spotColor = dockShadow
                )
                .clip(PillShape)
                .background(brush = dockFill)
                .liquidSurfaceWave()
                .drawWithContent {
                    drawContent()
                    val inset = 1.2.dp.toPx()
                    if (size.width <= inset * 2f + 1f || size.height <= inset * 2f + 1f) return@drawWithContent
                    val r = (size.height / 2f).coerceAtLeast(0f)
                    val innerR = (r - 1.dp.toPx()).coerceAtLeast(0f)
                    // Glossy outer glass edge
                    drawRoundRect(
                        color = dockOuterHairline,
                        topLeft = Offset(0.5f, 0.5f),
                        size = Size((size.width - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(r, r),
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Bright inner curved glass reflection rim
                    drawRoundRect(
                        brush = dockInnerRim,
                        topLeft = Offset(inset, inset),
                        size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(innerR, innerR),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                val haptics = LocalHapticFeedback.current
                val density = LocalDensity.current
                val tabCount = primaryTabs.size
                val slotWidth = maxWidth / tabCount
                val slotWidthPx = with(density) { slotWidth.toPx() }.coerceAtLeast(1f)
                val pillWidth = (slotWidth - 6.dp).coerceIn(52.dp, 68.dp)
                val targetX = slotWidth * selectedIndex + (slotWidth - pillWidth) / 2f

                var isDragging by remember { mutableStateOf(false) }
                var dragCenterPx by remember { mutableFloatStateOf(0f) }

                val animatedX by animateDpAsState(
                    targetValue = if (isDragging) {
                        with(density) { dragCenterPx.toDp() } - pillWidth / 2f
                    } else {
                        targetX
                    },
                    animationSpec = when {
                        isDragging -> tween(durationMillis = 0)
                        g.reduceMotion -> tween(durationMillis = 170, easing = FastOutSlowInEasing)
                        else -> spring(dampingRatio = 0.78f, stiffness = 420f)
                    },
                    label = "dock_liquid_glide"
                )
                val pillWidthPx = with(density) { pillWidth.toPx() }.coerceAtLeast(1f)
                val maxTranslatePx = with(density) { (maxWidth - pillWidth).coerceAtLeast(0.dp).toPx() }
                val capsuleBorder = remember(g.isDark) {
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (g.isDark) 0.50f else 0.35f), Color.Transparent)
                    )
                }

                // Gliding liquid glass active capsule driven purely on GPU layer (zero layout thrash)
                Box(
                    modifier = Modifier
                        .width(pillWidth)
                        .height(44.dp)
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            val currentPx = with(density) { animatedX.toPx() }.coerceIn(0f, maxTranslatePx)
                            val targetPx = with(density) { targetX.toPx() }
                            val travelFrac = (kotlin.math.abs(targetPx - currentPx) / pillWidthPx).coerceIn(0f, 1f)
                            translationX = currentPx
                            if (!g.reduceMotion) {
                                scaleX = 1f + travelFrac * 0.14f + if (isDragging) 0.05f else 0f
                                scaleY = 1f - travelFrac * 0.04f
                            }
                        }
                        .shadow(
                            elevation = 6.dp,
                            shape = PillShape,
                            clip = false,
                            ambientColor = dockShadow,
                            spotColor = dockShadow
                        )
                        .clip(PillShape)
                        .background(g.brand)
                        .border(BorderStroke(1.dp, capsuleBorder), PillShape)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(selectedIndex, slotWidthPx) {
                            detectHorizontalDragGestures(
                                onDragStart = { start ->
                                    isDragging = true
                                    dragCenterPx = start.x.coerceIn(slotWidthPx * 0.5f, slotWidthPx * (tabCount - 0.5f))
                                    val idx = (dragCenterPx / slotWidthPx).toInt().coerceIn(0, tabCount - 1)
                                    if (idx != selectedIndex) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateTab(primaryTabs[idx].route)
                                    }
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    dragCenterPx = change.position.x.coerceIn(slotWidthPx * 0.5f, slotWidthPx * (tabCount - 0.5f))
                                    val idx = (dragCenterPx / slotWidthPx).toInt().coerceIn(0, tabCount - 1)
                                    if (idx != selectedIndex) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateTab(primaryTabs[idx].route)
                                    }
                                },
                                onDragEnd = { isDragging = false },
                                onDragCancel = { isDragging = false }
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    primaryTabs.forEachIndexed { idx, tab ->
                        val selected = idx == selectedIndex
                        val tint by animateColorAsState(
                            if (selected) g.onBrand else MaterialTheme.colorScheme.onSurface,
                            animationSpec = tween(160),
                            label = "dock_tint"
                        )
                        Box(
                            modifier = Modifier
                                .testTag("nav_${tab.route}")
                                .weight(1f)
                                .height(48.dp)
                                .clip(PillShape)
                                .liquidTouch(
                                    pressScale = 0.90f,
                                    rippleColor = if (selected) Color.White else null,
                                    onClick = { onNavigateTab(tab.route) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                                    contentDescription = tab.label,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (tab.route == TalqentRoutes.CHATS && unreadBadgeCount > 0 && !selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .align(Alignment.TopEnd)
                                            .clip(CircleShape)
                                            .background(g.brand)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlassDivider() {
    val g = LocalTalqentGlass.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(1.dp)
            .background(g.glassDivider)
    )
}
