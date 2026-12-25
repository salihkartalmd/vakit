package com.salihkartal.vakit.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.PrayerPalette
import com.salihkartal.vakit.ui.theme.palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val WarmIvory = Color(0xFFFFFCF5)
private val LanternGold = Color(0xFFFFD88A)
private val LanternAmber = Color(0xFFE69745)

/**
 * Multi-layered, parallax-reactive Compose Canvas celestial artwork unique to each of the
 * 6 prayers (Sabah, Öğle, İkindi, Akşam, Yatsı, Vitir), with living atmospheric breathing
 * and adaptive portrait/landscape framing.
 */
@Composable
fun PrayerCelestialCanvas(
    prayer: PrayerType,
    normalizedDragX: Float,
    normalizedDragY: Float,
    isDark: Boolean,
    isLandscapeCard: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = prayer.palette(isDark)
    val dx = if (normalizedDragX.isFinite()) normalizedDragX.coerceIn(-1f, 1f) else 0f
    val dy = if (normalizedDragY.isFinite()) normalizedDragY.coerceIn(-1f, 1f) else 0f

    val infiniteTransition = rememberInfiniteTransition(label = "celestial_${prayer.name}")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "celestial_breath",
    )
    val shimmer by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "celestial_shimmer",
    )
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "celestial_drift",
    )

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        // 1. Rich three-stop atmospheric sky backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to palette.gradientStart,
                    0.52f to palette.gradientMid,
                    1.0f to palette.gradientEnd,
                ),
            ),
        )

        // 2. Prayer-specific multi-layered celestial & architectural composition
        when (prayer) {
            PrayerType.SABAH -> drawSabahScene(palette, dx, dy, breath, shimmer, isDark, isLandscapeCard)
            PrayerType.OGLE -> drawOgleScene(palette, dx, dy, breath, drift, isDark, isLandscapeCard)
            PrayerType.IKINDI -> drawIkindiScene(palette, dx, dy, breath, shimmer, drift, isDark, isLandscapeCard)
            PrayerType.AKSAM -> drawAksamScene(palette, dx, dy, breath, shimmer, isDark, isLandscapeCard)
            PrayerType.YATSI -> drawYatsiScene(palette, dx, dy, breath, shimmer, isDark, isLandscapeCard)
            PrayerType.VITIR -> drawVitirScene(palette, dx, dy, breath, shimmer, isDark, isLandscapeCard)
        }

        // 3. Subtle top & bottom framing vignette for effortless pill & cue contrast
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color.Black.copy(alpha = if (isDark) 0.16f else 0.12f),
                    0.22f to Color.Transparent,
                    0.76f to Color.Transparent,
                    1.0f to Color.Black.copy(alpha = if (isDark) 0.24f else 0.18f),
                ),
            ),
        )

        // 4. Tactile enamel diagonal light sheen reactive to horizontal drag tilt
        val sheenCenterX = size.width * (0.50f + dx * 0.38f)
        val sheenSpan = size.width * 0.56f
        val sheenAlpha = 0.075f + (abs(dx) * 0.065f)
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.35f to WarmIvory.copy(alpha = sheenAlpha * 0.45f),
                    0.50f to WarmIvory.copy(alpha = sheenAlpha),
                    0.65f to WarmIvory.copy(alpha = sheenAlpha * 0.45f),
                    1.0f to Color.Transparent,
                ),
                start = Offset(sheenCenterX - sheenSpan, 0f),
                end = Offset(sheenCenterX + sheenSpan * 0.72f, size.height),
            ),
        )
    }
}

/**
 * SABAH — Fecir & Tan:
 * Deep indigo twilight melting into rose-apricot dawn horizon, luminous rising dawn arcs,
 * subtle morning star (Zühre), and two-plane parallax Anatolian mountain ridge silhouettes.
 */
private fun DrawScope.drawSabahScene(
    palette: PrayerPalette,
    dx: Float,
    dy: Float,
    breath: Float,
    shimmer: Float,
    isDark: Boolean,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.032f
    val farDy = dy * h * 0.022f
    val midDx = dx * w * 0.056f
    val midDy = dy * h * 0.032f
    val nearDx = dx * w * 0.088f
    val nearDy = dy * h * 0.042f

    // Luminous rising dawn glow behind the horizon (Fecr-i Sadık)
    val dawnCenter = Offset(
        x = w * 0.50f + farDx,
        y = h * (if (isLandscape) 0.87f else 0.83f) + farDy,
    )
    val dawnRadius = (minDim * (0.78f + breath * 0.07f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.subtleGlow.copy(alpha = if (isDark) 0.34f else 0.44f),
                palette.accent.copy(alpha = if (isDark) 0.16f else 0.24f),
                Color.Transparent,
            ),
            center = dawnCenter,
            radius = dawnRadius,
        ),
        radius = dawnRadius,
        center = dawnCenter,
    )

    // Gossamer concentric dawn light arcs
    for (i in 0..2) {
        val arcRadius = minDim * (0.34f + i * 0.16f + breath * 0.015f)
        drawCircle(
            color = palette.subtleGlow.copy(alpha = (0.16f - i * 0.04f).coerceAtLeast(0.03f)),
            radius = arcRadius,
            center = dawnCenter,
            style = Stroke(width = (1.1f - i * 0.2f).dp.toPx()),
        )
    }

    // Fading twilight stars in upper indigo dome
    val dawnStars = arrayOf(
        Triple(0.14f, 0.14f, 0.2f),
        Triple(0.28f, 0.22f, 1.4f),
        Triple(0.41f, 0.11f, 2.6f),
        Triple(0.62f, 0.15f, 3.8f),
        Triple(0.87f, 0.26f, 4.9f),
        Triple(0.20f, 0.32f, 5.4f),
    )
    dawnStars.forEach { (sx, sy, phase) ->
        val twinkle = 0.32f + 0.45f * ((sin(shimmer * PI.toFloat() * 2f + phase) + 1f) * 0.5f)
        drawCircle(
            color = WarmIvory.copy(alpha = twinkle * 0.55f),
            radius = 1.4.dp.toPx(),
            center = Offset(w * sx + farDx * 0.7f, h * sy + farDy * 0.7f),
        )
    }

    // Morning Star (Zühre / Venus) at upper-right
    val zuhreCenter = Offset(
        x = w * (if (isLandscape) 0.83f else 0.78f) + farDx,
        y = h * (if (isLandscape) 0.22f else 0.19f) + farDy,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WarmIvory.copy(alpha = 0.42f + breath * 0.16f),
                palette.subtleGlow.copy(alpha = 0.12f),
                Color.Transparent,
            ),
            center = zuhreCenter,
            radius = (18.dp.toPx() * (1f + breath * 0.14f)).coerceAtLeast(1f),
        ),
        radius = 18.dp.toPx() * (1f + breath * 0.14f),
        center = zuhreCenter,
    )
    drawFourPointStar(
        center = zuhreCenter,
        outerRadius = 6.2.dp.toPx() * (0.94f + breath * 0.10f),
        innerRadius = 1.5.dp.toPx(),
        color = WarmIvory.copy(alpha = 0.92f),
    )

    // Distant misty mountain ridge (mid-depth parallax)
    val farRidgeY = h * (if (isLandscape) 0.80f else 0.77f) + midDy
    val farRidge = Path().apply {
        moveTo(-w * 0.15f + midDx, h * 1.12f)
        lineTo(-w * 0.15f + midDx, farRidgeY)
        cubicTo(
            w * 0.10f + midDx, farRidgeY - h * 0.085f,
            w * 0.26f + midDx, farRidgeY - h * 0.045f,
            w * 0.46f + midDx, farRidgeY + h * 0.012f,
        )
        cubicTo(
            w * 0.66f + midDx, farRidgeY + h * 0.055f,
            w * 0.82f + midDx, farRidgeY - h * 0.095f,
            w * 1.15f + midDx, farRidgeY - h * 0.025f,
        )
        lineTo(w * 1.15f + midDx, h * 1.12f)
        close()
    }
    drawPath(
        path = farRidge,
        color = if (isDark) Color(0xFF1A1B33).copy(alpha = 0.56f) else Color(0xFF3A2D4F).copy(alpha = 0.36f),
    )

    // Foreground ridge silhouette + soft rose-apricot dawn rim light
    val nearRidgeY = h * (if (isLandscape) 0.87f else 0.85f) + nearDy
    val nearCrest = Path().apply {
        moveTo(-w * 0.15f + nearDx, nearRidgeY - h * 0.02f)
        cubicTo(
            w * 0.14f + nearDx, nearRidgeY - h * 0.06f,
            w * 0.34f + nearDx, nearRidgeY + h * 0.04f,
            w * 0.54f + nearDx, nearRidgeY + h * 0.015f,
        )
        cubicTo(
            w * 0.74f + nearDx, nearRidgeY - h * 0.015f,
            w * 0.90f + nearDx, nearRidgeY - h * 0.065f,
            w * 1.15f + nearDx, nearRidgeY - h * 0.01f,
        )
    }
    val nearFill = Path().apply {
        addPath(nearCrest)
        lineTo(w * 1.15f + nearDx, h * 1.15f)
        lineTo(-w * 0.15f + nearDx, h * 1.15f)
        close()
    }
    drawPath(
        path = nearFill,
        color = if (isDark) Color(0xFF101222).copy(alpha = 0.74f) else Color(0xFF281F36).copy(alpha = 0.54f),
    )
    drawPath(
        path = nearCrest,
        color = palette.subtleGlow.copy(alpha = 0.28f),
        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
    )
}

/**
 * OGLE — Gün Ortası:
 * High zenith solar astrolabe / meridian arcs, engraved degree ticks, crisp solar halo,
 * sunlit Mediterranean azure & limestone brilliance.
 */
private fun DrawScope.drawOgleScene(
    palette: PrayerPalette,
    dx: Float,
    dy: Float,
    breath: Float,
    drift: Float,
    isDark: Boolean,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.030f
    val farDy = dy * h * 0.022f
    val midDx = dx * w * 0.055f
    val midDy = dy * h * 0.036f

    // High zenith sun focal point
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.79f else 0.50f) + farDx,
        y = h * (if (isLandscape) 0.24f else 0.17f) + farDy,
    )
    val coronaRadius = (minDim * (0.64f + breath * 0.06f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WarmIvory.copy(alpha = if (isDark) 0.26f else 0.36f),
                palette.subtleGlow.copy(alpha = if (isDark) 0.18f else 0.26f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = coronaRadius,
        ),
        radius = coronaRadius,
        center = sunCenter,
    )

    // Subtle slow-rotating zenith sunbeams
    val rayAngleOffset = drift * 30f
    for (i in 0 until 12) {
        val deg = i * 30f + rayAngleOffset
        val rad = deg * (PI / 180.0)
        val innerR = minDim * 0.08f
        val outerR = minDim * (if (i % 2 == 0) 0.44f else 0.30f)
        val start = Offset(
            sunCenter.x + (cos(rad) * innerR).toFloat(),
            sunCenter.y + (sin(rad) * innerR).toFloat(),
        )
        val end = Offset(
            sunCenter.x + (cos(rad) * outerR).toFloat(),
            sunCenter.y + (sin(rad) * outerR).toFloat(),
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    WarmIvory.copy(alpha = if (i % 2 == 0) 0.14f else 0.08f),
                    Color.Transparent,
                ),
                start = start,
                end = end,
            ),
            start = start,
            end = end,
            strokeWidth = (if (i % 2 == 0) 1.4.dp else 0.9.dp).toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Precision Muvakkithane Solar Astrolabe Rings & Engraved Degree Ticks
    val dialCenter = Offset(
        x = w * (if (isLandscape) 0.79f else 0.50f) + midDx * 0.72f,
        y = h * (if (isLandscape) 0.50f else 0.46f) + midDy * 0.72f,
    )
    val outerDialR = minDim * (if (isLandscape) 0.44f else 0.43f)
    val midDialR = outerDialR * 0.76f
    val innerDialR = outerDialR * 0.52f

    // Outer engraved meridian ring
    drawCircle(
        color = WarmIvory.copy(alpha = if (isDark) 0.14f else 0.18f),
        radius = outerDialR,
        center = dialCenter,
        style = Stroke(width = 1.dp.toPx()),
    )

    // Middle dashed celestial ecliptic ring
    drawCircle(
        color = palette.subtleGlow.copy(alpha = if (isDark) 0.16f else 0.20f),
        radius = midDialR,
        center = dialCenter,
        style = Stroke(
            width = 0.9.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx())),
        ),
    )

    // Inner quiet ring
    drawCircle(
        color = WarmIvory.copy(alpha = 0.09f),
        radius = innerDialR,
        center = dialCenter,
        style = Stroke(width = 0.8.dp.toPx()),
    )

    // 36 engraved astrolabe degree tick marks around the outer meridian ring
    for (tick in 0 until 36) {
        val rad = (tick * 10.0) * (PI / 180.0)
        val isMajor = tick % 3 == 0
        val tickLen = if (isMajor) 8.5.dp.toPx() else 4.dp.toPx()
        val r0 = outerDialR - tickLen
        val r1 = outerDialR
        drawLine(
            color = WarmIvory.copy(alpha = if (isMajor) 0.26f else 0.12f),
            start = Offset(
                dialCenter.x + (cos(rad) * r0).toFloat(),
                dialCenter.y + (sin(rad) * r0).toFloat(),
            ),
            end = Offset(
                dialCenter.x + (cos(rad) * r1).toFloat(),
                dialCenter.y + (sin(rad) * r1).toFloat(),
            ),
            strokeWidth = (if (isMajor) 1.1.dp else 0.75.dp).toPx(),
            cap = StrokeCap.Round,
        )
    }

    // Sweeping altitude arc across lower meridian
    val altArcRect = Rect(
        left = w * -0.18f + midDx,
        top = h * 0.68f + midDy,
        right = w * 1.18f + midDx,
        bottom = h * 1.44f + midDy,
    )
    drawArc(
        color = palette.subtleGlow.copy(alpha = 0.16f),
        startAngle = 200f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = altArcRect.topLeft,
        size = altArcRect.size,
        style = Stroke(width = 1.dp.toPx()),
    )

    // Sunlit limestone horizon luminance at bottom edge
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                palette.subtleGlow.copy(alpha = if (isDark) 0.09f else 0.16f),
            ),
            startY = h * 0.78f,
            endY = h,
        ),
    )
}

/**
 * IKINDI — İkindi Güneşi:
 * Golden-hour warm amber & honey ochre, slanting architectural sunbeams, floating warm
 * light motes shifting on parallax, and a delicate arched muvakkithane colonnade silhouette.
 */
private fun DrawScope.drawIkindiScene(
    palette: PrayerPalette,
    dx: Float,
    dy: Float,
    breath: Float,
    shimmer: Float,
    drift: Float,
    isDark: Boolean,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.032f
    val farDy = dy * h * 0.022f
    val midDx = dx * w * 0.062f
    val midDy = dy * h * 0.036f
    val nearDx = dx * w * 0.092f
    val nearDy = dy * h * 0.042f

    // Warm afternoon sun perched on upper-right flank
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.84f else 0.81f) + farDx,
        y = h * (if (isLandscape) 0.24f else 0.21f) + farDy,
    )
    val sunHaloR = (minDim * (0.62f + breath * 0.07f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.subtleGlow.copy(alpha = if (isDark) 0.34f else 0.44f),
                palette.accent.copy(alpha = if (isDark) 0.14f else 0.20f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = sunHaloR,
        ),
        radius = sunHaloR,
        center = sunCenter,
    )
    drawCircle(
        color = palette.subtleGlow.copy(alpha = if (isDark) 0.26f else 0.36f),
        radius = minDim * 0.075f,
        center = sunCenter,
    )

    // 4 Slanting golden-hour architectural sunbeams slicing diagonally from upper-right
    val beamConfigs = arrayOf(
        floatArrayOf(0.68f, 0.14f, 0.12f, 0.09f),
        floatArrayOf(0.84f, 0.12f, 0.32f, 0.11f),
        floatArrayOf(0.98f, 0.16f, 0.52f, 0.08f),
        floatArrayOf(1.12f, 0.11f, 0.72f, 0.06f),
    )
    beamConfigs.forEachIndexed { idx, cfg ->
        val topX = w * cfg[0] + midDx * (0.65f + idx * 0.08f)
        val topW = w * cfg[1]
        val botX = w * cfg[2] + midDx * (0.85f + idx * 0.08f)
        val botW = topW * 1.65f
        val beamAlpha = cfg[3] * (0.88f + breath * 0.22f)
        val beamPath = Path().apply {
            moveTo(topX, -h * 0.06f)
            lineTo(topX + topW, -h * 0.06f)
            lineTo(botX + botW, h * 0.96f)
            lineTo(botX, h * 0.96f)
            close()
        }
        drawPath(
            path = beamPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.subtleGlow.copy(alpha = beamAlpha),
                    palette.subtleGlow.copy(alpha = beamAlpha * 0.35f),
                    Color.Transparent,
                ),
                start = Offset(topX, 0f),
                end = Offset(botX, h * 0.92f),
            ),
        )
    }

    // Floating warm golden dust motes shifting smoothly on parallax
    val motes = arrayOf(
        floatArrayOf(0.18f, 0.36f, 1.9f, 0.2f),
        floatArrayOf(0.32f, 0.56f, 2.4f, 1.1f),
        floatArrayOf(0.46f, 0.30f, 1.5f, 2.0f),
        floatArrayOf(0.58f, 0.64f, 2.2f, 2.9f),
        floatArrayOf(0.71f, 0.42f, 2.6f, 3.8f),
        floatArrayOf(0.24f, 0.70f, 1.6f, 4.4f),
        floatArrayOf(0.64f, 0.22f, 1.8f, 5.1f),
        floatArrayOf(0.84f, 0.52f, 1.5f, 0.9f),
        floatArrayOf(0.40f, 0.74f, 2.0f, 3.2f),
        floatArrayOf(0.14f, 0.52f, 1.4f, 1.7f),
    )
    motes.forEach { m ->
        val floatY = sin(drift * 2.0 * PI + m[3]).toFloat() * 6.dp.toPx()
        val pulse = 0.28f + 0.52f * ((sin(shimmer * PI.toFloat() * 2f + m[3]) + 1f) * 0.5f)
        drawCircle(
            color = palette.subtleGlow.copy(alpha = pulse * 0.55f),
            radius = m[2].dp.toPx(),
            center = Offset(
                x = w * m[0] + midDx * 1.15f,
                y = h * m[1] + midDy + floatY,
            ),
        )
    }

    // Delicate arched Muvakkithane colonnade silhouette along bottom edge
    val archCount = if (isLandscape) 6 else 5
    val totalSpan = w * 1.24f
    val archWidth = totalSpan / archCount
    val startX = -w * 0.12f + nearDx
    val springY = h * (if (isLandscape) 0.87f else 0.85f) + nearDy
    val archApexY = springY - h * (if (isLandscape) 0.085f else 0.072f)
    val pillarHalfW = archWidth * 0.11f

    val colonnadeFill = Path().apply {
        moveTo(startX, h * 1.15f)
        lineTo(startX, springY)
        for (i in 0 until archCount) {
            val left = startX + i * archWidth
            val right = left + archWidth
            val mid = (left + right) * 0.5f
            val innerL = left + pillarHalfW
            val innerR = right - pillarHalfW

            // Pointed Ottoman arch silhouette (spandrel solid above, open airy arch underneath)
            lineTo(innerL, springY)
            // Left half of pointed arch up to apex
            cubicTo(
                innerL, archApexY + (springY - archApexY) * 0.35f,
                mid - archWidth * 0.16f, archApexY + (springY - archApexY) * 0.08f,
                mid, archApexY,
            )
            // Right half of pointed arch down to next springer
            cubicTo(
                mid + archWidth * 0.16f, archApexY + (springY - archApexY) * 0.08f,
                innerR, archApexY + (springY - archApexY) * 0.35f,
                innerR, springY,
            )
            lineTo(right, springY)
        }
        lineTo(startX + totalSpan, h * 1.15f)
        close()
    }

    // Subtle arched colonnade shadow + slender column pilasters + gilded highlight contour
    drawPath(
        path = colonnadeFill,
        color = if (isDark) Color(0xFF1F1004).copy(alpha = 0.52f) else Color(0xFF4A2508).copy(alpha = 0.28f),
    )

    // Delicate gilded outline tracing the pointed arches
    val archOutline = Path().apply {
        for (i in 0 until archCount) {
            val left = startX + i * archWidth
            val right = left + archWidth
            val mid = (left + right) * 0.5f
            val innerL = left + pillarHalfW
            val innerR = right - pillarHalfW
            moveTo(innerL, h * 1.04f)
            lineTo(innerL, springY)
            cubicTo(
                innerL, archApexY + (springY - archApexY) * 0.35f,
                mid - archWidth * 0.16f, archApexY + (springY - archApexY) * 0.08f,
                mid, archApexY,
            )
            cubicTo(
                mid + archWidth * 0.16f, archApexY + (springY - archApexY) * 0.08f,
                innerR, archApexY + (springY - archApexY) * 0.35f,
                innerR, springY,
            )
            lineTo(innerR, h * 1.04f)
        }
    }
    drawPath(
        path = archOutline,
        color = palette.subtleGlow.copy(alpha = if (isDark) 0.22f else 0.28f),
        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Delicate column capital notches at each arch springer
    val capHalf = (pillarHalfW * 0.95f).coerceAtLeast(2.dp.toPx())
    for (i in 0..archCount) {
        val colX = startX + i * archWidth
        drawLine(
            color = palette.subtleGlow.copy(alpha = if (isDark) 0.20f else 0.26f),
            start = Offset(colX - capHalf, springY),
            end = Offset(colX + capHalf, springY),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * AKSAM — Gün Batımı:
 * Rich crimson-plum & burnished copper dusk, sun sphere kissing a calm horizon silhouette,
 * subtle shimmering water reflection bands, and a delicate emerging crescent (hilal) above.
 */
private fun DrawScope.drawAksamScene(
    palette: PrayerPalette,
    dx: Float,
    dy: Float,
    breath: Float,
    shimmer: Float,
    isDark: Boolean,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.032f
    val farDy = dy * h * 0.022f
    val midDx = dx * w * 0.062f
    val midDy = dy * h * 0.032f
    val nearDx = dx * w * 0.086f
    val nearDy = dy * h * 0.040f

    val horizonY = h * (if (isLandscape) 0.81f else 0.79f) + midDy * 0.65f
    val sunCenter = Offset(
        x = w * (if (isLandscape) 0.74f else 0.50f) + farDx,
        y = horizonY - minDim * 0.01f,
    )

    // Broad burnished copper sunset aura
    val auraR = (minDim * (0.72f + breath * 0.06f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.subtleGlow.copy(alpha = if (isDark) 0.34f else 0.44f),
                palette.accent.copy(alpha = if (isDark) 0.16f else 0.24f),
                Color.Transparent,
            ),
            center = sunCenter,
            radius = auraR,
        ),
        radius = auraR,
        center = sunCenter,
    )

    // Setting sun sphere kissing the horizon
    val sunR = minDim * (if (isLandscape) 0.125f else 0.115f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WarmIvory.copy(alpha = if (isDark) 0.56f else 0.72f),
                palette.subtleGlow.copy(alpha = if (isDark) 0.36f else 0.48f),
                palette.accent.copy(alpha = 0.06f),
            ),
            center = sunCenter,
            radius = sunR.coerceAtLeast(1f),
        ),
        radius = sunR,
        center = sunCenter,
    )

    // Delicate emerging crescent (hilal) + dusk star in upper-left mulberry sky
    val hilalCenter = Offset(
        x = w * (if (isLandscape) 0.18f else 0.21f) + farDx * 0.9f,
        y = h * (if (isLandscape) 0.22f else 0.19f) + farDy * 0.9f,
    )
    drawCrescentShape(
        center = hilalCenter,
        radius = (if (isLandscape) 12.5.dp else 13.5.dp).toPx(),
        cutOffsetX = 0.44f,
        cutOffsetY = -0.22f,
        cutScale = 0.88f,
        color = WarmIvory.copy(alpha = 0.84f),
    )
    // Quiet dusk star next to the crescent
    val duskStarAlpha = 0.48f + 0.35f * shimmer
    drawFourPointStar(
        center = Offset(hilalCenter.x + 20.dp.toPx(), hilalCenter.y + 5.dp.toPx()),
        outerRadius = 3.8.dp.toPx(),
        innerRadius = 1.dp.toPx(),
        color = WarmIvory.copy(alpha = duskStarAlpha),
    )

    // Calm water plane & distant flank headland silhouettes
    val shoreline = Path().apply {
        moveTo(-w * 0.15f + nearDx, h * 1.14f)
        lineTo(-w * 0.15f + nearDx, horizonY)
        cubicTo(
            w * 0.08f + nearDx, horizonY - h * 0.036f,
            w * 0.22f + nearDx, horizonY - h * 0.008f,
            w * 0.34f + nearDx, horizonY,
        )
        lineTo(w * (if (isLandscape) 0.85f else 0.72f) + nearDx, horizonY)
        cubicTo(
            w * (if (isLandscape) 0.92f else 0.86f) + nearDx, horizonY - h * 0.028f,
            w * (if (isLandscape) 1.02f else 0.98f) + nearDx, horizonY - h * 0.042f,
            w * 1.15f + nearDx, horizonY - h * 0.01f,
        )
        lineTo(w * 1.15f + nearDx, h * 1.14f)
        close()
    }
    drawPath(
        path = shoreline,
        brush = Brush.verticalGradient(
            colors = listOf(
                if (isDark) Color(0xFF1F0C16).copy(alpha = 0.78f) else Color(0xFF3E182B).copy(alpha = 0.56f),
                if (isDark) Color(0xFF12060D).copy(alpha = 0.88f) else Color(0xFF2B1020).copy(alpha = 0.68f),
            ),
            startY = horizonY,
            endY = h,
        ),
    )

    // Subtle horizon rim line
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                palette.subtleGlow.copy(alpha = 0.38f),
                Color.Transparent,
            ),
        ),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 1.dp.toPx(),
    )

    // Shimmering copper water reflection bands below the sun
    for (i in 0 until 5) {
        val bandY = horizonY + (7.dp + (i * 7.5f).dp).toPx()
        if (bandY < h * 0.97f) {
            val waveShift = sin(shimmer * 2.0 * PI + i * 1.1).toFloat() * 5.dp.toPx()
            val halfWidth = (sunR * (1.28f - i * 0.19f)).coerceAtLeast(8.dp.toPx())
            val alpha = (0.34f - i * 0.055f).coerceAtLeast(0.06f)
            drawLine(
                color = palette.subtleGlow.copy(alpha = alpha),
                start = Offset(sunCenter.x - halfWidth + waveShift, bandY),
                end = Offset(sunCenter.x + halfWidth + waveShift, bandY),
                strokeWidth = (2.1f - i * 0.25f).dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * YATSI — Gece:
 * Deep lapis midnight dome, ultra-fine geometric 8-pointed Seljuk star (Selçuklu yıldızı)
 * filigree watermark, crisp starfield constellation, and calm midnight moon aura.
 */
private fun DrawScope.drawYatsiScene(
    palette: PrayerPalette,
    dx: Float,
    dy: Float,
    breath: Float,
    shimmer: Float,
    isDark: Boolean,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.028f
    val farDy = dy * h * 0.020f
    val midDx = dx * w * 0.052f
    val midDy = dy * h * 0.032f

    // Ultra-fine 8-pointed Seljuk Star (Rub el Hizb / Selçuklu Yıldızı) geometric filigree watermark
    val filigreeCenter = Offset(
        x = w * 0.50f + farDx,
        y = h * 0.50f + farDy,
    )
    val starRadius = minDim * (if (isLandscape) 0.43f else 0.42f)
    val filigreeAlpha = (if (isDark) 0.105f else 0.125f) + breath * 0.025f
    val filigreeColor = palette.subtleGlow.copy(alpha = filigreeAlpha)

    // Outer & inner celestial medallion rings
    drawCircle(
        color = filigreeColor,
        radius = starRadius,
        center = filigreeCenter,
        style = Stroke(width = 0.85.dp.toPx()),
    )
    drawCircle(
        color = filigreeColor.copy(alpha = filigreeAlpha * 0.72f),
        radius = starRadius * 0.71f,
        center = filigreeCenter,
        style = Stroke(width = 0.75.dp.toPx()),
    )

    // Two overlaid rotated squares (0° and 45°) creating the iconic 8-pointed Seljuk star
    drawRotatedSquare(filigreeCenter, starRadius * 0.96f, 0f, filigreeColor, 0.9.dp.toPx())
    drawRotatedSquare(filigreeCenter, starRadius * 0.96f, 45f, filigreeColor, 0.9.dp.toPx())

    // Inner nested 8-pointed rosette & tiny star-tip vertices
    drawRotatedSquare(filigreeCenter, starRadius * 0.54f, 22.5f, filigreeColor.copy(alpha = filigreeAlpha * 0.65f), 0.7.dp.toPx())
    for (k in 0 until 8) {
        val rad = (k * 45.0) * (PI / 180.0)
        val vx = filigreeCenter.x + (cos(rad) * starRadius * 0.96f).toFloat()
        val vy = filigreeCenter.y + (sin(rad) * starRadius * 0.96f).toFloat()
        drawCircle(
            color = WarmIvory.copy(alpha = filigreeAlpha * 1.4f),
            radius = 1.6.dp.toPx(),
            center = Offset(vx, vy),
        )
    }

    // Calm midnight moon aura in upper-right dome
    val moonCenter = Offset(
        x = w * (if (isLandscape) 0.83f else 0.79f) + midDx * 0.7f,
        y = h * (if (isLandscape) 0.22f else 0.19f) + midDy * 0.7f,
    )
    val moonHaloR = (minDim * (0.36f + breath * 0.04f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WarmIvory.copy(alpha = if (isDark) 0.24f else 0.30f),
                palette.subtleGlow.copy(alpha = if (isDark) 0.12f else 0.16f),
                Color.Transparent,
            ),
            center = moonCenter,
            radius = moonHaloR,
        ),
        radius = moonHaloR,
        center = moonCenter,
    )
    drawCircle(
        color = WarmIvory.copy(alpha = 0.18f),
        radius = 16.dp.toPx(),
        center = moonCenter,
        style = Stroke(width = 0.9.dp.toPx()),
    )
    drawCircle(
        color = WarmIvory.copy(alpha = 0.86f),
        radius = 9.5.dp.toPx(),
        center = moonCenter,
    )

    // Constellation hairline threads in upper-left dome
    val constellation = arrayOf(
        Offset(w * 0.12f + farDx, h * 0.18f + farDy),
        Offset(w * 0.21f + farDx, h * 0.13f + farDy),
        Offset(w * 0.29f + farDx, h * 0.22f + farDy),
        Offset(w * 0.19f + farDx, h * 0.29f + farDy),
    )
    for (i in 0 until constellation.size - 1) {
        drawLine(
            color = palette.subtleGlow.copy(alpha = 0.14f),
            start = constellation[i],
            end = constellation[i + 1],
            strokeWidth = 0.7.dp.toPx(),
        )
    }

    // Crisp twinkling starfield across the midnight dome
    val stars = arrayOf(
        floatArrayOf(0.12f, 0.18f, 1.9f, 0.3f),
        floatArrayOf(0.21f, 0.13f, 2.2f, 1.2f),
        floatArrayOf(0.29f, 0.22f, 1.6f, 2.4f),
        floatArrayOf(0.19f, 0.29f, 1.8f, 3.1f),
        floatArrayOf(0.42f, 0.14f, 1.3f, 4.0f),
        floatArrayOf(0.56f, 0.11f, 1.6f, 5.2f),
        floatArrayOf(0.66f, 0.26f, 1.4f, 0.8f),
        floatArrayOf(0.89f, 0.36f, 1.7f, 2.0f),
        floatArrayOf(0.11f, 0.56f, 1.5f, 3.6f),
        floatArrayOf(0.88f, 0.68f, 1.8f, 1.5f),
        floatArrayOf(0.16f, 0.82f, 1.6f, 4.7f),
        floatArrayOf(0.76f, 0.84f, 1.4f, 2.8f),
        floatArrayOf(0.35f, 0.88f, 1.3f, 0.5f),
        floatArrayOf(0.61f, 0.89f, 1.5f, 3.9f),
    )
    stars.forEach { s ->
        val twinkle = 0.30f + 0.65f * ((sin(shimmer * PI.toFloat() * 2f + s[3]) + 1f) * 0.5f)
        val pos = Offset(w * s[0] + farDx * 0.85f, h * s[1] + farDy * 0.85f)
        drawCircle(
            color = WarmIvory.copy(alpha = twinkle * 0.82f),
            radius = s[2].dp.toPx(),
            center = pos,
        )
    }

    // Two delicate 4-point accent star sparkles
    drawFourPointStar(
        center = Offset(w * 0.21f + farDx, h * 0.13f + farDy),
        outerRadius = 5.2.dp.toPx() * (0.92f + breath * 0.12f),
        innerRadius = 1.2.dp.toPx(),
        color = WarmIvory.copy(alpha = 0.84f),
    )
    drawFourPointStar(
        center = Offset(w * 0.88f + farDx, h * 0.68f + farDy),
        outerRadius = 4.4.dp.toPx() * (0.94f + shimmer * 0.10f),
        innerRadius = 1.0.dp.toPx(),
        color = palette.subtleGlow.copy(alpha = 0.72f),
    )
}

/**
 * VITIR — Gece Huzuru:
 * Velvet aubergine & deep sanctuary indigo, warm glowing kandil / lantern light pool in
 * lower/side focus, delicate hanging kandil silhouette, intimate crescent & celestial arc.
 */
private fun DrawScope.drawVitirScene(
    palette: PrayerPalette,
    dx: Float,
    dy: Float,
    breath: Float,
    shimmer: Float,
    isDark: Boolean,
    isLandscape: Boolean,
) {
    val w = size.width
    val h = size.height
    val minDim = min(w, h)
    val farDx = dx * w * 0.030f
    val farDy = dy * h * 0.022f
    val midDx = dx * w * 0.056f
    val midDy = dy * h * 0.034f
    val nearDx = dx * w * 0.082f
    val nearDy = dy * h * 0.042f

    // Warm sanctuary lantern light pool glowing serenely from lower focus
    val poolCenter = Offset(
        x = w * (if (isLandscape) 0.80f else 0.50f) + midDx,
        y = h * (if (isLandscape) 0.78f else 0.85f) + midDy,
    )
    val poolRadius = (minDim * (0.72f + breath * 0.08f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                LanternGold.copy(alpha = if (isDark) 0.30f else 0.34f),
                LanternAmber.copy(alpha = if (isDark) 0.14f else 0.17f),
                Color.Transparent,
            ),
            center = poolCenter,
            radius = poolRadius,
        ),
        radius = poolRadius,
        center = poolCenter,
    )

    // Delicate sweeping dotted celestial orbital arc across the velvet upper dome
    val arcCenter = Offset(w * 0.50f + farDx, h * (if (isLandscape) 1.02f else 0.92f) + farDy)
    val arcR = minDim * (if (isLandscape) 0.86f else 0.78f)
    drawCircle(
        color = LanternGold.copy(alpha = 0.14f),
        radius = arcR,
        center = arcCenter,
        style = Stroke(
            width = 0.9.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.5.dp.toPx(), 7.dp.toPx())),
        ),
    )

    // Intimate glowing crescent tucked at upper-left
    val crescentCenter = Offset(
        x = w * (if (isLandscape) 0.18f else 0.21f) + farDx,
        y = h * (if (isLandscape) 0.23f else 0.20f) + farDy,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                LanternGold.copy(alpha = 0.22f + breath * 0.08f),
                Color.Transparent,
            ),
            center = crescentCenter,
            radius = 28.dp.toPx().coerceAtLeast(1f),
        ),
        radius = 28.dp.toPx(),
        center = crescentCenter,
    )
    drawCrescentShape(
        center = crescentCenter,
        radius = 12.dp.toPx(),
        cutOffsetX = 0.42f,
        cutOffsetY = -0.18f,
        cutScale = 0.86f,
        color = WarmIvory.copy(alpha = 0.88f),
    )

    // Graceful hanging Kandil (sanctuary oil lantern) on the right flank
    val kandilX = w * (if (isLandscape) 0.84f else 0.81f) + nearDx * 0.75f
    val kandilTopY = h * (if (isLandscape) 0.24f else 0.23f) + nearDy * 0.55f
    val kandilScale = if (isLandscape) 0.92f else 1.0f
    val chainTopY = -h * 0.05f
    val lanternStroke = LanternGold.copy(alpha = if (isDark) 0.34f else 0.38f)

    // Delicate suspension chain
    drawLine(
        color = lanternStroke.copy(alpha = 0.24f),
        start = Offset(kandilX, chainTopY),
        end = Offset(kandilX, kandilTopY),
        strokeWidth = 0.9.dp.toPx(),
    )

    // Warm flame aura inside the kandil vessel
    val flameCenter = Offset(kandilX, kandilTopY + 18.dp.toPx() * kandilScale)
    val flameAuraR = (38.dp.toPx() * (0.94f + breath * 0.14f)).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                LanternGold.copy(alpha = 0.40f + breath * 0.14f),
                LanternAmber.copy(alpha = 0.16f),
                Color.Transparent,
            ),
            center = flameCenter,
            radius = flameAuraR,
        ),
        radius = flameAuraR,
        center = flameCenter,
    )

    // Graceful Ottoman kandil vessel silhouette & inner flame droplet
    val vesselW = 11.dp.toPx() * kandilScale
    val vesselH = 26.dp.toPx() * kandilScale
    val vesselPath = Path().apply {
        moveTo(kandilX, kandilTopY)
        cubicTo(
            kandilX + vesselW * 0.95f, kandilTopY + vesselH * 0.28f,
            kandilX + vesselW * 0.85f, kandilTopY + vesselH * 0.78f,
            kandilX, kandilTopY + vesselH,
        )
        cubicTo(
            kandilX - vesselW * 0.85f, kandilTopY + vesselH * 0.78f,
            kandilX - vesselW * 0.95f, kandilTopY + vesselH * 0.28f,
            kandilX, kandilTopY,
        )
        close()
    }
    drawPath(
        path = vesselPath,
        color = LanternGold.copy(alpha = 0.10f),
        style = Fill,
    )
    drawPath(
        path = vesselPath,
        color = lanternStroke,
        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Finial tassel tip below kandil
    drawLine(
        color = lanternStroke,
        start = Offset(kandilX, kandilTopY + vesselH),
        end = Offset(kandilX, kandilTopY + vesselH + 6.dp.toPx() * kandilScale),
        strokeWidth = 1.dp.toPx(),
        cap = StrokeCap.Round,
    )
    // Tiny inner candle flame droplet
    val flameH = 7.dp.toPx() * (0.94f + shimmer * 0.12f)
    val flameW = 3.2.dp.toPx()
    val flamePath = Path().apply {
        moveTo(flameCenter.x, flameCenter.y - flameH * 0.65f)
        cubicTo(
            flameCenter.x + flameW, flameCenter.y,
            flameCenter.x + flameW * 0.7f, flameCenter.y + flameH * 0.55f,
            flameCenter.x, flameCenter.y + flameH * 0.55f,
        )
        cubicTo(
            flameCenter.x - flameW * 0.7f, flameCenter.y + flameH * 0.55f,
            flameCenter.x - flameW, flameCenter.y,
            flameCenter.x, flameCenter.y - flameH * 0.65f,
        )
        close()
    }
    drawPath(path = flamePath, color = WarmIvory.copy(alpha = 0.90f))

    // Quiet sanctuary night stars
    val quietStars = arrayOf(
        Triple(0.36f, 0.14f, 0.4f),
        Triple(0.54f, 0.16f, 1.8f),
        Triple(0.68f, 0.12f, 3.1f),
        Triple(0.14f, 0.44f, 2.3f),
        Triple(0.18f, 0.72f, 4.5f),
        Triple(0.89f, 0.62f, 1.1f),
        Triple(0.34f, 0.86f, 3.8f),
    )
    quietStars.forEach { (sx, sy, phase) ->
        val twinkle = 0.25f + 0.55f * ((sin(shimmer * PI.toFloat() * 2f + phase) + 1f) * 0.5f)
        drawCircle(
            color = LanternGold.copy(alpha = twinkle * 0.62f),
            radius = 1.4.dp.toPx(),
            center = Offset(w * sx + farDx * 0.75f, h * sy + farDy * 0.75f),
        )
    }
}

/**
 * Bespoke Canvas-drawn miniature celestial emblem distinct for EACH of the 6 prayers:
 * - SABAH: Rising dawn horizon + half-sun + fan rays + morning star (Zühre)
 * - OGLE: Zenith astrolabe solar disc + meridian ring + 8 precision cardinal rays
 * - IKINDI: Golden afternoon sun + 3 slanted diagonal rays over serene horizon
 * - AKSAM: Setting sun kissing calm water + reflection dashes + emerging crescent
 * - YATSI: Midnight crescent cradling an 8-point / 4-point star sparkle
 * - VITIR: Graceful Ottoman kandil / sanctuary lantern with glowing inner flame
 */
@Composable
fun PrayerEmblem(
    prayer: PrayerType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    onDarkCard: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = prayer.palette(isDark)

    Canvas(modifier = modifier.size(size)) {
        val dim = min(this.size.width, this.size.height)
        if (dim <= 0f) return@Canvas

        val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        val medallionRadius = dim * 0.485f

        // 1. Medallion backdrop circle with subtle specular ring
        if (onDarkCard) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.subtleGlow.copy(alpha = 0.26f),
                        Color.White.copy(alpha = 0.13f),
                        Color.White.copy(alpha = 0.08f),
                    ),
                    center = Offset(center.x, center.y - medallionRadius * 0.22f),
                    radius = medallionRadius.coerceAtLeast(1f),
                ),
                radius = medallionRadius,
                center = center,
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.10f),
                    ),
                ),
                radius = medallionRadius,
                center = center,
                style = Stroke(width = (dim * 0.026f).coerceIn(0.9.dp.toPx(), 1.5.dp.toPx())),
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = if (isDark) 0.24f else 0.15f),
                        palette.accent.copy(alpha = if (isDark) 0.14f else 0.08f),
                    ),
                    center = Offset(center.x, center.y - medallionRadius * 0.2f),
                    radius = medallionRadius.coerceAtLeast(1f),
                ),
                radius = medallionRadius,
                center = center,
            )
            drawCircle(
                color = palette.accent.copy(alpha = if (isDark) 0.34f else 0.22f),
                radius = medallionRadius,
                center = center,
                style = Stroke(width = (dim * 0.024f).coerceIn(0.8.dp.toPx(), 1.3.dp.toPx())),
            )
        }

        // 2. Bespoke geometric celestial icon per prayer
        val strokeColor = if (onDarkCard) WarmIvory else palette.accent
        val glowAccent = if (onDarkCard) palette.subtleGlow else palette.accent.copy(alpha = 0.28f)
        val strokeWidth = (dim * 0.052f).coerceIn(1.05.dp.toPx(), 2.6.dp.toPx())
        val iconR = dim * 0.27f

        when (prayer) {
            PrayerType.SABAH -> drawSabahEmblem(center, iconR, strokeColor, glowAccent, strokeWidth)
            PrayerType.OGLE -> drawOgleEmblem(center, iconR, strokeColor, glowAccent, strokeWidth)
            PrayerType.IKINDI -> drawIkindiEmblem(center, iconR, strokeColor, glowAccent, strokeWidth)
            PrayerType.AKSAM -> drawAksamEmblem(center, iconR, strokeColor, glowAccent, strokeWidth)
            PrayerType.YATSI -> drawYatsiEmblem(center, iconR, strokeColor, glowAccent, strokeWidth)
            PrayerType.VITIR -> drawVitirEmblem(center, iconR, strokeColor, glowAccent, strokeWidth, onDarkCard)
        }
    }
}

private fun DrawScope.drawSabahEmblem(
    center: Offset,
    r: Float,
    ink: Color,
    accentFill: Color,
    strokeW: Float,
) {
    val horizonY = center.y + r * 0.38f
    val sunR = r * 0.56f
    val sunRect = Rect(
        left = center.x - sunR,
        top = horizonY - sunR,
        right = center.x + sunR,
        bottom = horizonY + sunR,
    )

    // Rising half-sun dome filled softly + crisp arc
    drawArc(
        color = accentFill.copy(alpha = 0.40f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = sunRect.topLeft,
        size = sunRect.size,
    )
    drawArc(
        color = ink,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = sunRect.topLeft,
        size = sunRect.size,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )

    // Crisp dawn horizon baseline
    drawLine(
        color = ink,
        start = Offset(center.x - r * 0.96f, horizonY),
        end = Offset(center.x + r * 0.96f, horizonY),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )

    // 3 ascending dawn rays
    for (angleDeg in listOf(-135.0, -90.0, -45.0)) {
        val rad = angleDeg * (PI / 180.0)
        val r0 = sunR + r * 0.20f
        val r1 = sunR + r * 0.44f
        drawLine(
            color = ink.copy(alpha = 0.88f),
            start = Offset(center.x + (cos(rad) * r0).toFloat(), horizonY + (sin(rad) * r0).toFloat()),
            end = Offset(center.x + (cos(rad) * r1).toFloat(), horizonY + (sin(rad) * r1).toFloat()),
            strokeWidth = strokeW * 0.88f,
            cap = StrokeCap.Round,
        )
    }

    // Tiny morning star (Zühre) tucked at upper-right
    drawFourPointStar(
        center = Offset(center.x + r * 0.72f, center.y - r * 0.62f),
        outerRadius = r * 0.24f,
        innerRadius = r * 0.08f,
        color = ink,
    )
}

private fun DrawScope.drawOgleEmblem(
    center: Offset,
    r: Float,
    ink: Color,
    accentFill: Color,
    strokeW: Float,
) {
    // High zenith solar core + delicate meridian ring + 8 alternating precision rays
    val coreR = r * 0.42f
    drawCircle(color = accentFill.copy(alpha = 0.42f), radius = coreR, center = center)
    drawCircle(
        color = ink,
        radius = coreR,
        center = center,
        style = Stroke(width = strokeW),
    )

    // Subtle astrolabe meridian hairline ring
    drawCircle(
        color = ink.copy(alpha = 0.34f),
        radius = r * 0.70f,
        center = center,
        style = Stroke(width = strokeW * 0.55f),
    )

    // 8 crisp solar rays (4 cardinal longer, 4 diagonal shorter)
    for (i in 0 until 8) {
        val rad = (i * 45.0) * (PI / 180.0)
        val isCardinal = i % 2 == 0
        val r0 = r * 0.64f
        val r1 = if (isCardinal) r * 1.04f else r * 0.88f
        drawLine(
            color = ink.copy(alpha = if (isCardinal) 1f else 0.82f),
            start = Offset(center.x + (cos(rad) * r0).toFloat(), center.y + (sin(rad) * r0).toFloat()),
            end = Offset(center.x + (cos(rad) * r1).toFloat(), center.y + (sin(rad) * r1).toFloat()),
            strokeWidth = if (isCardinal) strokeW else strokeW * 0.82f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawIkindiEmblem(
    center: Offset,
    r: Float,
    ink: Color,
    accentFill: Color,
    strokeW: Float,
) {
    // Afternoon sun perched upper-right casting 3 parallel slanting golden rays to lower-left
    val sunC = Offset(center.x + r * 0.38f, center.y - r * 0.34f)
    val sunR = r * 0.36f
    drawCircle(color = accentFill.copy(alpha = 0.46f), radius = sunR, center = sunC)
    drawCircle(
        color = ink,
        radius = sunR,
        center = sunC,
        style = Stroke(width = strokeW),
    )

    // 3 parallel slanting afternoon sunbeams descending diagonally toward lower-left
    val rayStarts = listOf(
        Offset(center.x - r * 0.08f, center.y - r * 0.24f),
        Offset(center.x + r * 0.14f, center.y + r * 0.06f),
        Offset(center.x + r * 0.40f, center.y + r * 0.24f),
    )
    val rayLengths = listOf(r * 0.72f, r * 0.82f, r * 0.56f)
    rayStarts.forEachIndexed { idx, start ->
        val len = rayLengths[idx]
        drawLine(
            color = ink.copy(alpha = if (idx == 1) 1f else 0.84f),
            start = start,
            end = Offset(start.x - len * 0.72f, start.y + len * 0.62f),
            strokeWidth = strokeW * 0.90f,
            cap = StrokeCap.Round,
        )
    }

    // Subtle ground horizon bar anchoring the slanting rays
    val baseY = center.y + r * 0.78f
    drawLine(
        color = ink.copy(alpha = 0.62f),
        start = Offset(center.x - r * 0.88f, baseY),
        end = Offset(center.x + r * 0.88f, baseY),
        strokeWidth = strokeW * 0.82f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawAksamEmblem(
    center: Offset,
    r: Float,
    ink: Color,
    accentFill: Color,
    strokeW: Float,
) {
    // Setting sun kissing the water horizon + reflection dashes + emerging crescent above-right
    val horizonY = center.y + r * 0.16f
    val sunCenterX = center.x - r * 0.14f
    val sunR = r * 0.50f
    val sunRect = Rect(
        left = sunCenterX - sunR,
        top = horizonY - sunR,
        right = sunCenterX + sunR,
        bottom = horizonY + sunR,
    )

    drawArc(
        color = accentFill.copy(alpha = 0.42f),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = sunRect.topLeft,
        size = sunRect.size,
    )
    drawArc(
        color = ink,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = sunRect.topLeft,
        size = sunRect.size,
        style = Stroke(width = strokeW, cap = StrokeCap.Round),
    )

    // Calm horizon line
    drawLine(
        color = ink,
        start = Offset(center.x - r * 0.96f, horizonY),
        end = Offset(center.x + r * 0.96f, horizonY),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )

    // Two shimmering dusk water reflection lines beneath the setting sun
    drawLine(
        color = ink.copy(alpha = 0.76f),
        start = Offset(sunCenterX - r * 0.44f, horizonY + r * 0.32f),
        end = Offset(sunCenterX + r * 0.44f, horizonY + r * 0.32f),
        strokeWidth = strokeW * 0.85f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = ink.copy(alpha = 0.50f),
        start = Offset(sunCenterX - r * 0.24f, horizonY + r * 0.60f),
        end = Offset(sunCenterX + r * 0.24f, horizonY + r * 0.60f),
        strokeWidth = strokeW * 0.78f,
        cap = StrokeCap.Round,
    )

    // Delicate emerging dusk crescent (hilal) at upper-right
    drawCrescentShape(
        center = Offset(center.x + r * 0.58f, center.y - r * 0.52f),
        radius = r * 0.30f,
        cutOffsetX = 0.46f,
        cutOffsetY = -0.22f,
        cutScale = 0.86f,
        color = ink,
    )
}

private fun DrawScope.drawYatsiEmblem(
    center: Offset,
    r: Float,
    ink: Color,
    accentFill: Color,
    strokeW: Float,
) {
    // Deep midnight crescent cradling a crisp star sparkle
    val moonCenter = Offset(center.x - r * 0.08f, center.y + r * 0.04f)
    val moonR = r * 0.84f

    drawCrescentShape(
        center = moonCenter,
        radius = moonR,
        cutOffsetX = 0.42f,
        cutOffsetY = -0.22f,
        cutScale = 0.82f,
        color = ink,
    )

    // Soft halo behind the primary night star
    val starCenter = Offset(center.x + r * 0.46f, center.y - r * 0.34f)
    drawCircle(
        color = accentFill.copy(alpha = 0.42f),
        radius = r * 0.28f,
        center = starCenter,
    )
    drawFourPointStar(
        center = starCenter,
        outerRadius = r * 0.36f,
        innerRadius = r * 0.11f,
        color = ink,
    )
    // Secondary tiny companion star
    drawCircle(
        color = ink.copy(alpha = 0.78f),
        radius = (strokeW * 0.55f).coerceAtLeast(1.dp.toPx()),
        center = Offset(center.x + r * 0.68f, center.y + r * 0.18f),
    )
}

private fun DrawScope.drawVitirEmblem(
    center: Offset,
    r: Float,
    ink: Color,
    accentFill: Color,
    strokeW: Float,
    onDarkCard: Boolean,
) {
    // Graceful Ottoman Kandil / Sanctuary Lantern with warm glowing inner flame
    val topY = center.y - r * 0.76f
    val bodyTopY = center.y - r * 0.44f
    val bodyBotY = center.y + r * 0.64f
    val halfW = r * 0.54f

    // Hanging finial ring + short suspension stem
    drawLine(
        color = ink,
        start = Offset(center.x, topY - r * 0.22f),
        end = Offset(center.x, bodyTopY),
        strokeWidth = strokeW * 0.88f,
        cap = StrokeCap.Round,
    )
    // Cap crown above vessel
    drawLine(
        color = ink,
        start = Offset(center.x - halfW * 0.56f, bodyTopY),
        end = Offset(center.x + halfW * 0.56f, bodyTopY),
        strokeWidth = strokeW,
        cap = StrokeCap.Round,
    )

    // Teardrop sanctuary glass lantern silhouette
    val bodyPath = Path().apply {
        moveTo(center.x, bodyTopY)
        cubicTo(
            center.x + halfW * 1.18f, center.y - r * 0.16f,
            center.x + halfW * 0.96f, center.y + r * 0.44f,
            center.x, bodyBotY,
        )
        cubicTo(
            center.x - halfW * 0.96f, center.y + r * 0.44f,
            center.x - halfW * 1.18f, center.y - r * 0.16f,
            center.x, bodyTopY,
        )
        close()
    }

    drawPath(
        path = bodyPath,
        color = if (onDarkCard) LanternGold.copy(alpha = 0.24f) else accentFill.copy(alpha = 0.36f),
    )
    drawPath(
        path = bodyPath,
        color = ink,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Bottom finial stem
    drawLine(
        color = ink,
        start = Offset(center.x, bodyBotY),
        end = Offset(center.x, bodyBotY + r * 0.26f),
        strokeWidth = strokeW * 0.88f,
        cap = StrokeCap.Round,
    )

    // Luminous inner candle flame droplet
    val flameTopY = center.y - r * 0.12f
    val flameBotY = center.y + r * 0.34f
    val flameW = r * 0.24f
    val flamePath = Path().apply {
        moveTo(center.x, flameTopY)
        cubicTo(
            center.x + flameW, center.y + r * 0.12f,
            center.x + flameW * 0.72f, flameBotY,
            center.x, flameBotY,
        )
        cubicTo(
            center.x - flameW * 0.72f, flameBotY,
            center.x - flameW, center.y + r * 0.12f,
            center.x, flameTopY,
        )
        close()
    }
    drawPath(
        path = flamePath,
        color = if (onDarkCard) LanternGold else ink,
    )
}

private fun DrawScope.drawCrescentShape(
    center: Offset,
    radius: Float,
    cutOffsetX: Float,
    cutOffsetY: Float,
    cutScale: Float,
    color: Color,
) {
    if (radius <= 0f) return
    val outer = Path().apply {
        addOval(Rect(center = center, radius = radius))
    }
    val inner = Path().apply {
        addOval(
            Rect(
                center = Offset(
                    x = center.x + radius * cutOffsetX,
                    y = center.y + radius * cutOffsetY,
                ),
                radius = radius * cutScale,
            ),
        )
    }
    val crescent = Path.combine(PathOperation.Difference, outer, inner)
    drawPath(path = crescent, color = color)
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color,
) {
    val path = Path().apply {
        for (i in 0 until 8) {
            val angle = (i * 45.0 - 90.0) * (PI / 180.0)
            val rad = if (i % 2 == 0) outerRadius else innerRadius
            val x = center.x + (cos(angle) * rad).toFloat()
            val y = center.y + (sin(angle) * rad).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawRotatedSquare(
    center: Offset,
    circumRadius: Float,
    rotationDegrees: Float,
    color: Color,
    strokeWidth: Float,
) {
    val path = Path().apply {
        for (i in 0 until 4) {
            val angle = (i * 90.0 + rotationDegrees) * (PI / 180.0)
            val x = center.x + (cos(angle) * circumRadius).toFloat()
            val y = center.y + (sin(angle) * circumRadius).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, join = StrokeJoin.Miter),
    )
}
