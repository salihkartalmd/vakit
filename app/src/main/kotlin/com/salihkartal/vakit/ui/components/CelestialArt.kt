package com.salihkartal.vakit.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.PrayerPalette
import com.salihkartal.vakit.ui.theme.palette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val WarmIvory = Color(0xFFFFFCF5)
private val LanternGold = Color(0xFFFFDE8F)
private val LanternAmber = Color(0xFFFFA542)
private val TwoPi = (2.0 * PI).toFloat()

/**
 * Reusable path scratchpad so animated Canvas scenes allocate zero Path objects per frame.
 */
private class ScenePaths {
    val p1 = Path()
    val p2 = Path()
    val p3 = Path()
    val star = Path()
    val cloud = Path()
    val crescentOuter = Path()
    val crescentCut = Path()
    val crescentResult = Path()
}

/**
 * Brand-new animation-style ("animasyon stilinde") multi-layered prayer artwork with
 * completely distinct artistic directions for Light Mode (airy storybook/anime daylight
 * illustration) and Dark Mode (cinematic luminous nocturnal glow).
 *
 * FPS-first design:
 * - Only the active top card runs a single consolidated animation clock (`animate = true`);
 *   peeking back cards render statically with zero infinite transitions.
 * - Drag parallax is read via lambdas inside the Canvas draw phase (zero recompositions).
 * - Scratch [Path] instances are reused across frames to eliminate GC churn.
 */
@Composable
fun PrayerCelestialCanvas(
    prayer: PrayerType,
    dragXProvider: () -> Float,
    dragYProvider: () -> Float,
    isDark: Boolean,
    isLandscapeCard: Boolean,
    animate: Boolean = true,
    isTabActiveState: State<Boolean>? = null,
    modifier: Modifier = Modifier,
) {
    val palette = remember(prayer, isDark) { prayer.palette(isDark) }
    val paths = remember { ScenePaths() }

    // Persistent phase so pausing/resuming never snaps artwork or structurally recomposes.
    // Waiting 550ms after becoming active keeps pageBackdrop 100% static until even the longest
    // Liquid Glass navigation lens leap (Settings -> Today) fully settles.
    // While paused (including the 550ms lens leap and peeking static cards), CompositingStrategy.Offscreen
    // caches the vector scene in a GPU texture so every lens frame is a cheap 2D blit.
    val cycleState = remember(prayer) { mutableFloatStateOf(0.18f) }
    val isRunningState = remember(prayer) { mutableStateOf(false) }
    LaunchedEffect(animate, isTabActiveState, prayer) {
        if (!animate) {
            isRunningState.value = false
            return@LaunchedEffect
        }
        snapshotFlow { isTabActiveState?.value ?: true }
            .distinctUntilChanged()
            .collectLatest { tabActive ->
                if (!tabActive) {
                    isRunningState.value = false
                    return@collectLatest
                }
                isRunningState.value = false
                delay(550L)
                isRunningState.value = true
                var lastFrameNanos = 0L
                val cycleDurationNanos = 18_000_000_000f
                try {
                    while (true) {
                        withFrameNanos { frameNanos ->
                            if (lastFrameNanos != 0L) {
                                val deltaNanos = (frameNanos - lastFrameNanos).coerceIn(0L, 64_000_000L)
                                var next = cycleState.floatValue + deltaNanos / cycleDurationNanos
                                if (next >= 1f) next -= 1f
                                cycleState.floatValue = next
                            }
                            lastFrameNanos = frameNanos
                        }
                    }
                } finally {
                    isRunningState.value = false
                }
            }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = if (isRunningState.value) {
                    CompositingStrategy.Auto
                } else {
                    CompositingStrategy.Offscreen
                }
            }
            .drawWithCache {
                val skyBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to palette.gradientStart,
                        0.50f to palette.gradientMid,
                        1.0f to palette.gradientEnd,
                    ),
                )
                val veilStart = if (isLandscapeCard) 0.44f else 0.50f
                val veilBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        veilStart to Color.Transparent,
                        veilStart + 0.16f to palette.bottomVeil.copy(alpha = if (isDark) 0.28f else 0.22f),
                        veilStart + 0.34f to palette.bottomVeil.copy(alpha = if (isDark) 0.62f else 0.56f),
                        1.0f to palette.bottomVeil.copy(alpha = if (isDark) 0.84f else 0.80f),
                    ),
                )

                onDrawBehind {
                    if (size.width <= 0f || size.height <= 0f) return@onDrawBehind

                    val t = cycleState.floatValue
                    val rawDx = dragXProvider()
                    val rawDy = dragYProvider()
                    val dx = if (rawDx.isFinite()) rawDx.coerceIn(-1f, 1f) else 0f
                    val dy = if (rawDy.isFinite()) rawDy.coerceIn(-1f, 1f) else 0f

                    // 1. Sky atmospheric gradient
                    drawRect(brush = skyBrush)

                    // 2. Distinct Light Mode vs Dark Mode animated scene per prayer
                    if (!isDark) {
                        when (prayer) {
                            PrayerType.SABAH -> drawLightSabahAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.OGLE -> drawLightOgleAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.IKINDI -> drawLightIkindiAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.AKSAM -> drawLightAksamAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.YATSI -> drawLightYatsiAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.VITIR -> drawLightVitirAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                        }
                    } else {
                        when (prayer) {
                            PrayerType.SABAH -> drawDarkSabahAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.OGLE -> drawDarkOgleAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.IKINDI -> drawDarkIkindiAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.AKSAM -> drawDarkAksamAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.YATSI -> drawDarkYatsiAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                            PrayerType.VITIR -> drawDarkVitirAnimation(palette, paths, dx, dy, t, isLandscapeCard)
                        }
                    }

                    // 3. Seamless soft progressive bottom legibility cushion
                    drawRect(brush = veilBrush)

                    // 4. Tactile glass-card diagonal light sheen responsive to horizontal drag
                    if (abs(dx) > 0.005f) {
                        val sheenCenterX = size.width * (0.50f + dx * 0.40f)
                        val sheenSpan = size.width * 0.52f
                        val sheenAlpha = (0.04f + abs(dx) * 0.08f).coerceAtMost(0.14f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.36f to WarmIvory.copy(alpha = sheenAlpha * 0.45f),
                                    0.50f to WarmIvory.copy(alpha = sheenAlpha),
                                    0.64f to WarmIvory.copy(alpha = sheenAlpha * 0.45f),
                                    1.0f to Color.Transparent,
                                ),
                                start = Offset(sheenCenterX - sheenSpan, 0f),
                                end = Offset(sheenCenterX + sheenSpan * 0.68f, size.height),
                            ),
                        )
                    }
                }
            },
    )
}

// ============================================================================================
// LIGHT MODE — AIRY STORYBOOK / ANIME ILLUSTRATED ANIMATIONS
// ============================================================================================

/**
 * LIGHT SABAH: Rising pastel sunrise with rotating geometric petal rays, drifting peach-cream
 * anime clouds, 3 flapping soaring morning birds, and layered pastel lavender-terracotta hills.
 */
private fun DrawScope.drawLightSabahAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.72f else 0.54f) + farDx,
        y = h * (if (isLandscape) 0.62f else 0.56f) + farDy - pulse * 5.dp.toPx(),
    )

    // Warm buttercream rising glow
    val haloR = minDim * (0.58f + pulse * 0.05f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.82f),
                p.celestialHalo.copy(alpha = 0.44f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = haloR.coerceAtLeast(1f),
        ),
        radius = haloR,
        center = sunCenter,
    )

    // Smoothly rotating stylized cartoon sunbeam petals
    val rayCount = 12
    val rotDeg = t * 360f
    rotate(degrees = rotDeg, pivot = sunCenter) {
        val innerR = minDim * 0.14f
        val outerLong = minDim * 0.25f
        val outerShort = minDim * 0.20f
        for (i in 0 until rayCount) {
            val rad = (i * (360.0 / rayCount)) * (PI / 180.0)
            val rEnd = if (i % 2 == 0) outerLong else outerShort
            drawLine(
                color = p.celestialCore.copy(alpha = if (i % 2 == 0) 0.72f else 0.46f),
                start = Offset(sunCenter.x + (cos(rad) * innerR).toFloat(), sunCenter.y + (sin(rad) * innerR).toFloat()),
                end = Offset(sunCenter.x + (cos(rad) * rEnd).toFloat(), sunCenter.y + (sin(rad) * rEnd).toFloat()),
                strokeWidth = (if (i % 2 == 0) 4.2.dp else 2.8.dp).toPx(),
                cap = StrokeCap.Round,
            )
        }
    }

    // Crisp luminous sun disc
    val sunR = minDim * 0.115f
    drawCircle(color = p.celestialCore, radius = sunR, center = sunCenter)
    drawCircle(
        color = p.celestialHalo.copy(alpha = 0.35f),
        radius = sunR * 1.18f,
        center = sunCenter,
        style = Stroke(width = 2.dp.toPx()),
    )

    // Drifting puffy pastel clouds (wrapping smoothly across card width)
    val c1X = wrapX(w * 0.18f + t * w * 1.35f, w, w * 0.28f) + midDx * 0.6f
    val c2X = wrapX(w * 0.72f + t * w * 0.95f, w, w * 0.24f) + farDx * 0.7f
    val c3X = wrapX(w * 0.48f + t * w * 0.65f, w, w * 0.20f) + farDx * 0.5f
    drawStylizedCloud(
        center = Offset(c2X, h * 0.22f + farDy),
        scale = minDim * 0.0024f,
        topColor = Color.White.copy(alpha = 0.84f),
        bellyColor = Color(0xFFF6C2C4).copy(alpha = 0.78f),
        path = paths.cloud,
    )
    drawStylizedCloud(
        center = Offset(c1X, h * 0.34f + midDy * 0.6f),
        scale = minDim * 0.0031f,
        topColor = Color.White.copy(alpha = 0.92f),
        bellyColor = Color(0xFFFFD8B8).copy(alpha = 0.85f),
        path = paths.cloud,
    )
    drawStylizedCloud(
        center = Offset(c3X, h * 0.14f + farDy),
        scale = minDim * 0.0017f,
        topColor = Color.White.copy(alpha = 0.68f),
        bellyColor = Color(0xFFE7C2E0).copy(alpha = 0.65f),
        path = paths.cloud,
    )

    // 3 Animated flapping morning birds soaring across the pastel sky
    val birdColor = Color(0xFF47376E).copy(alpha = 0.68f)
    for (b in 0..2) {
        val bx = wrapX(w * (0.20f + b * 0.13f) + t * w * (1.25f + b * 0.08f), w, 40.dp.toPx()) + midDx
        val by = h * (0.26f + b * 0.045f) + sin(t * TwoPi * 4f + b * 1.4f) * 6.dp.toPx() + farDy
        val flap = sin(t * TwoPi * 12f + b * 1.9f)
        drawFlappingBird(
            center = Offset(bx, by),
            span = (13f - b * 2.2f).dp.toPx(),
            flap = flap,
            color = birdColor,
            paths = paths,
        )
    }

    // Layered storybook rolling hills
    drawRollingHill(
        path = paths.p1,
        baseY = h * (if (isLandscape) 0.72f else 0.67f) + farDy,
        amp = h * 0.055f,
        phase = 0.4f,
        dx = farDx,
        color = p.sceneryFar.copy(alpha = 0.68f),
    )
    drawRollingHill(
        path = paths.p2,
        baseY = h * (if (isLandscape) 0.79f else 0.75f) + midDy,
        amp = h * 0.062f,
        phase = 2.1f,
        dx = midDx,
        color = p.sceneryMid.copy(alpha = 0.82f),
    )

    // Soft atmospheric dawn mist glow along the valley floor (zero sharp bar edges)
    val mistX = w * 0.50f + sin(t * TwoPi) * w * 0.08f + midDx
    val mistY = h * (if (isLandscape) 0.79f else 0.76f) + midDy
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(mistX, mistY),
            radius = (w * 0.48f).coerceAtLeast(1f),
        ),
        topLeft = Offset(mistX - w * 0.48f, mistY - 22.dp.toPx()),
        size = Size(w * 0.96f, 44.dp.toPx()),
    )

    drawRollingHill(
        path = paths.p3,
        baseY = h * (if (isLandscape) 0.86f else 0.83f) + nearDy,
        amp = h * 0.048f,
        phase = 4.2f,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.92f),
    )
}

/**
 * LIGHT OGLE: Crisp Mediterranean anime midday — radiant sun with counter-rotating geometric
 * rays, fluffy sunlit cumulus clouds, whitewashed sunlit Anatolian dome & gently swaying cypresses.
 */
private fun DrawScope.drawLightOgleAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.78f else 0.72f) + farDx,
        y = h * (if (isLandscape) 0.28f else 0.21f) + farDy,
    )

    // Radiant midday solar aura
    val auraR = minDim * (0.48f + pulse * 0.05f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.85f),
                p.celestialHalo.copy(alpha = 0.40f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = auraR.coerceAtLeast(1f),
        ),
        radius = auraR,
        center = sunCenter,
    )

    // Outer slow clockwise rays
    rotate(degrees = t * 360f, pivot = sunCenter) {
        val r0 = minDim * 0.125f
        val r1 = minDim * 0.22f
        for (i in 0 until 8) {
            val rad = (i * 45.0) * (PI / 180.0)
            drawLine(
                color = p.celestialHalo.copy(alpha = 0.82f),
                start = Offset(sunCenter.x + (cos(rad) * r0).toFloat(), sunCenter.y + (sin(rad) * r0).toFloat()),
                end = Offset(sunCenter.x + (cos(rad) * r1).toFloat(), sunCenter.y + (sin(rad) * r1).toFloat()),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }

    // Inner counter-rotating subtle rays
    rotate(degrees = -t * 180f + 22.5f, pivot = sunCenter) {
        val r0 = minDim * 0.115f
        val r1 = minDim * 0.175f
        for (i in 0 until 8) {
            val rad = (i * 45.0) * (PI / 180.0)
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(sunCenter.x + (cos(rad) * r0).toFloat(), sunCenter.y + (sin(rad) * r0).toFloat()),
                end = Offset(sunCenter.x + (cos(rad) * r1).toFloat(), sunCenter.y + (sin(rad) * r1).toFloat()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }

    // Warm crisp sun sphere
    drawCircle(color = p.celestialHalo, radius = minDim * 0.105f, center = sunCenter)
    drawCircle(color = p.celestialCore, radius = minDim * 0.086f, center = sunCenter)

    // Fluffy sunlit cumulus clouds drifting across the azure sky
    val c1 = wrapX(w * 0.22f + t * w * 1.15f, w, w * 0.30f) + midDx * 0.7f
    val c2 = wrapX(w * 0.80f + t * w * 0.78f, w, w * 0.26f) + farDx * 0.7f
    val c3 = wrapX(w * 0.45f + t * w * 0.55f, w, w * 0.20f) + farDx * 0.5f
    drawStylizedCloud(
        center = Offset(c3, h * 0.17f + farDy),
        scale = minDim * 0.0020f,
        topColor = Color.White.copy(alpha = 0.78f),
        bellyColor = Color(0xFFBDE6FF).copy(alpha = 0.72f),
        path = paths.cloud,
    )
    drawStylizedCloud(
        center = Offset(c2, h * 0.37f + farDy),
        scale = minDim * 0.0027f,
        topColor = Color.White.copy(alpha = 0.90f),
        bellyColor = Color(0xFFC5EAFF).copy(alpha = 0.82f),
        path = paths.cloud,
    )
    drawStylizedCloud(
        center = Offset(c1, h * 0.48f + midDy * 0.7f),
        scale = minDim * 0.0033f,
        topColor = Color.White.copy(alpha = 0.95f),
        bellyColor = Color(0xFFD0EEFF).copy(alpha = 0.88f),
        path = paths.cloud,
    )

    // Sunlit sparkling air motes
    for (i in 0 until 6) {
        val sx = w * (0.14f + i * 0.14f) + farDx
        val sy = h * (0.28f + (i % 3) * 0.11f) + sin(t * TwoPi * 2f + i * 1.1f) * 4.dp.toPx()
        val alpha = 0.35f + 0.55f * ((sin(t * TwoPi * 4f + i * 1.7f) + 1f) * 0.5f)
        drawFourPointStar(
            center = Offset(sx, sy),
            outerRadius = (4.2f + (i % 2) * 1.8f).dp.toPx(),
            innerRadius = 1.1.dp.toPx(),
            color = Color.White.copy(alpha = alpha),
            path = paths.star,
        )
    }

    // Soft coastal hills + sunlit Anatolian whitewashed dome & gently swaying cypress trees
    drawRollingHill(
        path = paths.p1,
        baseY = h * (if (isLandscape) 0.75f else 0.71f) + midDy,
        amp = h * 0.048f,
        phase = 1.2f,
        dx = midDx,
        color = p.sceneryFar.copy(alpha = 0.75f),
    )

    // Stylized sunlit dome pavilion on right hill
    val domeX = w * (if (isLandscape) 0.78f else 0.74f) + nearDx * 0.85f
    val domeBaseY = h * (if (isLandscape) 0.80f else 0.76f) + nearDy * 0.85f
    val domeR = minDim * 0.10f
    // Main whitewashed dome
    drawArc(
        color = Color(0xFFFFFFFF).copy(alpha = 0.92f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(domeX - domeR, domeBaseY - domeR),
        size = Size(domeR * 2f, domeR * 2f),
    )
    // Sunlit side wall with subtle shading & charming miniature arched doorway
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFF6FBFF), Color(0xFFD8EEFC)),
            startX = domeX - domeR * 0.88f,
            endX = domeX + domeR * 0.88f,
        ),
        topLeft = Offset(domeX - domeR * 0.88f, domeBaseY),
        size = Size(domeR * 1.76f, h * 0.26f),
    )
    val doorW = domeR * 0.38f
    val doorH = domeR * 0.56f
    drawRoundRect(
        color = p.accent.copy(alpha = 0.32f),
        topLeft = Offset(domeX - doorW * 0.5f, domeBaseY + domeR * 0.26f),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(doorW * 0.5f),
    )
    // Finial alem on top of dome
    drawLine(
        color = p.accent.copy(alpha = 0.75f),
        start = Offset(domeX, domeBaseY - domeR),
        end = Offset(domeX, domeBaseY - domeR - 10.dp.toPx()),
        strokeWidth = 1.8.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = p.celestialHalo, radius = 2.6.dp.toPx(), center = Offset(domeX, domeBaseY - domeR - 11.dp.toPx()))

    // Gently swaying stylized Mediterranean cypress silhouettes beside the dome
    val sway = sin(t * TwoPi * 3f) * 3.5.dp.toPx()
    drawSwayingCypress(
        base = Offset(domeX - domeR * 1.25f, domeBaseY + 18.dp.toPx()),
        height = minDim * 0.19f,
        width = minDim * 0.042f,
        swayPx = sway,
        color = Color(0xFF2B7A8C).copy(alpha = 0.72f),
        path = paths.p2,
    )
    drawSwayingCypress(
        base = Offset(domeX + domeR * 1.22f, domeBaseY + 22.dp.toPx()),
        height = minDim * 0.15f,
        width = minDim * 0.036f,
        swayPx = sway * 0.82f,
        color = Color(0xFF348D9E).copy(alpha = 0.65f),
        path = paths.p2,
    )

    drawRollingHill(
        path = paths.p3,
        baseY = h * (if (isLandscape) 0.85f else 0.82f) + nearDy,
        amp = h * 0.045f,
        phase = 3.6f,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.94f),
    )
}

/**
 * LIGHT IKINDI: Golden-hour animated storybook scene — warm mango-apricot sun, breathing
 * diagonal sunlit shafts, warm drifting clouds, floating golden breeze leaves/motes, and
 * sunlit terracotta arches.
 */
private fun DrawScope.drawLightIkindiAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.82f else 0.78f) + farDx,
        y = h * (if (isLandscape) 0.27f else 0.22f) + farDy,
    )

    // Warm golden halo
    val haloR = minDim * (0.56f + pulse * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.84f),
                p.celestialHalo.copy(alpha = 0.44f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = haloR.coerceAtLeast(1f),
        ),
        radius = haloR,
        center = sunCenter,
    )
    drawCircle(color = p.celestialCore, radius = minDim * 0.10f, center = sunCenter)

    // Animated diagonal golden-hour shafts
    val beamOffsets = floatArrayOf(0.58f, 0.76f, 0.94f)
    beamOffsets.forEachIndexed { idx, frac ->
        val shift = sin(t * TwoPi + idx * 1.4f) * w * 0.018f
        val topX = w * frac + midDx * 0.6f + shift
        val topW = w * 0.13f
        val botX = topX - w * 0.50f
        paths.p1.reset()
        paths.p1.moveTo(topX, -h * 0.05f)
        paths.p1.lineTo(topX + topW, -h * 0.05f)
        paths.p1.lineTo(botX + topW * 1.7f, h * 0.92f)
        paths.p1.lineTo(botX, h * 0.92f)
        paths.p1.close()
        val beamAlpha = (0.17f + pulse * 0.06f) * (1f - idx * 0.14f)
        drawPath(
            path = paths.p1,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = beamAlpha), Color.Transparent),
                start = Offset(topX, 0f),
                end = Offset(botX, h * 0.90f),
            ),
        )
    }

    // Warm sunlit clouds drifting lazily
    val c1 = wrapX(w * 0.24f + t * w * 0.85f, w, w * 0.28f) + farDx
    val c2 = wrapX(w * 0.72f + t * w * 0.60f, w, w * 0.22f) + farDx * 0.6f
    drawStylizedCloud(
        center = Offset(c1, h * 0.30f + farDy),
        scale = minDim * 0.0028f,
        topColor = Color(0xFFFFF8E6).copy(alpha = 0.88f),
        bellyColor = Color(0xFFF6B97A).copy(alpha = 0.72f),
        path = paths.cloud,
    )
    drawStylizedCloud(
        center = Offset(c2, h * 0.16f + farDy),
        scale = minDim * 0.0019f,
        topColor = Color(0xFFFFF6DF).copy(alpha = 0.74f),
        bellyColor = Color(0xFFF2AA6B).copy(alpha = 0.62f),
        path = paths.cloud,
    )

    // Drifting golden sunlit motes & tiny breeze leaves gliding diagonally
    for (i in 0 until 9) {
        val phase = (t * 2f + i * 0.13f) % 1f
        val mx = w * (1.05f - phase * 1.15f) + midDx
        val my = h * (0.20f + (i % 5) * 0.11f + phase * 0.24f) + sin(phase * TwoPi * 2f + i) * 9.dp.toPx()
        val fade = sin(phase * PI.toFloat()).coerceIn(0f, 1f)
        drawCircle(
            color = Color(0xFFFFFCEB).copy(alpha = fade * 0.78f),
            radius = (2.2f + (i % 3) * 1.1f).dp.toPx(),
            center = Offset(mx, my),
        )
    }

    // Warm ochre rolling hills
    drawRollingHill(
        path = paths.p2,
        baseY = h * (if (isLandscape) 0.74f else 0.70f) + midDy,
        amp = h * 0.055f,
        phase = 0.8f,
        dx = midDx,
        color = p.sceneryFar.copy(alpha = 0.78f),
    )

    // Stylized sunlit Ottoman arch colonnade silhouette
    drawArchedColonnade(
        path = paths.p3,
        archCount = if (isLandscape) 5 else 4,
        springY = h * (if (isLandscape) 0.84f else 0.81f) + nearDy,
        archHeight = h * 0.072f,
        dx = nearDx,
        fillColor = p.sceneryMid.copy(alpha = 0.84f),
        rimColor = Color(0xFFFFF3D4).copy(alpha = 0.55f),
    )
}

/**
 * LIGHT AKSAM: Vibrant coral-magenta & tangerine sunset over calm pastel ocean, large setting
 * sun with animated golden water ripples, coral-rimmed clouds, dusk birds, and emerging hilal.
 */
private fun DrawScope.drawLightAksamAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val horizonY = h * (if (isLandscape) 0.67f else 0.64f) + midDy * 0.6f
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.72f else 0.52f) + farDx,
        y = horizonY - minDim * 0.03f + sin(t * TwoPi) * 3.dp.toPx(),
    )

    // Molten sunset sky bloom
    val bloomR = minDim * (0.64f + pulse * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.72f),
                p.celestialHalo.copy(alpha = 0.42f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = bloomR.coerceAtLeast(1f),
        ),
        radius = bloomR,
        center = sunCenter,
    )

    // Large glowing setting sun
    val sunR = minDim * 0.145f
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(p.celestialCore, p.celestialHalo),
            startY = sunCenter.y - sunR,
            endY = sunCenter.y + sunR,
        ),
        radius = sunR,
        center = sunCenter,
    )

    // Delicate emerging ivory crescent + dusk sparkle in upper-left rose sky
    val hilalCenter = Offset(w * 0.21f + farDx, h * 0.22f + farDy)
    drawCrescentShape(
        center = hilalCenter,
        radius = 14.dp.toPx(),
        cutOffsetX = 0.44f,
        cutOffsetY = -0.22f,
        cutScale = 0.86f,
        color = WarmIvory.copy(alpha = 0.92f),
        paths = paths,
    )
    val starPulse = 0.55f + 0.45f * ((sin(t * TwoPi * 4f) + 1f) * 0.5f)
    drawFourPointStar(
        center = Offset(hilalCenter.x + 22.dp.toPx(), hilalCenter.y + 4.dp.toPx()),
        outerRadius = 4.6.dp.toPx(),
        innerRadius = 1.2.dp.toPx(),
        color = WarmIvory.copy(alpha = starPulse),
        path = paths.star,
    )

    // Coral-rimmed sunset clouds drifting peacefully
    val c1 = wrapX(w * 0.75f + t * w * 0.75f, w, w * 0.28f) + farDx
    val c2 = wrapX(w * 0.30f + t * w * 0.52f, w, w * 0.24f) + farDx * 0.6f
    drawStylizedCloud(
        center = Offset(c1, h * 0.29f + farDy),
        scale = minDim * 0.0026f,
        topColor = Color(0xFFFFDFC2).copy(alpha = 0.62f),
        bellyColor = Color(0xFF9C3A64).copy(alpha = 0.54f),
        path = paths.cloud,
    )
    drawStylizedCloud(
        center = Offset(c2, h * 0.43f + midDy * 0.5f),
        scale = minDim * 0.0021f,
        topColor = Color(0xFFFFD1A8).copy(alpha = 0.55f),
        bellyColor = Color(0xFF8C3159).copy(alpha = 0.48f),
        path = paths.cloud,
    )

    // Flapping dusk birds flying gently across the glowing horizon
    for (b in 0..1) {
        val bx = wrapX(w * (0.64f - b * 0.14f) - t * w * 1.05f, w, 34.dp.toPx()) + midDx
        val by = h * (0.40f + b * 0.055f) + sin(t * TwoPi * 3f + b * 2f) * 5.dp.toPx()
        val flap = sin(t * TwoPi * 10f + b * 1.6f)
        drawFlappingBird(
            center = Offset(bx, by),
            span = (12f - b * 2f).dp.toPx(),
            flap = flap,
            color = p.sceneryNear.copy(alpha = 0.78f),
            paths = paths,
        )
    }

    // Calm pastel twilight ocean plane
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.sceneryFar, p.sceneryMid, p.sceneryNear),
            startY = horizonY,
            endY = h,
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )

    // Distant flank headlands framing the bay
    drawCoastalHeadlands(
        path = paths.p1,
        horizonY = horizonY,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.88f),
    )

    // Animated golden water reflection pills dancing below the sun
    for (i in 0 until 6) {
        val ry = horizonY + (8.dp + (i * 9.5f).dp).toPx()
        if (ry < h * 0.94f) {
            val wave = sin(t * TwoPi * 4f + i * 1.15f) * 8.dp.toPx()
            val halfW = (sunR * (1.24f - i * 0.16f)).coerceAtLeast(10.dp.toPx())
            val alpha = (0.72f - i * 0.095f).coerceAtLeast(0.14f)
            drawLine(
                color = p.celestialHalo.copy(alpha = alpha),
                start = Offset(sunCenter.x - halfW + wave, ry),
                end = Offset(sunCenter.x + halfW + wave, ry),
                strokeWidth = (3.6f - i * 0.35f).dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * LIGHT YATSI: Dreamy pastel storybook night — gently rocking glowing crescent moon, staggered
 * twinkling cartoon sparkles, graceful periodic shooting star, and sleeping indigo hills with
 * tiny warm glowing village/mosque windows.
 */
private fun DrawScope.drawLightYatsiAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val moonCenter = Offset(
        x = w * (if (isLandscape) 0.78f else 0.73f) + farDx,
        y = h * (if (isLandscape) 0.27f else 0.23f) + farDy + sin(t * TwoPi * 2f) * 3.dp.toPx(),
    )

    // Soft dreamy moonlight halo
    val haloR = minDim * (0.40f + pulse * 0.04f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.42f),
                p.celestialHalo.copy(alpha = 0.18f),
                Color.Transparent,
            ),
            center = moonCenter,
            radius = haloR.coerceAtLeast(1f),
        ),
        radius = haloR,
        center = moonCenter,
    )

    // Gently rocking stylized crescent moon
    rotate(degrees = sin(t * TwoPi * 2f) * 6f, pivot = moonCenter) {
        drawCrescentShape(
            center = moonCenter,
            radius = minDim * 0.115f,
            cutOffsetX = 0.42f,
            cutOffsetY = -0.22f,
            cutScale = 0.84f,
            color = p.celestialCore,
            paths = paths,
        )
    }

    // Periodic animated shooting star streaking across upper sky
    drawShootingStar(t = t, startX = w * 0.12f, startY = h * 0.18f, travelX = w * 0.46f, travelY = h * 0.18f, color = WarmIvory)

    // Twinkling cartoon sparkle stars
    val starCoords = arrayOf(
        floatArrayOf(0.16f, 0.18f, 5.2f, 0.2f),
        floatArrayOf(0.32f, 0.13f, 3.8f, 1.3f),
        floatArrayOf(0.47f, 0.24f, 6.0f, 2.5f),
        floatArrayOf(0.24f, 0.36f, 4.4f, 3.7f),
        floatArrayOf(0.86f, 0.42f, 4.8f, 4.4f),
        floatArrayOf(0.58f, 0.38f, 3.6f, 5.1f),
        floatArrayOf(0.14f, 0.50f, 4.0f, 0.9f),
    )
    starCoords.forEach { s ->
        val twinkle = 0.35f + 0.65f * ((sin(t * TwoPi * 5f + s[3]) + 1f) * 0.5f)
        drawFourPointStar(
            center = Offset(w * s[0] + farDx, h * s[1] + farDy),
            outerRadius = s[2].dp.toPx() * (0.82f + 0.28f * twinkle),
            innerRadius = 1.1.dp.toPx(),
            color = WarmIvory.copy(alpha = twinkle * 0.92f),
            path = paths.star,
        )
    }

    // Soft dreamy twilight clouds
    val c1 = wrapX(w * 0.34f + t * w * 0.55f, w, w * 0.26f) + farDx
    drawStylizedCloud(
        center = Offset(c1, h * 0.48f + midDy * 0.5f),
        scale = minDim * 0.0025f,
        topColor = Color(0xFF9FB2F0).copy(alpha = 0.34f),
        bellyColor = Color(0xFF3A4E94).copy(alpha = 0.32f),
        path = paths.cloud,
    )

    // Sleeping pastel indigo hills
    drawRollingHill(
        path = paths.p1,
        baseY = h * (if (isLandscape) 0.74f else 0.70f) + midDy,
        amp = h * 0.052f,
        phase = 1.6f,
        dx = midDx,
        color = p.sceneryFar.copy(alpha = 0.85f),
    )
    drawRollingHill(
        path = paths.p2,
        baseY = h * (if (isLandscape) 0.82f else 0.78f) + nearDy,
        amp = h * 0.044f,
        phase = 3.9f,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.94f),
    )

    // Charming distant village silhouette & warm twinkling windows along the sleeping ridge
    val ridgeY = h * (if (isLandscape) 0.82f else 0.78f) + nearDy
    val domeCx = w * 0.62f + nearDx
    val domeR = 14.dp.toPx()
    drawArc(
        color = p.sceneryNear,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(domeCx - domeR, ridgeY - domeR * 0.95f),
        size = Size(domeR * 2f, domeR * 2f),
    )
    drawRect(
        color = p.sceneryNear,
        topLeft = Offset(domeCx - domeR * 0.9f, ridgeY - 1.dp.toPx()),
        size = Size(domeR * 1.8f, 18.dp.toPx()),
    )
    // Slender miniature minaret silhouette
    drawRoundRect(
        color = p.sceneryNear,
        topLeft = Offset(domeCx + domeR * 1.15f, ridgeY - domeR * 1.65f),
        size = Size(4.2.dp.toPx(), domeR * 2.2f),
        cornerRadius = CornerRadius(2.dp.toPx()),
    )
    val windows = arrayOf(
        floatArrayOf(0.20f, 3f),
        floatArrayOf(0.23f, 5f),
        floatArrayOf(0.595f, 3f),
        floatArrayOf(0.62f, 2f),
        floatArrayOf(0.645f, 3f),
        floatArrayOf(0.81f, 4f),
    )
    windows.forEachIndexed { idx, wCfg ->
        val glow = 0.55f + 0.45f * ((sin(t * TwoPi * 3f + idx * 1.4f) + 1f) * 0.5f)
        val pos = Offset(w * wCfg[0] + nearDx, ridgeY + wCfg[1].dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(LanternGold.copy(alpha = glow * 0.45f), Color.Transparent),
                center = pos,
                radius = 7.dp.toPx(),
            ),
            radius = 7.dp.toPx(),
            center = pos,
        )
        drawRoundRect(
            color = LanternGold.copy(alpha = glow * 0.95f),
            topLeft = Offset(pos.x - 1.6.dp.toPx(), pos.y - 2.4.dp.toPx()),
            size = Size(3.2.dp.toPx(), 4.8.dp.toPx()),
            cornerRadius = CornerRadius(1.4.dp.toPx()),
        )
    }
}

/**
 * LIGHT VITIR: Enchanted wisteria-lavender sanctuary with 3 gently pendulum-swaying glowing
 * pastel lanterns, rising golden fireflies, dreamy clouds, and serene crescent.
 */
private fun DrawScope.drawLightVitirAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    // Serene crescent nestled at upper-left
    val crescentC = Offset(w * 0.22f + farDx, h * 0.22f + farDy)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(p.celestialHalo.copy(alpha = 0.36f), Color.Transparent),
            center = crescentC,
            radius = 36.dp.toPx(),
        ),
        radius = 36.dp.toPx(),
        center = crescentC,
    )
    drawCrescentShape(
        center = crescentC,
        radius = 15.dp.toPx(),
        cutOffsetX = 0.42f,
        cutOffsetY = -0.20f,
        cutScale = 0.85f,
        color = p.celestialCore,
        paths = paths,
    )

    // Soft lavender clouds drifting gently
    val c1 = wrapX(w * 0.45f + t * w * 0.48f, w, w * 0.28f) + farDx
    drawStylizedCloud(
        center = Offset(c1, h * 0.56f + farDy),
        scale = minDim * 0.0026f,
        topColor = Color(0xFFEBD7FF).copy(alpha = 0.32f),
        bellyColor = Color(0xFF5D4394).copy(alpha = 0.26f),
        path = paths.cloud,
    )

    // 3 Gently pendulum-swaying glowing golden sanctuary lanterns
    val lanterns = arrayOf(
        floatArrayOf(0.56f, 0.24f, 0.82f, 0.0f),
        floatArrayOf(0.75f, 0.35f, 1.08f, 1.7f),
        floatArrayOf(0.89f, 0.20f, 0.72f, 3.1f),
    )
    lanterns.forEach { cfg ->
        val anchorX = w * cfg[0] + nearDx * (0.65f + cfg[2] * 0.25f)
        val cordLen = h * cfg[1] + nearDy * 0.4f
        val swingDeg = sin(t * TwoPi * 2f + cfg[3]) * (4.2f / cfg[2])
        drawSwayingLantern(
            anchor = Offset(anchorX, -8.dp.toPx()),
            cordLength = cordLen,
            scale = cfg[2] * (if (isLandscape) 0.84f else 1.0f),
            swingDeg = swingDeg,
            flicker = (sin(t * TwoPi * 6f + cfg[3]) + 1f) * 0.5f,
            isDark = false,
            paths = paths,
        )
    }

    // Rising golden fireflies / lantern embers
    drawRisingEmbers(t = t, count = 11, dx = midDx, color = LanternGold, alphaScale = 0.80f)

    // Quiet lavender sanctuary hills at bottom
    drawRollingHill(
        path = paths.p3,
        baseY = h * (if (isLandscape) 0.82f else 0.79f) + nearDy,
        amp = h * 0.045f,
        phase = 2.6f,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.88f),
    )
}

// ============================================================================================
// DARK MODE — CINEMATIC LUMINOUS NOCTURNAL ANIMATIONS
// ============================================================================================

/**
 * DARK SABAH: Cosmic twilight navy with undulating rose-amber dawn aurora wave, luminous rising
 * dawn crest, pulsing Venus (Zühre) crosshair star, and dark mountains with crisp coral rim-light.
 */
private fun DrawScope.drawDarkSabahAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f

    // Undulating nocturnal dawn aurora ribbon across upper-mid sky
    drawAuroraRibbon(
        path = paths.p1,
        centerY = h * 0.42f + farDy,
        thickness = h * 0.16f,
        t = t,
        dx = farDx,
        colorA = Color(0xFFFF7A90).copy(alpha = 0.16f + pulse * 0.06f),
        colorB = Color(0xFF7B61FF).copy(alpha = 0.14f),
    )

    // Glowing Fecr-i Sadık dawn pulse behind the horizon
    val dawnCenter = Offset(w * 0.50f + farDx, h * (if (isLandscape) 0.78f else 0.75f) + farDy)
    val dawnR = minDim * (0.72f + pulse * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.42f),
                p.celestialHalo.copy(alpha = 0.24f),
                Color.Transparent,
            ),
            center = dawnCenter,
            radius = dawnR.coerceAtLeast(1f),
        ),
        radius = dawnR,
        center = dawnCenter,
    )

    // Expanding breathing concentric dawn light waves
    for (i in 0..2) {
        val wavePhase = (t * 2f + i / 3f) % 1f
        val r = minDim * (0.18f + wavePhase * 0.46f)
        val alpha = (1f - wavePhase) * 0.24f
        drawCircle(
            color = p.subtleGlow.copy(alpha = alpha),
            radius = r,
            center = dawnCenter,
            style = Stroke(width = 1.4.dp.toPx()),
        )
    }

    // Fading twilight stars
    for (i in 0 until 10) {
        val sx = w * (0.10f + ((i * 37) % 82) / 100f) + farDx * 0.7f
        val sy = h * (0.10f + ((i * 23) % 38) / 100f) + farDy * 0.7f
        val twinkle = 0.22f + 0.68f * ((sin(t * TwoPi * 5f + i * 1.3f) + 1f) * 0.5f)
        drawCircle(
            color = WarmIvory.copy(alpha = twinkle * 0.72f),
            radius = (1.1f + (i % 3) * 0.55f).dp.toPx(),
            center = Offset(sx, sy),
        )
    }

    // Radiant Venus (Zühre) morning star with slow rotating sparkle cross
    val zuhre = Offset(w * (if (isLandscape) 0.82f else 0.78f) + farDx, h * 0.20f + farDy)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WarmIvory.copy(alpha = 0.58f), p.celestialHalo.copy(alpha = 0.20f), Color.Transparent),
            center = zuhre,
            radius = 24.dp.toPx() * (0.92f + pulse * 0.16f),
        ),
        radius = 24.dp.toPx() * (0.92f + pulse * 0.16f),
        center = zuhre,
    )
    rotate(degrees = t * 90f, pivot = zuhre) {
        drawFourPointStar(
            center = zuhre,
            outerRadius = 8.dp.toPx() * (0.92f + pulse * 0.14f),
            innerRadius = 1.8.dp.toPx(),
            color = WarmIvory,
            path = paths.star,
        )
    }

    // Dark Anatolian mountain ridges with glowing coral-rose dawn rim highlight
    drawRollingHill(
        path = paths.p2,
        baseY = h * (if (isLandscape) 0.75f else 0.72f) + midDy,
        amp = h * 0.058f,
        phase = 0.7f,
        dx = midDx,
        color = p.sceneryFar.copy(alpha = 0.86f),
        rimColor = p.celestialHalo.copy(alpha = 0.34f),
    )
    drawRollingHill(
        path = paths.p3,
        baseY = h * (if (isLandscape) 0.84f else 0.81f) + nearDy,
        amp = h * 0.048f,
        phase = 3.2f,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.94f),
        rimColor = p.subtleGlow.copy(alpha = 0.42f),
    )
}

/**
 * DARK OGLE: Deep luminous sapphire sky with glowing celestial solar orb, counter-rotating
 * precision orbital astrolabe rings with orbiting glowing nodes, and translucent cyan-rimmed clouds.
 */
private fun DrawScope.drawDarkOgleAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val center = Offset(
        x = w * (if (isLandscape) 0.72f else 0.50f) + midDx * 0.6f,
        y = h * (if (isLandscape) 0.48f else 0.38f) + midDy * 0.6f,
    )

    // Luminous cyan-ivory solar bloom
    val bloomR = minDim * (0.58f + pulse * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.36f),
                p.celestialHalo.copy(alpha = 0.22f),
                Color.Transparent,
            ),
            center = center,
            radius = bloomR.coerceAtLeast(1f),
        ),
        radius = bloomR,
        center = center,
    )

    // Outer rotating precision astrolabe ring + degree ticks
    val outerR = minDim * 0.36f
    val midR = outerR * 0.74f
    val innerR = outerR * 0.48f

    rotate(degrees = t * 180f, pivot = center) {
        drawCircle(
            color = p.celestialHalo.copy(alpha = 0.32f),
            radius = outerR,
            center = center,
            style = Stroke(width = 1.2.dp.toPx()),
        )
        for (i in 0 until 24) {
            val rad = (i * 15.0) * (PI / 180.0)
            val isMajor = i % 3 == 0
            val len = if (isMajor) 8.dp.toPx() else 3.5.dp.toPx()
            drawLine(
                color = p.subtleGlow.copy(alpha = if (isMajor) 0.55f else 0.24f),
                start = Offset(center.x + (cos(rad) * (outerR - len)).toFloat(), center.y + (sin(rad) * (outerR - len)).toFloat()),
                end = Offset(center.x + (cos(rad) * outerR).toFloat(), center.y + (sin(rad) * outerR).toFloat()),
                strokeWidth = (if (isMajor) 1.4.dp else 0.8.dp).toPx(),
                cap = StrokeCap.Round,
            )
        }
        // Orbiting glowing cyan-ivory pearl on outer ring
        val orbA = Offset(center.x + outerR, center.y)
        drawCircle(color = p.celestialHalo.copy(alpha = 0.42f), radius = 9.dp.toPx(), center = orbA)
        drawCircle(color = WarmIvory, radius = 3.6.dp.toPx(), center = orbA)
    }

    // Counter-rotating middle dashed ecliptic ring + orbiting node
    rotate(degrees = -t * 360f, pivot = center) {
        drawCircle(
            color = p.subtleGlow.copy(alpha = 0.36f),
            radius = midR,
            center = center,
            style = Stroke(
                width = 1.1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
            ),
        )
        val orbB = Offset(center.x, center.y - midR)
        drawCircle(color = p.accent.copy(alpha = 0.50f), radius = 7.dp.toPx(), center = orbB)
        drawCircle(color = p.celestialCore, radius = 2.8.dp.toPx(), center = orbB)
    }

    // Inner glowing solar core
    drawCircle(
        color = p.celestialHalo.copy(alpha = 0.28f),
        radius = innerR,
        center = center,
        style = Stroke(width = 1.dp.toPx()),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WarmIvory, p.celestialHalo.copy(alpha = 0.65f), Color.Transparent),
            center = center,
            radius = (minDim * 0.11f).coerceAtLeast(1f),
        ),
        radius = minDim * 0.11f,
        center = center,
    )

    // Translucent midnight glass clouds drifting calmly across lower sky
    val c1 = wrapX(w * 0.25f + t * w * 0.72f, w, w * 0.28f) + farDx
    drawStylizedCloud(
        center = Offset(c1, h * 0.68f + farDy),
        scale = minDim * 0.0026f,
        topColor = p.celestialHalo.copy(alpha = 0.16f),
        bellyColor = p.sceneryNear.copy(alpha = 0.48f),
        path = paths.cloud,
    )
}

/**
 * DARK IKINDI: Espresso-bronze twilight with glowing molten-amber sun, volumetric breathing
 * golden shafts, rising luminous firefly dust motes, and gilded Ottoman pointed-arch colonnade.
 */
private fun DrawScope.drawDarkIkindiAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val sunCenter = Offset(w * 0.80f + farDx, h * 0.22f + farDy)

    // Molten amber solar aura
    val haloR = minDim * (0.58f + pulse * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.48f),
                p.celestialHalo.copy(alpha = 0.26f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = haloR.coerceAtLeast(1f),
        ),
        radius = haloR,
        center = sunCenter,
    )
    drawCircle(color = p.celestialCore.copy(alpha = 0.86f), radius = minDim * 0.085f, center = sunCenter)

    // Volumetric slanting amber sunbeams
    val beams = floatArrayOf(0.62f, 0.80f, 0.98f)
    beams.forEachIndexed { idx, frac ->
        val shift = sin(t * TwoPi + idx * 1.5f) * w * 0.016f
        val topX = w * frac + midDx * 0.6f + shift
        val topW = w * 0.14f
        val botX = topX - w * 0.52f
        paths.p1.reset()
        paths.p1.moveTo(topX, -h * 0.05f)
        paths.p1.lineTo(topX + topW, -h * 0.05f)
        paths.p1.lineTo(botX + topW * 1.65f, h * 0.94f)
        paths.p1.lineTo(botX, h * 0.94f)
        paths.p1.close()
        drawPath(
            path = paths.p1,
            brush = Brush.linearGradient(
                colors = listOf(p.celestialHalo.copy(alpha = 0.16f + pulse * 0.05f), Color.Transparent),
                start = Offset(topX, 0f),
                end = Offset(botX, h * 0.92f),
            ),
        )
    }

    // Rising glowing golden dust motes
    drawRisingEmbers(t = t, count = 12, dx = midDx, color = p.subtleGlow, alphaScale = 0.78f)

    // Deep obsidian Ottoman arched colonnade with crisp burnished-gold rim outlines
    drawArchedColonnade(
        path = paths.p2,
        archCount = if (isLandscape) 6 else 4,
        springY = h * (if (isLandscape) 0.83f else 0.79f) + nearDy,
        archHeight = h * 0.082f,
        dx = nearDx,
        fillColor = p.sceneryNear.copy(alpha = 0.90f),
        rimColor = p.celestialHalo.copy(alpha = 0.58f),
    )
}

/**
 * DARK AKSAM: Deep obsidian-wine & crimson dusk with glowing molten setting sun, shimmering
 * neon-amber water reflection ripples, ember-rimmed island silhouettes, and luminous hilal.
 */
private fun DrawScope.drawDarkAksamAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val midDy = dy * h * 0.03f
    val nearDx = dx * w * 0.09f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f
    val horizonY = h * (if (isLandscape) 0.69f else 0.66f) + midDy * 0.6f
    val sunCenter = Offset(w * (if (isLandscape) 0.72f else 0.52f) + farDx, horizonY - minDim * 0.02f)

    // Glowing copper-coral sunset bloom
    val bloomR = minDim * (0.68f + pulse * 0.06f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                p.celestialCore.copy(alpha = 0.50f),
                p.celestialHalo.copy(alpha = 0.30f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = bloomR.coerceAtLeast(1f),
        ),
        radius = bloomR,
        center = sunCenter,
    )
    val sunR = minDim * 0.13f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(WarmIvory.copy(alpha = 0.90f), p.celestialHalo.copy(alpha = 0.78f), Color.Transparent),
            center = sunCenter,
            radius = sunR.coerceAtLeast(1f),
        ),
        radius = sunR,
        center = sunCenter,
    )

    // Luminous ivory hilal + twinkling evening star
    val hilalCenter = Offset(w * 0.21f + farDx, h * 0.21f + farDy)
    drawCrescentShape(
        center = hilalCenter,
        radius = 14.dp.toPx(),
        cutOffsetX = 0.44f,
        cutOffsetY = -0.22f,
        cutScale = 0.86f,
        color = WarmIvory.copy(alpha = 0.92f),
        paths = paths,
    )
    val starPulse = 0.45f + 0.55f * ((sin(t * TwoPi * 5f) + 1f) * 0.5f)
    drawFourPointStar(
        center = Offset(hilalCenter.x + 22.dp.toPx(), hilalCenter.y + 5.dp.toPx()),
        outerRadius = 4.6.dp.toPx(),
        innerRadius = 1.1.dp.toPx(),
        color = WarmIvory.copy(alpha = starPulse),
        path = paths.star,
    )

    // Midnight glassy sea plane
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.sceneryFar, p.sceneryNear),
            startY = horizonY,
            endY = h,
        ),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )

    // Ember-rimmed headlands
    drawCoastalHeadlands(
        path = paths.p1,
        horizonY = horizonY,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.94f),
    )
    // Glowing horizon rim line
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, p.celestialHalo.copy(alpha = 0.65f), Color.Transparent),
        ),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 1.3.dp.toPx(),
    )

    // Shimmering neon-amber water reflections
    for (i in 0 until 6) {
        val ry = horizonY + (8f + i * 9f).dp.toPx()
        if (ry < h * 0.94f) {
            val wave = sin(t * TwoPi * 4f + i * 1.2f) * 7.dp.toPx()
            val halfW = (sunR * (1.28f - i * 0.16f)).coerceAtLeast(10.dp.toPx())
            val alpha = (0.62f - i * 0.085f).coerceAtLeast(0.10f)
            drawLine(
                color = p.celestialHalo.copy(alpha = alpha),
                start = Offset(sunCenter.x - halfW + wave, ry),
                end = Offset(sunCenter.x + halfW + wave, ry),
                strokeWidth = (2.8f - i * 0.25f).dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * DARK YATSI: Pure obsidian midnight cosmos with undulating aurora-cobalt mist ribbon, slow-
 * rotating Seljuk 8-point filigree watermark, radiant crescent moon, bright shooting star,
 * rich multi-depth starfield, and sleeping skyline with tiny warm glowing windows.
 */
private fun DrawScope.drawDarkYatsiAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val nearDx = dx * w * 0.08f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f

    // Subtle undulating nocturnal aurora ribbon
    drawAuroraRibbon(
        path = paths.p1,
        centerY = h * 0.38f + farDy,
        thickness = h * 0.18f,
        t = t,
        dx = farDx,
        colorA = Color(0xFF42C2FF).copy(alpha = 0.12f + pulse * 0.05f),
        colorB = Color(0xFF6B7CFF).copy(alpha = 0.14f),
    )

    // Slow-rotating ultra-fine 8-pointed Seljuk star geometric watermark
    val filigreeC = Offset(w * 0.50f + farDx, h * 0.44f + farDy)
    val starR = minDim * 0.36f
    val filigreeColor = p.subtleGlow.copy(alpha = 0.11f + pulse * 0.03f)
    rotate(degrees = t * 45f, pivot = filigreeC) {
        drawCircle(color = filigreeColor, radius = starR, center = filigreeC, style = Stroke(0.9.dp.toPx()))
        drawRotatedSquare(filigreeC, starR * 0.94f, 0f, filigreeColor, 0.9.dp.toPx(), paths.p2)
        drawRotatedSquare(filigreeC, starR * 0.94f, 45f, filigreeColor, 0.9.dp.toPx(), paths.p2)
    }

    // Radiant crescent moon in upper-right dome
    val moonC = Offset(w * (if (isLandscape) 0.80f else 0.76f) + farDx, h * 0.21f + farDy)
    val moonHaloR = minDim * (0.34f + pulse * 0.04f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(p.celestialCore.copy(alpha = 0.38f), p.celestialHalo.copy(alpha = 0.18f), Color.Transparent),
            center = moonC,
            radius = moonHaloR.coerceAtLeast(1f),
        ),
        radius = moonHaloR,
        center = moonC,
    )
    rotate(degrees = sin(t * TwoPi * 2f) * 5f, pivot = moonC) {
        drawCrescentShape(
            center = moonC,
            radius = minDim * 0.095f,
            cutOffsetX = 0.44f,
            cutOffsetY = -0.22f,
            cutScale = 0.85f,
            color = p.celestialCore,
            paths = paths,
        )
    }

    // Bright shooting star streaking smoothly
    drawShootingStar(t = t, startX = w * 0.10f, startY = h * 0.16f, travelX = w * 0.50f, travelY = h * 0.22f, color = p.subtleGlow)

    // Curated organic multi-depth twinkling starfield (zero artificial grid alignment)
    val darkStars = arrayOf(
        floatArrayOf(0.14f, 0.14f, 5.2f, 0.2f, 1f),
        floatArrayOf(0.29f, 0.11f, 1.5f, 1.4f, 0f),
        floatArrayOf(0.42f, 0.20f, 1.9f, 2.7f, 0f),
        floatArrayOf(0.57f, 0.13f, 4.4f, 3.9f, 1f),
        floatArrayOf(0.11f, 0.31f, 1.6f, 4.8f, 0f),
        floatArrayOf(0.24f, 0.27f, 2.0f, 0.9f, 0f),
        floatArrayOf(0.37f, 0.37f, 1.4f, 2.1f, 0f),
        floatArrayOf(0.61f, 0.33f, 1.7f, 3.3f, 0f),
        floatArrayOf(0.88f, 0.36f, 5.0f, 5.2f, 1f),
        floatArrayOf(0.17f, 0.49f, 1.8f, 1.8f, 0f),
        floatArrayOf(0.49f, 0.48f, 1.3f, 4.1f, 0f),
        floatArrayOf(0.79f, 0.51f, 1.9f, 0.6f, 0f),
        floatArrayOf(0.28f, 0.60f, 4.2f, 2.9f, 1f),
        floatArrayOf(0.66f, 0.62f, 1.5f, 5.6f, 0f),
        floatArrayOf(0.89f, 0.64f, 1.6f, 3.5f, 0f),
        floatArrayOf(0.12f, 0.66f, 1.3f, 1.1f, 0f),
    )
    darkStars.forEachIndexed { idx, s ->
        val sx = w * s[0] + farDx * (0.65f + (idx % 3) * 0.18f)
        val sy = h * s[1] + farDy
        val twinkle = 0.24f + 0.76f * ((sin(t * TwoPi * 5f + s[3]) + 1f) * 0.5f)
        if (s[4] > 0.5f) {
            drawFourPointStar(
                center = Offset(sx, sy),
                outerRadius = s[2].dp.toPx() * (0.85f + 0.22f * twinkle),
                innerRadius = 1.1.dp.toPx(),
                color = WarmIvory.copy(alpha = twinkle * 0.92f),
                path = paths.star,
            )
        } else {
            drawCircle(
                color = WarmIvory.copy(alpha = twinkle * 0.84f),
                radius = s[2].dp.toPx(),
                center = Offset(sx, sy),
            )
        }
    }

    // Sleeping obsidian hills with subtle starry skyline & glowing warm windows
    val darkRidgeY = h * (if (isLandscape) 0.82f else 0.79f) + nearDy
    drawRollingHill(
        path = paths.p3,
        baseY = darkRidgeY,
        amp = h * 0.045f,
        phase = 2.4f,
        dx = nearDx,
        color = p.sceneryNear.copy(alpha = 0.96f),
        rimColor = p.accent.copy(alpha = 0.28f),
    )
    val windows = floatArrayOf(0.19f, 0.22f, 0.61f, 0.64f, 0.81f)
    windows.forEachIndexed { idx, wx ->
        val glow = 0.48f + 0.52f * ((sin(t * TwoPi * 3f + idx * 1.7f) + 1f) * 0.5f)
        val pos = Offset(w * wx + nearDx, darkRidgeY + (2 + (idx % 2) * 4).dp.toPx())
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(LanternGold.copy(alpha = glow * 0.45f), Color.Transparent),
                center = pos,
                radius = 7.dp.toPx(),
            ),
            radius = 7.dp.toPx(),
            center = pos,
        )
        drawCircle(color = LanternGold.copy(alpha = glow * 0.94f), radius = 1.8.dp.toPx(), center = pos)
    }
}

/**
 * DARK VITIR: Deep velvet obsidian-violet sanctuary with 3 gently swaying luminous Ottoman
 * kandil lanterns, flickering inner flames, warm amber volumetric glow pools, and rising embers.
 */
private fun DrawScope.drawDarkVitirAnimation(
    p: PrayerPalette,
    paths: ScenePaths,
    dx: Float,
    dy: Float,
    t: Float,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.03f
    val farDy = dy * h * 0.02f
    val midDx = dx * w * 0.06f
    val nearDx = dx * w * 0.09f
    val nearDy = dy * h * 0.04f

    val pulse = (sin(t * TwoPi * 2f) + 1f) * 0.5f

    // Warm sanctuary ambient light pool from below
    val poolC = Offset(w * 0.68f + midDx, h * 0.68f)
    val poolR = minDim * (0.64f + pulse * 0.08f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(LanternGold.copy(alpha = 0.24f), LanternAmber.copy(alpha = 0.12f), Color.Transparent),
            center = poolC,
            radius = poolR.coerceAtLeast(1f),
        ),
        radius = poolR,
        center = poolC,
    )

    // Quiet sanctuary stars
    for (i in 0 until 8) {
        val sx = w * (0.12f + ((i * 31) % 72) / 100f) + farDx
        val sy = h * (0.12f + ((i * 17) % 44) / 100f) + farDy
        val twinkle = 0.25f + 0.65f * ((sin(t * TwoPi * 5f + i * 1.4f) + 1f) * 0.5f)
        drawCircle(color = LanternGold.copy(alpha = twinkle * 0.68f), radius = 1.5.dp.toPx(), center = Offset(sx, sy))
    }

    // Intimate glowing crescent at upper-left
    val crescentC = Offset(w * 0.21f + farDx, h * 0.21f + farDy)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(LanternGold.copy(alpha = 0.28f), Color.Transparent),
            center = crescentC,
            radius = 30.dp.toPx(),
        ),
        radius = 30.dp.toPx(),
        center = crescentC,
    )
    drawCrescentShape(
        center = crescentC,
        radius = 13.dp.toPx(),
        cutOffsetX = 0.42f,
        cutOffsetY = -0.18f,
        cutScale = 0.85f,
        color = WarmIvory.copy(alpha = 0.92f),
        paths = paths,
    )

    // 3 Gently pendulum-swaying glowing Ottoman kandil lanterns
    val lanterns = arrayOf(
        floatArrayOf(0.55f, 0.25f, 0.82f, 0.2f),
        floatArrayOf(0.75f, 0.37f, 1.12f, 2.0f),
        floatArrayOf(0.89f, 0.21f, 0.72f, 3.6f),
    )
    lanterns.forEach { cfg ->
        val anchorX = w * cfg[0] + nearDx * (0.65f + cfg[2] * 0.25f)
        val cordLen = h * cfg[1] + nearDy * 0.4f
        val swingDeg = sin(t * TwoPi * 2f + cfg[3]) * (4.6f / cfg[2])
        drawSwayingLantern(
            anchor = Offset(anchorX, -8.dp.toPx()),
            cordLength = cordLen,
            scale = cfg[2] * (if (isLandscape) 0.84f else 1.0f),
            swingDeg = swingDeg,
            flicker = (sin(t * TwoPi * 7f + cfg[3]) + 1f) * 0.5f,
            isDark = true,
            paths = paths,
        )
    }

    // Rising golden lantern embers
    drawRisingEmbers(t = t, count = 13, dx = midDx, color = LanternGold, alphaScale = 0.86f)
}

// ============================================================================================
// SHARED ANIMATED VECTOR BUILDING BLOCKS (ZERO PER-FRAME PATH ALLOCATION)
// ============================================================================================

private fun wrapX(rawX: Float, width: Float, margin: Float): Float {
    val span = width + margin * 2f
    if (span <= 0f) return 0f
    val shifted = ((rawX + margin) % span + span) % span
    return shifted - margin
}

/**
 * Single-path seamless puffy anime cloud silhouette with soft vertical tint from top to belly
 * (zero internal overlapping circle seams!).
 */
private fun DrawScope.drawStylizedCloud(
    center: Offset,
    scale: Float,
    topColor: Color,
    bellyColor: Color,
    path: Path,
) {
    val u = scale.coerceAtLeast(0.4f) * 28f
    val left = center.x - u * 1.48f
    val right = center.x + u * 1.48f
    val bottom = center.y + u * 0.54f
    val top = center.y - u * 1.12f

    path.reset()
    path.moveTo(left + u * 0.44f, bottom)
    // Left rounded end cap
    path.cubicTo(
        left - u * 0.08f, bottom,
        left - u * 0.12f, center.y - u * 0.22f,
        left + u * 0.42f, center.y - u * 0.30f,
    )
    // Left-mid puff rising into center tall puff
    path.cubicTo(
        left + u * 0.36f, center.y - u * 0.82f,
        center.x - u * 0.62f, center.y - u * 0.88f,
        center.x - u * 0.44f, center.y - u * 0.62f,
    )
    // Main tall central puff
    path.cubicTo(
        center.x - u * 0.34f, top - u * 0.08f,
        center.x + u * 0.46f, top - u * 0.06f,
        center.x + u * 0.56f, center.y - u * 0.52f,
    )
    // Right puff sweeping into rounded right end cap
    path.cubicTo(
        center.x + u * 1.05f, center.y - u * 0.72f,
        right + u * 0.10f, center.y - u * 0.16f,
        right - u * 0.44f, bottom,
    )
    path.close()

    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to topColor,
                0.62f to topColor,
                1.0f to bellyColor,
            ),
            startY = top,
            endY = bottom,
        ),
    )
}

private fun DrawScope.drawFlappingBird(
    center: Offset,
    span: Float,
    flap: Float,
    color: Color,
    paths: ScenePaths,
) {
    val wingLift = flap * span * 0.36f
    paths.p1.reset()
    paths.p1.moveTo(center.x - span, center.y - wingLift)
    paths.p1.quadraticTo(center.x - span * 0.45f, center.y - span * 0.34f - wingLift * 0.4f, center.x, center.y)
    paths.p1.quadraticTo(center.x + span * 0.45f, center.y - span * 0.34f - wingLift * 0.4f, center.x + span, center.y - wingLift)
    drawPath(
        path = paths.p1,
        color = color,
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawRollingHill(
    path: Path,
    baseY: Float,
    amp: Float,
    phase: Float,
    dx: Float,
    color: Color,
    rimColor: Color? = null,
) {
    val w = size.width
    val h = size.height
    val leftX = -w * 0.18f + dx
    val rightX = w * 1.18f + dx
    val midX = w * 0.50f + dx
    val c1Y = baseY - amp * sin(phase)
    val c2Y = baseY + amp * cos(phase)
    val midY = baseY - amp * 0.35f * sin(phase + 1.2f)
    val c3Y = baseY - amp * 0.85f * cos(phase + 0.6f)
    val c4Y = baseY + amp * 0.70f * sin(phase + 0.9f)

    path.reset()
    path.moveTo(leftX, baseY)
    path.cubicTo(w * 0.12f + dx, c1Y, w * 0.30f + dx, c2Y, midX, midY)
    path.cubicTo(w * 0.72f + dx, c3Y, w * 0.92f + dx, c4Y, rightX, baseY - amp * 0.2f)

    if (rimColor != null) {
        drawPath(
            path = path,
            color = rimColor,
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
        )
    }

    path.lineTo(rightX, h * 1.15f)
    path.lineTo(leftX, h * 1.15f)
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawSwayingCypress(
    base: Offset,
    height: Float,
    width: Float,
    swayPx: Float,
    color: Color,
    path: Path,
) {
    val tipX = base.x + swayPx
    val tipY = base.y - height
    path.reset()
    path.moveTo(tipX, tipY)
    path.cubicTo(
        base.x + width * 1.05f + swayPx * 0.45f, base.y - height * 0.52f,
        base.x + width * 0.95f, base.y - height * 0.12f,
        base.x, base.y,
    )
    path.cubicTo(
        base.x - width * 0.95f, base.y - height * 0.12f,
        base.x - width * 1.05f + swayPx * 0.45f, base.y - height * 0.52f,
        tipX, tipY,
    )
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawArchedColonnade(
    path: Path,
    archCount: Int,
    springY: Float,
    archHeight: Float,
    dx: Float,
    fillColor: Color,
    rimColor: Color,
) {
    val w = size.width
    val h = size.height
    val totalSpan = w * 1.24f
    val archW = totalSpan / archCount
    val startX = -w * 0.12f + dx
    val apexY = springY - archHeight
    val pillarHalfW = archW * 0.12f

    path.reset()
    path.moveTo(startX, h * 1.15f)
    path.lineTo(startX, springY)
    for (i in 0 until archCount) {
        val left = startX + i * archW
        val right = left + archW
        val mid = (left + right) * 0.5f
        val innerL = left + pillarHalfW
        val innerR = right - pillarHalfW
        path.lineTo(innerL, springY)
        path.cubicTo(innerL, apexY + archHeight * 0.34f, mid - archW * 0.16f, apexY + archHeight * 0.08f, mid, apexY)
        path.cubicTo(mid + archW * 0.16f, apexY + archHeight * 0.08f, innerR, apexY + archHeight * 0.34f, innerR, springY)
        path.lineTo(right, springY)
    }
    path.lineTo(startX + totalSpan, h * 1.15f)
    path.close()
    drawPath(path = path, color = fillColor)
    drawPath(
        path = path,
        color = rimColor,
        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawCoastalHeadlands(
    path: Path,
    horizonY: Float,
    dx: Float,
    color: Color,
) {
    val w = size.width
    val h = size.height
    path.reset()
    path.moveTo(-w * 0.15f + dx, horizonY + 1f)
    path.cubicTo(w * 0.04f + dx, horizonY - h * 0.045f, w * 0.18f + dx, horizonY - h * 0.02f, w * 0.32f + dx, horizonY + 1f)
    path.close()
    drawPath(path = path, color = color)

    path.reset()
    path.moveTo(w * 0.72f + dx, horizonY + 1f)
    path.cubicTo(w * 0.84f + dx, horizonY - h * 0.032f, w * 0.98f + dx, horizonY - h * 0.052f, w * 1.16f + dx, horizonY + 1f)
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Feathered atmospheric aurora glow using a vertical multi-stop gradient (zero sharp edges).
 */
private fun DrawScope.drawAuroraRibbon(
    path: Path,
    centerY: Float,
    thickness: Float,
    t: Float,
    dx: Float,
    colorA: Color,
    colorB: Color,
) {
    val w = size.width
    val wave1 = sin(t * TwoPi * 2f) * thickness * 0.26f
    val wave2 = cos(t * TwoPi * 2f) * thickness * 0.22f
    val topY = centerY - thickness * 1.05f
    val botY = centerY + thickness * 1.05f
    path.reset()
    path.moveTo(-w * 0.12f + dx, topY + wave1)
    path.cubicTo(w * 0.28f + dx, topY - thickness * 0.35f + wave2, w * 0.68f + dx, topY + thickness * 0.35f + wave1, w * 1.12f + dx, topY - wave2)
    path.lineTo(w * 1.12f + dx, botY - wave2)
    path.cubicTo(w * 0.68f + dx, botY + thickness * 0.35f + wave1, w * 0.28f + dx, botY - thickness * 0.35f + wave2, -w * 0.12f + dx, botY + wave1)
    path.close()
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.Transparent,
                0.32f to colorA,
                0.64f to colorB,
                1.00f to Color.Transparent,
            ),
            startY = topY - thickness * 0.35f,
            endY = botY + thickness * 0.35f,
        ),
    )
}

private fun DrawScope.drawShootingStar(
    t: Float,
    startX: Float,
    startY: Float,
    travelX: Float,
    travelY: Float,
    color: Color,
) {
    // Active briefly once per cycle (t in 0.16..0.28) so it feels magical & never frantic
    val windowStart = 0.16f
    val windowSpan = 0.11f
    if (t < windowStart || t > windowStart + windowSpan) return
    val p = ((t - windowStart) / windowSpan).coerceIn(0f, 1f)
    val eased = 1f - (1f - p) * (1f - p)
    val headX = startX + travelX * eased
    val headY = startY + travelY * eased
    val tailFactor = (eased - 0.22f).coerceAtLeast(0f)
    val tailX = startX + travelX * tailFactor
    val tailY = startY + travelY * tailFactor
    val alpha = sin(p * PI.toFloat()).coerceIn(0f, 1f)

    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, color.copy(alpha = alpha * 0.90f)),
            start = Offset(tailX, tailY),
            end = Offset(headX, headY),
        ),
        start = Offset(tailX, tailY),
        end = Offset(headX, headY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = WarmIvory.copy(alpha = alpha), radius = 2.2.dp.toPx(), center = Offset(headX, headY))
}

private fun DrawScope.drawSwayingLantern(
    anchor: Offset,
    cordLength: Float,
    scale: Float,
    swingDeg: Float,
    flicker: Float,
    isDark: Boolean,
    paths: ScenePaths,
) {
    rotate(degrees = swingDeg, pivot = anchor) {
        val topY = anchor.y + cordLength
        val vesselW = 13.dp.toPx() * scale
        val vesselH = 30.dp.toPx() * scale
        val flameC = Offset(anchor.x, topY + vesselH * 0.56f)

        // Delicate suspension cord
        drawLine(
            color = LanternGold.copy(alpha = if (isDark) 0.42f else 0.50f),
            start = anchor,
            end = Offset(anchor.x, topY),
            strokeWidth = 1.dp.toPx(),
        )

        // Warm pulsing lantern halo
        val auraR = (42.dp.toPx() * scale * (0.92f + flicker * 0.16f)).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    LanternGold.copy(alpha = (if (isDark) 0.46f else 0.42f) + flicker * 0.12f),
                    LanternAmber.copy(alpha = if (isDark) 0.18f else 0.15f),
                    Color.Transparent,
                ),
                center = flameC,
                radius = auraR,
            ),
            radius = auraR,
            center = flameC,
        )

        // Ottoman kandil teardrop body
        paths.p1.reset()
        paths.p1.moveTo(anchor.x, topY)
        paths.p1.cubicTo(
            anchor.x + vesselW, topY + vesselH * 0.28f,
            anchor.x + vesselW * 0.86f, topY + vesselH * 0.78f,
            anchor.x, topY + vesselH,
        )
        paths.p1.cubicTo(
            anchor.x - vesselW * 0.86f, topY + vesselH * 0.78f,
            anchor.x - vesselW, topY + vesselH * 0.28f,
            anchor.x, topY,
        )
        paths.p1.close()

        drawPath(
            path = paths.p1,
            color = LanternGold.copy(alpha = if (isDark) 0.20f else 0.28f),
            style = Fill,
        )
        drawPath(
            path = paths.p1,
            color = LanternGold.copy(alpha = if (isDark) 0.72f else 0.78f),
            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Finial tassel tip
        drawLine(
            color = LanternGold.copy(alpha = 0.65f),
            start = Offset(anchor.x, topY + vesselH),
            end = Offset(anchor.x, topY + vesselH + 7.dp.toPx() * scale),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Flickering warm inner flame droplet
        val fH = 8.dp.toPx() * scale * (0.90f + flicker * 0.18f)
        val fW = 3.6.dp.toPx() * scale
        paths.p2.reset()
        paths.p2.moveTo(flameC.x, flameC.y - fH * 0.65f)
        paths.p2.cubicTo(flameC.x + fW, flameC.y, flameC.x + fW * 0.7f, flameC.y + fH * 0.55f, flameC.x, flameC.y + fH * 0.55f)
        paths.p2.cubicTo(flameC.x - fW * 0.7f, flameC.y + fH * 0.55f, flameC.x - fW, flameC.y, flameC.x, flameC.y - fH * 0.65f)
        paths.p2.close()
        drawPath(path = paths.p2, color = WarmIvory.copy(alpha = 0.94f))
    }
}

private fun DrawScope.drawRisingEmbers(
    t: Float,
    count: Int,
    dx: Float,
    color: Color,
    alphaScale: Float,
) {
    val w = size.width
    val h = size.height
    val xAnchors = floatArrayOf(0.14f, 0.27f, 0.38f, 0.52f, 0.64f, 0.77f, 0.86f, 0.21f, 0.46f, 0.69f, 0.82f, 0.33f, 0.58f)
    for (i in 0 until count) {
        val phase = (t * 2f + i / count.toFloat()) % 1f
        val baseX = w * xAnchors[i % xAnchors.size]
        val sway = sin(phase * TwoPi * 2f + i * 1.4f) * 10.dp.toPx()
        val ey = h * (0.88f - phase * 0.66f)
        val alpha = sin(phase * PI.toFloat()).coerceIn(0f, 1f) * alphaScale
        val r = (1.5f + (i % 3) * 0.8f).dp.toPx()
        val haloR = (r * 4.2f).coerceAtLeast(1f)
        val pos = Offset(baseX + sway + dx, ey)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = alpha * 0.52f), Color.Transparent),
                center = pos,
                radius = haloR,
            ),
            radius = haloR,
            center = pos,
        )
        drawCircle(color = WarmIvory.copy(alpha = alpha * 0.95f), radius = r, center = pos)
    }
}

private fun DrawScope.drawCrescentShape(
    center: Offset,
    radius: Float,
    cutOffsetX: Float,
    cutOffsetY: Float,
    cutScale: Float,
    color: Color,
    paths: ScenePaths,
) {
    if (radius <= 0f) return
    paths.crescentOuter.reset()
    paths.crescentOuter.addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))

    val cutR = radius * cutScale
    val cutCx = center.x + radius * cutOffsetX
    val cutCy = center.y + radius * cutOffsetY
    paths.crescentCut.reset()
    paths.crescentCut.addOval(Rect(cutCx - cutR, cutCy - cutR, cutCx + cutR, cutCy + cutR))

    paths.crescentResult.reset()
    paths.crescentResult.op(paths.crescentOuter, paths.crescentCut, PathOperation.Difference)
    drawPath(path = paths.crescentResult, color = color)
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
    path: Path,
) {
    path.reset()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val rad = (i * 45.0 - 90.0) * (PI / 180.0)
        val x = center.x + (cos(rad) * r).toFloat()
        val y = center.y + (sin(rad) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

private fun DrawScope.drawRotatedSquare(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    strokeWidth: Float,
    path: Path,
) {
    path.reset()
    for (i in 0 until 4) {
        val rad = (rotationDeg + i * 90.0) * (PI / 180.0)
        val x = center.x + (cos(rad) * radius).toFloat()
        val y = center.y + (sin(rad) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth, join = StrokeJoin.Miter))
}

/**
 * Miniature celestial emblem preserved for reuse across secondary surfaces.
 */
@Composable
fun PrayerEmblem(
    prayer: PrayerType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    onDarkCard: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = remember(prayer, isDark) { prayer.palette(isDark) }

    Canvas(modifier = modifier.size(size)) {
        val dim = min(this.size.width, this.size.height)
        if (dim <= 0f) return@Canvas
        val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val radius = dim * 0.48f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.accent.copy(alpha = if (onDarkCard) 0.34f else 0.20f),
                    palette.accent.copy(alpha = if (onDarkCard) 0.14f else 0.08f),
                ),
                center = center,
                radius = radius.coerceAtLeast(1f),
            ),
            radius = radius,
            center = center,
        )
        drawCircle(
            color = if (onDarkCard) WarmIvory else palette.accent,
            radius = dim * 0.16f,
            center = center,
        )
    }
}
