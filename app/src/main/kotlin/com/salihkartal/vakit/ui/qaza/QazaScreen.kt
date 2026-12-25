package com.salihkartal.vakit.ui.qaza

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.PrayerEmblem
import com.salihkartal.vakit.ui.components.VakitEditorialCard
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.VakitDisplayFontFamily
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.theme.palette
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun QazaScreen(
    uiState: VakitUiState,
    onCompleteSingleQaza: (PrayerType) -> Unit,
    onCompleteFullDayQaza: () -> Unit,
    onSetExactQaza: (PrayerType, Int) -> Unit,
    onApplyCalculatedQaza: (Map<PrayerType, Int>, QazaApplyMode) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isDark = LocalIsDarkTheme.current
    val layout = LocalVakitLayoutMetrics.current
    val layoutDirection = LocalLayoutDirection.current
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val haptic = LocalHapticFeedback.current
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")) }

    var showCalculator by remember { mutableStateOf(false) }
    var editingPrayer by remember { mutableStateOf<PrayerType?>(null) }

    val state = uiState.state
    val totalRemaining = state.totalQazaRemaining
    val approxDays = totalRemaining / PrayerType.ordered.size
    val completedToday = state.completedQazaOn(uiState.todayDateIso)
    val nonZeroPrayersCount = PrayerType.ordered.count { state.qazaCountFor(it) > 0 }
    val poolCounts = remember(state.qazaPool) {
        PrayerType.ordered.associateWith { state.qazaCountFor(it) }
    }

    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    val triggerHaptic = {
        if (state.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    if (layout.isLandscape) {
        val useTwoColumnGrid = layout.screenWidthDp >= 740.dp
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(
                    start = startInset + 14.dp,
                    end = endInset + 16.dp,
                    top = topInset + 6.dp,
                    bottom = bottomInset + 6.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Left Pane (~42% width): Header + Hero Vault Card
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QazaHeader(compact = true)

                KazaVaultHeroCard(
                    totalRemaining = totalRemaining,
                    approxDays = approxDays,
                    completedToday = completedToday,
                    nonZeroPrayersCount = nonZeroPrayersCount,
                    poolCounts = poolCounts,
                    numberFormat = numberFormat,
                    isDark = isDark,
                    compact = true,
                    onOpenCalculator = { showCalculator = true },
                    onCompleteFullDay = {
                        triggerHaptic()
                        onCompleteFullDayQaza()
                    },
                )
            }

            // Right Pane (~58% width): Section Header + 6 Prayer Vakit Grid / List
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VakitPoolSectionHeader(compact = true)

                if (useTwoColumnGrid) {
                    val prayerPairs = remember { PrayerType.ordered.chunked(2) }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(prayerPairs, key = { pair -> pair.joinToString("_") { it.name } }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { prayer ->
                                    val count = state.qazaCountFor(prayer)
                                    val palette = prayer.palette(isDark)
                                    PrayerQazaGridTile(
                                        prayer = prayer,
                                        count = count,
                                        numberFormat = numberFormat,
                                        accentColor = palette.accent,
                                        prayedColor = prayedColor,
                                        isDark = isDark,
                                        onDecrement = {
                                            triggerHaptic()
                                            onCompleteSingleQaza(prayer)
                                        },
                                        onEdit = { editingPrayer = prayer },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(PrayerType.ordered, key = { it.name }) { prayer ->
                            val count = state.qazaCountFor(prayer)
                            val palette = prayer.palette(isDark)
                            PrayerQazaRowCard(
                                prayer = prayer,
                                count = count,
                                numberFormat = numberFormat,
                                accentColor = palette.accent,
                                prayedColor = prayedColor,
                                isDark = isDark,
                                onDecrement = {
                                    triggerHaptic()
                                    onCompleteSingleQaza(prayer)
                                },
                                onEdit = { editingPrayer = prayer },
                            )
                        }
                    }
                }
            }
        }
    } else {
        // Portrait Layout
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = startInset + 20.dp,
                end = endInset + 20.dp,
                top = topInset + 14.dp,
                bottom = bottomInset + 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                QazaHeader(compact = false)
            }

            item(key = "hero") {
                KazaVaultHeroCard(
                    totalRemaining = totalRemaining,
                    approxDays = approxDays,
                    completedToday = completedToday,
                    nonZeroPrayersCount = nonZeroPrayersCount,
                    poolCounts = poolCounts,
                    numberFormat = numberFormat,
                    isDark = isDark,
                    compact = false,
                    onOpenCalculator = { showCalculator = true },
                    onCompleteFullDay = {
                        triggerHaptic()
                        onCompleteFullDayQaza()
                    },
                )
            }

            item(key = "section_header") {
                VakitPoolSectionHeader(
                    compact = false,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            items(PrayerType.ordered, key = { it.name }) { prayer ->
                val count = state.qazaCountFor(prayer)
                val palette = prayer.palette(isDark)

                PrayerQazaRowCard(
                    prayer = prayer,
                    count = count,
                    numberFormat = numberFormat,
                    accentColor = palette.accent,
                    prayedColor = prayedColor,
                    isDark = isDark,
                    onDecrement = {
                        triggerHaptic()
                        onCompleteSingleQaza(prayer)
                    },
                    onEdit = { editingPrayer = prayer },
                )
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }

    if (showCalculator) {
        QazaCalculatorSheet(
            currentPool = state.qazaPool,
            onApply = { additions, mode ->
                onApplyCalculatedQaza(additions, mode)
                showCalculator = false
            },
            onDismiss = { showCalculator = false },
        )
    }

    editingPrayer?.let { prayer ->
        EditSingleQazaDialog(
            prayer = prayer,
            currentCount = state.qazaCountFor(prayer),
            onSave = { newValue ->
                onSetExactQaza(prayer, newValue)
                editingPrayer = null
            },
            onDismiss = { editingPrayer = null },
        )
    }
}

@Composable
private fun QazaHeader(
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = "Kaza Havuzu",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = VakitDisplayFontFamily,
                fontSize = if (compact) 23.sp else 28.sp,
                lineHeight = if (compact) 28.sp else 34.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun VakitPoolSectionHeader(
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Vakit Bazlı Havuz",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 14.sp else 16.sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = if (compact) "Sayıya dokun · düzenle" else "Düzenlemek için sayıya dokun",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun KazaVaultHeroCard(
    totalRemaining: Int,
    approxDays: Int,
    completedToday: Int,
    nonZeroPrayersCount: Int,
    poolCounts: Map<PrayerType, Int>,
    numberFormat: NumberFormat,
    isDark: Boolean,
    compact: Boolean,
    onOpenCalculator: () -> Unit,
    onCompleteFullDay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(if (compact) 24.dp else 28.dp)
    val gradientColors = if (isDark) {
        listOf(
            Color(0xFF0E1D1C),
            Color(0xFF152C29),
            Color(0xFF0B1418),
        )
    } else {
        listOf(
            Color(0xFF11352D),
            Color(0xFF18493E),
            Color(0xFF0E2924),
        )
    }
    val outerBorderColor = if (isDark) Color(0x3D7FD4B8) else Color(0x38EFE3C8)
    val innerRimColor = if (isDark) Color(0x16E8D19A) else Color(0x1EFFFFFF)
    val ivoryPrimary = Color(0xFFF7F4EC)
    val ivorySecondary = Color(0xFFC5DBD3)
    val mintHighlight = Color(0xFF7BE8B4)

    val calcInteraction = remember { MutableInteractionSource() }
    val calcPressed by calcInteraction.collectIsPressedAsState()
    val calcScale by animateFloatAsState(
        targetValue = if (calcPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "calcButtonScale",
    )

    val fullDayInteraction = remember { MutableInteractionSource() }
    val fullDayPressed by fullDayInteraction.collectIsPressedAsState()
    val fullDayScale by animateFloatAsState(
        targetValue = if (fullDayPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "fullDayButtonScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                brush = Brush.linearGradient(colors = gradientColors),
            )
            .border(1.dp, outerBorderColor, cardShape),
    ) {
        // Architectural Astrolabe Arc Watermark
        Canvas(modifier = Modifier.matchParentSize()) {
            val anchor = Offset(size.width * 0.87f, size.height * 0.28f)
            val baseRadius = min(size.width, size.height) * 0.66f
            val goldTone = if (isDark) Color(0xFFE6C682) else Color(0xFFF2DCAA)
            val emeraldTone = if (isDark) Color(0xFF6CD6B2) else Color(0xFF8BE2C6)

            // Soft zenith ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        goldTone.copy(alpha = if (isDark) 0.13f else 0.15f),
                        emeraldTone.copy(alpha = if (isDark) 0.06f else 0.07f),
                        Color.Transparent,
                    ),
                    center = anchor,
                    radius = baseRadius * 1.45f,
                ),
                center = anchor,
                radius = baseRadius * 1.45f,
            )

            // Specular top-left sheen
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.05f else 0.09f),
                        Color.Transparent,
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.55f, size.height * 0.6f),
                ),
            )

            // Concentric astrolabe rings
            val ringRadii = listOf(0.42f, 0.72f, 1.0f)
            ringRadii.forEachIndexed { idx, factor ->
                val r = baseRadius * factor
                drawCircle(
                    color = goldTone.copy(alpha = if (idx == 1) 0.14f else 0.09f),
                    radius = r,
                    center = anchor,
                    style = Stroke(width = if (idx == 1) 1.dp.toPx() else 0.75.dp.toPx()),
                )
            }

            // Engraved degree tick marks on outer meridian ring
            val tickRadius = baseRadius * 1.0f
            for (deg in 0 until 360 step 10) {
                val rad = deg * (PI / 180.0)
                val isMajor = deg % 30 == 0
                val innerR = tickRadius - (if (isMajor) 7.dp.toPx() else 3.5.dp.toPx())
                val startPt = Offset(
                    x = anchor.x + (cos(rad) * innerR).toFloat(),
                    y = anchor.y + (sin(rad) * innerR).toFloat(),
                )
                val endPt = Offset(
                    x = anchor.x + (cos(rad) * tickRadius).toFloat(),
                    y = anchor.y + (sin(rad) * tickRadius).toFloat(),
                )
                drawLine(
                    color = goldTone.copy(alpha = if (isMajor) 0.19f else 0.10f),
                    start = startPt,
                    end = endPt,
                    strokeWidth = if (isMajor) 1.1.dp.toPx() else 0.7.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Sweeping meridian arc across upper-right vault
            val arcRadius = baseRadius * 1.32f
            drawArc(
                color = emeraldTone.copy(alpha = 0.13f),
                startAngle = 110f,
                sweepAngle = 135f,
                useCenter = false,
                topLeft = Offset(anchor.x - arcRadius, anchor.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round),
            )

            // Delicate 8-ray compass node at focal point
            val rayLen = baseRadius * 0.18f
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                val len = if (i % 2 == 0) rayLen else rayLen * 0.62f
                drawLine(
                    color = goldTone.copy(alpha = 0.22f),
                    start = anchor,
                    end = Offset(
                        x = anchor.x + (cos(angle) * len).toFloat(),
                        y = anchor.y + (sin(angle) * len).toFloat(),
                    ),
                    strokeWidth = 0.9.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(
                color = goldTone.copy(alpha = 0.35f),
                radius = 2.5.dp.toPx(),
                center = anchor,
            )
        }

        // Delicate inner architectural rim
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(5.dp)
                .border(0.75.dp, innerRimColor, RoundedCornerShape(if (compact) 20.dp else 23.dp)),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 16.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 11.dp else 15.dp),
        ) {
            // Top overline + Today celebration pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "TOPLAM KALAN KAZA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.1.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = ivorySecondary.copy(alpha = 0.88f),
                )

                if (completedToday > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = mintHighlight.copy(alpha = 0.16f),
                        border = BorderStroke(0.75.dp, mintHighlight.copy(alpha = 0.36f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = mintHighlight,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Bugün -$completedToday",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = mintHighlight,
                            )
                        }
                    }
                } else if (totalRemaining == 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = mintHighlight.copy(alpha = 0.16f),
                        border = BorderStroke(0.75.dp, mintHighlight.copy(alpha = 0.34f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = mintHighlight,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Tertemiz",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = mintHighlight,
                            )
                        }
                    }
                }
            }

            // Big Editorial Serif Counter with Smooth Vertical Rolling Digit Animation
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RollingVaultCounter(
                    value = totalRemaining,
                    numberFormat = numberFormat,
                    color = ivoryPrimary,
                    compact = compact,
                )

                Text(
                    text = if (totalRemaining == 0) {
                        "Havuzun tertemiz · kaza borcu görünmüyor"
                    } else {
                        "Yaklaşık ${numberFormat.format(approxDays)} tam gün (${PrayerType.ordered.size} vakit)"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = ivorySecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 6-Vakit Proportional Ribbon Bar
            QazaProportionalRibbon(
                poolCounts = poolCounts,
                totalRemaining = totalRemaining,
                compact = compact,
            )

            // Tactile Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenCalculator,
                    interactionSource = calcInteraction,
                    modifier = Modifier
                        .weight(0.95f)
                        .graphicsLayer {
                            scaleX = calcScale
                            scaleY = calcScale
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color(0xFF69C5A8) else Color(0xFFF6F1E6),
                        contentColor = Color(0xFF0E2A23),
                    ),
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 8.dp else 12.dp,
                        vertical = if (compact) 10.dp else 12.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                    )
                    Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                    Text(
                        text = "Kaza Hesapla",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onCompleteFullDay,
                    enabled = nonZeroPrayersCount > 0,
                    interactionSource = fullDayInteraction,
                    modifier = Modifier
                        .weight(1.05f)
                        .graphicsLayer {
                            scaleX = fullDayScale
                            scaleY = fullDayScale
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = if (nonZeroPrayersCount > 0) 0.12f else 0.05f),
                        contentColor = ivoryPrimary,
                        disabledContainerColor = Color.White.copy(alpha = 0.04f),
                        disabledContentColor = ivorySecondary.copy(alpha = 0.42f),
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (nonZeroPrayersCount > 0) {
                            Color.White.copy(alpha = 0.28f)
                        } else {
                            Color.White.copy(alpha = 0.10f)
                        },
                    ),
                    contentPadding = PaddingValues(
                        horizontal = if (compact) 8.dp else 12.dp,
                        vertical = if (compact) 10.dp else 12.dp,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 15.dp else 17.dp),
                    )
                    Spacer(modifier = Modifier.width(if (compact) 4.dp else 6.dp))
                    Text(
                        text = if (nonZeroPrayersCount > 0) {
                            "1 Gün Düş (-$nonZeroPrayersCount)"
                        } else {
                            "1 Gün Düş"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RollingVaultCounter(
    value: Int,
    numberFormat: NumberFormat,
    color: Color,
    compact: Boolean,
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val rollingDown = targetState < initialState
            val enter = slideInVertically(
                animationSpec = tween(durationMillis = 280),
            ) { height -> if (rollingDown) -height / 2 else height / 2 } +
                fadeIn(animationSpec = tween(durationMillis = 220)) +
                scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = 240))

            val exit = slideOutVertically(
                animationSpec = tween(durationMillis = 240),
            ) { height -> if (rollingDown) height / 2 else -height / 2 } +
                fadeOut(animationSpec = tween(durationMillis = 170))

            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        label = "rollingTotalQazaCounter",
    ) { targetCount ->
        Text(
            text = numberFormat.format(targetCount),
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = VakitDisplayFontFamily,
                fontSize = if (compact) 36.sp else 46.sp,
                lineHeight = if (compact) 40.sp else 52.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.8).sp,
                fontFeatureSettings = "tnum",
            ),
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
private fun QazaProportionalRibbon(
    poolCounts: Map<PrayerType, Int>,
    totalRemaining: Int,
    compact: Boolean,
) {
    val activePrayers = remember(poolCounts) {
        PrayerType.ordered.filter { (poolCounts[it] ?: 0) > 0 }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
    ) {
        if (totalRemaining == 0 || activePrayers.isEmpty()) {
            // Calm serene emerald complete state
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 7.dp else 9.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF47C98F),
                                Color(0xFF83EBC0),
                                Color(0xFF4AD18E),
                            ),
                        ),
                    ),
            )
            Text(
                text = "Tüm vakitler dengede · kaza bakiyesi sıfır",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 10.sp else 11.sp),
                color = Color(0xFFA9DEC9),
            )
        } else {
            // 6-Vakit segmented proportional pill bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 8.dp else 10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .padding(1.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                activePrayers.forEach { prayer ->
                    val count = poolCounts[prayer] ?: 0
                    val targetShare = (count.toFloat() / totalRemaining.toFloat()).coerceAtLeast(0.035f)
                    val animatedShare by animateFloatAsState(
                        targetValue = targetShare,
                        animationSpec = spring(
                            dampingRatio = 0.8f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "ribbonShare_${prayer.name}",
                    )
                    // Use darkTheme = true palette accent so every vakit pops cleanly on the deep hero card
                    val accent = prayer.palette(darkTheme = true).accent
                    Box(
                        modifier = Modifier
                            .weight(animatedShare.coerceAtLeast(0.001f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        accent,
                                        accent.copy(alpha = 0.80f),
                                    ),
                                ),
                            ),
                    )
                }
            }

            // Compact dot legend for all 6 vakits
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrayerType.ordered.forEach { prayer ->
                    val count = poolCounts[prayer] ?: 0
                    val isActive = count > 0
                    val accent = prayer.palette(darkTheme = true).accent
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.5.dp else 3.5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (compact) 5.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (isActive) accent else Color.White.copy(alpha = 0.22f)),
                        )
                        Text(
                            text = prayer.shortName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compact) 9.5.sp else 10.5.sp,
                                letterSpacing = 0.sp,
                                fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                            ),
                            color = if (isActive) {
                                Color(0xFFE5EFEA)
                            } else {
                                Color(0xFFC5DBD3).copy(alpha = 0.40f)
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerQazaRowCard(
    prayer: PrayerType,
    count: Int,
    numberFormat: NumberFormat,
    accentColor: Color,
    prayedColor: Color,
    isDark: Boolean,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isComplete = count == 0
    val cardAccent by animateColorAsState(
        targetValue = if (isComplete) prayedColor else accentColor,
        animationSpec = tween(durationMillis = 280),
        label = "rowAccent_${prayer.name}",
    )

    val decrementInteraction = remember { MutableInteractionSource() }
    val decrementPressed by decrementInteraction.collectIsPressedAsState()
    val decrementScale by animateFloatAsState(
        targetValue = if (decrementPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "decrementScale_${prayer.name}",
    )

    VakitEditorialCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        accentTint = cardAccent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                PrayerEmblem(
                    prayer = prayer,
                    size = 42.dp,
                    onDarkCard = false,
                )

                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = prayer.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isComplete) "Kaza borcu yok" else prayer.rakatLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = if (isComplete) {
                            prayedColor.copy(alpha = 0.90f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Tappable tabular count pill
                EditableCountPill(
                    count = count,
                    numberFormat = numberFormat,
                    prayedColor = prayedColor,
                    isDark = isDark,
                    compact = false,
                    onClick = onEdit,
                )

                // Tactile spring-pressed -1 Kıldım pill or calm completed badge
                if (isComplete) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = prayedColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                        border = BorderStroke(0.75.dp, prayedColor.copy(alpha = 0.28f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Tamamlandı",
                                tint = prayedColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Tamam",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = prayedColor,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onDecrement,
                        interactionSource = decrementInteraction,
                        shape = RoundedCornerShape(14.dp),
                        color = prayedColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                        border = BorderStroke(1.dp, prayedColor.copy(alpha = if (isDark) 0.36f else 0.28f)),
                        modifier = Modifier.graphicsLayer {
                            scaleX = decrementScale
                            scaleY = decrementScale
                        },
                    ) {
                        Text(
                            text = "-1 Kıldım",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = prayedColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerQazaGridTile(
    prayer: PrayerType,
    count: Int,
    numberFormat: NumberFormat,
    accentColor: Color,
    prayedColor: Color,
    isDark: Boolean,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isComplete = count == 0
    val cardAccent by animateColorAsState(
        targetValue = if (isComplete) prayedColor else accentColor,
        animationSpec = tween(durationMillis = 280),
        label = "tileAccent_${prayer.name}",
    )

    val decrementInteraction = remember { MutableInteractionSource() }
    val decrementPressed by decrementInteraction.collectIsPressedAsState()
    val decrementScale by animateFloatAsState(
        targetValue = if (decrementPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "tileDecrementScale_${prayer.name}",
    )

    VakitEditorialCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        accentTint = cardAccent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Top Row: Emblem + Name + Rakat
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                PrayerEmblem(
                    prayer = prayer,
                    size = 32.dp,
                    onDarkCard = false,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = prayer.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isComplete) "Tamamlandı" else prayer.rakatLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (isComplete) {
                            prayedColor.copy(alpha = 0.90f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Bottom Row: Compact clickable count pill + -1 Kıldım pill (no 48dp Surface inflation)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditableCountPill(
                    count = count,
                    numberFormat = numberFormat,
                    prayedColor = prayedColor,
                    isDark = isDark,
                    compact = true,
                    onClick = onEdit,
                )

                Spacer(modifier = Modifier.weight(1f))

                if (isComplete) {
                    val completeShape = RoundedCornerShape(10.dp)
                    Row(
                        modifier = Modifier
                            .clip(completeShape)
                            .background(prayedColor.copy(alpha = if (isDark) 0.16f else 0.12f))
                            .border(0.75.dp, prayedColor.copy(alpha = 0.28f), completeShape)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Tamamlandı",
                            tint = prayedColor,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "Tamam",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = prayedColor,
                            maxLines = 1,
                        )
                    }
                } else {
                    val decrementShape = RoundedCornerShape(10.dp)
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = decrementScale
                                scaleY = decrementScale
                            }
                            .clip(decrementShape)
                            .background(prayedColor.copy(alpha = if (isDark) 0.20f else 0.13f))
                            .border(1.dp, prayedColor.copy(alpha = if (isDark) 0.36f else 0.28f), decrementShape)
                            .clickable(
                                interactionSource = decrementInteraction,
                                indication = LocalIndication.current,
                                role = Role.Button,
                                onClick = onDecrement,
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "-1 Kıldım",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = prayedColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditableCountPill(
    count: Int,
    numberFormat: NumberFormat,
    prayedColor: Color,
    isDark: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val isComplete = count == 0
    val pillShape = RoundedCornerShape(if (compact) 10.dp else 13.dp)
    val bgColor = if (isComplete) {
        prayedColor.copy(alpha = if (isDark) 0.12f else 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.65f)
    }
    val borderColor = if (isComplete) {
        prayedColor.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }

    val pillContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 11.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AnimatedContent(
                targetState = count,
                transitionSpec = {
                    val down = targetState < initialState
                    (slideInVertically(tween(220)) { if (down) -it / 2 else it / 2 } + fadeIn(tween(180)))
                        .togetherWith(
                            slideOutVertically(tween(180)) { if (down) it / 2 else -it / 2 } + fadeOut(tween(140)),
                        )
                        .using(SizeTransform(clip = false))
                },
                label = "pillCountRoll",
            ) { target ->
                Text(
                    text = numberFormat.format(target),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = if (compact) 13.sp else 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (target == 0) prayedColor else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = "Düzenle",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                modifier = Modifier.size(if (compact) 11.dp else 12.5.dp),
            )
        }
    }

    if (compact) {
        Box(
            modifier = Modifier
                .clip(pillShape)
                .background(bgColor)
                .border(0.75.dp, borderColor, pillShape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            pillContent()
        }
    } else {
        Surface(
            onClick = onClick,
            shape = pillShape,
            color = bgColor,
            border = BorderStroke(0.75.dp, borderColor),
        ) {
            pillContent()
        }
    }
}

@Composable
private fun EditSingleQazaDialog(
    prayer: PrayerType,
    currentCount: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var inputText by remember(currentCount) { mutableStateOf(currentCount.toString()) }
    val parsed = inputText.toIntOrNull()?.coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrayerEmblem(
                    prayer = prayer,
                    size = 36.dp,
                    onDarkCard = false,
                )
                Column {
                    Text(
                        text = "${prayer.displayName} kaza sayısı",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = VakitDisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Text(
                        text = prayer.rakatLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        inputText = digits
                    },
                    label = { Text("Kalan kaza adedi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold,
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(-10, -1, 1, 10).forEach { delta ->
                        OutlinedButton(
                            onClick = {
                                val next = ((parsed ?: 0) + delta).coerceAtLeast(0)
                                inputText = next.toString()
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(
                                text = if (delta > 0) "+$delta" else "$delta",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsed ?: 0) },
                enabled = parsed != null,
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}

@Preview(showBackground = true, name = "Kaza Havuzu - Açık Tema")
@Composable
private fun QazaScreenPreview() {
    VakitTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            QazaScreen(
                uiState = VakitUiState(
                    state = VakitState(
                        qazaPool = mapOf(
                            PrayerType.SABAH to 42,
                            PrayerType.OGLE to 38,
                            PrayerType.IKINDI to 45,
                            PrayerType.AKSAM to 27,
                            PrayerType.YATSI to 51,
                            PrayerType.VITIR to 51,
                        ),
                        qazaCompletedTodayDate = java.time.LocalDate.now().toString(),
                        qazaCompletedTodayCount = 3,
                    ),
                    isLoaded = true,
                ),
                onCompleteSingleQaza = {},
                onCompleteFullDayQaza = {},
                onSetExactQaza = { _, _ -> },
                onApplyCalculatedQaza = { _, _ -> },
            )
        }
    }
}
