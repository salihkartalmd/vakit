package com.salihkartal.vakit.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.data.PrayerStatus
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.MissedTerracottaDark
import com.salihkartal.vakit.ui.theme.MissedTerracottaLight
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.theme.palette
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class TodayContentMode {
    LOADING,
    DECK,
    COMPLETED,
}

internal sealed interface TodayContentState {
    val mode: TodayContentMode

    data object Loading : TodayContentState {
        override val mode: TodayContentMode = TodayContentMode.LOADING
    }

    data class Deck(
        val dateIso: String,
        val pendingPrayers: List<PrayerType>,
        val canUndoSwipe: Boolean,
        val hapticsEnabled: Boolean,
    ) : TodayContentState {
        override val mode: TodayContentMode = TodayContentMode.DECK
    }

    data class Completed(
        val dateIso: String,
        val statuses: Map<PrayerType, PrayerStatus>,
        val prayedCount: Int,
        val missedCount: Int,
        val totalQazaRemaining: Int,
        val canUndoSwipe: Boolean,
    ) : TodayContentState {
        override val mode: TodayContentMode = TodayContentMode.COMPLETED
    }
}

internal fun VakitUiState.toTodayContentState(): TodayContentState {
    if (!isLoaded) return TodayContentState.Loading
    val pending = pendingPrayers
    return if (pending.isNotEmpty()) {
        TodayContentState.Deck(
            dateIso = selectedDateIso,
            pendingPrayers = pending,
            canUndoSwipe = canUndoSwipe,
            hapticsEnabled = state.hapticsEnabled,
        )
    } else {
        val dateIso = selectedDateIso
        TodayContentState.Completed(
            dateIso = dateIso,
            statuses = PrayerType.ordered.associateWith { state.statusFor(dateIso, it) },
            prayedCount = prayedCount,
            missedCount = missedCount,
            totalQazaRemaining = state.totalQazaRemaining,
            canUndoSwipe = canUndoSwipe,
        )
    }
}

private class SnapshotHolder<T>(var value: T? = null)

@Composable
fun TodayScreen(
    uiState: VakitUiState,
    onSwipePrayer: (String, PrayerType, Boolean) -> Unit,
    onUpdatePrayerStatus: (String, PrayerType, PrayerStatus) -> Unit,
    onUndoSwipe: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQazaTab: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val missedColor = if (isDark) MissedTerracottaDark else MissedTerracottaLight
    var editingPrayer by remember(uiState.selectedDateIso) { mutableStateOf<PrayerType?>(null) }

    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    // Snapshot each branch so AnimatedContent's exiting slot never reads an empty or mismatched live uiState.
    val contentState = uiState.toTodayContentState()
    val lastDeckHolder = remember { SnapshotHolder<TodayContentState.Deck>() }
    val lastCompletedHolder = remember { SnapshotHolder<TodayContentState.Completed>() }
    when (contentState) {
        is TodayContentState.Deck -> lastDeckHolder.value = contentState
        is TodayContentState.Completed -> lastCompletedHolder.value = contentState
        TodayContentState.Loading -> Unit
    }
    val deckSnapshot = (contentState as? TodayContentState.Deck) ?: lastDeckHolder.value
    val completedSnapshot = (contentState as? TodayContentState.Completed) ?: lastCompletedHolder.value

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(modifier = Modifier.height(topInset + 10.dp))

        // Top Bar: Date Navigation + Qaza Pool Badge
        TodayTopBar(
            selectedDate = uiState.selectedDate,
            isToday = uiState.isViewingToday,
            canGoForward = uiState.canNavigateForward,
            totalQaza = uiState.state.totalQazaRemaining,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            onJumpToToday = onJumpToToday,
            onOpenQazaTab = onOpenQazaTab,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 6-Vakit Compact Progress Strip
        PrayerStatusStrip(
            dateIso = uiState.selectedDateIso,
            state = uiState.state,
            activePrayer = if (uiState.isLoaded) uiState.pendingPrayers.firstOrNull() else null,
            prayedColor = prayedColor,
            missedColor = missedColor,
            onPrayerClick = { prayer ->
                if (uiState.state.statusFor(uiState.selectedDateIso, prayer) != PrayerStatus.PENDING) {
                    editingPrayer = prayer
                }
            },
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Main Area: Swipe Deck or Day Completed Summary
        AnimatedContent(
            targetState = contentState.mode,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "today_deck_or_summary",
            modifier = Modifier.weight(1f),
        ) { targetMode ->
            when (targetMode) {
                TodayContentMode.LOADING -> {
                    Box(modifier = Modifier.fillMaxSize())
                }

                TodayContentMode.DECK -> {
                    val deck = deckSnapshot
                    if (deck != null && deck.pendingPrayers.isNotEmpty()) {
                        SwipeDeckSection(
                            deck = deck,
                            isInteractive = contentState.mode == TodayContentMode.DECK,
                            bottomPadding = bottomInset,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            onSwipe = onSwipePrayer,
                            onUndo = onUndoSwipe,
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }

                TodayContentMode.COMPLETED -> {
                    val completed = completedSnapshot
                    if (completed != null) {
                        val isInteractive = contentState.mode == TodayContentMode.COMPLETED
                        DayCompletedSummary(
                            completed = completed,
                            bottomPadding = bottomInset,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            onEditPrayer = { prayer ->
                                if (isInteractive) editingPrayer = prayer
                            },
                            onUndoLast = {
                                if (isInteractive) onUndoSwipe()
                            },
                            onOpenQazaTab = {
                                if (isInteractive) onOpenQazaTab()
                            },
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }

    editingPrayer?.let { prayer ->
        val selectedDateIso = uiState.selectedDateIso
        val currentStatus = uiState.state.statusFor(selectedDateIso, prayer)
        EditPrayerStatusDialog(
            prayer = prayer,
            currentStatus = currentStatus,
            prayedColor = prayedColor,
            missedColor = missedColor,
            onSelect = { newStatus ->
                onUpdatePrayerStatus(selectedDateIso, prayer, newStatus)
                editingPrayer = null
            },
            onDismiss = { editingPrayer = null },
        )
    }
}

@Composable
private fun TodayTopBar(
    selectedDate: LocalDate,
    isToday: Boolean,
    canGoForward: Boolean,
    totalQaza: Int,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQazaTab: () -> Unit,
) {
    val turkishLocale = remember { Locale.forLanguageTag("tr-TR") }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM, EEE", turkishLocale) }
    val formattedDate = remember(selectedDate) {
        selectedDate.format(dateFormatter).replaceFirstChar { it.titlecase(turkishLocale) }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Önceki gün",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isToday, onClick = onJumpToToday)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = if (isToday) "Bugün" else "Geçmiş Gün",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            IconButton(
                onClick = onNextDay,
                enabled = canGoForward,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Sonraki gün",
                    tint = if (canGoForward) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    },
                )
            }
        }

        // Quick Qaza Pool Badge
        Surface(
            onClick = onOpenQazaTab,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Kaza: $totalQaza",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun PrayerStatusStrip(
    dateIso: String,
    state: VakitState,
    activePrayer: PrayerType?,
    prayedColor: Color,
    missedColor: Color,
    onPrayerClick: (PrayerType) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PrayerType.ordered.forEach { prayer ->
            val status = state.statusFor(dateIso, prayer)
            val isActive = prayer == activePrayer
            val palette = prayer.palette(isDark)

            val containerColor = when (status) {
                PrayerStatus.PRAYED -> prayedColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                PrayerStatus.MISSED -> missedColor.copy(alpha = if (isDark) 0.22f else 0.14f)
                PrayerStatus.PENDING -> if (isActive) {
                    palette.accent.copy(alpha = if (isDark) 0.22f else 0.15f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                }
            }

            val borderColor = when {
                isActive -> palette.accent
                status == PrayerStatus.PRAYED -> prayedColor.copy(alpha = 0.45f)
                status == PrayerStatus.MISSED -> missedColor.copy(alpha = 0.45f)
                else -> Color.Transparent
            }

            val labelColor = when (status) {
                PrayerStatus.PRAYED -> prayedColor
                PrayerStatus.MISSED -> missedColor
                PrayerStatus.PENDING -> if (isActive) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = status != PrayerStatus.PENDING) {
                        onPrayerClick(prayer)
                    },
                shape = RoundedCornerShape(12.dp),
                color = containerColor,
                border = if (borderColor != Color.Transparent) BorderStroke(1.2.dp, borderColor) else null,
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = prayer.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                when (status) {
                                    PrayerStatus.PRAYED -> prayedColor
                                    PrayerStatus.MISSED -> missedColor
                                    PrayerStatus.PENDING -> if (isActive) palette.accent else MaterialTheme.colorScheme.outline
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun SwipeDeckSection(
    deck: TodayContentState.Deck,
    isInteractive: Boolean,
    bottomPadding: Dp,
    prayedColor: Color,
    missedColor: Color,
    onSwipe: (String, PrayerType, Boolean) -> Unit,
    onUndo: () -> Unit,
) {
    val topPrayer = deck.pendingPrayers.firstOrNull() ?: return
    val density = LocalDensity.current
    val screenWidthPx = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }.coerceAtLeast(1f)
    val swipeThresholdPx = with(density) { 108.dp.toPx() }.coerceAtLeast(1f)
    val haptic = LocalHapticFeedback.current

    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentHapticsEnabled by rememberUpdatedState(deck.hapticsEnabled)
    val currentIsInteractive by rememberUpdatedState(isInteractive)
    val currentScreenWidthPx by rememberUpdatedState(screenWidthPx)
    val currentSwipeThresholdPx by rememberUpdatedState(swipeThresholdPx)

    key(topPrayer, deck.dateIso) {
        val cardScope = rememberCoroutineScope()
        val offsetX = remember { Animatable(0f) }
        val offsetY = remember { Animatable(0f) }
        var isCommitting by remember { mutableStateOf(false) }
        var crossedThreshold by remember { mutableStateOf(false) }

        fun animateCommit(prayed: Boolean) {
            if (!currentIsInteractive || isCommitting) return
            isCommitting = true
            if (currentHapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            cardScope.launch {
                var committed = false
                try {
                    val targetX = if (prayed) {
                        currentScreenWidthPx * 1.35f
                    } else {
                        -currentScreenWidthPx * 1.35f
                    }
                    offsetX.animateTo(
                        targetValue = targetX,
                        animationSpec = tween(durationMillis = 230),
                    )
                    committed = true
                    currentOnSwipe(deck.dateIso, topPrayer, prayed)
                } finally {
                    if (!committed) {
                        isCommitting = false
                    }
                }
            }
        }

        val rawProgress = abs(offsetX.value) / swipeThresholdPx
        val dragProgress = if (rawProgress.isFinite()) rawProgress.coerceIn(0f, 1f) else 0f

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Card Stack
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                val cardHeight = if (maxHeight > 24.dp) {
                    (maxHeight - 24.dp).coerceAtMost(410.dp)
                } else {
                    maxHeight
                }
                val visibleCards = deck.pendingPrayers.take(3)

                // Back cards rendered bottom-up
                for (depth in (visibleCards.size - 1) downTo 1) {
                    val prayer = visibleCards[depth]
                    val baseScale = 1f - (depth * 0.055f)
                    val targetScale = 1f - ((depth - 1) * 0.055f)
                    val animatedScale = baseScale + (targetScale - baseScale) * dragProgress

                    val baseOffsetY = depth * 18f
                    val targetOffsetY = (depth - 1) * 18f
                    val animatedOffsetY = baseOffsetY + (targetOffsetY - baseOffsetY) * dragProgress

                    PrayerCard(
                        prayer = prayer,
                        dragOffsetX = 0f,
                        swipeThresholdPx = swipeThresholdPx,
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardHeight)
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                translationY = animatedOffsetY.dp.toPx()
                                alpha = (1f - depth * 0.14f) + (0.14f * dragProgress)
                            },
                    )
                }

                // Active top swipeable card
                PrayerCard(
                    prayer = topPrayer,
                    dragOffsetX = offsetX.value,
                    swipeThresholdPx = swipeThresholdPx,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .offset {
                            IntOffset(
                                x = if (offsetX.value.isFinite()) offsetX.value.roundToInt() else 0,
                                y = if (offsetY.value.isFinite()) offsetY.value.roundToInt() else 0,
                            )
                        }
                        .graphicsLayer {
                            val rawRotation = (offsetX.value / screenWidthPx) * 14f
                            rotationZ = if (rawRotation.isFinite()) rawRotation else 0f
                        }
                        .pointerInput(topPrayer, deck.dateIso) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                    val threshold = currentSwipeThresholdPx
                                    when {
                                        offsetX.value >= threshold -> animateCommit(prayed = true)
                                        offsetX.value <= -threshold -> animateCommit(prayed = false)
                                        else -> {
                                            crossedThreshold = false
                                            cardScope.launch {
                                                launch {
                                                    offsetX.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium,
                                                        ),
                                                    )
                                                }
                                                launch {
                                                    offsetY.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                onDragCancel = {
                                    if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                    crossedThreshold = false
                                    cardScope.launch {
                                        launch { offsetX.animateTo(0f, spring()) }
                                        launch { offsetY.animateTo(0f, spring()) }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                    change.consume()
                                    val nextX = offsetX.value + dragAmount.x
                                    val nextY = (offsetY.value + dragAmount.y * 0.25f).coerceIn(-60f, 60f)
                                    val nowCrossed = abs(nextX) >= currentSwipeThresholdPx
                                    if (nowCrossed && !crossedThreshold && currentHapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    crossedThreshold = nowCrossed
                                    cardScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        offsetX.snapTo(nextX)
                                        offsetY.snapTo(nextY)
                                    }
                                },
                            )
                        },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tactile Action Row (Missed / Undo / Prayed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPadding.coerceAtLeast(18.dp)),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalIconButton(
                        onClick = { animateCommit(prayed = false) },
                        modifier = Modifier.size(62.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = missedColor.copy(alpha = 0.14f),
                            contentColor = missedColor,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Kılmadım, kazaya ekle",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kaza",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalIconButton(
                        onClick = {
                            if (currentIsInteractive && !isCommitting) currentOnUndo()
                        },
                        enabled = deck.canUndoSwipe,
                        modifier = Modifier.size(48.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = "Geri al",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Geri Al",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = if (deck.canUndoSwipe) 1f else 0.45f,
                        ),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    FilledTonalIconButton(
                        onClick = { animateCommit(prayed = true) },
                        modifier = Modifier.size(62.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = prayedColor.copy(alpha = 0.15f),
                            contentColor = prayedColor,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Kıldım",
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Kıldım",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerCard(
    prayer: PrayerType,
    dragOffsetX: Float,
    swipeThresholdPx: Float,
    prayedColor: Color,
    missedColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = prayer.palette(isDark)
    val safeThreshold = swipeThresholdPx.coerceAtLeast(1f)
    val rightStrength = if (dragOffsetX.isFinite()) (dragOffsetX / safeThreshold).coerceIn(0f, 1f) else 0f
    val leftStrength = if (dragOffsetX.isFinite()) (-dragOffsetX / safeThreshold).coerceIn(0f, 1f) else 0f

    val borderStroke = when {
        rightStrength > 0.12f -> BorderStroke(2.5.dp, prayedColor.copy(alpha = rightStrength))
        leftStrength > 0.12f -> BorderStroke(2.5.dp, missedColor.copy(alpha = leftStrength))
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(30.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        border = borderStroke,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(palette.gradientStart, palette.gradientEnd),
                        start = Offset(0f, 0f),
                        end = Offset(900f, 1200f),
                    ),
                ),
        ) {
            // Subtle architectural / celestial horizon motif
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val glowCenter = when (prayer) {
                    PrayerType.SABAH -> Offset(size.width * 0.5f, size.height * 0.88f)
                    PrayerType.OGLE -> Offset(size.width * 0.5f, size.height * 0.18f)
                    PrayerType.IKINDI -> Offset(size.width * 0.78f, size.height * 0.32f)
                    PrayerType.AKSAM -> Offset(size.width * 0.5f, size.height * 0.85f)
                    PrayerType.YATSI -> Offset(size.width * 0.8f, size.height * 0.22f)
                    PrayerType.VITIR -> Offset(size.width * 0.5f, size.height * 0.26f)
                }
                val glowRadius = (size.width * 0.65f).coerceAtLeast(1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.subtleGlow.copy(alpha = 0.28f),
                            Color.Transparent,
                        ),
                        center = glowCenter,
                        radius = glowRadius,
                    ),
                    radius = glowRadius,
                    center = glowCenter,
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.width * 0.42f,
                    center = glowCenter,
                    style = Stroke(width = 1.5.dp.toPx()),
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.05f),
                    radius = size.width * 0.60f,
                    center = glowCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            // Soft tint wash during swipe
            if (rightStrength > 0.05f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(prayedColor.copy(alpha = rightStrength * 0.20f)),
                )
            } else if (leftStrength > 0.05f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(missedColor.copy(alpha = leftStrength * 0.22f)),
                )
            }

            // Card Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(26.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Header pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "${prayer.orderIndex + 1} / ${PrayerType.ordered.size}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }

                    Text(
                        text = prayer.phaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }

                // Center Prayer Identity
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.size(76.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = prayer.icon(),
                                contentDescription = prayer.displayName,
                                tint = Color.White,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Text(
                        text = prayer.displayName,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.18f),
                    ) {
                        Text(
                            text = prayer.rakatLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }

                // Bottom Swipe Hints
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Kılmadım",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "Kıldım",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            // Dynamic Directional Stamp Overlays
            if (rightStrength > 0.12f) {
                SwipeStamp(
                    label = "KILINDI",
                    color = prayedColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 68.dp, start = 24.dp)
                        .alpha(rightStrength)
                        .graphicsLayer { rotationZ = -10f },
                )
            }

            if (leftStrength > 0.12f) {
                SwipeStamp(
                    label = "KAZAYA EKLE",
                    color = missedColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 68.dp, end = 24.dp)
                        .alpha(leftStrength)
                        .graphicsLayer { rotationZ = 10f },
                )
            }
        }
    }
}

@Composable
private fun SwipeStamp(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.Black.copy(alpha = 0.32f),
        border = BorderStroke(2.dp, color),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.2.sp),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun DayCompletedSummary(
    completed: TodayContentState.Completed,
    bottomPadding: Dp,
    prayedColor: Color,
    missedColor: Color,
    onEditPrayer: (PrayerType) -> Unit,
    onUndoLast: () -> Unit,
    onOpenQazaTab: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val allPrayed = completed.missedCount == 0

    key(completed.dateIso) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding.coerceAtLeast(12.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
        // Hero completion banner
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (allPrayed) {
                prayedColor.copy(alpha = if (isDark) 0.18f else 0.11f)
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (allPrayed) prayedColor.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (allPrayed) prayedColor else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (allPrayed) "Günün tamamı kılındı" else "Günün kartları tamamlandı",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${completed.prayedCount} kılındı · ${completed.missedCount} kazaya eklendi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (completed.missedCount > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = onOpenQazaTab,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kaza Havuzunu Gör (${completed.totalQazaRemaining})")
                    }
                }
            }
        }

        // Breakdown list (tappable to edit)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "Vakit özeti · değiştirmek için dokun",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                )

                PrayerType.ordered.forEach { prayer ->
                    val status = completed.statuses[prayer] ?: PrayerStatus.PENDING
                    val palette = prayer.palette(isDark)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditPrayer(prayer) }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent),
                            )
                            Column {
                                Text(
                                    text = prayer.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = prayer.rakatLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        val (chipText, chipColor) = when (status) {
                            PrayerStatus.PRAYED -> "Kılındı" to prayedColor
                            PrayerStatus.MISSED -> "Kazada" to missedColor
                            PrayerStatus.PENDING -> "Bekliyor" to MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = chipColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelMedium,
                                color = chipColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        if (completed.canUndoSwipe) {
            TextButton(
                onClick = onUndoLast,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Son kartı geri al")
            }
        }
        }
    }
}

@Composable
private fun EditPrayerStatusDialog(
    prayer: PrayerType,
    currentStatus: PrayerStatus,
    prayedColor: Color,
    missedColor: Color,
    onSelect: (PrayerStatus) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${prayer.displayName} durumunu değiştir") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Değişiklik kaza havuzunu da otomatik olarak günceller.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { onSelect(PrayerStatus.PRAYED) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = currentStatus != PrayerStatus.PRAYED,
                    colors = ButtonDefaults.buttonColors(containerColor = prayedColor),
                ) {
                    Text("Kılındı olarak işaretle")
                }
                Button(
                    onClick = { onSelect(PrayerStatus.MISSED) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = currentStatus != PrayerStatus.MISSED,
                    colors = ButtonDefaults.buttonColors(containerColor = missedColor),
                ) {
                    Text("Kılınmadı (Kaza havuzuna +1)")
                }
                OutlinedButton(
                    onClick = { onSelect(PrayerStatus.PENDING) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Kartı tekrar sıraya al")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        },
    )
}

fun PrayerType.icon(): ImageVector = when (this) {
    PrayerType.SABAH -> Icons.Rounded.WbTwilight
    PrayerType.OGLE -> Icons.Rounded.WbSunny
    PrayerType.IKINDI -> Icons.Rounded.WbSunny
    PrayerType.AKSAM -> Icons.Rounded.WbTwilight
    PrayerType.YATSI -> Icons.Rounded.NightsStay
    PrayerType.VITIR -> Icons.Rounded.Bedtime
}

@Preview(showBackground = true, name = "Bugün - Açık Tema")
@Composable
private fun TodayScreenPreviewLight() {
    VakitTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            TodayScreen(
                uiState = VakitUiState(
                    state = VakitState(
                        qazaPool = mapOf(
                            PrayerType.SABAH to 12,
                            PrayerType.OGLE to 15,
                            PrayerType.IKINDI to 14,
                            PrayerType.AKSAM to 10,
                            PrayerType.YATSI to 16,
                            PrayerType.VITIR to 16,
                        ),
                    ),
                    isLoaded = true,
                ),
                onSwipePrayer = { _, _, _ -> },
                onUpdatePrayerStatus = { _, _, _ -> },
                onUndoSwipe = {},
                onPreviousDay = {},
                onNextDay = {},
                onJumpToToday = {},
                onOpenQazaTab = {},
            )
        }
    }
}
