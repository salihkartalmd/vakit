package com.salihkartal.vakit.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.ui.VakitTab
import com.salihkartal.vakit.ui.theme.GlassShadowDark
import com.salihkartal.vakit.ui.theme.GlassShadowLight
import com.salihkartal.vakit.ui.theme.GlassSurfaceDark
import com.salihkartal.vakit.ui.theme.GlassSurfaceLight
import com.salihkartal.vakit.ui.theme.LightOutline
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

val FloatingNavBarHeight: Dp = 64.dp
val FloatingNavBarBottomMargin: Dp = 12.dp
val FloatingNavBarContentGap: Dp = 16.dp

val FloatingNavRailWidth: Dp = 74.dp
val FloatingNavRailStartMargin: Dp = 12.dp
val FloatingNavRailContentGap: Dp = 12.dp
val FloatingNavRailPreferredHeight: Dp = 236.dp

const val DefaultScrubOverscrollFactor: Float = 0.18f
const val DefaultTabBoundaryHysteresis: Float = 0.08f

private const val HoldLiftDelayMs: Long = 130L
private const val ScrubRubberBandResistance: Float = 2.0f

/**
 * Total bottom padding needed so scrollable screens can scroll completely clear
 * above the floating frosted glass navigation pill in Portrait.
 */
fun floatingBarBottomClearance(navBarBottom: Dp): Dp =
    navBarBottom + FloatingNavBarBottomMargin + FloatingNavBarHeight + FloatingNavBarContentGap

/**
 * Bottom offset placing Snackbars cleanly above the floating frosted glass navigation pill.
 */
fun snackbarBottomPadding(navBarBottom: Dp): Dp =
    navBarBottom + FloatingNavBarBottomMargin + FloatingNavBarHeight + 10.dp

/**
 * Total start padding needed in Landscape so screen content never overlaps
 * the vertical frosted glass rail or leading display cutout / navigation bar.
 */
fun floatingRailStartClearance(startInset: Dp): Dp =
    startInset + FloatingNavRailStartMargin + FloatingNavRailWidth + FloatingNavRailContentGap

/**
 * Maps a raw touch coordinate along the dock's primary axis (X in portrait, Y in landscape)
 * to a continuous tab position in `[-overscrollFactor, (tabCount - 1) + overscrollFactor]`.
 *
 * Inside the slot centers `[0.5 * slotSpan, (tabCount - 0.5) * slotSpan]`, the mapping is
 * strictly linear 1:1 (`0f` at slot 0 center, `1f` at slot 1 center, etc.).
 * Outside `[0f, lastIndex]`, smooth hyperbolic rubber-band resistance asymptotes strictly
 * below `overscrollFactor`.
 */
fun computeScrubPosition(
    touchCoordPx: Float,
    totalSpanPx: Float,
    tabCount: Int,
    overscrollFactor: Float = DefaultScrubOverscrollFactor,
): Float {
    if (tabCount <= 1 || !totalSpanPx.isFinite() || totalSpanPx <= 0f || !touchCoordPx.isFinite()) {
        return 0f
    }
    val lastIndex = (tabCount - 1).toFloat()
    val slotSpan = totalSpanPx / tabCount.toFloat()
    val raw = (touchCoordPx / slotSpan) - 0.5f
    val maxOverscroll = if (overscrollFactor.isFinite()) overscrollFactor.coerceIn(0f, 0.45f) else 0f

    return when {
        raw < 0f -> {
            if (maxOverscroll == 0f) 0f
            else -rubberBandOverscroll(-raw, maxOverscroll)
        }

        raw > lastIndex -> {
            if (maxOverscroll == 0f) lastIndex
            else lastIndex + rubberBandOverscroll(raw - lastIndex, maxOverscroll)
        }

        else -> raw
    }
}

private fun rubberBandOverscroll(excess: Float, maxOverscroll: Float): Float {
    if (excess <= 0f || maxOverscroll <= 0f) return 0f
    return (excess * maxOverscroll) / (maxOverscroll * ScrubRubberBandResistance + excess)
}

/**
 * Resolves a continuous scrub position to the nearest valid tab index in `0 until tabCount`.
 */
fun resolveScrubTabIndex(
    position: Float,
    tabCount: Int,
): Int {
    if (tabCount <= 1 || position.isNaN()) return 0
    if (position == Float.POSITIVE_INFINITY) return tabCount - 1
    if (position == Float.NEGATIVE_INFINITY) return 0
    return position.roundToInt().coerceIn(0, tabCount - 1)
}

/**
 * Resolves the active tab index during live scrubbing with symmetric boundary hysteresis,
 * preventing jitter when the user's finger hovers right on a midpoint (e.g. `0.5f`, `1.5f`).
 */
fun resolveScrubTabIndexWithHysteresis(
    position: Float,
    currentIndex: Int,
    tabCount: Int,
    hysteresis: Float = DefaultTabBoundaryHysteresis,
): Int {
    if (tabCount <= 1) return 0
    val clampedCurrent = currentIndex.coerceIn(0, tabCount - 1)
    if (!position.isFinite()) return clampedCurrent

    val clampedHysteresis = if (hysteresis.isFinite()) hysteresis.coerceIn(0f, 0.45f) else 0f
    val clampedPos = position.coerceIn(0f, (tabCount - 1).toFloat())

    return when {
        clampedPos > clampedCurrent + 0.5f + clampedHysteresis -> {
            floor(clampedPos + 0.5f - clampedHysteresis).toInt().coerceIn(0, tabCount - 1)
        }

        clampedPos < clampedCurrent - 0.5f - clampedHysteresis -> {
            ceil(clampedPos - 0.5f + clampedHysteresis).toInt().coerceIn(0, tabCount - 1)
        }

        else -> clampedCurrent
    }
}

/**
 * Maps a tap coordinate along the dock's primary axis directly to its slot index in `0 until tabCount`.
 */
fun resolveTapTabIndex(
    touchCoordPx: Float,
    totalSpanPx: Float,
    tabCount: Int,
): Int {
    if (tabCount <= 1 || !totalSpanPx.isFinite() || totalSpanPx <= 0f || !touchCoordPx.isFinite()) {
        return 0
    }
    val slotSpan = totalSpanPx / tabCount.toFloat()
    return floor(touchCoordPx / slotSpan).toInt().coerceIn(0, tabCount - 1)
}

/**
 * Returns a smooth `0f..1f` proximity weight for [tabIndex] relative to the current
 * continuous [thumbPosition]. `1f` at exact center, tapering linearly to `0f` one slot away.
 */
fun computeTabProximity(
    tabIndex: Int,
    thumbPosition: Float,
): Float {
    if (!thumbPosition.isFinite()) return 0f
    val distance = abs(thumbPosition - tabIndex.toFloat())
    return (1f - distance).coerceIn(0f, 1f)
}

/**
 * Computes a bounded liquid-glass stretch factor (`1.0f..1.10f`) along the drag axis
 * based on instantaneous scrub velocity in slot-widths per second.
 */
fun computeLiquidStretch(slotsPerSecond: Float): Float {
    if (!slotsPerSecond.isFinite()) return 1f
    val speed = abs(slotsPerSecond)
    val normalized = (speed / (speed + 8f)).coerceIn(0f, 1f)
    return 1f + normalized * 0.10f
}

/**
 * Compact 1-word labels in the narrow vertical Landscape rail so text never truncates.
 */
fun VakitTab.dockLabel(orientation: VakitDockOrientation): String =
    when (orientation) {
        VakitDockOrientation.HORIZONTAL_BOTTOM -> label
        VakitDockOrientation.VERTICAL_START -> when (this) {
            VakitTab.TODAY -> "Bugün"
            VakitTab.QAZA -> "Kaza"
            VakitTab.SETTINGS -> "Ayarlar"
        }
    }

private fun VakitTab.dockIcon(): ImageVector =
    when (this) {
        VakitTab.TODAY -> Icons.Rounded.Style
        VakitTab.QAZA -> Icons.Rounded.HourglassBottom
        VakitTab.SETTINGS -> Icons.Rounded.Tune
    }

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

/**
 * Slim, seamless top progressive blur that stays right at status bar level with a delicate
 * feathering tail so status bar icons remain crisp when content scrolls underneath, while
 * staying completely invisible at rest (zero abrupt pop or heavy top curtain).
 */
@Composable
fun TopProgressiveBlur(
    hazeState: HazeState,
    statusBarTop: Dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val blurHeight = if (statusBarTop > 0.dp) statusBarTop + 12.dp else 24.dp

    val style = remember(backgroundColor, isDark) {
        HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(backgroundColor.copy(alpha = if (isDark) 0.46f else 0.50f)),
            blurRadius = 16.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(
                Brush.verticalGradient(
                    colors = listOf(
                        backgroundColor.copy(alpha = 0.90f),
                        backgroundColor.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                ),
            ),
        )
    }

    val progressive = remember {
        HazeProgressive.verticalGradient(
            easing = EaseInOut,
            startIntensity = 1f,
            endIntensity = 0f,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(blurHeight)
            .hazeEffect(state = hazeState, style = style) {
                this.progressive = progressive
            },
    )
}

/**
 * Slim bottom progressive blur positioned behind the floating frosted glass bar in Portrait,
 * gently feathering downward underneath the floating bar to the bottom screen edge.
 */
@Composable
fun BottomProgressiveBlur(
    hazeState: HazeState,
    navBarBottom: Dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val blurHeight = navBarBottom + FloatingNavBarBottomMargin + 40.dp

    val style = remember(backgroundColor, isDark) {
        HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(backgroundColor.copy(alpha = if (isDark) 0.50f else 0.56f)),
            blurRadius = 16.dp,
            noiseFactor = 0f,
            fallbackTint = HazeTint(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        backgroundColor.copy(alpha = 0.48f),
                        backgroundColor.copy(alpha = 0.92f),
                    ),
                ),
            ),
        )
    }

    val progressive = remember {
        HazeProgressive.verticalGradient(
            easing = EaseInOut,
            startIntensity = 0f,
            endIntensity = 1f,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(blurHeight)
            .hazeEffect(state = hazeState, style = style) {
                this.progressive = progressive
            },
    )
}

/**
 * Backwards-compatible Portrait wrapper delegating directly to [FloatingGlassDock].
 */
@Composable
fun FloatingGlassNavBar(
    activeTab: VakitTab,
    onSelectTab: (VakitTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    onScrubStateChange: (isScrubbing: Boolean, scrubPosition: Float) -> Unit = { _, _ -> },
) {
    FloatingGlassDock(
        activeTab = activeTab,
        onSelectTab = onSelectTab,
        hazeState = hazeState,
        orientation = VakitDockOrientation.HORIZONTAL_BOTTOM,
        modifier = modifier,
        hapticsEnabled = hapticsEnabled,
        onScrubStateChange = onScrubStateChange,
    )
}

/**
 * Adaptive interactive Liquid Frosted Glass navigation dock.
 *
 * - In [VakitDockOrientation.HORIZONTAL_BOTTOM] (Portrait), renders a floating bottom pill.
 * - In [VakitDockOrientation.VERTICAL_START] (Landscape), morphs into a vertical frosted glass rail.
 * - Supports both crisp single-tap navigation AND smooth hold-and-drag ("tut sürükle bırak")
 *   continuous scrubbing with rubber-band overscroll, tactile lift, liquid velocity stretch,
 *   live haptic detents, and seamless spring settling.
 */
@Composable
fun FloatingGlassDock(
    activeTab: VakitTab,
    onSelectTab: (VakitTab) -> Unit,
    hazeState: HazeState,
    orientation: VakitDockOrientation,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    onScrubStateChange: (isScrubbing: Boolean, scrubPosition: Float) -> Unit = { _, _ -> },
) {
    val isDark = LocalIsDarkTheme.current
    val isVertical = orientation == VakitDockOrientation.VERTICAL_START
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val tabs = VakitTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    val latestActiveTab by rememberUpdatedState(activeTab)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    val latestOnScrubStateChange by rememberUpdatedState(onScrubStateChange)

    val thumbAnim = remember { Animatable(selectedIndex.toFloat()) }
    var scrubDirectPos by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var isDirectDragging by remember { mutableStateOf(false) }
    var isScrubbingActive by remember { mutableStateOf(false) }
    var isLifted by remember { mutableStateOf(false) }
    var scrubSpeedSlotsPerSec by remember { mutableFloatStateOf(0f) }

    var outerWidthPx by remember { mutableFloatStateOf(0f) }
    var outerHeightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(selectedIndex, isScrubbingActive) {
        if (!isScrubbingActive) {
            thumbAnim.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val displayThumbPosition = if (isDirectDragging) scrubDirectPos else thumbAnim.value

    val liftFraction by animateFloatAsState(
        targetValue = if (isLifted) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dock_thumb_lift",
    )

    val liquidStretch by animateFloatAsState(
        targetValue = if (isDirectDragging) computeLiquidStretch(scrubSpeedSlotsPerSec) else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "dock_liquid_stretch",
    )

    val shadowElevation by animateDpAsState(
        targetValue = when {
            isDark && isLifted -> 22.dp
            isDark -> 16.dp
            isLifted -> 16.dp
            else -> 12.dp
        },
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dock_shadow_elevation",
    )

    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    val innerHorizontalPadding = if (isVertical) 5.dp else 6.dp
    val innerVerticalPadding = if (isVertical) 6.dp else 5.dp
    val containerShape = RoundedCornerShape(if (isVertical) 30.dp else 32.dp)
    val itemShape = RoundedCornerShape(if (isVertical) 24.dp else 27.dp)

    val glassStyle = remember(backgroundColor, isDark) {
        val glassSurface = if (isDark) GlassSurfaceDark else GlassSurfaceLight
        HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(glassSurface.copy(alpha = if (isDark) 0.66f else 0.62f)),
            blurRadius = 26.dp,
            noiseFactor = 0.045f,
            fallbackTint = HazeTint(glassSurface.copy(alpha = 0.92f)),
        )
    }

    val specularSheen = remember(isDark, isVertical, liftFraction) {
        val boost = liftFraction * if (isDark) 0.05f else 0.12f
        val colors = if (isDark) {
            listOf(
                Color.White.copy(alpha = (0.11f + boost).coerceAtMost(0.22f)),
                Color.White.copy(alpha = 0.025f),
                Color.Transparent,
            )
        } else {
            listOf(
                Color.White.copy(alpha = (0.48f + boost).coerceAtMost(0.68f)),
                Color.White.copy(alpha = 0.10f),
                Color.Transparent,
            )
        }
        if (isVertical) {
            Brush.linearGradient(
                colors = colors,
                start = Offset.Zero,
                end = Offset(180f, 360f),
            )
        } else {
            Brush.verticalGradient(colors = colors)
        }
    }

    val rimBorderBrush = remember(isDark, isVertical, primaryColor, liftFraction) {
        val colors = if (isDark) {
            listOf(
                lerpColor(Color.White.copy(alpha = 0.24f), primaryColor.copy(alpha = 0.45f), liftFraction * 0.45f),
                Color.White.copy(alpha = lerpFloat(0.07f, 0.14f, liftFraction)),
            )
        } else {
            listOf(
                Color.White.copy(alpha = lerpFloat(0.95f, 1.0f, liftFraction)),
                lerpColor(LightOutline.copy(alpha = 0.60f), primaryColor.copy(alpha = 0.26f), liftFraction * 0.6f),
            )
        }
        if (isVertical) {
            Brush.linearGradient(
                colors = colors,
                start = Offset.Zero,
                end = Offset(160f, 440f),
            )
        } else {
            Brush.verticalGradient(colors = colors)
        }
    }

    val sizeModifier = if (isVertical) {
        modifier
            .width(FloatingNavRailWidth)
            .height(FloatingNavRailPreferredHeight)
    } else {
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 368.dp)
            .height(FloatingNavBarHeight)
    }

    val trackStartPx = with(density) {
        (if (isVertical) innerVerticalPadding else innerHorizontalPadding).toPx()
    }

    Box(
        modifier = sizeModifier
            .shadow(
                elevation = shadowElevation,
                shape = containerShape,
                clip = false,
                ambientColor = if (isDark) {
                    GlassShadowDark.copy(alpha = 0.48f)
                } else {
                    GlassShadowLight.copy(alpha = 0.14f)
                },
                spotColor = if (isDark) {
                    GlassShadowDark.copy(alpha = 0.68f)
                } else {
                    GlassShadowLight.copy(alpha = 0.22f)
                },
            )
            .clip(containerShape)
            .hazeEffect(state = hazeState, style = glassStyle)
            .background(specularSheen)
            .border(width = 1.dp, brush = rimBorderBrush, shape = containerShape)
            .onSizeChanged { size ->
                outerWidthPx = size.width.toFloat()
                outerHeightPx = size.height.toFloat()
            }
            .pointerInput(isVertical, tabs.size) {
                val dragSlopPx = (viewConfiguration.touchSlop * 0.45f)
                    .coerceIn(6.dp.toPx(), 12.dp.toPx())

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val totalOuterSpan = if (isVertical) outerHeightPx else outerWidthPx
                    val spanPx = (totalOuterSpan - trackStartPx * 2f)
                    if (spanPx <= 0f) return@awaitEachGesture

                    val downPrimary = (if (isVertical) down.position.y else down.position.x) - trackStartPx
                    val downCross = if (isVertical) down.position.x else down.position.y

                    var isScrubbingGesture = false
                    var hasHeldLift = false
                    var handledRelease = false
                    var liveIndex = tabs.indexOf(latestActiveTab).coerceAtLeast(0)
                    var lastPrimary = downPrimary
                    var lastTimestampMs = down.uptimeMillis
                    var lastScrubPos = computeScrubPosition(downPrimary, spanPx, tabs.size)

                    val holdJob = coroutineScope.launch {
                        delay(HoldLiftDelayMs)
                        hasHeldLift = true
                        isLifted = true
                        isScrubbingActive = true
                        val heldPos = computeScrubPosition(lastPrimary, spanPx, tabs.size)
                        val heldIndex = resolveScrubTabIndex(heldPos, tabs.size)
                        lastScrubPos = heldPos
                        scrubDirectPos = heldPos
                        latestOnScrubStateChange(true, heldPos)
                        if (heldIndex != liveIndex) {
                            liveIndex = heldIndex
                            if (latestHapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            latestOnSelectTab(tabs[heldIndex])
                        } else if (latestHapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        thumbAnim.animateTo(
                            targetValue = heldPos,
                            animationSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessHigh,
                            ),
                        )
                    }

                    try {
                        var activePointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == activePointerId }
                                ?: event.changes.firstOrNull()
                                ?: break
                            activePointerId = change.id

                            val primary = (if (isVertical) change.position.y else change.position.x) - trackStartPx
                            val cross = if (isVertical) change.position.x else change.position.y

                            if (!change.pressed) {
                                holdJob.cancel()
                                change.consume()
                                handledRelease = true

                                if (isScrubbingGesture || hasHeldLift) {
                                    val finalPos = computeScrubPosition(primary, spanPx, tabs.size)
                                    val finalIndex = resolveScrubTabIndex(finalPos, tabs.size)
                                    val targetTab = tabs[finalIndex]
                                    if (targetTab != latestActiveTab) {
                                        if (latestHapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        latestOnSelectTab(targetTab)
                                    }

                                    val releasePos = if (isDirectDragging) finalPos else thumbAnim.value
                                    isLifted = false
                                    scrubSpeedSlotsPerSec = 0f
                                    latestOnScrubStateChange(false, releasePos)

                                    if (isDirectDragging) {
                                        scrubDirectPos = releasePos
                                        coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            thumbAnim.snapTo(releasePos)
                                            isDirectDragging = false
                                            isScrubbingActive = false
                                        }
                                    } else {
                                        isScrubbingActive = false
                                    }
                                } else {
                                    val tapIndex = resolveTapTabIndex(primary, spanPx, tabs.size)
                                    val tappedTab = tabs[tapIndex]
                                    if (tappedTab != latestActiveTab) {
                                        if (latestHapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        latestOnSelectTab(tappedTab)
                                    }
                                }
                                break
                            }

                            if (!isScrubbingGesture) {
                                val deltaPrimary = abs(primary - downPrimary)
                                val deltaCross = abs(cross - downCross)
                                val moveThreshold = if (hasHeldLift) 3.dp.toPx() else dragSlopPx
                                val engagedByMove = deltaPrimary >= moveThreshold &&
                                    (hasHeldLift || deltaPrimary >= deltaCross * 0.55f)
                                if (engagedByMove) {
                                    holdJob.cancel()
                                    isScrubbingGesture = true
                                    isDirectDragging = true
                                    isScrubbingActive = true
                                    isLifted = true
                                }
                            }

                            if (isScrubbingGesture) {
                                change.consume()
                                val dtMs = (change.uptimeMillis - lastTimestampMs).coerceAtLeast(1L)
                                val slotSpanPx = (spanPx / tabs.size.toFloat()).coerceAtLeast(1f)
                                val deltaSlots = (primary - lastPrimary) / slotSpanPx
                                val instantSpeed = deltaSlots / (dtMs / 1000f)
                                scrubSpeedSlotsPerSec = scrubSpeedSlotsPerSec * 0.65f + instantSpeed * 0.35f

                                lastPrimary = primary
                                lastTimestampMs = change.uptimeMillis

                                val scrubPos = computeScrubPosition(primary, spanPx, tabs.size)
                                lastScrubPos = scrubPos
                                scrubDirectPos = scrubPos
                                latestOnScrubStateChange(true, scrubPos)

                                val nextIndex = resolveScrubTabIndexWithHysteresis(
                                    position = scrubPos,
                                    currentIndex = liveIndex,
                                    tabCount = tabs.size,
                                )
                                if (nextIndex != liveIndex) {
                                    liveIndex = nextIndex
                                    if (latestHapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    latestOnSelectTab(tabs[nextIndex])
                                }
                            } else {
                                lastPrimary = primary
                                lastTimestampMs = change.uptimeMillis
                            }
                        }
                    } finally {
                        holdJob.cancel()
                        if (!handledRelease && (isDirectDragging || isScrubbingActive || isLifted)) {
                            val settlePos = if (isDirectDragging) lastScrubPos else thumbAnim.value
                            val settleIndex = resolveScrubTabIndex(settlePos, tabs.size)
                            val targetTab = tabs[settleIndex]
                            if (targetTab != latestActiveTab) {
                                latestOnSelectTab(targetTab)
                            }
                            isLifted = false
                            scrubSpeedSlotsPerSec = 0f
                            latestOnScrubStateChange(false, settlePos)
                            coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                thumbAnim.snapTo(settlePos)
                                isDirectDragging = false
                                isScrubbingActive = false
                            }
                        }
                    }
                }
            }
            .padding(horizontal = innerHorizontalPadding, vertical = innerVerticalPadding),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val slotSpanDp = if (isVertical) maxHeight / tabs.size else maxWidth / tabs.size
            val slotSpanPx = with(density) { slotSpanDp.toPx() }

            val thumbFillBrush = remember(isDark, primaryColor, liftFraction) {
                Brush.verticalGradient(
                    colors = listOf(
                        primaryColor.copy(
                            alpha = if (isDark) {
                                lerpFloat(0.22f, 0.34f, liftFraction)
                            } else {
                                lerpFloat(0.14f, 0.22f, liftFraction)
                            },
                        ),
                        primaryColor.copy(
                            alpha = if (isDark) {
                                lerpFloat(0.12f, 0.21f, liftFraction)
                            } else {
                                lerpFloat(0.08f, 0.14f, liftFraction)
                            },
                        ),
                    ),
                )
            }

            val thumbSpecularBrush = remember(isDark, isVertical, liftFraction) {
                val topAlpha = if (isDark) {
                    lerpFloat(0.14f, 0.28f, liftFraction)
                } else {
                    lerpFloat(0.62f, 0.88f, liftFraction)
                }
                if (isVertical) {
                    Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = topAlpha), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(130f, 170f),
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = topAlpha), Color.Transparent),
                    )
                }
            }

            val thumbBorderBrush = remember(isDark, primaryColor, liftFraction) {
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = lerpFloat(0.22f, 0.48f, liftFraction)),
                            primaryColor.copy(alpha = lerpFloat(0.28f, 0.50f, liftFraction)),
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = lerpFloat(0.92f, 1.0f, liftFraction)),
                            primaryColor.copy(alpha = lerpFloat(0.20f, 0.42f, liftFraction)),
                        )
                    },
                )
            }

            val liftScale = lerpFloat(1.0f, 1.06f, liftFraction)
            val crossSqueeze = 1f - (liquidStretch - 1f) * 0.35f

            val thumbSizeModifier = if (isVertical) {
                Modifier
                    .fillMaxWidth()
                    .height(slotSpanDp)
            } else {
                Modifier
                    .width(slotSpanDp)
                    .fillMaxHeight()
            }

            // Sliding liquid glass active pill indicator
            Box(
                modifier = Modifier
                    .offset {
                        val offsetPx = (displayThumbPosition * slotSpanPx).roundToInt()
                        if (isVertical) IntOffset(0, offsetPx) else IntOffset(offsetPx, 0)
                    }
                    .then(thumbSizeModifier)
                    .graphicsLayer {
                        if (isVertical) {
                            scaleX = liftScale * crossSqueeze
                            scaleY = liftScale * liquidStretch
                        } else {
                            scaleX = liftScale * liquidStretch
                            scaleY = liftScale * crossSqueeze
                        }
                    }
                    .clip(itemShape)
                    .background(thumbFillBrush)
                    .background(thumbSpecularBrush)
                    .border(
                        width = if (isLifted) 1.dp else 0.75.dp,
                        brush = thumbBorderBrush,
                        shape = itemShape,
                    ),
            )

            // Tab items with continuous proximity interpolation & accessible semantics
            if (isVertical) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        DockTabItem(
                            tab = tab,
                            orientation = orientation,
                            isSelected = activeTab == tab,
                            proximity = computeTabProximity(index, displayThumbPosition),
                            liftFraction = liftFraction,
                            primaryColor = primaryColor,
                            inactiveColor = inactiveColor,
                            onSelectTab = onSelectTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, tab ->
                        DockTabItem(
                            tab = tab,
                            orientation = orientation,
                            isSelected = activeTab == tab,
                            proximity = computeTabProximity(index, displayThumbPosition),
                            liftFraction = liftFraction,
                            primaryColor = primaryColor,
                            inactiveColor = inactiveColor,
                            onSelectTab = onSelectTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTabItem(
    tab: VakitTab,
    orientation: VakitDockOrientation,
    isSelected: Boolean,
    proximity: Float,
    liftFraction: Float,
    primaryColor: Color,
    inactiveColor: Color,
    onSelectTab: (VakitTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isVertical = orientation == VakitDockOrientation.VERTICAL_START
    val contentColor = lerpColor(inactiveColor, primaryColor, proximity)
    val iconScale = lerpFloat(1.0f, 1.12f, proximity) + (0.03f * proximity * liftFraction)

    Column(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                role = Role.Tab
                selected = isSelected
                contentDescription = tab.label
                onClick(label = tab.label) {
                    onSelectTab(tab)
                    true
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = tab.dockIcon(),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier
                .size(if (isVertical) 22.dp else 21.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        Spacer(modifier = Modifier.height(if (isVertical) 3.dp else 2.dp))
        Text(
            text = tab.dockLabel(orientation),
            style = MaterialTheme.typography.labelSmall,
            fontSize = if (isVertical) 10.5.sp else 11.sp,
            fontWeight = if (proximity >= 0.45f) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = if (isVertical) 0.1.sp else 0.15.sp,
            color = contentColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
