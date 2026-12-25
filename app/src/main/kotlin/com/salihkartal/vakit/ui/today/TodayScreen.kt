package com.salihkartal.vakit.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.data.PrayerStatus
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.PrayerCelestialCanvas
import com.salihkartal.vakit.ui.components.PrayerEmblem
import com.salihkartal.vakit.ui.components.VakitEditorialCard
import com.salihkartal.vakit.ui.components.computeVakitLayoutMetrics
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.MissedTerracottaDark
import com.salihkartal.vakit.ui.theme.MissedTerracottaLight
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.VakitDisplayFontFamily
import com.salihkartal.vakit.ui.theme.VakitSansFontFamily
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.theme.palette
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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
    val layout = LocalVakitLayoutMetrics.current
    val layoutDirection = LocalLayoutDirection.current
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val missedColor = if (isDark) MissedTerracottaDark else MissedTerracottaLight
    var editingPrayer by remember(uiState.selectedDateIso) { mutableStateOf<PrayerType?>(null) }

    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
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

    // Living atmospheric tint breathing smoothly from Sabah -> Öğle -> İkindi -> Akşam -> Yatsı -> Vitir
    val activeTopPrayer = (contentState as? TodayContentState.Deck)?.pendingPrayers?.firstOrNull()
    val activePalette = activeTopPrayer?.palette(isDark)
    val targetBackdropColor = when {
        activePalette != null -> activePalette.ambientBackdrop
        contentState is TodayContentState.Completed && contentState.missedCount == 0 ->
            prayedColor.copy(alpha = if (isDark) 0.16f else 0.10f)
        contentState is TodayContentState.Completed ->
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.12f else 0.08f)
        else -> Color.Transparent
    }
    val targetHaloColor = when {
        activePalette != null -> activePalette.subtleGlow.copy(alpha = if (isDark) 0.11f else 0.16f)
        contentState is TodayContentState.Completed && contentState.missedCount == 0 ->
            prayedColor.copy(alpha = if (isDark) 0.11f else 0.09f)
        else -> Color.Transparent
    }

    val animatedBackdrop by animateColorAsState(
        targetValue = targetBackdropColor,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "today_ambient_backdrop",
    )
    val animatedHalo by animateColorAsState(
        targetValue = targetHaloColor,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "today_ambient_halo",
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed atmospheric radial tint painted behind everything (and captured by Haze!)
        TodayAtmosphericBackdrop(
            primaryTint = animatedBackdrop,
            secondaryHalo = animatedHalo,
            isDark = isDark,
            isLandscape = layout.isLandscape,
            modifier = Modifier.fillMaxSize(),
        )

        if (layout.isLandscape) {
            TodayLandscapeShell(
                uiState = uiState,
                contentState = contentState,
                deckSnapshot = deckSnapshot,
                completedSnapshot = completedSnapshot,
                startInset = startInset,
                endInset = endInset,
                topInset = topInset,
                bottomInset = bottomInset,
                prayedColor = prayedColor,
                missedColor = missedColor,
                onSwipePrayer = onSwipePrayer,
                onUndoSwipe = onUndoSwipe,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onJumpToToday = onJumpToToday,
                onOpenQazaTab = onOpenQazaTab,
                onEditPrayer = { editingPrayer = it },
            )
        } else {
            TodayPortraitShell(
                uiState = uiState,
                contentState = contentState,
                deckSnapshot = deckSnapshot,
                completedSnapshot = completedSnapshot,
                startInset = startInset,
                endInset = endInset,
                topInset = topInset,
                bottomInset = bottomInset,
                prayedColor = prayedColor,
                missedColor = missedColor,
                onSwipePrayer = onSwipePrayer,
                onUndoSwipe = onUndoSwipe,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onJumpToToday = onJumpToToday,
                onOpenQazaTab = onOpenQazaTab,
                onEditPrayer = { editingPrayer = it },
            )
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
private fun TodayAtmosphericBackdrop(
    primaryTint: Color,
    secondaryHalo: Color,
    isDark: Boolean,
    isLandscape: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val mainTint = if (primaryTint.alpha > 0.5f) {
            primaryTint.copy(alpha = if (isDark) 0.28f else 0.18f)
        } else {
            primaryTint
        }
        val mainCenter = if (isLandscape) {
            Offset(size.width * 0.67f, size.height * 0.48f)
        } else {
            Offset(size.width * 0.50f, size.height * 0.43f)
        }
        val mainRadius = maxOf(size.width, size.height) * 0.72f

        if (mainTint.alpha > 0.004f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        mainTint,
                        mainTint.copy(alpha = mainTint.alpha * 0.42f),
                        Color.Transparent,
                    ),
                    center = mainCenter,
                    radius = mainRadius.coerceAtLeast(1f),
                ),
                radius = mainRadius,
                center = mainCenter,
            )
        }

        if (secondaryHalo.alpha > 0.004f) {
            val haloCenter = if (isLandscape) {
                Offset(size.width * 0.24f, size.height * 0.16f)
            } else {
                Offset(size.width * 0.84f, size.height * 0.14f)
            }
            val haloRadius = maxOf(size.width, size.height) * 0.48f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryHalo,
                        Color.Transparent,
                    ),
                    center = haloCenter,
                    radius = haloRadius.coerceAtLeast(1f),
                ),
                radius = haloRadius,
                center = haloCenter,
            )
        }
    }
}

@Composable
private fun TodayPortraitShell(
    uiState: VakitUiState,
    contentState: TodayContentState,
    deckSnapshot: TodayContentState.Deck?,
    completedSnapshot: TodayContentState.Completed?,
    startInset: Dp,
    endInset: Dp,
    topInset: Dp,
    bottomInset: Dp,
    prayedColor: Color,
    missedColor: Color,
    onSwipePrayer: (String, PrayerType, Boolean) -> Unit,
    onUndoSwipe: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQazaTab: () -> Unit,
    onEditPrayer: (PrayerType) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = startInset + 20.dp,
                end = endInset + 20.dp,
            ),
    ) {
        Spacer(modifier = Modifier.height(topInset + 8.dp))

        TodayTopBar(
            selectedDate = uiState.selectedDate,
            isToday = uiState.isViewingToday,
            canGoForward = uiState.canNavigateForward,
            totalQaza = uiState.state.totalQazaRemaining,
            isCompact = false,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            onJumpToToday = onJumpToToday,
            onOpenQazaTab = onOpenQazaTab,
        )

        Spacer(modifier = Modifier.height(12.dp))

        PrayerStatusStrip(
            dateIso = uiState.selectedDateIso,
            state = uiState.state,
            activePrayer = if (uiState.isLoaded) uiState.pendingPrayers.firstOrNull() else null,
            prayedColor = prayedColor,
            missedColor = missedColor,
            onPrayerClick = { prayer ->
                if (uiState.state.statusFor(uiState.selectedDateIso, prayer) != PrayerStatus.PENDING) {
                    onEditPrayer(prayer)
                }
            },
        )

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = contentState.mode,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "today_portrait_content",
            modifier = Modifier.weight(1f),
        ) { targetMode ->
            when (targetMode) {
                TodayContentMode.LOADING -> Box(modifier = Modifier.fillMaxSize())

                TodayContentMode.DECK -> {
                    val deck = deckSnapshot
                    if (deck != null && deck.pendingPrayers.isNotEmpty()) {
                        PortraitSwipeDeckSection(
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
                            isLandscape = false,
                            bottomPadding = bottomInset,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            onEditPrayer = { prayer -> if (isInteractive) onEditPrayer(prayer) },
                            onUndoLast = { if (isInteractive) onUndoSwipe() },
                            onOpenQazaTab = { if (isInteractive) onOpenQazaTab() },
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayLandscapeShell(
    uiState: VakitUiState,
    contentState: TodayContentState,
    deckSnapshot: TodayContentState.Deck?,
    completedSnapshot: TodayContentState.Completed?,
    startInset: Dp,
    endInset: Dp,
    topInset: Dp,
    bottomInset: Dp,
    prayedColor: Color,
    missedColor: Color,
    onSwipePrayer: (String, PrayerType, Boolean) -> Unit,
    onUndoSwipe: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQazaTab: () -> Unit,
    onEditPrayer: (PrayerType) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = startInset + 14.dp,
                end = endInset + 16.dp,
                top = topInset + 8.dp,
                bottom = bottomInset + 8.dp,
            ),
    ) {
        AnimatedContent(
            targetState = contentState.mode,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "today_landscape_cockpit",
            modifier = Modifier.fillMaxSize(),
        ) { targetMode ->
            when (targetMode) {
                TodayContentMode.LOADING -> {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.43f)
                                .fillMaxHeight(),
                        ) {
                            TodayTopBar(
                                selectedDate = uiState.selectedDate,
                                isToday = uiState.isViewingToday,
                                canGoForward = uiState.canNavigateForward,
                                totalQaza = uiState.state.totalQazaRemaining,
                                isCompact = true,
                                onPreviousDay = onPreviousDay,
                                onNextDay = onNextDay,
                                onJumpToToday = onJumpToToday,
                                onOpenQazaTab = onOpenQazaTab,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.57f)
                                .fillMaxHeight(),
                        )
                    }
                }

                TodayContentMode.DECK -> {
                    val deck = deckSnapshot
                    if (deck != null && deck.pendingPrayers.isNotEmpty()) {
                        LandscapeDeckCockpit(
                            uiState = uiState,
                            deck = deck,
                            isInteractive = contentState.mode == TodayContentMode.DECK,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            onSwipe = onSwipePrayer,
                            onUndo = onUndoSwipe,
                            onPreviousDay = onPreviousDay,
                            onNextDay = onNextDay,
                            onJumpToToday = onJumpToToday,
                            onOpenQazaTab = onOpenQazaTab,
                            onEditPrayer = onEditPrayer,
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }

                TodayContentMode.COMPLETED -> {
                    val completed = completedSnapshot
                    if (completed != null) {
                        val isInteractive = contentState.mode == TodayContentMode.COMPLETED
                        LandscapeCompletedCockpit(
                            uiState = uiState,
                            completed = completed,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            onPreviousDay = onPreviousDay,
                            onNextDay = onNextDay,
                            onJumpToToday = onJumpToToday,
                            onOpenQazaTab = { if (isInteractive) onOpenQazaTab() },
                            onEditPrayer = { prayer -> if (isInteractive) onEditPrayer(prayer) },
                            onUndoLast = { if (isInteractive) onUndoSwipe() },
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayTopBar(
    selectedDate: LocalDate,
    isToday: Boolean,
    canGoForward: Boolean,
    totalQaza: Int,
    isCompact: Boolean,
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
    val isDark = LocalIsDarkTheme.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.size(if (isCompact) 32.dp else 36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Önceki gün",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(if (isCompact) 20.dp else 22.dp),
                )
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isToday, onClick = onJumpToToday)
                    .padding(horizontal = if (isCompact) 4.dp else 6.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = if (isToday) "Bugün" else "Geçmiş Gün",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = VakitDisplayFontFamily,
                        fontSize = if (isCompact) 18.sp else 23.sp,
                        lineHeight = if (isCompact) 21.sp else 26.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = VakitSansFontFamily,
                        fontSize = if (isCompact) 12.sp else 13.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onNextDay,
                enabled = canGoForward,
                modifier = Modifier.size(if (isCompact) 32.dp else 36.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Sonraki gün",
                    tint = if (canGoForward) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
                    },
                    modifier = Modifier.size(if (isCompact) 20.dp else 22.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Surface(
            onClick = onOpenQazaTab,
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.86f else 0.92f),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
            ),
            tonalElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = if (isCompact) 10.dp else 12.dp,
                    vertical = if (isCompact) 5.dp else 7.dp,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = null,
                    modifier = Modifier.size(if (isCompact) 13.dp else 15.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Kaza: $totalQaza",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = VakitSansFontFamily,
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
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

            val containerColor by animateColorAsState(
                targetValue = when (status) {
                    PrayerStatus.PRAYED -> prayedColor.copy(alpha = if (isDark) 0.22f else 0.13f)
                    PrayerStatus.MISSED -> missedColor.copy(alpha = if (isDark) 0.22f else 0.13f)
                    PrayerStatus.PENDING -> if (isActive) {
                        palette.accent.copy(alpha = if (isDark) 0.24f else 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.72f)
                    }
                },
                animationSpec = tween(260),
                label = "strip_bg_${prayer.name}",
            )

            val borderColor by animateColorAsState(
                targetValue = when {
                    isActive -> palette.accent.copy(alpha = 0.92f)
                    status == PrayerStatus.PRAYED -> prayedColor.copy(alpha = 0.45f)
                    status == PrayerStatus.MISSED -> missedColor.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                },
                animationSpec = tween(260),
                label = "strip_border_${prayer.name}",
            )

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
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = status != PrayerStatus.PENDING) {
                        onPrayerClick(prayer)
                    },
                shape = RoundedCornerShape(14.dp),
                color = containerColor,
                border = BorderStroke(if (isActive) 1.35.dp else 0.8.dp, borderColor),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = prayer.shortName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VakitSansFontFamily,
                            fontSize = 11.sp,
                        ),
                        fontWeight = if (isActive || status != PrayerStatus.PENDING) FontWeight.SemiBold else FontWeight.Medium,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )

                    StatusMicroIndicator(
                        status = status,
                        isActive = isActive,
                        accentColor = palette.accent,
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapeVakitStatusGrid(
    dateIso: String,
    state: VakitState,
    activePrayer: PrayerType?,
    prayedColor: Color,
    missedColor: Color,
    onPrayerClick: (PrayerType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val rows = remember { PrayerType.ordered.chunked(3) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEach { rowPrayers ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowPrayers.forEach { prayer ->
                    val status = state.statusFor(dateIso, prayer)
                    val isActive = prayer == activePrayer
                    val palette = prayer.palette(isDark)

                    val tileBg by animateColorAsState(
                        targetValue = when (status) {
                            PrayerStatus.PRAYED -> prayedColor.copy(alpha = if (isDark) 0.22f else 0.13f)
                            PrayerStatus.MISSED -> missedColor.copy(alpha = if (isDark) 0.22f else 0.13f)
                            PrayerStatus.PENDING -> if (isActive) {
                                palette.accent.copy(alpha = if (isDark) 0.25f else 0.17f)
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.65f else 0.80f)
                            }
                        },
                        animationSpec = tween(240),
                        label = "grid_bg_${prayer.name}",
                    )
                    val tileBorder by animateColorAsState(
                        targetValue = when {
                            isActive -> palette.accent
                            status == PrayerStatus.PRAYED -> prayedColor.copy(alpha = 0.45f)
                            status == PrayerStatus.MISSED -> missedColor.copy(alpha = 0.45f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        },
                        animationSpec = tween(240),
                        label = "grid_border_${prayer.name}",
                    )

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = status != PrayerStatus.PENDING) {
                                onPrayerClick(prayer)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = tileBg,
                        border = BorderStroke(if (isActive) 1.4.dp else 0.85.dp, tileBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            PrayerEmblem(
                                prayer = prayer,
                                size = 20.dp,
                                onDarkCard = false,
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = prayer.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = VakitSansFontFamily,
                                        fontSize = 11.sp,
                                    ),
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                                    color = when (status) {
                                        PrayerStatus.PRAYED -> prayedColor
                                        PrayerStatus.MISSED -> missedColor
                                        PrayerStatus.PENDING -> if (isActive) {
                                            MaterialTheme.colorScheme.onBackground
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                StatusMicroIndicator(
                                    status = status,
                                    isActive = isActive,
                                    accentColor = palette.accent,
                                    prayedColor = prayedColor,
                                    missedColor = missedColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMicroIndicator(
    status: PrayerStatus,
    isActive: Boolean,
    accentColor: Color,
    prayedColor: Color,
    missedColor: Color,
) {
    when (status) {
        PrayerStatus.PRAYED -> {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(prayedColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp),
                )
            }
        }

        PrayerStatus.MISSED -> {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(missedColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(missedColor),
                )
            }
        }

        PrayerStatus.PENDING -> {
            Box(
                modifier = Modifier
                    .size(13.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun PortraitSwipeDeckSection(
    deck: TodayContentState.Deck,
    isInteractive: Boolean,
    bottomPadding: Dp,
    prayedColor: Color,
    missedColor: Color,
    onSwipe: (String, PrayerType, Boolean) -> Unit,
    onUndo: () -> Unit,
) {
    SwipeDeckControllerHost(
        deck = deck,
        isInteractive = isInteractive,
        isLandscape = false,
        prayedColor = prayedColor,
        missedColor = missedColor,
        onSwipe = onSwipe,
        onUndo = onUndo,
    ) { deckContent, onMissClick, onUndoClick, onPrayClick ->
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                deckContent(Modifier.fillMaxSize())
            }

            Spacer(modifier = Modifier.height(14.dp))

            TactileDeckActionRow(
                canUndo = deck.canUndoSwipe,
                prayedColor = prayedColor,
                missedColor = missedColor,
                primaryButtonSize = 62.dp,
                undoButtonSize = 48.dp,
                buttonSpacing = 22.dp,
                onMiss = onMissClick,
                onUndo = onUndoClick,
                onPray = onPrayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = bottomPadding.coerceAtLeast(16.dp)),
            )
        }
    }
}

@Composable
private fun LandscapeDeckCockpit(
    uiState: VakitUiState,
    deck: TodayContentState.Deck,
    isInteractive: Boolean,
    prayedColor: Color,
    missedColor: Color,
    onSwipe: (String, PrayerType, Boolean) -> Unit,
    onUndo: () -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQazaTab: () -> Unit,
    onEditPrayer: (PrayerType) -> Unit,
) {
    SwipeDeckControllerHost(
        deck = deck,
        isInteractive = isInteractive,
        isLandscape = true,
        prayedColor = prayedColor,
        missedColor = missedColor,
        onSwipe = onSwipe,
        onUndo = onUndo,
    ) { deckContent, onMissClick, onUndoClick, onPrayClick ->
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Column (~42% width): Compact TopBar + 2x3 Vakit Grid + Thumb-Reach Action Row
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TodayTopBar(
                        selectedDate = uiState.selectedDate,
                        isToday = uiState.isViewingToday,
                        canGoForward = uiState.canNavigateForward,
                        totalQaza = uiState.state.totalQazaRemaining,
                        isCompact = true,
                        onPreviousDay = onPreviousDay,
                        onNextDay = onNextDay,
                        onJumpToToday = onJumpToToday,
                        onOpenQazaTab = onOpenQazaTab,
                    )

                    LandscapeVakitStatusGrid(
                        dateIso = deck.dateIso,
                        state = uiState.state,
                        activePrayer = deck.pendingPrayers.firstOrNull(),
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                        onPrayerClick = { prayer ->
                            if (isInteractive && uiState.state.statusFor(deck.dateIso, prayer) != PrayerStatus.PENDING) {
                                onEditPrayer(prayer)
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))

                TactileDeckActionRow(
                    canUndo = deck.canUndoSwipe,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    primaryButtonSize = 54.dp,
                    undoButtonSize = 44.dp,
                    buttonSpacing = 16.dp,
                    onMiss = onMissClick,
                    onUndo = onUndoClick,
                    onPray = onPrayClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 2.dp),
                )
            }

            // Right Column (~58% width): Full-height Landscape Card Deck
            Box(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center,
            ) {
                deckContent(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun SwipeDeckControllerHost(
    deck: TodayContentState.Deck,
    isInteractive: Boolean,
    isLandscape: Boolean,
    prayedColor: Color,
    missedColor: Color,
    onSwipe: (String, PrayerType, Boolean) -> Unit,
    onUndo: () -> Unit,
    content: @Composable (
        deckSlot: @Composable (Modifier) -> Unit,
        onMiss: () -> Unit,
        onUndoClick: () -> Unit,
        onPray: () -> Unit,
    ) -> Unit,
) {
    val topPrayer = deck.pendingPrayers.firstOrNull() ?: return
    val localDensity = LocalDensity.current
    val layout = LocalVakitLayoutMetrics.current
    val screenWidthPx = with(localDensity) { layout.screenWidthDp.toPx() }.coerceAtLeast(1f)
    val swipeThresholdPx = with(localDensity) { SwipePhysicsConstants.DEFAULT_SWIPE_THRESHOLD_DP.dp.toPx() }
        .coerceAtLeast(1f)
    val flingVelocityThresholdPx = with(localDensity) { 290.dp.toPx() }.coerceAtLeast(480f)
    val haptic = LocalHapticFeedback.current

    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentOnUndo by rememberUpdatedState(onUndo)
    val currentHapticsEnabled by rememberUpdatedState(deck.hapticsEnabled)
    val currentIsInteractive by rememberUpdatedState(isInteractive)
    val currentScreenWidthPx by rememberUpdatedState(screenWidthPx)
    val currentSwipeThresholdPx by rememberUpdatedState(swipeThresholdPx)
    val currentFlingVelocityPx by rememberUpdatedState(flingVelocityThresholdPx)

    // Keep sparkle burst state outside key(topPrayer, deck.dateIso) so bursts finish smoothly after card advances!
    var burstEvent by remember(deck.dateIso) { mutableStateOf<SparkleBurstEvent?>(null) }
    var burstSequence by remember { mutableLongStateOf(0L) }

    key(topPrayer, deck.dateIso) {
        val cardScope = rememberCoroutineScope()
        val offsetX = remember { Animatable(0f) }
        val offsetY = remember { Animatable(0f) }
        val exitExtraRotation = remember { Animatable(0f) }
        val grabAnchorAnim = remember { Animatable(0f) }
        var isCommitting by remember { mutableStateOf(false) }
        var isDragging by remember { mutableStateOf(false) }
        var crossedThreshold by remember { mutableStateOf(false) }
        var cardSizePx by remember { mutableStateOf(IntSize(1, 1)) }

        val dragLiftScale by animateFloatAsState(
            targetValue = if (isDragging) 1.015f else 1f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            label = "card_drag_lift",
        )

        fun animateCommit(
            prayed: Boolean,
            velocityX: Float = 0f,
            velocityY: Float = 0f,
        ) {
            if (!currentIsInteractive || isCommitting) return
            isCommitting = true
            isDragging = false
            if (currentHapticsEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            burstSequence += 1L
            burstEvent = SparkleBurstEvent(
                id = burstSequence,
                prayed = prayed,
                particles = generateSparkleBurst(
                    seed = burstSequence * 37L + topPrayer.orderIndex * 19L,
                    prayed = prayed,
                ),
            )
            val containerW = cardSizePx.width.toFloat().coerceAtLeast(currentScreenWidthPx * 0.55f)
            val containerH = cardSizePx.height.toFloat().coerceAtLeast(240f)
            val trajectory = computeExitTrajectory(
                prayed = prayed,
                currentOffsetX = offsetX.value,
                currentOffsetY = offsetY.value,
                velocityX = velocityX,
                velocityY = velocityY,
                containerWidthPx = containerW,
                containerHeightPx = containerH,
            )

            cardScope.launch {
                var committed = false
                try {
                    val exitEasing = CubicBezierEasing(0.18f, 0.84f, 0.34f, 1f)
                    val animSpec = tween<Float>(
                        durationMillis = trajectory.durationMs,
                        easing = exitEasing,
                    )
                    coroutineScope {
                        launch { offsetX.animateTo(trajectory.targetX, animSpec) }
                        launch { offsetY.animateTo(trajectory.targetY, animSpec) }
                        launch { exitExtraRotation.animateTo(trajectory.extraRotationZDeg, animSpec) }
                    }
                    committed = true
                    currentOnSwipe(deck.dateIso, topPrayer, prayed)
                } finally {
                    if (!committed) {
                        isCommitting = false
                    }
                }
            }
        }

        val effectiveCardWidthPx = cardSizePx.width.toFloat().coerceAtLeast(currentScreenWidthPx * 0.6f)
        val transform = computeCardDragTransform(
            offsetX = offsetX.value,
            offsetY = offsetY.value,
            grabAnchorY = grabAnchorAnim.value,
            cardWidthPx = effectiveCardWidthPx,
            swipeThresholdPx = swipeThresholdPx,
        )

        content(
            { slotModifier ->
                BoxWithConstraints(
                    modifier = slotModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    val cardHeight = if (isLandscape) {
                        val maxSafe = (maxHeight - 14.dp).coerceAtLeast(1.dp)
                        val target = (maxHeight * 0.90f).coerceAtMost(375.dp)
                        target.coerceAtMost(maxSafe)
                    } else {
                        val available = if (maxHeight > 28.dp) maxHeight - 28.dp else maxHeight
                        available.coerceAtMost(450.dp)
                    }

                    val cardWidth = if (isLandscape) {
                        val availableWidth = (maxWidth - 10.dp).coerceAtLeast(1.dp)
                        val aspectCap = (cardHeight * 1.48f).coerceAtLeast(1.dp)
                        minOf(availableWidth, 440.dp, aspectCap)
                    } else {
                        maxWidth.coerceAtMost(420.dp)
                    }

                    val visibleCards = deck.pendingPrayers.take(3)
                    val neutralTransform = remember {
                        computeCardDragTransform(
                            offsetX = 0f,
                            offsetY = 0f,
                            grabAnchorY = 0f,
                            cardWidthPx = 400f,
                            swipeThresholdPx = 100f,
                        )
                    }

                    // Back cards rendered bottom-up with playful hand-dealt micro-angles
                    for (depth in (visibleCards.size - 1) downTo 1) {
                        val backPrayer = visibleCards[depth]
                        val pose = computeStackCardPose(
                            depth = depth,
                            dragProgress = transform.dragProgress,
                            isLandscape = isLandscape,
                        )

                        PrayerCard(
                            prayer = backPrayer,
                            transform = neutralTransform,
                            isDragging = false,
                            isLandscapeCard = isLandscape,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            modifier = Modifier
                                .width(cardWidth)
                                .height(cardHeight)
                                .graphicsLayer {
                                    scaleX = pose.scale
                                    scaleY = pose.scale
                                    translationX = pose.translationXDp.dp.toPx()
                                    translationY = pose.translationYDp.dp.toPx()
                                    rotationZ = pose.rotationZDeg
                                    alpha = pose.alpha
                                },
                        )
                    }

                    // Active top swipeable card
                    PrayerCard(
                        prayer = topPrayer,
                        transform = transform,
                        isDragging = isDragging || isCommitting,
                        isLandscapeCard = isLandscape,
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight)
                            .onSizeChanged { cardSizePx = it }
                            .pointerInput(topPrayer, deck.dateIso) {
                                val velocityTracker = VelocityTracker()
                                var cumulativeDrag = Offset.Zero

                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                        velocityTracker.resetTracking()
                                        cumulativeDrag = Offset(offsetX.value, offsetY.value)
                                        isDragging = true
                                        val anchor = computeGrabAnchorY(
                                            touchY = startOffset.y,
                                            cardHeightPx = size.height.toFloat(),
                                        )
                                        cardScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            grabAnchorAnim.snapTo(anchor)
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                        change.consume()
                                        cumulativeDrag += dragAmount
                                        velocityTracker.addPosition(change.uptimeMillis, cumulativeDrag)

                                        val nextX = offsetX.value + dragAmount.x
                                        val nextY = dampVerticalOffset(offsetY.value, dragAmount.y)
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
                                    onDragEnd = {
                                        isDragging = false
                                        if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                        val velocity = velocityTracker.calculateVelocity()
                                        when (
                                            resolveSwipeCommit(
                                                offsetX = offsetX.value,
                                                velocityX = velocity.x,
                                                swipeThresholdPx = currentSwipeThresholdPx,
                                                flingVelocityThresholdPxPerSec = currentFlingVelocityPx,
                                            )
                                        ) {
                                            SwipeDecision.COMMIT_PRAYED -> animateCommit(
                                                prayed = true,
                                                velocityX = velocity.x,
                                                velocityY = velocity.y,
                                            )

                                            SwipeDecision.COMMIT_MISSED -> animateCommit(
                                                prayed = false,
                                                velocityX = velocity.x,
                                                velocityY = velocity.y,
                                            )

                                            SwipeDecision.NONE -> {
                                                crossedThreshold = false
                                                cardScope.launch {
                                                    val elasticSpring = spring<Float>(
                                                        dampingRatio = SwipePhysicsConstants.SNAP_BACK_DAMPING_RATIO,
                                                        stiffness = Spring.StiffnessMediumLow,
                                                    )
                                                    launch { offsetX.animateTo(0f, elasticSpring) }
                                                    launch { offsetY.animateTo(0f, elasticSpring) }
                                                    launch { exitExtraRotation.animateTo(0f, elasticSpring) }
                                                    launch { grabAnchorAnim.animateTo(0f, elasticSpring) }
                                                }
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        if (!currentIsInteractive || isCommitting) return@detectDragGestures
                                        crossedThreshold = false
                                        cardScope.launch {
                                            val elasticSpring = spring<Float>(
                                                dampingRatio = SwipePhysicsConstants.SNAP_BACK_DAMPING_RATIO,
                                                stiffness = Spring.StiffnessMediumLow,
                                            )
                                            launch { offsetX.animateTo(0f, elasticSpring) }
                                            launch { offsetY.animateTo(0f, elasticSpring) }
                                            launch { exitExtraRotation.animateTo(0f, elasticSpring) }
                                            launch { grabAnchorAnim.animateTo(0f, elasticSpring) }
                                        }
                                    },
                                )
                            }
                            .graphicsLayer {
                                translationX = offsetX.value.safeFinite(0f)
                                translationY = offsetY.value.safeFinite(0f)
                                rotationZ = (transform.rotationZDeg + exitExtraRotation.value).safeFinite(0f)
                                rotationY = transform.rotationYDeg.safeFinite(0f)
                                rotationX = transform.rotationXDeg.safeFinite(0f)
                                scaleX = (transform.scale * dragLiftScale).safeFinite(1f)
                                scaleY = (transform.scale * dragLiftScale).safeFinite(1f)
                                cameraDistance = SwipePhysicsConstants.CAMERA_DISTANCE_FACTOR * this.density
                            },
                    )

                    // Celebratory micro-particle burst overlay (zero layout shift)
                    SparkleBurstOverlay(
                        burst = burstEvent,
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            },
            { animateCommit(prayed = false) },
            { if (currentIsInteractive && !isCommitting) currentOnUndo() },
            { animateCommit(prayed = true) },
        )
    }
}

@Composable
private fun SparkleBurstOverlay(
    burst: SparkleBurstEvent?,
    prayedColor: Color,
    missedColor: Color,
    modifier: Modifier = Modifier,
) {
    val activeBurst = burst ?: return
    val progress = remember(activeBurst.id) { Animatable(0f) }

    LaunchedEffect(activeBurst.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = SwipePhysicsConstants.SPARKLE_DURATION_MS,
                easing = LinearEasing,
            ),
        )
    }

    val currentProgress = progress.value
    if (currentProgress >= 0.999f) return

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val goldHighlight = Color(0xFFF4D27C)
        val ivoryShimmer = Color(0xFFFFF8E8)
        val warmAmber = Color(0xFFE5A46B)
        val mutedSand = Color(0xFFF4DAC0)

        activeBurst.particles.forEach { particle ->
            val frame = evaluateSparkleParticle(particle, currentProgress)
            if (frame.alpha <= 0.01f || frame.scale <= 0.01f) return@forEach

            val cx = frame.xFraction * size.width
            val cy = frame.yFraction * size.height
            val baseRadius = particle.radiusDp.dp.toPx() * frame.scale

            val color = if (activeBurst.prayed) {
                when (particle.tintVariant) {
                    0 -> prayedColor
                    1 -> goldHighlight
                    else -> ivoryShimmer
                }
            } else {
                when (particle.tintVariant) {
                    0 -> missedColor
                    1 -> warmAmber
                    else -> mutedSand
                }
            }

            // Soft luminous glow halo
            drawCircle(
                color = color.copy(alpha = frame.alpha * 0.26f),
                radius = baseRadius * 2.2f,
                center = Offset(cx, cy),
            )

            if (particle.isStarShape) {
                drawFourPointStar(
                    center = Offset(cx, cy),
                    outerRadius = baseRadius * 1.45f,
                    innerRadius = baseRadius * 0.36f,
                    rotationDeg = frame.rotationDeg,
                    color = color.copy(alpha = frame.alpha),
                )
            } else {
                drawCircle(
                    color = color.copy(alpha = frame.alpha * 0.92f),
                    radius = baseRadius,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    color = Color.White.copy(alpha = frame.alpha * 0.65f),
                    radius = baseRadius * 0.42f,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    rotationDeg: Float,
    color: Color,
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - outerRadius)
            lineTo(center.x + innerRadius, center.y - innerRadius)
            lineTo(center.x + outerRadius, center.y)
            lineTo(center.x + innerRadius, center.y + innerRadius)
            lineTo(center.x, center.y + outerRadius)
            lineTo(center.x - innerRadius, center.y + innerRadius)
            lineTo(center.x - outerRadius, center.y)
            lineTo(center.x - innerRadius, center.y - innerRadius)
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun TactileDeckActionRow(
    canUndo: Boolean,
    prayedColor: Color,
    missedColor: Color,
    primaryButtonSize: Dp,
    undoButtonSize: Dp,
    buttonSpacing: Dp,
    onMiss: () -> Unit,
    onUndo: () -> Unit,
    onPray: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val baseSurface = MaterialTheme.colorScheme.surface

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(buttonSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TactileActionButton(
            label = "Kaza",
            contentDescription = "Kılmadım, kazaya ekle",
            icon = Icons.Rounded.Close,
            size = primaryButtonSize,
            buttonSlotHeight = primaryButtonSize,
            iconSize = if (primaryButtonSize >= 60.dp) 27.dp else 24.dp,
            containerColor = missedColor.copy(alpha = if (isDark) 0.22f else 0.13f).compositeOver(baseSurface),
            borderColor = missedColor.copy(alpha = if (isDark) 0.48f else 0.36f),
            contentColor = missedColor,
            enabled = true,
            onClick = onMiss,
        )

        TactileActionButton(
            label = "Geri Al",
            contentDescription = "Geri al",
            icon = Icons.AutoMirrored.Rounded.Undo,
            size = undoButtonSize,
            buttonSlotHeight = primaryButtonSize,
            iconSize = if (undoButtonSize >= 48.dp) 21.dp else 19.dp,
            containerColor = if (canUndo) {
                baseSurface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f).compositeOver(baseSurface)
            },
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            enabled = canUndo,
            onClick = onUndo,
        )

        TactileActionButton(
            label = "Kıldım",
            contentDescription = "Kıldım",
            icon = Icons.Rounded.Check,
            size = primaryButtonSize,
            buttonSlotHeight = primaryButtonSize,
            iconSize = if (primaryButtonSize >= 60.dp) 27.dp else 24.dp,
            containerColor = prayedColor.copy(alpha = if (isDark) 0.24f else 0.14f).compositeOver(baseSurface),
            borderColor = prayedColor.copy(alpha = if (isDark) 0.56f else 0.42f),
            contentColor = prayedColor,
            enabled = true,
            onClick = onPray,
        )
    }
}

@Composable
private fun TactileActionButton(
    label: String,
    contentDescription: String,
    icon: ImageVector,
    size: Dp,
    buttonSlotHeight: Dp,
    iconSize: Dp,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.89f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
        label = "tactile_btn_scale_$label",
    )
    val buttonShape = RoundedCornerShape(percent = 36)
    val opaqueFill = containerColor.compositeOver(MaterialTheme.colorScheme.surface)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier.height(buttonSlotHeight),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                onClick = onClick,
                enabled = enabled,
                interactionSource = interactionSource,
                shape = buttonShape,
                color = opaqueFill,
                border = BorderStroke(
                    width = 1.2.dp,
                    color = if (enabled) borderColor else borderColor.copy(alpha = 0.35f),
                ),
                shadowElevation = 0.dp,
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        tint = if (enabled) contentColor else contentColor.copy(alpha = 0.36f),
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = VakitSansFontFamily,
                fontWeight = FontWeight.Medium,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                alpha = if (enabled) 0.92f else 0.42f,
            ),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun PrayerCard(
    prayer: PrayerType,
    transform: CardDragTransform,
    isDragging: Boolean,
    isLandscapeCard: Boolean,
    prayedColor: Color,
    missedColor: Color,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val palette = prayer.palette(isDark)
    val rightStrength = transform.rightStrength
    val leftStrength = transform.leftStrength
    val dragProgress = transform.dragProgress

    val cardCornerRadius = if (isLandscapeCard) 26.dp else 32.dp
    val cardShape = RoundedCornerShape(cardCornerRadius)
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 16.dp else 9.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "prayer_card_elevation",
    )

    val borderStroke = when {
        rightStrength > 0.08f -> BorderStroke(
            width = (1.5f + 1.4f * rightStrength).dp,
            color = prayedColor.copy(alpha = (0.35f + 0.65f * rightStrength).coerceIn(0f, 1f)),
        )
        leftStrength > 0.08f -> BorderStroke(
            width = (1.5f + 1.4f * leftStrength).dp,
            color = missedColor.copy(alpha = (0.35f + 0.65f * leftStrength).coerceIn(0f, 1f)),
        )
        else -> BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    }

    Card(
        modifier = modifier,
        shape = cardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = borderStroke,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Layer 1: Living parallax-reactive bespoke celestial artwork
            PrayerCelestialCanvas(
                prayer = prayer,
                normalizedDragX = transform.normalizedDragX,
                normalizedDragY = transform.normalizedDragY,
                isDark = isDark,
                isLandscapeCard = isLandscapeCard,
                modifier = Modifier.fillMaxSize(),
            )

            // Layer 2: Dynamic diagonal specular sheen + architectural double-hairline frame + gentle contrast vignette
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas

                // Gentle center contrast veil (restrained so PrayerCelestialCanvas artwork shines cleanly)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.12f),
                            Color.Black.copy(alpha = 0.03f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.50f),
                        radius = maxOf(size.width, size.height) * 0.56f,
                    ),
                )

                // Extra tilt-reactive specular highlight while actively dragging
                if (dragProgress > 0.02f) {
                    val sheenOffset = transform.sheenPosition * size.width * 0.42f
                    val sheenCenterX = size.width * 0.5f + sheenOffset
                    val sheenSpan = size.width * 0.44f
                    val sheenAlpha = 0.065f * dragProgress
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = sheenAlpha),
                                Color.Transparent,
                            ),
                            start = Offset(sheenCenterX - sheenSpan, 0f),
                            end = Offset(sheenCenterX + sheenSpan, size.height),
                        ),
                    )
                }

                // Crisp architectural double-hairline inner frame
                val outerInset = (if (isLandscapeCard) 8.dp else 10.dp).toPx()
                val innerInset = (if (isLandscapeCard) 11.5.dp else 14.5.dp).toPx()
                val outerCorner = (cardCornerRadius - if (isLandscapeCard) 7.dp else 9.dp).coerceAtLeast(10.dp).toPx()
                val innerCorner = (cardCornerRadius - if (isLandscapeCard) 10.dp else 13.dp).coerceAtLeast(8.dp).toPx()

                if (size.width > innerInset * 2.5f && size.height > innerInset * 2.5f) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.18f),
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(size.width - outerInset * 2f, size.height - outerInset * 2f),
                        cornerRadius = CornerRadius(outerCorner, outerCorner),
                        style = Stroke(width = 0.85.dp.toPx()),
                    )
                    drawRoundRect(
                        color = palette.subtleGlow.copy(alpha = 0.24f),
                        topLeft = Offset(innerInset, innerInset),
                        size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                        cornerRadius = CornerRadius(innerCorner, innerCorner),
                        style = Stroke(width = 0.6.dp.toPx()),
                    )

                    // Subtle illuminated corner luster accents
                    val cornerMarkOffset = innerInset + 8.dp.toPx()
                    val starOuter = 3.2.dp.toPx()
                    val starInner = 0.9.dp.toPx()
                    val lusterColor = palette.subtleGlow.copy(alpha = 0.42f)
                    val corners = listOf(
                        Offset(cornerMarkOffset, cornerMarkOffset),
                        Offset(size.width - cornerMarkOffset, cornerMarkOffset),
                        Offset(cornerMarkOffset, size.height - cornerMarkOffset),
                        Offset(size.width - cornerMarkOffset, size.height - cornerMarkOffset),
                    )
                    corners.forEach { corner ->
                        drawFourPointStar(
                            center = corner,
                            outerRadius = starOuter,
                            innerRadius = starInner,
                            rotationDeg = 0f,
                            color = lusterColor,
                        )
                    }
                }
            }

            // Layer 3: Soft semantic tint wash during swipe
            if (rightStrength > 0.04f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(prayedColor.copy(alpha = rightStrength * 0.22f)),
                )
            } else if (leftStrength > 0.04f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(missedColor.copy(alpha = leftStrength * 0.24f)),
                )
            }

            // Layer 4: Artisanal Card Typography & Emblem Composition
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isLandscapeCard) 20.dp else 24.dp,
                        vertical = if (isLandscapeCard) 17.dp else 24.dp,
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Row: Index pill + Phase label (+ subtle rekât badge in ultra-compact landscape)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.24f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.26f)),
                    ) {
                        Text(
                            text = "${prayer.orderIndex + 1} / ${PrayerType.ordered.size}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = VakitSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(
                                horizontal = if (isLandscapeCard) 10.dp else 12.dp,
                                vertical = if (isLandscapeCard) 4.dp else 5.dp,
                            ),
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.subtleGlow),
                        )
                        Text(
                            text = prayer.phaseLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = VakitSansFontFamily,
                                letterSpacing = 0.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = Color.White.copy(alpha = 0.90f),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Center Identity: Adaptive BoxWithConstraints guarantees zero clipping at any height
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    val useHorizontalCompactCenter = isLandscapeCard && maxHeight < 174.dp
                    val useCompactVerticalCenter = isLandscapeCard || maxHeight < 224.dp

                    if (useHorizontalCompactCenter) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            CardEmblemMedallion(
                                prayer = prayer,
                                glowColor = palette.subtleGlow,
                                medallionSize = 56.dp,
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.Start,
                            ) {
                                PrayerTitleText(
                                    text = prayer.displayName,
                                    fontSizeSp = 30f,
                                    textAlign = TextAlign.Start,
                                )
                                RakatGlassPill(
                                    label = prayer.rakatLabel,
                                    isCompact = true,
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            CardEmblemMedallion(
                                prayer = prayer,
                                glowColor = palette.subtleGlow,
                                medallionSize = if (useCompactVerticalCenter) 62.dp else 78.dp,
                            )

                            Spacer(modifier = Modifier.height(if (useCompactVerticalCenter) 10.dp else 18.dp))

                            PrayerTitleText(
                                text = prayer.displayName,
                                fontSizeSp = if (useCompactVerticalCenter) 34f else 43f,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(if (useCompactVerticalCenter) 7.dp else 10.dp))

                            RakatGlassPill(
                                label = prayer.rakatLabel,
                                isCompact = useCompactVerticalCenter,
                            )
                        }
                    }
                }

                // Bottom Row: Reactive directional cue pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DirectionalCuePill(
                        label = "Kaza",
                        isLeftDirection = true,
                        activeStrength = leftStrength,
                        oppositeStrength = rightStrength,
                        highlightColor = missedColor,
                        isCompact = isLandscapeCard,
                    )

                    DirectionalCuePill(
                        label = "Kıldım",
                        isLeftDirection = false,
                        activeStrength = rightStrength,
                        oppositeStrength = leftStrength,
                        highlightColor = prayedColor,
                        isCompact = isLandscapeCard,
                    )
                }
            }

            // Layer 5: Spring-popping translucent seal badges
            if (rightStrength > 0.08f) {
                SpringSwipeSealBadge(
                    label = "KILINDI",
                    icon = Icons.Rounded.Check,
                    color = prayedColor,
                    strength = rightStrength,
                    tiltSign = -1f,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            top = if (isLandscapeCard) 48.dp else 66.dp,
                            start = if (isLandscapeCard) 18.dp else 22.dp,
                        ),
                )
            }

            if (leftStrength > 0.08f) {
                SpringSwipeSealBadge(
                    label = "KAZAYA EKLE",
                    icon = Icons.Rounded.Close,
                    color = missedColor,
                    strength = leftStrength,
                    tiltSign = 1f,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            top = if (isLandscapeCard) 48.dp else 66.dp,
                            end = if (isLandscapeCard) 18.dp else 22.dp,
                        ),
                )
            }
        }
    }
}

@Composable
private fun CardEmblemMedallion(
    prayer: PrayerType,
    glowColor: Color,
    medallionSize: Dp,
) {
    Box(
        modifier = Modifier.size(medallionSize + 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension * 0.5f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        glowColor.copy(alpha = 0.30f),
                        glowColor.copy(alpha = 0.09f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )
        }

        PrayerEmblem(
            prayer = prayer,
            size = medallionSize,
            onDarkCard = true,
        )
    }
}

@Composable
private fun PrayerTitleText(
    text: String,
    fontSizeSp: Float,
    textAlign: TextAlign,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.displaySmall.copy(
            fontFamily = VakitDisplayFontFamily,
            fontSize = fontSizeSp.sp,
            lineHeight = (fontSizeSp + 4f).sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            shadow = Shadow(
                color = Color.Black.copy(alpha = 0.36f),
                offset = Offset(0f, 3f),
                blurRadius = 12f,
            ),
        ),
        color = Color.White,
        textAlign = textAlign,
        maxLines = 1,
    )
}

@Composable
private fun RakatGlassPill(
    label: String,
    isCompact: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.24f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = VakitSansFontFamily,
                fontSize = if (isCompact) 12.sp else 13.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
            ),
            color = Color.White.copy(alpha = 0.94f),
            modifier = Modifier.padding(
                horizontal = if (isCompact) 12.dp else 15.dp,
                vertical = if (isCompact) 4.dp else 6.dp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun DirectionalCuePill(
    label: String,
    isLeftDirection: Boolean,
    activeStrength: Float,
    oppositeStrength: Float,
    highlightColor: Color,
    isCompact: Boolean,
) {
    val scale = 1f + 0.08f * activeStrength
    val alpha = (1f - 0.55f * oppositeStrength).coerceIn(0.32f, 1f)
    val bgColor = if (activeStrength > 0.05f) {
        highlightColor.copy(alpha = (0.24f + 0.58f * activeStrength).coerceIn(0f, 0.86f))
    } else {
        Color.Black.copy(alpha = 0.20f)
    }
    val borderColor = if (activeStrength > 0.05f) {
        Color.White.copy(alpha = (0.36f + 0.48f * activeStrength).coerceIn(0f, 0.88f))
    } else {
        Color.White.copy(alpha = 0.16f)
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(0.85.dp, borderColor),
        modifier = Modifier
            .alpha(alpha)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (isCompact) 10.dp else 12.dp,
                vertical = if (isCompact) 4.5.dp else 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isLeftDirection) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = (0.82f + 0.18f * activeStrength).coerceIn(0f, 1f)),
                    modifier = Modifier.size(if (isCompact) 13.dp else 14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = VakitSansFontFamily,
                    fontSize = if (isCompact) 11.5.sp else 12.5.sp,
                    fontWeight = if (activeStrength > 0.35f) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = (0.86f + 0.14f * activeStrength).coerceIn(0f, 1f)),
                maxLines = 1,
                softWrap = false,
            )
            if (!isLeftDirection) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = (0.82f + 0.18f * activeStrength).coerceIn(0f, 1f)),
                    modifier = Modifier.size(if (isCompact) 13.dp else 14.dp),
                )
            }
        }
    }
}

@Composable
private fun SpringSwipeSealBadge(
    label: String,
    icon: ImageVector,
    color: Color,
    strength: Float,
    tiltSign: Float,
    modifier: Modifier = Modifier,
) {
    val crossed = strength >= 0.96f
    val popMultiplier by animateFloatAsState(
        targetValue = if (crossed) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = 0.44f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "swipe_seal_pop_$label",
    )
    val baseScale = 0.72f + (0.28f * strength.coerceIn(0f, 1f))
    val totalScale = baseScale * popMultiplier
    val rotation = tiltSign * (9.5f - 3.5f * strength.coerceIn(0f, 1f))

    Surface(
        modifier = modifier
            .alpha(((strength - 0.06f) / 0.48f).coerceIn(0f, 1f))
            .graphicsLayer {
                scaleX = totalScale
                scaleY = totalScale
                rotationZ = rotation
            },
        shape = RoundedCornerShape(999.dp),
        color = color,
        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.82f)),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = VakitSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    fontSize = 12.5.sp,
                ),
                color = Color.White,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun LandscapeCompletedCockpit(
    uiState: VakitUiState,
    completed: TodayContentState.Completed,
    prayedColor: Color,
    missedColor: Color,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onOpenQazaTab: () -> Unit,
    onEditPrayer: (PrayerType) -> Unit,
    onUndoLast: () -> Unit,
) {
    key(completed.dateIso) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Left Column (~44% width): TopBar + Celebratory Illuminated 6-Vakit Seal + CTA + Undo
            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TodayTopBar(
                    selectedDate = uiState.selectedDate,
                    isToday = uiState.isViewingToday,
                    canGoForward = uiState.canNavigateForward,
                    totalQaza = uiState.state.totalQazaRemaining,
                    isCompact = true,
                    onPreviousDay = onPreviousDay,
                    onNextDay = onNextDay,
                    onJumpToToday = onJumpToToday,
                    onOpenQazaTab = onOpenQazaTab,
                )

                CompletionHarmonyHeroCard(
                    completed = completed,
                    isLandscape = true,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    onOpenQazaTab = onOpenQazaTab,
                )

                if (completed.canUndoSwipe) {
                    TextButton(
                        onClick = onUndoLast,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Son kartı geri al",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Right Column (~56% width): Clean 6-vakit breakdown panel
            Column(
                modifier = Modifier
                    .weight(0.56f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
            ) {
                CompletionBreakdownPanel(
                    completed = completed,
                    isLandscape = true,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    onEditPrayer = onEditPrayer,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DayCompletedSummary(
    completed: TodayContentState.Completed,
    isLandscape: Boolean,
    bottomPadding: Dp,
    prayedColor: Color,
    missedColor: Color,
    onEditPrayer: (PrayerType) -> Unit,
    onUndoLast: () -> Unit,
    onOpenQazaTab: () -> Unit,
) {
    key(completed.dateIso) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = bottomPadding.coerceAtLeast(14.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            CompletionHarmonyHeroCard(
                completed = completed,
                isLandscape = isLandscape,
                prayedColor = prayedColor,
                missedColor = missedColor,
                onOpenQazaTab = onOpenQazaTab,
            )

            CompletionBreakdownPanel(
                completed = completed,
                isLandscape = isLandscape,
                prayedColor = prayedColor,
                missedColor = missedColor,
                onEditPrayer = onEditPrayer,
                modifier = Modifier.fillMaxWidth(),
            )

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
private fun CompletionHarmonyHeroCard(
    completed: TodayContentState.Completed,
    isLandscape: Boolean,
    prayedColor: Color,
    missedColor: Color,
    onOpenQazaTab: () -> Unit,
) {
    val allPrayed = completed.missedCount == 0
    val accentTint = if (allPrayed) prayedColor else MaterialTheme.colorScheme.primary

    VakitEditorialCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = if (isLandscape) 22.dp else 26.dp,
        accentTint = accentTint,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isLandscape) 16.dp else 22.dp,
                    vertical = if (isLandscape) 14.dp else 20.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isLandscape) 10.dp else 12.dp),
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CelestialHarmonyRing(
                        dateIso = completed.dateIso,
                        statuses = completed.statuses,
                        prayedCount = completed.prayedCount,
                        allPrayed = allPrayed,
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                        size = 86.dp,
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (allPrayed) "Günün tamamı kılındı" else "Günün kartları tamamlandı",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = VakitDisplayFontFamily,
                                fontSize = 20.sp,
                                lineHeight = 24.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${completed.prayedCount} kılındı · ${completed.missedCount} kazaya eklendi",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                CelestialHarmonyRing(
                    dateIso = completed.dateIso,
                    statuses = completed.statuses,
                    prayedCount = completed.prayedCount,
                    allPrayed = allPrayed,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    size = 112.dp,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (allPrayed) "Günün tamamı kılındı" else "Günün kartları tamamlandı",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = VakitDisplayFontFamily,
                            fontSize = 24.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${completed.prayedCount} kılındı · ${completed.missedCount} kazaya eklendi",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            if (completed.missedCount > 0) {
                OutlinedButton(
                    onClick = onOpenQazaTab,
                    contentPadding = PaddingValues(
                        horizontal = 14.dp,
                        vertical = if (isLandscape) 6.dp else 8.dp,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = if (isLandscape) Modifier.fillMaxWidth() else Modifier,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Inventory2,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Kaza Havuzunu Gör (${completed.totalQazaRemaining})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CelestialHarmonyRing(
    dateIso: String,
    statuses: Map<PrayerType, PrayerStatus>,
    prayedCount: Int,
    allPrayed: Boolean,
    prayedColor: Color,
    missedColor: Color,
    size: Dp,
) {
    val isDark = LocalIsDarkTheme.current
    val outlineColor = MaterialTheme.colorScheme.outline
    val palettes = remember(isDark) {
        PrayerType.ordered.map { it.palette(isDark) }
    }
    val revealProgress = remember(dateIso) { Animatable(0f) }

    LaunchedEffect(dateIso) {
        revealProgress.snapTo(0f)
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        )
    }

    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (this.size.minDimension <= 0f) return@Canvas
            val minDim = this.size.minDimension
            val centerPt = Offset(this.size.width / 2f, this.size.height / 2f)
            val strokePx = (minDim * 0.068f).coerceAtLeast(3.5.dp.toPx())
            val ringRadius = (minDim / 2f) - strokePx * 1.5f
            if (ringRadius <= 2f) return@Canvas

            val topLeft = Offset(centerPt.x - ringRadius, centerPt.y - ringRadius)
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

            // Soft celebratory core glow when all 6 prayers are completed
            if (allPrayed) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            prayedColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                            Color.Transparent,
                        ),
                        center = centerPt,
                        radius = ringRadius,
                    ),
                    radius = ringRadius,
                    center = centerPt,
                )
            }

            // Fine astrolabe concentric reference track
            drawCircle(
                color = outlineColor.copy(alpha = 0.24f),
                radius = ringRadius,
                center = centerPt,
                style = Stroke(width = 0.85.dp.toPx()),
            )
            drawCircle(
                color = outlineColor.copy(alpha = 0.14f),
                radius = ringRadius * 0.74f,
                center = centerPt,
                style = Stroke(width = 0.65.dp.toPx()),
            )

            // 6 Vakit celestial petal arcs around the 360° dial
            PrayerType.ordered.forEachIndexed { index, prayer ->
                val status = statuses[prayer] ?: PrayerStatus.PENDING
                val palette = palettes[index]
                val slotStart = -90f + (index * 60f) + 8f
                val fullSweep = 44f
                val localProgress = ((revealProgress.value * 1.35f) - (index * 0.06f)).coerceIn(0f, 1f)
                val eased = 1f - (1f - localProgress) * (1f - localProgress)
                val sweep = fullSweep * eased
                val midAngleRad = ((slotStart + fullSweep / 2f) * PI / 180.0)
                val midPoint = Offset(
                    x = centerPt.x + (cos(midAngleRad) * ringRadius).toFloat(),
                    y = centerPt.y + (sin(midAngleRad) * ringRadius).toFloat(),
                )

                when (status) {
                    PrayerStatus.PRAYED -> {
                        if (sweep > 0.5f) {
                            drawArc(
                                color = palette.accent.copy(alpha = 0.22f),
                                startAngle = slotStart,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx * 1.95f, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = palette.accent,
                                startAngle = slotStart,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            )
                        }
                        if (eased > 0.7f) {
                            drawCircle(
                                color = palette.subtleGlow.copy(alpha = ((eased - 0.7f) / 0.3f).coerceIn(0f, 1f)),
                                radius = strokePx * 0.30f,
                                center = midPoint,
                            )
                        }
                    }

                    PrayerStatus.MISSED -> {
                        if (sweep > 0.5f) {
                            drawArc(
                                color = missedColor.copy(alpha = 0.24f),
                                startAngle = slotStart,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx * 0.55f, cap = StrokeCap.Round),
                            )
                        }
                        if (eased > 0.35f) {
                            val dotAlpha = ((eased - 0.35f) / 0.65f).coerceIn(0f, 1f)
                            drawCircle(
                                color = missedColor.copy(alpha = 0.26f * dotAlpha),
                                radius = strokePx * 0.92f,
                                center = midPoint,
                            )
                            drawCircle(
                                color = missedColor.copy(alpha = dotAlpha),
                                radius = strokePx * 0.50f,
                                center = midPoint,
                            )
                        }
                    }

                    PrayerStatus.PENDING -> {
                        drawArc(
                            color = outlineColor.copy(alpha = 0.28f),
                            startAngle = slotStart,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx * 0.5f, cap = StrokeCap.Round),
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = "$prayedCount/6",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = VakitDisplayFontFamily,
                    fontSize = if (size >= 104.dp) 25.sp else 20.sp,
                    lineHeight = if (size >= 104.dp) 28.sp else 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (allPrayed) prayedColor else MaterialTheme.colorScheme.onSurface,
            )
            if (allPrayed) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(prayedColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            } else {
                Text(
                    text = "vakit",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VakitSansFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CompletionBreakdownPanel(
    completed: TodayContentState.Completed,
    isLandscape: Boolean,
    prayedColor: Color,
    missedColor: Color,
    onEditPrayer: (PrayerType) -> Unit,
    modifier: Modifier = Modifier,
) {
    VakitEditorialCard(
        modifier = modifier,
        cornerRadius = if (isLandscape) 22.dp else 24.dp,
    ) {
        Column(modifier = Modifier.padding(vertical = if (isLandscape) 6.dp else 8.dp)) {
            Text(
                text = "Vakit özeti · değiştirmek için dokun",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = VakitSansFontFamily,
                    letterSpacing = 0.25.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = if (isLandscape) 16.dp else 18.dp,
                    vertical = if (isLandscape) 6.dp else 8.dp,
                ),
            )

            PrayerType.ordered.forEachIndexed { index, prayer ->
                val status = completed.statuses[prayer] ?: PrayerStatus.PENDING

                if (index > 0) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        thickness = 0.6.dp,
                        modifier = Modifier.padding(horizontal = if (isLandscape) 16.dp else 18.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditPrayer(prayer) }
                        .padding(
                            horizontal = if (isLandscape) 16.dp else 18.dp,
                            vertical = if (isLandscape) 8.dp else 11.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PrayerEmblem(
                            prayer = prayer,
                            size = if (isLandscape) 32.dp else 38.dp,
                            onDarkCard = false,
                        )
                        Column {
                            Text(
                                text = prayer.displayName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = VakitSansFontFamily,
                                    fontSize = if (isLandscape) 14.5.sp else 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = prayer.rakatLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = if (isLandscape) 12.sp else 13.sp,
                                ),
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
                        border = BorderStroke(0.8.dp, chipColor.copy(alpha = 0.32f)),
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = VakitSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = chipColor,
                            modifier = Modifier.padding(
                                horizontal = if (isLandscape) 10.dp else 12.dp,
                                vertical = if (isLandscape) 4.dp else 5.dp,
                            ),
                        )
                    }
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
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrayerEmblem(
                    prayer = prayer,
                    size = 34.dp,
                    onDarkCard = false,
                )
                Text(
                    text = "${prayer.displayName} durumunu değiştir",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = VakitDisplayFontFamily,
                    ),
                )
            }
        },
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

@Preview(showBackground = true, name = "Bugün - Açık Tema (Dikey)")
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

@Preview(showBackground = true, widthDp = 840, heightDp = 390, name = "Bugün - Yatay Kokpit")
@Composable
private fun TodayScreenPreviewLandscape() {
    VakitTheme {
        CompositionLocalProvider(
            LocalVakitLayoutMetrics provides computeVakitLayoutMetrics(840.dp, 390.dp),
        ) {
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
                    contentPadding = PaddingValues(start = 86.dp),
                )
            }
        }
    }
}
