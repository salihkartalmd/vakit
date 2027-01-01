package com.salihkartal.vakit.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.salihkartal.vakit.data.PrayerStatus
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.PrayerCelestialCanvas
import com.salihkartal.vakit.ui.components.PrayerIosIconBadge
import com.salihkartal.vakit.ui.components.sfSymbolName
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.MissedTerracottaDark
import com.salihkartal.vakit.ui.theme.MissedTerracottaLight
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.palette
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.GlassSurfaceStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.scaffold.GlasmioListPage
import io.github.neoruaa.glasmio.ui.GlasmioActionSheetContent
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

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
    isTabActiveState: State<Boolean> = remember { mutableStateOf(true) },
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val layout = LocalVakitLayoutMetrics.current
    val layoutDirection = LocalLayoutDirection.current
    val colors = GlasmioTheme.colors
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val missedColor = if (isDark) MissedTerracottaDark else MissedTerracottaLight

    var editingPrayer by remember(uiState.selectedDateIso) { mutableStateOf<PrayerType?>(null) }
    var lastEditedPrayer by remember { mutableStateOf<PrayerType?>(null) }
    if (editingPrayer != null) {
        lastEditedPrayer = editingPrayer
    }

    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    // Snapshot branches so exiting AnimatedContent slots never read an empty list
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

    // Subtle atmospheric ambient wash inspired by Apple Weather / Fitness
    val activeTopPrayer = (contentState as? TodayContentState.Deck)?.pendingPrayers?.firstOrNull()
    val activePalette = activeTopPrayer?.palette(isDark)
    val targetBackdropColor = when {
        activePalette != null -> activePalette.ambientBackdrop
        contentState is TodayContentState.Completed && contentState.missedCount == 0 ->
            prayedColor.copy(alpha = if (isDark) 0.22f else 0.14f)
        contentState is TodayContentState.Completed ->
            colors.accent.copy(alpha = if (isDark) 0.16f else 0.10f)
        else -> Color.Transparent
    }
    val animatedBackdrop by animateColorAsState(
        targetValue = targetBackdropColor,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "today_ios_backdrop",
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed subtle ambient gradient over iOS groupedBackground (cached Brush)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val color = animatedBackdrop
                    val radius = maxOf(size.width, size.height) * 0.85f
                    val center = Offset(size.width * 0.5f, size.height * 0.22f)
                    val brush = if (size.width > 0f && size.height > 0f && color != Color.Transparent) {
                        Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = if (isDark) 0.24f else 0.18f),
                                color.copy(alpha = if (isDark) 0.08f else 0.05f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        )
                    } else {
                        null
                    }
                    onDrawBehind {
                        if (brush != null) {
                            drawCircle(brush = brush, radius = radius, center = center)
                        }
                    }
                },
        )

        if (layout.isLandscape) {
            TodayIosLandscapeShell(
                uiState = uiState,
                contentState = contentState,
                deckSnapshot = deckSnapshot,
                completedSnapshot = completedSnapshot,
                isTabActiveState = isTabActiveState,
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
            TodayIosPortraitShell(
                uiState = uiState,
                contentState = contentState,
                deckSnapshot = deckSnapshot,
                completedSnapshot = completedSnapshot,
                isTabActiveState = isTabActiveState,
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

    // Native iOS 27 Liquid Glass Action Sheet for editing a prayer status after completion
    val modalPrayer = editingPrayer ?: lastEditedPrayer
    GlasmioBottomSheet(
        visible = editingPrayer != null && modalPrayer != null,
        fitContent = true,
        onDismissRequest = { editingPrayer = null },
    ) {
        if (modalPrayer != null) {
            val currentStatus = uiState.state.statusFor(uiState.selectedDateIso, modalPrayer)
            val statusSubtitle = when (currentStatus) {
                PrayerStatus.PRAYED -> "Mevcut durum: Kılındı"
                PrayerStatus.MISSED -> "Mevcut durum: Kazaya eklendi"
                PrayerStatus.PENDING -> "Mevcut durum: Bekliyor"
            }
            GlasmioActionSheetContent(
                title = "${modalPrayer.displayName} Namazı",
                message = statusSubtitle,
            ) {
                GlasmioListRow(
                    title = "Kılındı olarak işaretle",
                    systemName = "checkmark.circle.fill",
                    showTopSeparator = false,
                    showDisclosure = false,
                    titleColor = prayedColor,
                    onClick = {
                        onUpdatePrayerStatus(uiState.selectedDateIso, modalPrayer, PrayerStatus.PRAYED)
                        editingPrayer = null
                    },
                )
                GlasmioListRow(
                    title = "Kazaya ekle",
                    systemName = "clock.badge.exclamationmark",
                    showDisclosure = false,
                    titleColor = missedColor,
                    onClick = {
                        onUpdatePrayerStatus(uiState.selectedDateIso, modalPrayer, PrayerStatus.MISSED)
                        editingPrayer = null
                    },
                )
                GlasmioListRow(
                    title = "Tekrar sıraya al",
                    systemName = "arrow.uturn.backward.circle",
                    showDisclosure = false,
                    onClick = {
                        onUpdatePrayerStatus(uiState.selectedDateIso, modalPrayer, PrayerStatus.PENDING)
                        editingPrayer = null
                    },
                )
                GlasmioListRow(
                    title = "Vazgeç",
                    showDisclosure = false,
                    titleAlignment = TextAlign.Center,
                    onClick = { editingPrayer = null },
                )
            }
        }
    }
}

@Composable
private fun TodayIosPortraitShell(
    uiState: VakitUiState,
    contentState: TodayContentState,
    deckSnapshot: TodayContentState.Deck?,
    completedSnapshot: TodayContentState.Completed?,
    isTabActiveState: State<Boolean>,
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
                start = startInset,
                end = endInset,
                top = topInset,
            ),
    ) {
        TodayIosTopToolbar(
            selectedDate = uiState.selectedDate,
            todayDate = uiState.todayDate,
            isViewingToday = uiState.isViewingToday,
            canNavigateForward = uiState.canNavigateForward,
            canUndo = uiState.canUndoSwipe,
            pendingCount = uiState.pendingPrayers.size,
            prayedCount = uiState.prayedCount,
            missedCount = uiState.missedCount,
            compact = false,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            onJumpToToday = onJumpToToday,
            onUndo = onUndoSwipe,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        TodayProgressPills(
            uiState = uiState,
            prayedColor = prayedColor,
            missedColor = missedColor,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = 8.dp),
        )

        AnimatedContent(
            targetState = contentState.mode,
            transitionSpec = {
                fadeIn(tween(240)) togetherWith fadeOut(tween(180))
            },
            label = "today_ios_portrait_content",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { mode ->
            when (mode) {
                TodayContentMode.LOADING -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = GlasmioTheme.colors.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                TodayContentMode.DECK -> {
                    val deck = deckSnapshot
                    if (deck != null && deck.pendingPrayers.isNotEmpty()) {
                        TodayIosDeckPane(
                            deck = deck,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            isLandscape = false,
                            isTabActiveState = isTabActiveState,
                            bottomClearance = bottomInset,
                            onSwipePrayer = onSwipePrayer,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                TodayContentMode.COMPLETED -> {
                    val completed = completedSnapshot
                    if (completed != null) {
                        TodayIosCompletedPane(
                            completed = completed,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            bottomClearance = bottomInset,
                            onEditPrayer = onEditPrayer,
                            onOpenQazaTab = onOpenQazaTab,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayIosLandscapeShell(
    uiState: VakitUiState,
    contentState: TodayContentState,
    deckSnapshot: TodayContentState.Deck?,
    completedSnapshot: TodayContentState.Completed?,
    isTabActiveState: State<Boolean>,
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
                start = startInset + 16.dp,
                end = endInset + 16.dp,
                top = topInset + 4.dp,
            ),
    ) {
        TodayIosTopToolbar(
            selectedDate = uiState.selectedDate,
            todayDate = uiState.todayDate,
            isViewingToday = uiState.isViewingToday,
            canNavigateForward = uiState.canNavigateForward,
            canUndo = uiState.canUndoSwipe,
            pendingCount = uiState.pendingPrayers.size,
            prayedCount = uiState.prayedCount,
            missedCount = uiState.missedCount,
            compact = true,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            onJumpToToday = onJumpToToday,
            onUndo = onUndoSwipe,
        )

        AnimatedContent(
            targetState = contentState.mode,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(160))
            },
            label = "today_ios_landscape_content",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { mode ->
            when (mode) {
                TodayContentMode.LOADING -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = GlasmioTheme.colors.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                TodayContentMode.DECK -> {
                    val deck = deckSnapshot
                    if (deck != null && deck.pendingPrayers.isNotEmpty()) {
                        TodayIosDeckPane(
                            deck = deck,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            isLandscape = true,
                            isTabActiveState = isTabActiveState,
                            bottomClearance = bottomInset,
                            onSwipePrayer = onSwipePrayer,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                TodayContentMode.COMPLETED -> {
                    val completed = completedSnapshot
                    if (completed != null) {
                        TodayIosCompletedPane(
                            completed = completed,
                            prayedColor = prayedColor,
                            missedColor = missedColor,
                            bottomClearance = bottomInset,
                            onEditPrayer = onEditPrayer,
                            onOpenQazaTab = onOpenQazaTab,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayIosTopToolbar(
    selectedDate: LocalDate,
    todayDate: LocalDate,
    isViewingToday: Boolean,
    canNavigateForward: Boolean,
    canUndo: Boolean,
    pendingCount: Int,
    prayedCount: Int,
    missedCount: Int,
    compact: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val turkishLocale = remember { Locale.forLanguageTag("tr-TR") }
    val fullDateFormatter = remember { DateTimeFormatter.ofPattern("d MMMM EEEE", turkishLocale) }
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("d MMM", turkishLocale) }

    val primaryTitle = remember(selectedDate, todayDate) {
        when (selectedDate) {
            todayDate -> "Bugün"
            todayDate.minusDays(1) -> "Dün"
            else -> selectedDate.format(shortDateFormatter)
        }
    }
    val dateSubtitle = remember(selectedDate, pendingCount, prayedCount, missedCount) {
        val dateText = selectedDate.format(fullDateFormatter)
        val statusText = when {
            pendingCount == 0 -> "$prayedCount kılındı" + if (missedCount > 0) " · $missedCount kaza" else ""
            else -> "$pendingCount vakit kaldı"
        }
        "$dateText · $statusText"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = primaryTitle,
                style = if (compact) {
                    textStyles[IosTextStyle.Title2, IosTextVariant.Emphasized]
                } else {
                    textStyles[IosTextStyle.LargeTitle, IosTextVariant.Emphasized]
                },
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = dateSubtitle,
                style = textStyles.footnote,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Liquid Glass iOS 27 trailing toolbar actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = canUndo,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f),
            ) {
                GlasmioIconButton(onClick = onUndo) {
                    SfIcon(
                        systemName = "arrow.uturn.backward",
                        contentDescription = "Geri al",
                        size = 18.dp,
                        tint = colors.content,
                    )
                }
            }

            if (!isViewingToday) {
                GlasmioButton(
                    onClick = onJumpToToday,
                    size = GlasmioButtonSize.Small,
                    emphasis = GlassEmphasis.Regular,
                ) {
                    Text(
                        text = "Bugün",
                        style = textStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
            }

            GlasmioIconButton(onClick = onPreviousDay) {
                SfIcon(
                    systemName = "chevron.left",
                    contentDescription = "Önceki gün",
                    size = 17.dp,
                    tint = colors.content,
                )
            }

            GlasmioIconButton(
                onClick = onNextDay,
                enabled = canNavigateForward,
            ) {
                SfIcon(
                    systemName = "chevron.right",
                    contentDescription = "Sonraki gün",
                    size = 17.dp,
                    tint = if (canNavigateForward) colors.content else colors.secondaryContent.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun TodayProgressPills(
    uiState: VakitUiState,
    prayedColor: Color,
    missedColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val activeTopPrayer = uiState.pendingPrayers.firstOrNull()

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrayerType.ordered.forEach { prayer ->
            val status = uiState.state.statusFor(uiState.selectedDateIso, prayer)
            val isCurrent = prayer == activeTopPrayer
            val targetColor = when {
                status == PrayerStatus.PRAYED -> prayedColor
                status == PrayerStatus.MISSED -> missedColor
                isCurrent -> colors.accent
                else -> colors.content.copy(alpha = 0.14f)
            }
            val barColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(260),
                label = "progress_pill_${prayer.name}",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(if (isCurrent) 4.5.dp else 3.5.dp)
                    .clip(CircleShape)
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun TodayIosDeckPane(
    deck: TodayContentState.Deck,
    prayedColor: Color,
    missedColor: Color,
    isLandscape: Boolean,
    isTabActiveState: State<Boolean>,
    bottomClearance: Dp,
    onSwipePrayer: (String, PrayerType, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles

    val visibleStack = remember(deck.pendingPrayers) { deck.pendingPrayers.take(3) }
    val topPrayer = visibleStack.first()
    val topCardKey = "${deck.dateIso}:${topPrayer.name}"

    val offsetX = remember(topCardKey) { Animatable(0f) }
    val offsetY = remember(topCardKey) { Animatable(0f) }
    var grabAnchorY by remember(topCardKey) { mutableStateOf(0f) }
    var cardSizePx by remember { mutableStateOf(IntSize(1, 1)) }
    var isCommitting by remember(topCardKey) { mutableStateOf(false) }
    var crossedThresholdDir by remember(topCardKey) { mutableStateOf(0) }

    // Sparkle celebration burst on card commit
    var sparkleSeed by remember { mutableLongStateOf(0L) }
    var sparklePrayed by remember { mutableStateOf(true) }
    val sparkleProgress = remember { Animatable(1f) }
    val sparkleParticles = remember(sparkleSeed, sparklePrayed) {
        if (sparkleSeed == 0L) emptyList() else generateSparkleBurst(sparkleSeed, sparklePrayed)
    }

    val currentDateIso by rememberUpdatedState(deck.dateIso)
    val currentHaptics by rememberUpdatedState(deck.hapticsEnabled)
    val currentOnSwipe by rememberUpdatedState(onSwipePrayer)

    val swipeThresholdPx = with(density) { (if (isLandscape) 86.dp else 104.dp).toPx() }
    val cardWidthPx = cardSizePx.width.toFloat().coerceAtLeast(with(density) { 280.dp.toPx() })
    val cardHeightPx = cardSizePx.height.toFloat().coerceAtLeast(with(density) { 340.dp.toPx() })

    val cardShape = remember { ContinuousRoundedRectangle(32.dp) }

    // Compute drag transform lazily inside graphicsLayer / Canvas lambdas (zero drag recompositions!)
    val readTransform = remember(topCardKey, cardWidthPx, swipeThresholdPx) {
        {
            computeCardDragTransform(
                offsetX = offsetX.value,
                offsetY = offsetY.value,
                grabAnchorY = grabAnchorY,
                cardWidthPx = cardWidthPx,
                swipeThresholdPx = swipeThresholdPx,
            )
        }
    }

    fun triggerCommit(prayed: Boolean, velocityX: Float = 0f, velocityY: Float = 0f) {
        if (isCommitting) return
        isCommitting = true
        if (currentHaptics) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val trajectory = computeExitTrajectory(
            prayed = prayed,
            currentOffsetX = offsetX.value,
            currentOffsetY = offsetY.value,
            velocityX = velocityX,
            velocityY = velocityY,
            containerWidthPx = cardWidthPx,
            containerHeightPx = cardHeightPx,
        )
        sparkleSeed = System.nanoTime()
        sparklePrayed = prayed
        scope.launch {
            sparkleProgress.snapTo(0f)
            sparkleProgress.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        scope.launch {
            val exitEasing = CubicBezierEasing(0.22f, 0.90f, 0.36f, 1f)
            coroutineScope {
                launch {
                    offsetX.animateTo(
                        targetValue = trajectory.targetX,
                        animationSpec = tween(trajectory.durationMs, easing = exitEasing),
                    )
                }
                launch {
                    offsetY.animateTo(
                        targetValue = trajectory.targetY,
                        animationSpec = tween(trajectory.durationMs, easing = exitEasing),
                    )
                }
            }
            currentOnSwipe(currentDateIso, topPrayer, prayed)
        }
    }

    val cardDeckContent: @Composable (Modifier) -> Unit = { deckModifier ->
        Box(
            modifier = deckModifier,
            contentAlignment = Alignment.Center,
        ) {
            // Render stacked cards back-to-front
            for (depth in (visibleStack.size - 1) downTo 0) {
                val prayer = visibleStack[depth]
                val isTop = depth == 0
                val cardKey = "${deck.dateIso}:${prayer.name}"

                key(cardKey) {
                    val totalIndex = PrayerType.ordered.indexOf(prayer) + 1

                    val interactiveModifier = if (isTop) {
                        Modifier
                            .onSizeChanged { cardSizePx = it }
                            .graphicsLayer {
                                val transform = readTransform()
                                translationX = offsetX.value
                                translationY = offsetY.value
                                rotationZ = transform.rotationZDeg
                                rotationY = transform.rotationYDeg
                                rotationX = transform.rotationXDeg
                                scaleX = transform.scale
                                scaleY = transform.scale
                                cameraDistance = 14f * density.density
                            }
                            .pointerInput(cardKey, swipeThresholdPx) {
                                val velocityTracker = VelocityTracker()
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        if (isCommitting) return@detectDragGestures
                                        velocityTracker.resetTracking()
                                        crossedThresholdDir = 0
                                        grabAnchorY = computeGrabAnchorY(
                                            touchY = startOffset.y,
                                            cardHeightPx = size.height.toFloat(),
                                        )
                                    },
                                    onDragCancel = {
                                        if (isCommitting) return@detectDragGestures
                                        crossedThresholdDir = 0
                                        scope.launch {
                                            coroutineScope {
                                                launch {
                                                    offsetX.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMediumLow,
                                                        ),
                                                    )
                                                }
                                                launch {
                                                    offsetY.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMediumLow,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (isCommitting) return@detectDragGestures
                                        val velocity = velocityTracker.calculateVelocity()
                                        val decision = resolveSwipeCommit(
                                            offsetX = offsetX.value,
                                            velocityX = velocity.x,
                                            swipeThresholdPx = swipeThresholdPx,
                                        )
                                        when (decision) {
                                            SwipeDecision.COMMIT_PRAYED -> triggerCommit(
                                                prayed = true,
                                                velocityX = velocity.x,
                                                velocityY = velocity.y,
                                            )
                                            SwipeDecision.COMMIT_MISSED -> triggerCommit(
                                                prayed = false,
                                                velocityX = velocity.x,
                                                velocityY = velocity.y,
                                            )
                                            SwipeDecision.NONE -> {
                                                crossedThresholdDir = 0
                                                scope.launch {
                                                    coroutineScope {
                                                        launch {
                                                            offsetX.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = 0.68f,
                                                                    stiffness = Spring.StiffnessMediumLow,
                                                                ),
                                                            )
                                                        }
                                                        launch {
                                                            offsetY.animateTo(
                                                                0f,
                                                                spring(
                                                                    dampingRatio = 0.68f,
                                                                    stiffness = Spring.StiffnessMediumLow,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        if (isCommitting) return@detectDragGestures
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val nextX = offsetX.value + dragAmount.x
                                        val nextY = dampVerticalOffset(offsetY.value, dragAmount.y)
                                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                            offsetX.snapTo(nextX)
                                            offsetY.snapTo(nextY)
                                        }
                                        val newDir = when {
                                            nextX >= swipeThresholdPx -> 1
                                            nextX <= -swipeThresholdPx -> -1
                                            else -> 0
                                        }
                                        if (newDir != 0 && newDir != crossedThresholdDir && currentHaptics) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        crossedThresholdDir = newDir
                                    },
                                )
                            }
                    } else {
                        Modifier.graphicsLayer {
                            val pose = computeStackCardPose(
                                depth = depth,
                                dragProgress = readTransform().dragProgress,
                                isLandscape = isLandscape,
                            )
                            translationX = pose.translationXDp.dp.toPx()
                            translationY = pose.translationYDp.dp.toPx()
                            rotationZ = pose.rotationZDeg
                            scaleX = pose.scale
                            scaleY = pose.scale
                            alpha = pose.alpha
                        }
                    }

                    IosPrayerDeckCard(
                        prayer = prayer,
                        orderNumber = totalIndex,
                        totalPrayers = PrayerType.ordered.size,
                        depth = depth,
                        isDark = isDark,
                        isLandscape = isLandscape,
                        isTabActiveState = isTabActiveState,
                        transformProvider = if (isTop) readTransform else null,
                        prayedColor = prayedColor,
                        missedColor = missedColor,
                        shape = cardShape,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(interactiveModifier),
                    )
                }
            }

            // Subtle celebratory particle overlay on card commit
            if (sparkleParticles.isNotEmpty() && sparkleProgress.value < 1f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val accent = if (sparklePrayed) prayedColor else missedColor
                    val t = sparkleProgress.value
                    sparkleParticles.forEach { p ->
                        val frame = evaluateSparkleParticle(p, t)
                        if (frame.alpha > 0.01f) {
                            val cx = frame.xFraction * size.width
                            val cy = frame.yFraction * size.height
                            val radius = (p.radiusDp.dp.toPx() * frame.scale).coerceAtLeast(1f)
                            drawCircle(
                                color = accent.copy(alpha = frame.alpha * 0.9f),
                                radius = radius,
                                center = Offset(cx, cy),
                            )
                        }
                    }
                }
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = bottomClearance + 4.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cardDeckContent(
                Modifier
                    .weight(0.56f)
                    .fillMaxHeight(),
            )

            Column(
                modifier = Modifier
                    .weight(0.44f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = topPrayer.displayName,
                    style = textStyles[IosTextStyle.Title1, IosTextVariant.Emphasized],
                    color = colors.content,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Kılındı için sağa, kaza için sola kaydır.",
                    style = textStyles.footnote,
                    color = colors.secondaryContent,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlasmioButton(
                        onClick = { triggerCommit(prayed = false) },
                        modifier = Modifier.weight(1f),
                        destructive = true,
                        emphasis = GlassEmphasis.Regular,
                        size = GlasmioButtonSize.Large,
                    ) {
                        SfIcon("xmark", null, size = 16.dp, tint = colors.destructive, weight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Text("Kaza", maxLines = 1)
                    }
                    GlasmioButton(
                        onClick = { triggerCommit(prayed = true) },
                        modifier = Modifier.weight(1f),
                        emphasis = GlassEmphasis.Prominent,
                        size = GlasmioButtonSize.Large,
                    ) {
                        SfIcon("checkmark", null, size = 16.dp, tint = Color.White, weight = FontWeight.SemiBold)
                        Spacer(Modifier.width(6.dp))
                        Text("Kılındı", maxLines = 1)
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = bottomClearance + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val deckWidth = minOf(maxWidth, 420.dp)
                val deckHeight = minOf(maxHeight, 520.dp)
                cardDeckContent(
                    Modifier
                        .width(deckWidth)
                        .height(deckHeight),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Authentic iOS 27 Liquid Glass action buttons below the card deck
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                GlasmioButton(
                    onClick = { triggerCommit(prayed = false) },
                    modifier = Modifier.weight(1f),
                    destructive = true,
                    emphasis = GlassEmphasis.Regular,
                    size = GlasmioButtonSize.Large,
                ) {
                    SfIcon(
                        systemName = "xmark",
                        contentDescription = null,
                        size = 17.dp,
                        tint = colors.destructive,
                        weight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Kaza", maxLines = 1)
                }

                GlasmioButton(
                    onClick = { triggerCommit(prayed = true) },
                    modifier = Modifier.weight(1f),
                    emphasis = GlassEmphasis.Prominent,
                    size = GlasmioButtonSize.Large,
                ) {
                    SfIcon(
                        systemName = "checkmark",
                        contentDescription = null,
                        size = 17.dp,
                        tint = Color.White,
                        weight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Kılındı", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun IosPrayerDeckCard(
    prayer: PrayerType,
    orderNumber: Int,
    totalPrayers: Int,
    depth: Int,
    isDark: Boolean,
    isLandscape: Boolean,
    isTabActiveState: State<Boolean>,
    transformProvider: (() -> CardDragTransform)?,
    prayedColor: Color,
    missedColor: Color,
    shape: ContinuousRoundedRectangle,
    modifier: Modifier = Modifier,
) {
    val textStyles = GlasmioTheme.textStyles
    val palette = remember(prayer, isDark) { prayer.palette(isDark) }
    val isTopCard = depth == 0
    val rimBrush = remember(isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
                Color.White.copy(alpha = if (isDark) 0.04f else 0.12f),
                Color.Transparent,
            ),
        )
    }

    // Only the front card casts a shadow, using analytic RRect fast-path while keeping
    // the exact ContinuousRoundedRectangle squircle for card clip & border.
    val shadowShape = remember { RoundedCornerShape(32.dp) }
    val shadowModifier = if (isTopCard) {
        Modifier.shadow(
            elevation = if (isDark) 20.dp else 14.dp,
            shape = shadowShape,
            clip = false,
            ambientColor = if (isDark) Color.Black.copy(alpha = 0.56f) else palette.accent.copy(alpha = 0.22f),
            spotColor = if (isDark) Color.Black.copy(alpha = 0.68f) else palette.accent.copy(alpha = 0.28f),
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .border(
                width = 0.65.dp,
                brush = rimBrush,
                shape = shape,
            ),
    ) {
        // Front card (depth 0) runs animated sky; next card (depth 1) renders static artwork so
        // it reveals seamlessly during drag; far back card (depth 2) only peeks ~10dp at the rim
        // so a lightweight sky gradient avoids a 3rd full multi-layer Canvas rasterization.
        if (depth <= 1) {
            PrayerCelestialCanvas(
                prayer = prayer,
                dragXProvider = { transformProvider?.invoke()?.normalizedDragX ?: 0f },
                dragYProvider = { transformProvider?.invoke()?.normalizedDragY ?: 0f },
                isDark = isDark,
                isLandscapeCard = isLandscape,
                animate = isTopCard,
                isTabActiveState = if (isTopCard) isTabActiveState else null,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val skyBrush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to palette.gradientStart,
                                0.50f to palette.gradientMid,
                                1.0f to palette.gradientEnd,
                            ),
                        )
                        onDrawBehind { drawRect(brush = skyBrush) }
                    },
            )
        }

        // Subtle directional feedback wash during drag — drawn in draw phase (zero recomposition)
        if (transformProvider != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = transformProvider()
                val strength = maxOf(t.rightStrength, t.leftStrength)
                if (strength > 0.01f) {
                    val tint = if (t.rightStrength >= t.leftStrength) prayedColor else missedColor
                    drawRect(color = tint.copy(alpha = strength * 0.22f))
                }
            }
        }

        // Card foreground content with soft frosted pills and high-contrast mode-aware typography
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (isLandscape) 18.dp else 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar inside card: soft translucent sequence pill + live swipe stamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.pillContainer.copy(alpha = if (isDark) 0.42f else 0.52f))
                        .border(
                            width = 0.5.dp,
                            color = Color.White.copy(alpha = if (isDark) 0.16f else 0.45f),
                            shape = CircleShape,
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SfIcon(
                            systemName = prayer.sfSymbolName(),
                            contentDescription = null,
                            size = 15.dp,
                            tint = palette.pillContent,
                            weight = FontWeight.Medium,
                        )
                        Text(
                            text = "$orderNumber / $totalPrayers",
                            style = textStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.pillContent,
                        )
                    }
                }

                // Dynamic swipe stamp pills (driven via graphicsLayer alpha for zero drag recomposition)
                if (transformProvider != null) {
                    Box(contentAlignment = Alignment.CenterEnd) {
                        SwipeStampBadge(
                            label = "KILINDI",
                            symbolName = "checkmark",
                            color = prayedColor,
                            alphaProvider = {
                                val r = transformProvider().rightStrength
                                if (r > 0.08f) ((r - 0.08f) / 0.92f).coerceIn(0f, 1f) else 0f
                            },
                        )
                        SwipeStampBadge(
                            label = "KAZA",
                            symbolName = "xmark",
                            color = missedColor,
                            alphaProvider = {
                                val l = transformProvider().leftStrength
                                if (l > 0.08f) ((l - 0.08f) / 0.92f).coerceIn(0f, 1f) else 0f
                            },
                        )
                    }
                }
            }

            // Bottom typography anchor over seamless progressive legibility cushion
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = prayer.displayName,
                    style = textStyles[IosTextStyle.LargeTitle, IosTextVariant.Emphasized].copy(
                        fontSize = if (isLandscape) 30.sp else 38.sp,
                        lineHeight = if (isLandscape) 34.sp else 42.sp,
                    ),
                    color = palette.inkPrimary,
                )
                Text(
                    text = "${prayer.phaseLabel} · ${prayer.rakatLabel}",
                    style = textStyles.subheadline.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!isLandscape) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            SfIcon("arrow.left", null, size = 12.dp, tint = palette.inkSecondary.copy(alpha = 0.80f))
                            Text(
                                text = "Kazaya ekle",
                                style = textStyles.caption1.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkSecondary.copy(alpha = 0.80f),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Kılındı",
                                style = textStyles.caption1.copy(fontWeight = FontWeight.Medium),
                                color = palette.inkSecondary.copy(alpha = 0.80f),
                            )
                            SfIcon("arrow.right", null, size = 12.dp, tint = palette.inkSecondary.copy(alpha = 0.80f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeStampBadge(
    label: String,
    symbolName: String,
    color: Color,
    alphaProvider: () -> Float,
) {
    val textStyles = GlasmioTheme.textStyles
    Box(
        modifier = Modifier
            .graphicsLayer {
                val a = alphaProvider()
                alpha = a
                val s = 0.88f + 0.12f * a
                scaleX = s
                scaleY = s
            }
            .clip(CircleShape)
            .background(color.copy(alpha = 0.92f))
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            SfIcon(
                systemName = symbolName,
                contentDescription = null,
                size = 13.dp,
                tint = Color.White,
                weight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = textStyles.caption1.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                ),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun TodayIosCompletedPane(
    completed: TodayContentState.Completed,
    prayedColor: Color,
    missedColor: Color,
    bottomClearance: Dp,
    onEditPrayer: (PrayerType) -> Unit,
    onOpenQazaTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val isPerfect = completed.missedCount == 0
    val prayedRatio by animateFloatAsState(
        targetValue = completed.prayedCount / PrayerType.ordered.size.toFloat(),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow),
        label = "completed_ring_ratio",
    )

    GlasmioListPage(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 6.dp,
            bottom = bottomClearance + 12.dp,
        ),
    ) {
        item(key = "completed_hero") {
            GlasmioCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Crisp Apple Fitness-inspired completion ring
                        Box(
                            modifier = Modifier.size(64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 7.dp.toPx()
                                val inset = strokeWidth / 2f
                                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                drawArc(
                                    color = colors.separator.copy(alpha = 0.35f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    color = if (isPerfect) prayedColor else colors.accent,
                                    startAngle = -90f,
                                    sweepAngle = 360f * prayedRatio,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                            }
                            SfIcon(
                                systemName = if (isPerfect) "checkmark" else "moon.stars.fill",
                                contentDescription = null,
                                size = 22.dp,
                                tint = if (isPerfect) prayedColor else colors.accent,
                                weight = FontWeight.Bold,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPerfect) "Günün tamamı kılındı" else "Gün tamamlandı",
                                style = textStyles[IosTextStyle.Title3, IosTextVariant.Emphasized],
                                color = colors.content,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (isPerfect) {
                                    "5 vaktin tamamı eksiksiz işaretlendi."
                                } else {
                                    "${completed.prayedCount} kılındı, ${completed.missedCount} vakit kaza havuzuna eklendi."
                                },
                                style = textStyles.subheadline,
                                color = colors.secondaryContent,
                            )
                        }
                    }

                    if (completed.totalQazaRemaining > 0) {
                        GlasmioButton(
                            onClick = onOpenQazaTab,
                            modifier = Modifier.fillMaxWidth(),
                            emphasis = GlassEmphasis.Prominent,
                            size = GlasmioButtonSize.Large,
                        ) {
                            SfIcon("clock.fill", null, size = 16.dp, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Kaza Havuzuna Git (${completed.totalQazaRemaining})")
                        }
                    }
                }
            }
        }

        item(key = "completed_list_title") {
            Spacer(modifier = Modifier.height(16.dp))
            GlasmioPreferenceGroupTitle("Günün Vakitleri")
        }

        item(key = "completed_grouped_list") {
            GlasmioGroupedList {
                PrayerType.ordered.forEachIndexed { index, prayer ->
                    val status = completed.statuses[prayer] ?: PrayerStatus.PENDING
                    val detailLabel = when (status) {
                        PrayerStatus.PRAYED -> "Kılındı"
                        PrayerStatus.MISSED -> "Kaza"
                        PrayerStatus.PENDING -> "Bekliyor"
                    }
                    val detailColor = when (status) {
                        PrayerStatus.PRAYED -> prayedColor
                        PrayerStatus.MISSED -> missedColor
                        PrayerStatus.PENDING -> colors.secondaryContent
                    }
                    GlasmioListRow(
                        title = prayer.displayName,
                        leading = { PrayerIosIconBadge(prayer = prayer) },
                        showTopSeparator = index > 0,
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = detailLabel,
                                    style = textStyles.subheadline.copy(fontWeight = FontWeight.Medium),
                                    color = detailColor,
                                )
                                SfIcon(
                                    systemName = "chevron.right",
                                    contentDescription = null,
                                    size = 14.dp,
                                    tint = colors.secondaryContent.copy(alpha = 0.55f),
                                )
                            }
                        },
                        onClick = { onEditPrayer(prayer) },
                    )
                }
            }
        }
    }
}
