package com.salihkartal.vakit.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.ui.theme.DarkOutline
import com.salihkartal.vakit.ui.theme.GlassShadowDark
import com.salihkartal.vakit.ui.theme.GlassShadowLight
import com.salihkartal.vakit.ui.theme.LightOutline
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme

enum class VakitDockOrientation {
    HORIZONTAL_BOTTOM,
    VERTICAL_START,
}

data class VakitLayoutMetrics(
    val isLandscape: Boolean = false,
    val isCompactHeight: Boolean = false,
    val dockOrientation: VakitDockOrientation = VakitDockOrientation.HORIZONTAL_BOTTOM,
    val screenWidthDp: Dp = 412.dp,
    val screenHeightDp: Dp = 915.dp,
)

val LocalVakitLayoutMetrics = staticCompositionLocalOf { VakitLayoutMetrics() }

fun computeVakitLayoutMetrics(widthDp: Dp, heightDp: Dp): VakitLayoutMetrics {
    val isLandscape = widthDp > heightDp
    val isCompactHeight = heightDp < 500.dp
    val dockOrientation = if (isLandscape) {
        VakitDockOrientation.VERTICAL_START
    } else {
        VakitDockOrientation.HORIZONTAL_BOTTOM
    }
    return VakitLayoutMetrics(
        isLandscape = isLandscape,
        isCompactHeight = isCompactHeight,
        dockOrientation = dockOrientation,
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
    )
}

/**
 * Refined artisanal editorial surface with warm tonal depth, delicate top specular edge,
 * optional vakit-tinted atmospheric edge glow, and precision hairline rim.
 */
@Composable
fun VakitEditorialCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentTint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val shape = RoundedCornerShape(cornerRadius)

    val baseBrush = remember(isDark, surfaceColor, surfaceLow) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    surfaceColor.copy(alpha = 0.98f),
                    surfaceLow.copy(alpha = 0.98f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    surfaceColor,
                    surfaceLow.copy(alpha = 0.86f),
                ),
            )
        }
    }

    val rimBorderBrush = remember(isDark, accentTint) {
        val topRim = when {
            accentTint != null && isDark -> accentTint.copy(alpha = 0.34f)
            accentTint != null -> Color.White.copy(alpha = 0.96f)
            isDark -> Color.White.copy(alpha = 0.14f)
            else -> Color.White.copy(alpha = 0.95f)
        }
        val midRim = when {
            accentTint != null && isDark -> accentTint.copy(alpha = 0.16f)
            accentTint != null -> accentTint.copy(alpha = 0.24f)
            isDark -> DarkOutline.copy(alpha = 0.56f)
            else -> LightOutline.copy(alpha = 0.62f)
        }
        val bottomRim = when {
            accentTint != null && isDark -> DarkOutline.copy(alpha = 0.42f)
            accentTint != null -> accentTint.copy(alpha = 0.16f)
            isDark -> Color.White.copy(alpha = 0.045f)
            else -> LightOutline.copy(alpha = 0.48f)
        }
        Brush.verticalGradient(colors = listOf(topRim, midRim, bottomRim))
    }

    val shadowElevation = if (isDark) 8.dp else 4.dp
    val ambientShadow = if (isDark) GlassShadowDark.copy(alpha = 0.42f) else GlassShadowLight.copy(alpha = 0.07f)
    val spotShadow = if (isDark) GlassShadowDark.copy(alpha = 0.58f) else GlassShadowLight.copy(alpha = 0.11f)

    Column(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = ambientShadow,
                spotColor = spotShadow,
            )
            .clip(shape)
            .background(baseBrush)
            .drawBehind {
                if (size.width <= 0f || size.height <= 0f) return@drawBehind

                // Subtle optional vakit atmospheric corner wash
                if (accentTint != null) {
                    val washRadius = (maxOf(size.width, size.height) * 0.78f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentTint.copy(alpha = if (isDark) 0.13f else 0.085f),
                                accentTint.copy(alpha = if (isDark) 0.04f else 0.025f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.08f, size.height * 0.05f),
                            radius = washRadius,
                        ),
                        radius = washRadius,
                        center = Offset(size.width * 0.08f, size.height * 0.05f),
                    )
                }

                // Delicate top-edge specular gleam for card-stock materiality
                val topGleamHeight = 28.dp.toPx().coerceAtMost(size.height * 0.45f)
                if (topGleamHeight > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.055f else 0.58f),
                                Color.Transparent,
                            ),
                            startY = 0f,
                            endY = topGleamHeight,
                        ),
                        size = size.copy(height = topGleamHeight),
                    )
                }
            }
            .border(
                width = 0.9.dp,
                brush = rimBorderBrush,
                shape = shape,
            ),
        content = content,
    )
}
