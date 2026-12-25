package com.salihkartal.vakit.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

val FloatingNavBarHeight: Dp = 64.dp
val FloatingNavBarBottomMargin: Dp = 12.dp
val FloatingNavBarContentGap: Dp = 16.dp

/**
 * Total bottom padding needed so scrollable screens can scroll completely clear
 * above the floating frosted glass navigation pill.
 */
fun floatingBarBottomClearance(navBarBottom: Dp): Dp =
    navBarBottom + FloatingNavBarBottomMargin + FloatingNavBarHeight + FloatingNavBarContentGap

/**
 * Bottom offset placing Snackbars cleanly above the floating frosted glass navigation pill.
 */
fun snackbarBottomPadding(navBarBottom: Dp): Dp =
    navBarBottom + FloatingNavBarBottomMargin + FloatingNavBarHeight + 10.dp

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
    val blurHeight = if (statusBarTop > 0.dp) statusBarTop + 14.dp else 28.dp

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
 * Slim bottom progressive blur positioned behind the floating frosted glass bar, gently
 * feathering downward underneath the floating bar to the bottom screen edge.
 */
@Composable
fun BottomProgressiveBlur(
    hazeState: HazeState,
    navBarBottom: Dp,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val backgroundColor = MaterialTheme.colorScheme.background
    // Starts tucked behind the lower-mid region of the floating bar (never a tall curtain above it)
    // and extends downward underneath the floating pill all the way to the screen bottom.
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
 * Floating capsule/pill navigation bar with true frosted glass backdrop blur, specular
 * hairline border, soft elevation, and sliding active-tab pill indicator.
 */
@Composable
fun FloatingGlassNavBar(
    activeTab: VakitTab,
    onSelectTab: (VakitTab) -> Unit,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val pillShape = RoundedCornerShape(32.dp)
    val itemShape = RoundedCornerShape(27.dp)

    val glassStyle = remember(backgroundColor, isDark) {
        val glassSurface = if (isDark) GlassSurfaceDark else GlassSurfaceLight
        HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(glassSurface.copy(alpha = if (isDark) 0.64f else 0.64f)),
            blurRadius = 24.dp,
            noiseFactor = 0.05f,
            fallbackTint = HazeTint(glassSurface.copy(alpha = 0.92f)),
        )
    }

    val specularSheen = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.02f),
                    Color.Transparent,
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.44f),
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                )
            },
        )
    }

    val rimBorderBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(
                    Color.White.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.06f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    LightOutline.copy(alpha = 0.62f),
                )
            },
        )
    }

    val indicatorFill = primaryColor.copy(alpha = if (isDark) 0.18f else 0.13f)
    val indicatorBorder = primaryColor.copy(alpha = if (isDark) 0.24f else 0.18f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .widthIn(max = 360.dp)
            .height(FloatingNavBarHeight)
            .shadow(
                elevation = if (isDark) 16.dp else 12.dp,
                shape = pillShape,
                clip = false,
                ambientColor = if (isDark) GlassShadowDark.copy(alpha = 0.45f) else GlassShadowLight.copy(alpha = 0.14f),
                spotColor = if (isDark) GlassShadowDark.copy(alpha = 0.65f) else GlassShadowLight.copy(alpha = 0.22f),
            )
            .clip(pillShape)
            .hazeEffect(state = hazeState, style = glassStyle)
            .background(specularSheen)
            .border(width = 1.dp, brush = rimBorderBrush, shape = pillShape)
            .padding(horizontal = 6.dp, vertical = 5.dp),
    ) {
        val tabs = VakitTab.entries
        val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val itemWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = itemWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "floating_nav_indicator",
            )

            // Sliding active pill indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(itemWidth)
                    .fillMaxHeight()
                    .clip(itemShape)
                    .background(indicatorFill)
                    .border(width = 0.75.dp, color = indicatorBorder, shape = itemShape),
            )

            // Tab buttons
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .selectableGroup(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = activeTab == tab
                    val icon = when (tab) {
                        VakitTab.TODAY -> Icons.Rounded.Style
                        VakitTab.QAZA -> Icons.Rounded.Inventory2
                        VakitTab.SETTINGS -> Icons.Rounded.Settings
                    }
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) primaryColor else inactiveColor,
                        animationSpec = tween(durationMillis = 180),
                        label = "floating_nav_color_${tab.name}",
                    )
                    val interactionSource = remember(tab) { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(itemShape)
                            .selectable(
                                selected = isSelected,
                                onClick = { onSelectTab(tab) },
                                role = Role.Tab,
                                interactionSource = interactionSource,
                                indication = ripple(
                                    bounded = true,
                                    color = primaryColor,
                                ),
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
