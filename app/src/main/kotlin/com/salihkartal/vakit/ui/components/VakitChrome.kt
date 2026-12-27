package com.salihkartal.vakit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.ui.VakitTab
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.palette
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioTabItem
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * Maps each prayer time to its authentic Apple SF Symbol name.
 */
fun PrayerType.sfSymbolName(): String = when (this) {
    PrayerType.SABAH -> "sunrise.fill"
    PrayerType.OGLE -> "sun.max.fill"
    PrayerType.IKINDI -> "sun.haze.fill"
    PrayerType.AKSAM -> "sunset.fill"
    PrayerType.YATSI -> "moon.stars.fill"
    PrayerType.VITIR -> "sparkles"
}

/**
 * Standard iOS 27 tab definitions for Vakit's root navigation bar.
 */
fun vakitTabItems(): List<GlasmioTabItem<VakitTab>> = listOf(
    GlasmioTabItem(
        key = VakitTab.TODAY,
        label = VakitTab.TODAY.label,
        symbol = SfSymbol.SquareStackFilled,
    ),
    GlasmioTabItem(
        key = VakitTab.QAZA,
        label = VakitTab.QAZA.label,
        symbol = SfSymbol.ClockFilled,
    ),
    GlasmioTabItem(
        key = VakitTab.SETTINGS,
        label = VakitTab.SETTINGS.label,
        symbol = SfSymbol.Gearshape,
    ),
)

/**
 * Resolves the active tab index from a vertical drag pointer coordinate inside the landscape
 * right-side navigation bar. Clamps safely on invalid or out-of-range coordinates.
 */
internal fun resolveVerticalNavTargetIndex(
    pointerY: Float,
    itemHeightPx: Float,
    itemCount: Int,
): Int {
    if (itemCount <= 1 || !pointerY.isFinite() || !itemHeightPx.isFinite() || itemHeightPx <= 0f) {
        return 0
    }
    return (pointerY / itemHeightPx).toInt().coerceIn(0, itemCount - 1)
}

/**
 * Portrait bottom floating glass navigation bar powered by Glasmio.
 */
@Composable
fun VakitIosNavigationBar(
    activeTab: VakitTab,
    onSelectTab: (VakitTab) -> Unit,
    onReselectTab: (VakitTab) -> Unit,
    style: GlasmioNavigationBarStyle,
    windowInsets: WindowInsets,
    bottomMargin: Dp,
    backdrop: Backdrop,
    compactProgress: State<Float>,
    scrollHintProgress: State<Float>,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = remember { vakitTabItems() }
    val horizontalMargin = if (style == GlasmioNavigationBarStyle.Horizontal) {
        GlasmioAdaptiveNavigationDefaults.HorizontalLayoutSideMargin
    } else {
        GlasmioAdaptiveNavigationDefaults.PortraitLayoutSideMargin
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
            .padding(bottom = bottomMargin)
            .windowInsetsPadding(windowInsets),
        contentAlignment = Alignment.BottomCenter,
    ) {
        GlasmioNavigationBar(
            items = items,
            selectedKey = activeTab,
            onSelected = onSelectTab,
            onReselect = onReselectTab,
            onExpand = onExpand,
            compactProgress = compactProgress,
            compactSize = style.surfaceHeight,
            backdrop = backdrop,
            style = style,
            modifier = Modifier
                .then(
                    if (style == GlasmioNavigationBarStyle.Portrait) Modifier.fillMaxWidth()
                    else Modifier,
                )
                .glasmioNavigationScrollHint(scrollHintProgress),
        )
    }
}

/**
 * Landscape right-side vertical floating glass navigation bar.
 * Supports both crisp taps and 120fps vertical drag-to-scrub with zero per-frame recomposition
 * (indicator position and press scale run purely inside `graphicsLayer`).
 */
@Composable
fun VakitRightVerticalNavigationBar(
    activeTab: VakitTab,
    onSelectTab: (VakitTab) -> Unit,
    onReselectTab: (VakitTab) -> Unit,
    backdrop: Backdrop,
    hapticsEnabled: Boolean,
    endInset: Dp,
    modifier: Modifier = Modifier,
) {
    val items = remember { vakitTabItems() }
    val isDark = LocalIsDarkTheme.current
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val currentActiveTab by rememberUpdatedState(activeTab)
    val currentOnSelect by rememberUpdatedState(onSelectTab)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    val railWidth = 74.dp
    val railPadding = 6.dp
    val itemHeight = 66.dp
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val totalHeight = itemHeight * items.size + railPadding * 2

    val activeIndex = items.indexOfFirst { it.key == activeTab }.coerceAtLeast(0)
    val indicatorIndexAnim = remember { Animatable(activeIndex.toFloat()) }
    var isDragging by remember { mutableStateOf(false) }
    val dragScaleAnim = remember { Animatable(1f) }

    LaunchedEffect(activeIndex, isDragging) {
        if (!isDragging) {
            indicatorIndexAnim.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    LaunchedEffect(isDragging) {
        dragScaleAnim.animateTo(
            targetValue = if (isDragging) 1.06f else 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }

    val capsuleShape = remember { ContinuousRoundedRectangle(36.dp) }
    val pillShape = remember { ContinuousRoundedRectangle(30.dp) }
    val indicatorFill = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.075f)
    }
    val indicatorBorder = if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.White.copy(alpha = 0.65f)
    }

    Box(
        modifier = modifier
            .padding(end = endInset + 14.dp)
            .width(railWidth)
            .height(totalHeight),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            backdrop = backdrop,
            shape = capsuleShape,
            style = GlassSurfaceStyle.Navigation,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(railPadding)
                    .pointerInput(items.size, itemHeightPx) {
                        var lastScrubIndex = -1
                        detectVerticalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                val idx = resolveVerticalNavTargetIndex(startOffset.y, itemHeightPx, items.size)
                                lastScrubIndex = idx
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    indicatorIndexAnim.snapTo(
                                        ((startOffset.y / itemHeightPx) - 0.5f).coerceIn(0f, (items.size - 1).toFloat()),
                                    )
                                }
                            },
                            onVerticalDrag = { change, _ ->
                                change.consume()
                                val y = change.position.y
                                val continuousIdx = ((y / itemHeightPx) - 0.5f).coerceIn(0f, (items.size - 1).toFloat())
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    indicatorIndexAnim.snapTo(continuousIdx)
                                }
                                val targetIdx = resolveVerticalNavTargetIndex(y, itemHeightPx, items.size)
                                if (targetIdx != lastScrubIndex) {
                                    lastScrubIndex = targetIdx
                                    val targetTab = items[targetIdx].key
                                    if (targetTab != currentActiveTab) {
                                        if (currentHaptics) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        currentOnSelect(targetTab)
                                    }
                                }
                            },
                            onDragEnd = {
                                isDragging = false
                                lastScrubIndex = -1
                            },
                            onDragCancel = {
                                isDragging = false
                                lastScrubIndex = -1
                            },
                        )
                    },
            ) {
                // Smoothly sliding glass selection pill driven purely in graphicsLayer (zero recomposition)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer {
                            translationY = indicatorIndexAnim.value * itemHeightPx
                            val s = dragScaleAnim.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(pillShape)
                        .background(indicatorFill)
                        .border(0.75.dp, indicatorBorder, pillShape),
                )

                // Stacked vertical tab buttons
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    items.forEach { item ->
                        val isSelected = item.key == activeTab
                        val tint by animateColorAsState(
                            targetValue = if (isSelected) colors.accent else colors.content.copy(alpha = 0.72f),
                            animationSpec = tween(180),
                            label = "rail_tint_${item.key.name}",
                        )
                        val interactionSource = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                ) {
                                    if (isSelected) {
                                        onReselectTab(item.key)
                                    } else {
                                        if (hapticsEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSelectTab(item.key)
                                    }
                                },
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            SfIcon(
                                symbol = item.symbol,
                                contentDescription = item.label,
                                size = 20.dp,
                                tint = tint,
                                weight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = textStyles.caption2.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class ProgressiveEdge {
    TOP,
    BOTTOM,
    END,
}

/**
 * Silky multi-layer edge softener combining Glasmio's progressive backdrop blur (when active)
 * with a cubic-eased multi-stop atmospheric scrim so no screen edge ever shows a hard line.
 */
@Composable
fun VakitProgressiveEdgeVeil(
    edge: ProgressiveEdge,
    backdrop: Backdrop,
    surfaceColor: Color,
    blurActive: Boolean,
    modifier: Modifier = Modifier,
    blurAlpha: Float = 1f,
) {
    val veilBrush = remember(edge, surfaceColor) {
        when (edge) {
            ProgressiveEdge.TOP -> Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to surfaceColor.copy(alpha = 0.92f),
                    0.34f to surfaceColor.copy(alpha = 0.68f),
                    0.62f to surfaceColor.copy(alpha = 0.32f),
                    0.84f to surfaceColor.copy(alpha = 0.08f),
                    1.00f to Color.Transparent,
                ),
            )

            ProgressiveEdge.BOTTOM -> Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.18f to surfaceColor.copy(alpha = 0.08f),
                    0.42f to surfaceColor.copy(alpha = 0.34f),
                    0.72f to surfaceColor.copy(alpha = 0.72f),
                    1.00f to surfaceColor.copy(alpha = 0.94f),
                ),
            )

            ProgressiveEdge.END -> Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to Color.Transparent,
                    0.22f to surfaceColor.copy(alpha = 0.10f),
                    0.50f to surfaceColor.copy(alpha = 0.38f),
                    0.78f to surfaceColor.copy(alpha = 0.74f),
                    1.00f to surfaceColor.copy(alpha = 0.94f),
                ),
            )
        }
    }

    val blurModifier = if (blurActive && edge != ProgressiveEdge.END) {
        Modifier.progressiveBlurBackdrop(
            backdrop = backdrop,
            active = true,
            alpha = { blurAlpha },
            bottomEdge = edge == ProgressiveEdge.BOTTOM,
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(blurModifier)
            .background(veilBrush),
    )
}

/**
 * Standard iOS Settings / Grouped List colored squircle icon badge (29dp x 29dp, 7dp continuous corner).
 */
@Composable
fun IosIconBadge(
    systemName: String,
    containerColor: Color,
    modifier: Modifier = Modifier,
    iconTint: Color = Color.White,
    size: Dp = 30.dp,
    iconSize: Dp = 16.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(ContinuousRoundedRectangle(8.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        SfIcon(
            systemName = systemName,
            contentDescription = null,
            size = iconSize,
            tint = iconTint,
            weight = FontWeight.Medium,
        )
    }
}

/**
 * Prayer-colored squircle icon badge using each prayer's daylight/nocturnal accent tone.
 */
@Composable
fun PrayerIosIconBadge(
    prayer: PrayerType,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 17.dp,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = remember(prayer, isDark) { prayer.palette(isDark) }
    IosIconBadge(
        systemName = prayer.sfSymbolName(),
        containerColor = palette.accent,
        iconTint = Color.White,
        size = size,
        iconSize = iconSize,
        modifier = modifier,
    )
}

/**
 * Standard iOS Large Title header row with optional trailing Liquid Glass action buttons.
 */
@Composable
fun IosLargeTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Column {
                Text(
                    text = title,
                    style = textStyles[IosTextStyle.LargeTitle, IosTextVariant.Emphasized],
                    color = colors.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = textStyles.subheadline,
                        color = colors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                trailing()
            }
        }
    }
}
