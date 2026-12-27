package com.salihkartal.vakit

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salihkartal.vakit.ui.VakitTab
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.VakitViewModel
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.ProgressiveEdge
import com.salihkartal.vakit.ui.components.VakitIosNavigationBar
import com.salihkartal.vakit.ui.components.VakitProgressiveEdgeVeil
import com.salihkartal.vakit.ui.components.VakitRightVerticalNavigationBar
import com.salihkartal.vakit.ui.components.computeVakitLayoutMetrics
import com.salihkartal.vakit.ui.qaza.QazaScreen
import com.salihkartal.vakit.ui.settings.SettingsScreen
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.today.TodayScreen
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    val scope = rememberCoroutineScope()

    val qazaListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

    val activeScrollState = when (activeTab) {
        VakitTab.TODAY -> null
        VakitTab.QAZA -> qazaListState
        VakitTab.SETTINGS -> settingsListState
    }
    val navigationScrollState = rememberGlasmioNavigationScrollState(
        scrollState = activeScrollState,
        enabled = activeTab != VakitTab.TODAY,
    )

    val topEdgeHasScrolledContent by remember(activeScrollState) {
        derivedStateOf { activeScrollState?.canScrollBackward == true }
    }
    val bottomEdgeHasScrollableContent by remember(activeScrollState) {
        derivedStateOf { activeScrollState?.canScrollForward == true }
    }

    val topBlurAlphaState = animateFloatAsState(
        targetValue = if (topEdgeHasScrolledContent) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "top_blur_alpha",
    )
    val showBottomEdgeBlur = bottomEdgeHasScrollableContent || activeTab != VakitTab.TODAY
    val bottomBlurAlphaState = animateFloatAsState(
        targetValue = if (showBottomEdgeBlur) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "bottom_blur_alpha",
    )

    val layoutDirection = LocalLayoutDirection.current
    val statusBarInsets = WindowInsets.statusBars.asPaddingValues()
    val navBarInsets = WindowInsets.navigationBars.asPaddingValues()
    val cutoutInsets = WindowInsets.displayCutout.asPaddingValues()

    val bottomBarStyle = glasmioNavigationBarStyle()
    val bottomSafeInsets = WindowInsets.navigationBars.union(
        WindowInsets.displayCutout.only(WindowInsetsSides.Bottom),
    )
    val bottomBarInsets = if (bottomBarStyle == GlasmioNavigationBarStyle.Horizontal) {
        bottomSafeInsets.only(WindowInsetsSides.Bottom)
    } else {
        bottomSafeInsets
    }
    val bottomBarMargin = glasmioNavigationBarBottomMargin(bottomBarInsets)
    val safeBottom = bottomSafeInsets.asPaddingValues().calculateBottomPadding()
    val bottomBarClearance = safeBottom + bottomBarStyle.surfaceHeight + bottomBarMargin + 14.dp

    val statusBarTop = maxOf(
        statusBarInsets.calculateTopPadding(),
        cutoutInsets.calculateTopPadding(),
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

    val colors = GlasmioTheme.colors

    // Clean, single-capture Liquid Glass backdrop architecture:
    // - Layer 1 records real rendered pixels ONCE into `pageBackdrop` with opaque `groupedBackground`
    //   painted inside the recorded layer (prevents alpha=0 dark patches or far-card bleed).
    // - Page-internal controls use zero-overhead `CanvasBackdrop` (full Liquid Glass without double capture).
    // - Layer 2 directly refracts real live `pageBackdrop` pixels for both portrait & landscape bars.
    val solidPageBackdrop = rememberCanvasBackdrop(colors.groupedBackground)
    val pageBackdrop = rememberLayerBackdrop()

    val onSelectTab: (VakitTab) -> Unit = remember(navigationScrollState) {
        { selected ->
            if (activeTab != selected) {
                activeTab = selected
            }
            navigationScrollState.expand()
        }
    }
    val onReselectTab: (VakitTab) -> Unit = remember(navigationScrollState, viewModel, qazaListState, settingsListState, scope) {
        { reselected ->
            navigationScrollState.expand()
            when (reselected) {
                VakitTab.TODAY -> viewModel.selectToday()
                VakitTab.QAZA -> scope.launch { qazaListState.animateScrollToItem(0) }
                VakitTab.SETTINGS -> scope.launch { settingsListState.animateScrollToItem(0) }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground),
    ) {
        val layoutMetrics = computeVakitLayoutMetrics(maxWidth, maxHeight)
        val isLandscape = layoutMetrics.isLandscape
        val rightRailClearance = 92.dp

        val contentPadding = if (isLandscape) {
            PaddingValues(
                start = safeStart,
                top = statusBarTop,
                end = safeEnd + rightRailClearance,
                bottom = safeBottom + 10.dp,
            )
        } else {
            PaddingValues(
                start = safeStart,
                top = statusBarTop,
                end = safeEnd,
                bottom = bottomBarClearance,
            )
        }

        CompositionLocalProvider(LocalVakitLayoutMetrics provides layoutMetrics) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Full-bleed screen content, recorded once into pageBackdrop.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(pageBackdrop, reuseContent = true)
                        .trackBackdropPosition(pageBackdrop)
                        .background(colors.groupedBackground)
                        .then(
                            if (!isLandscape) {
                                Modifier.nestedScroll(navigationScrollState.nestedScrollConnection)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    GlasmioBackdropProvider(backdrop = solidPageBackdrop) {
                        CompositionLocalProvider(LocalBlurBackdrop provides pageBackdrop) {
                            VakitRetainedTabHost(
                                activeTab = activeTab,
                                uiState = uiState,
                                viewModel = viewModel,
                                qazaListState = qazaListState,
                                settingsListState = settingsListState,
                                onOpenQazaTab = { onSelectTab(VakitTab.QAZA) },
                                contentPadding = contentPadding,
                            )
                        }
                    }
                }

                // Layer 2 (Sibling outside pageBackdrop): Permanently-mounted progressive edge blurs
                // (animated alpha -> zero shader creation jank on tab tap) & authentic iOS 27 Liquid Glass nav.
                CompositionLocalProvider(
                    LocalGlassBackdrop provides pageBackdrop,
                    LocalBlurBackdrop provides pageBackdrop,
                ) {
                    VakitProgressiveEdgeVeil(
                        edge = ProgressiveEdge.TOP,
                        backdrop = pageBackdrop,
                        surfaceColor = colors.groupedBackground,
                        blurActive = topEdgeHasScrolledContent,
                        blurAlphaProvider = { topBlurAlphaState.value },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(statusBarTop + 28.dp),
                    )

                    if (isLandscape) {
                        VakitProgressiveEdgeVeil(
                            edge = ProgressiveEdge.BOTTOM,
                            backdrop = pageBackdrop,
                            surfaceColor = colors.groupedBackground,
                            blurActive = bottomEdgeHasScrollableContent,
                            blurAlphaProvider = { if (bottomEdgeHasScrollableContent) bottomBlurAlphaState.value else 0f },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(safeBottom + 28.dp),
                        )

                        VakitRightVerticalNavigationBar(
                            activeTab = activeTab,
                            onSelectTab = onSelectTab,
                            onReselectTab = onReselectTab,
                            backdrop = pageBackdrop,
                            hapticsEnabled = uiState.state.hapticsEnabled,
                            endInset = safeEnd,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    } else {
                        VakitProgressiveEdgeVeil(
                            edge = ProgressiveEdge.BOTTOM,
                            backdrop = pageBackdrop,
                            surfaceColor = colors.groupedBackground,
                            blurActive = showBottomEdgeBlur,
                            blurAlphaProvider = { bottomBlurAlphaState.value },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(bottomBarClearance + 20.dp),
                        )

                        VakitIosNavigationBar(
                            activeTab = activeTab,
                            onSelectTab = onSelectTab,
                            onReselectTab = onReselectTab,
                            style = bottomBarStyle,
                            windowInsets = bottomBarInsets,
                            bottomMargin = bottomBarMargin,
                            backdrop = pageBackdrop,
                            compactProgress = navigationScrollState.compactProgress,
                            scrollHintProgress = navigationScrollState.scrollHintProgress,
                            onExpand = { navigationScrollState.expand() },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Retained + silently pre-warmed root tab host that eliminates the tap-to-switch micro-stutter:
 * - On cold launch (`prewarmStage == 0`), only the active tab composes for instant startup.
 * - ~280ms after first frame (`prewarmStage == 1`), the remaining two tabs compose & render
 *   at alpha=0 behind the active tab for 2 frames to warm Compose slots, SF Symbol glyphs, and
 *   GPU shaders completely off-sight.
 * - Thereafter (`prewarmStage == 2`), inactive tabs remain warm in composition but are NOT placed
 *   (zero draw cost, zero touch interception), so tapping any tab in the Liquid Glass nav bar
 *   performs a sub-millisecond placement swap without colliding with the glass lens leap animation.
 */
@Composable
private fun VakitRetainedTabHost(
    activeTab: VakitTab,
    uiState: VakitUiState,
    viewModel: VakitViewModel,
    qazaListState: LazyListState,
    settingsListState: LazyListState,
    onOpenQazaTab: () -> Unit,
    contentPadding: PaddingValues,
) {
    var prewarmStage by remember { mutableIntStateOf(0) }
    var everMountedTabs by remember { mutableStateOf(setOf(activeTab)) }

    if (activeTab !in everMountedTabs) {
        everMountedTabs = everMountedTabs + activeTab
    }

    LaunchedEffect(Unit) {
        delay(280L)
        everMountedTabs = VakitTab.entries.toSet()
        prewarmStage = 1
        withFrameNanos { }
        withFrameNanos { }
        prewarmStage = 2
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (VakitTab.TODAY in everMountedTabs) {
            val isActive = activeTab == VakitTab.TODAY
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .retainedTabSlot(
                        isActive = isActive,
                        isPrewarming = !isActive && prewarmStage == 1,
                    ),
            ) {
                TodayScreen(
                    uiState = uiState,
                    onSwipePrayer = viewModel::swipePrayerForDate,
                    onUpdatePrayerStatus = viewModel::updateDayPrayerStatusForDate,
                    onUndoSwipe = viewModel::undoLastSwipeOnCurrentDay,
                    onPreviousDay = viewModel::selectPreviousDay,
                    onNextDay = viewModel::selectNextDay,
                    onJumpToToday = viewModel::selectToday,
                    onOpenQazaTab = onOpenQazaTab,
                    isTabActive = isActive,
                    contentPadding = contentPadding,
                )
            }
        }

        if (VakitTab.QAZA in everMountedTabs) {
            val isActive = activeTab == VakitTab.QAZA
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .retainedTabSlot(
                        isActive = isActive,
                        isPrewarming = !isActive && prewarmStage == 1,
                    ),
            ) {
                QazaScreen(
                    uiState = uiState,
                    listState = qazaListState,
                    onCompleteSingleQaza = { prayer ->
                        viewModel.completeSingleQaza(prayer, 1)
                    },
                    onCompleteFullDayQaza = viewModel::completeFullDayQaza,
                    onUndoLastQaza = viewModel::undoLastQazaCompletion,
                    onSetExactQaza = viewModel::setExactQazaCount,
                    onApplyCalculatedQaza = viewModel::applyCalculatedQaza,
                    contentPadding = contentPadding,
                )
            }
        }

        if (VakitTab.SETTINGS in everMountedTabs) {
            val isActive = activeTab == VakitTab.SETTINGS
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .retainedTabSlot(
                        isActive = isActive,
                        isPrewarming = !isActive && prewarmStage == 1,
                    ),
            ) {
                SettingsScreen(
                    uiState = uiState,
                    listState = settingsListState,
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
}

private fun Modifier.retainedTabSlot(
    isActive: Boolean,
    isPrewarming: Boolean,
): Modifier = this
    .zIndex(if (isActive) 1f else -1f)
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            when {
                isActive -> placeable.place(0, 0)
                isPrewarming -> placeable.placeWithLayer(0, 0) { alpha = 0f }
                // Inactive & already pre-warmed: keep composition/layout warm, skip draw & hit-test completely
            }
        }
    }
