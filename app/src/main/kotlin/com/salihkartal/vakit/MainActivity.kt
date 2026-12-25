package com.salihkartal.vakit

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salihkartal.vakit.ui.VakitTab
import com.salihkartal.vakit.ui.VakitViewModel
import com.salihkartal.vakit.ui.components.BottomProgressiveBlur
import com.salihkartal.vakit.ui.components.FloatingGlassDock
import com.salihkartal.vakit.ui.components.FloatingNavBarBottomMargin
import com.salihkartal.vakit.ui.components.FloatingNavRailStartMargin
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.TopProgressiveBlur
import com.salihkartal.vakit.ui.components.VakitDockOrientation
import com.salihkartal.vakit.ui.components.computeVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.floatingBarBottomClearance
import com.salihkartal.vakit.ui.components.floatingRailStartClearance
import com.salihkartal.vakit.ui.qaza.QazaScreen
import com.salihkartal.vakit.ui.settings.SettingsScreen
import com.salihkartal.vakit.ui.theme.DarkPrimary
import com.salihkartal.vakit.ui.theme.DarkSurface
import com.salihkartal.vakit.ui.theme.DarkTextPrimary
import com.salihkartal.vakit.ui.theme.LightPrimary
import com.salihkartal.vakit.ui.theme.LightSurface
import com.salihkartal.vakit.ui.theme.LightTextPrimary
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.today.TodayScreen
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: VakitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        disableSystemBarContrastScrim()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            VakitTheme(themeMode = uiState.state.themeMode) {
                val isDark = LocalIsDarkTheme.current
                DisposableEffect(isDark) {
                    val barStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(
                        statusBarStyle = barStyle,
                        navigationBarStyle = barStyle,
                    )
                    disableSystemBarContrastScrim()
                    onDispose {}
                }

                VakitAppShell(viewModel = viewModel)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun disableSystemBarContrastScrim() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.isStatusBarContrastEnforced = false
            }
            window.isNavigationBarContrastEnforced = false
        }
    }
}

@Composable
private fun VakitAppShell(viewModel: VakitViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(VakitTab.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }
    val hazeState = rememberHazeState()
    val isDark = LocalIsDarkTheme.current

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember {
        mutableFloatStateOf(VakitTab.entries.indexOf(activeTab).coerceAtLeast(0).toFloat())
    }

    val layoutDirection = LocalLayoutDirection.current
    val statusBarInsets = WindowInsets.statusBars.asPaddingValues()
    val navBarInsets = WindowInsets.navigationBars.asPaddingValues()
    val cutoutInsets = WindowInsets.displayCutout.asPaddingValues()

    val statusBarTop = maxOf(
        statusBarInsets.calculateTopPadding(),
        cutoutInsets.calculateTopPadding(),
    )
    val navBarBottom = maxOf(
        navBarInsets.calculateBottomPadding(),
        cutoutInsets.calculateBottomPadding(),
    )
    val safeStart = maxOf(
        navBarInsets.calculateStartPadding(layoutDirection),
        statusBarInsets.calculateStartPadding(layoutDirection),
        cutoutInsets.calculateStartPadding(layoutDirection),
    )
    val safeEnd = maxOf(
        navBarInsets.calculateEndPadding(layoutDirection),
        statusBarInsets.calculateEndPadding(layoutDirection),
        cutoutInsets.calculateEndPadding(layoutDirection),
    )

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.showUndo) "Geri Al" else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoLastAction()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val layoutMetrics = computeVakitLayoutMetrics(maxWidth, maxHeight)
        val isVerticalDock = layoutMetrics.dockOrientation == VakitDockOrientation.VERTICAL_START

        val contentPadding = if (isVerticalDock) {
            PaddingValues(
                start = floatingRailStartClearance(safeStart),
                top = statusBarTop,
                end = safeEnd,
                bottom = navBarBottom,
            )
        } else {
            PaddingValues(
                start = safeStart,
                top = statusBarTop,
                end = safeEnd,
                bottom = floatingBarBottomClearance(navBarBottom),
            )
        }

        CompositionLocalProvider(LocalVakitLayoutMetrics provides layoutMetrics) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Full-bleed edge-to-edge screen content captured as backdrop blur source.
                // Applying background AFTER hazeSource keeps the captured source opaque
                // with zero transparent-edge halo artifacts while pages glide live.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = hazeState)
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    VakitScrubContentHost(
                        activeTab = activeTab,
                        isScrubbing = isScrubbing,
                        scrubPosition = scrubPosition,
                        isVertical = isVerticalDock,
                        modifier = Modifier.fillMaxSize(),
                    ) { tab ->
                        when (tab) {
                            VakitTab.TODAY -> TodayScreen(
                                uiState = uiState,
                                onSwipePrayer = viewModel::swipePrayerForDate,
                                onUpdatePrayerStatus = viewModel::updateDayPrayerStatusForDate,
                                onUndoSwipe = viewModel::undoLastSwipeOnCurrentDay,
                                onPreviousDay = viewModel::selectPreviousDay,
                                onNextDay = viewModel::selectNextDay,
                                onJumpToToday = viewModel::selectToday,
                                onOpenQazaTab = { activeTab = VakitTab.QAZA },
                                contentPadding = contentPadding,
                            )

                            VakitTab.QAZA -> QazaScreen(
                                uiState = uiState,
                                onCompleteSingleQaza = { prayer ->
                                    viewModel.completeSingleQaza(prayer, 1)
                                },
                                onCompleteFullDayQaza = viewModel::completeFullDayQaza,
                                onSetExactQaza = viewModel::setExactQazaCount,
                                onApplyCalculatedQaza = viewModel::applyCalculatedQaza,
                                contentPadding = contentPadding,
                            )

                            VakitTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onReminderEnabledChange = viewModel::setReminderEnabled,
                                onReminderTimeChange = viewModel::setReminderTime,
                                onSkipReminderIfDoneChange = viewModel::setSkipReminderIfDone,
                                onSendTestNotification = { viewModel.sendTestNotification() },
                                onThemeModeChange = viewModel::setThemeMode,
                                onHapticsChange = viewModel::setHapticsEnabled,
                                onResetToday = viewModel::resetSelectedDay,
                                contentPadding = contentPadding,
                            )
                        }
                    }
                }

                // Slim top progressive blur staying right at status bar level in both orientations
                TopProgressiveBlur(
                    hazeState = hazeState,
                    statusBarTop = statusBarTop,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                // Slim bottom progressive blur only in Portrait underneath the horizontal floating pill
                if (!isVerticalDock) {
                    BottomProgressiveBlur(
                        hazeState = hazeState,
                        navBarBottom = navBarBottom,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }

                // Adaptive Liquid Frosted Glass Dock (bottom pill in Portrait, start rail in Landscape)
                val dockModifier = if (isVerticalDock) {
                    Modifier
                        .align(Alignment.CenterStart)
                        .padding(
                            start = safeStart + FloatingNavRailStartMargin,
                            top = statusBarTop + 8.dp,
                            bottom = navBarBottom + 8.dp,
                        )
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = safeStart,
                            end = safeEnd,
                            bottom = navBarBottom + FloatingNavBarBottomMargin,
                        )
                }

                FloatingGlassDock(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    hazeState = hazeState,
                    orientation = layoutMetrics.dockOrientation,
                    hapticsEnabled = uiState.state.hapticsEnabled,
                    onScrubStateChange = { scrubbing, position ->
                        isScrubbing = scrubbing
                        scrubPosition = position
                    },
                    modifier = dockModifier,
                )

                // Undo/feedback Snackbar anchored as a sleek top floating banner so bottom thumb
                // controls and the floating glass dock are never obstructed in either orientation.
                val snackbarModifier = if (isVerticalDock) {
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(
                            start = floatingRailStartClearance(safeStart) + 12.dp,
                            top = statusBarTop + 8.dp,
                            end = safeEnd + 16.dp,
                        )
                        .widthIn(max = 460.dp)
                } else {
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(
                            start = safeStart + 16.dp,
                            top = statusBarTop + 8.dp,
                            end = safeEnd + 16.dp,
                        )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = snackbarModifier,
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(18.dp),
                        containerColor = if (isDark) LightSurface else DarkSurface,
                        contentColor = if (isDark) LightTextPrimary else DarkTextPrimary,
                        actionColor = if (isDark) LightPrimary else DarkPrimary,
                    )
                }
            }
        }
    }
}

/**
 * Passive, gesture-free page transition host driven exclusively by the floating glass dock's
 * live scrub state (`isScrubbing`, `scrubPosition`) and `activeTab`.
 *
 * - Never attaches pointer handlers so `TodayScreen`'s horizontal prayer card swipes are 100% uncontested.
 * - Glides horizontally in Portrait and vertically in Landscape with subtle depth scale & fade parallax.
 * - Direct non-adjacent taps (`TODAY` <-> `SETTINGS`) cross-glide cleanly without flashing `QAZA`.
 */
@Composable
private fun VakitScrubContentHost(
    activeTab: VakitTab,
    isScrubbing: Boolean,
    scrubPosition: Float,
    isVertical: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (VakitTab) -> Unit,
) {
    val tabs = VakitTab.entries
    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val lastIndex = (tabs.size - 1).coerceAtLeast(0)
    val layoutDirection = LocalLayoutDirection.current

    val pagePositionAnim = remember { Animatable(activeIndex.toFloat()) }
    var previousScrubbing by remember { mutableStateOf(false) }
    var lastObservedActiveIndex by remember { mutableIntStateOf(activeIndex) }

    var directFromIndex by remember { mutableStateOf<Int?>(null) }
    var directToIndex by remember { mutableIntStateOf(activeIndex) }
    val directProgressAnim = remember { Animatable(1f) }

    LaunchedEffect(activeIndex, isScrubbing, scrubPosition) {
        if (isScrubbing) {
            directFromIndex = null
            previousScrubbing = true
            lastObservedActiveIndex = activeIndex
        } else if (previousScrubbing) {
            // Settle smoothly from exact release position in lockstep with the glass pill
            directFromIndex = null
            lastObservedActiveIndex = activeIndex
            pagePositionAnim.snapTo(scrubPosition)
            previousScrubbing = false
            pagePositionAnim.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else if (activeIndex != lastObservedActiveIndex) {
            val from = lastObservedActiveIndex
            lastObservedActiveIndex = activeIndex
            if (abs(activeIndex - from) > 1) {
                directFromIndex = from
                directToIndex = activeIndex
                pagePositionAnim.snapTo(activeIndex.toFloat())
                directProgressAnim.snapTo(0f)
                directProgressAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.84f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
                directFromIndex = null
            } else {
                directFromIndex = null
                pagePositionAnim.animateTo(
                    targetValue = activeIndex.toFloat(),
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
        }
    }

    val displayPosition = if (isScrubbing || previousScrubbing) {
        scrubPosition
    } else {
        pagePositionAnim.value
    }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
    ) {
        val density = LocalDensity.current
        val viewportSpanPx = with(density) {
            (if (isVertical) maxHeight else maxWidth).toPx()
        }.coerceAtLeast(1f)
        val rtlSign = if (!isVertical && layoutDirection == LayoutDirection.Rtl) -1f else 1f

        val jumpFrom = directFromIndex
        val visibleSlots: List<ScrubPageSlotState> = if (jumpFrom != null && !isScrubbing) {
            val progress = directProgressAnim.value.coerceIn(0f, 1f)
            val direction = if (directToIndex > jumpFrom) 1f else -1f
            listOf(
                ScrubPageSlotState(
                    tabIndex = jumpFrom,
                    delta = -direction * progress,
                    isEdgeOverscroll = false,
                ),
                ScrubPageSlotState(
                    tabIndex = directToIndex,
                    delta = direction * (1f - progress),
                    isEdgeOverscroll = false,
                ),
            )
        } else {
            tabs.indices.mapNotNull { index ->
                val delta = index.toFloat() - displayPosition
                val isEdgeOverscroll = (index == 0 && displayPosition < 0f) ||
                    (index == lastIndex && displayPosition > lastIndex.toFloat())
                if (isEdgeOverscroll || abs(delta) < 0.995f) {
                    ScrubPageSlotState(
                        tabIndex = index,
                        delta = delta,
                        isEdgeOverscroll = isEdgeOverscroll,
                    )
                } else {
                    null
                }
            }
        }

        visibleSlots.forEach { slot ->
            val tab = tabs[slot.tabIndex]
            key(tab) {
                ScrubPageSlot(
                    delta = slot.delta,
                    isEdgeOverscroll = slot.isEdgeOverscroll,
                    viewportSpanPx = viewportSpanPx,
                    isVertical = isVertical,
                    rtlSign = rtlSign,
                ) {
                    content(tab)
                }
            }
        }
    }
}

private data class ScrubPageSlotState(
    val tabIndex: Int,
    val delta: Float,
    val isEdgeOverscroll: Boolean,
)

@Composable
private fun ScrubPageSlot(
    delta: Float,
    isEdgeOverscroll: Boolean,
    viewportSpanPx: Float,
    isVertical: Boolean,
    rtlSign: Float,
    content: @Composable () -> Unit,
) {
    val clampedProgress = if (isEdgeOverscroll) 0f else abs(delta).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(1f - clampedProgress)
            .graphicsLayer {
                val translationPx = if (isEdgeOverscroll) {
                    delta * viewportSpanPx * 0.26f
                } else {
                    delta * viewportSpanPx
                }
                if (isVertical) {
                    translationY = translationPx
                } else {
                    translationX = translationPx * rtlSign
                }
                val scale = 1f - 0.04f * clampedProgress
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.28f * clampedProgress
            },
    ) {
        content()
    }
}
