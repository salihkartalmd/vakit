package com.salihkartal.vakit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.ui.VakitTab
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.palette
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioAdaptiveNavigationDefaults
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationScrollHint
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBar
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import io.github.neoruaa.glasmio.ui.GlasmioTabItem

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
 * 1:1 iOS 27 Liquid Glass bottom navigation bar powered directly by Glasmio.
 * Uses native Apple height, side margins, continuous capsule geometry, optical refraction,
 * draggable lens indicator, and scroll-linked compacting.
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
    val palette = prayer.palette(isDark)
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
            androidx.compose.foundation.layout.Column {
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
