package com.salihkartal.vakit

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salihkartal.vakit.ui.VakitTab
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
import io.github.neoruaa.glasmio.glass.rememberDetachedSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.rememberSharedGlassBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.conditionalLayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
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

    // High-FPS backdrop pipeline:
    // - Page-internal controls (buttons, switches, segmented controls, sliders) use a zero-overhead
    //   coordinate-independent CanvasBackdrop instead of a nested full-screen LayerBackdrop.
    // - Full-screen pageBackdrop capture is disabled while Today's animated card deck is visible
    //   (no scrolling content passes behind the nav bar), eliminating continuous RenderNode
    //   invalidations and keeping both card animations and floating nav dragging at locked 60-120fps.
    // - On scrolling tabs (Qaza, Settings, Completed Today), pageBackdrop is wrapped in Glasmio's
    //   shared + detached hardware snapshot cache for smooth glass refraction.
    val isTodayDeckVisible = activeTab == VakitTab.TODAY && !uiState.isDayCompleted
    val needsLiveBackdrop = !isTodayDeckVisible

    val solidPageBackdrop = rememberCanvasBackdrop(colors.groupedBackground)
    val pageBackdrop = rememberLayerBackdrop()
    val sharedPageBackdrop = rememberSharedGlassBackdrop(base = pageBackdrop, source = pageBackdrop)
    val detachedPageBackdrop = rememberDetachedSharedGlassBackdrop(
        backdrop = sharedPageBackdrop,
        enabled = { needsLiveBackdrop },
    )
    val overlayBackdrop = if (needsLiveBackdrop) detachedPageBackdrop else solidPageBackdrop

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground),
    ) {
        val layoutMetrics = computeVakitLayoutMetrics(maxWidth, maxHeight)
        val isLandscape = layoutMetrics.isLandscape
        val rightRailClearance = 94.dp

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
                // Layer 1: Full-bleed screen content (conditionally captured into pageBackdrop)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .conditionalLayerBackdrop(
                            backdrop = pageBackdrop,
                            reuseContent = true,
                            captureEnabled = needsLiveBackdrop,
                        )
                        .trackBackdropPosition(pageBackdrop)
                        .then(
                            if (!isLandscape) {
                                Modifier.nestedScroll(navigationScrollState.nestedScrollConnection)
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    GlasmioBackdropProvider(backdrop = solidPageBackdrop) {
                        CompositionLocalProvider(LocalBlurBackdrop provides overlayBackdrop) {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(180)) togetherWith
                                        fadeOut(animationSpec = tween(140))
                                },
                                label = "vakit_ios_root_tabs",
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

                                    VakitTab.SETTINGS -> SettingsScreen(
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
                }

                // Layer 2 (Sibling outside pageBackdrop): Smooth progressive edge veils &
                // adaptive floating glass navigation (bottom in portrait, right-vertical in landscape).
                CompositionLocalProvider(
                    LocalGlassBackdrop provides overlayBackdrop,
                    LocalBlurBackdrop provides overlayBackdrop,
                ) {
                    // Top edge progressive blur + silky fade under status bar
                    if (statusBarTop > 0.dp || topEdgeHasScrolledContent) {
                        VakitProgressiveEdgeVeil(
                            edge = ProgressiveEdge.TOP,
                            backdrop = overlayBackdrop,
                            surfaceColor = colors.groupedBackground,
                            blurActive = needsLiveBackdrop && topEdgeHasScrolledContent,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(statusBarTop + 34.dp),
                        )
                    }

                    if (isLandscape) {
                        // Soft bottom edge veil so landscape scrolling lists never clip harshly
                        VakitProgressiveEdgeVeil(
                            edge = ProgressiveEdge.BOTTOM,
                            backdrop = overlayBackdrop,
                            surfaceColor = colors.groupedBackground,
                            blurActive = needsLiveBackdrop && bottomEdgeHasScrollableContent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(safeBottom + 30.dp),
                        )

                        // Soft right-edge progressive veil behind the floating vertical rail
                        VakitProgressiveEdgeVeil(
                            edge = ProgressiveEdge.END,
                            backdrop = overlayBackdrop,
                            surfaceColor = colors.groupedBackground,
                            blurActive = false,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(safeEnd + rightRailClearance + 18.dp),
                        )

                        VakitRightVerticalNavigationBar(
                            activeTab = activeTab,
                            onSelectTab = { selected ->
                                activeTab = selected
                                navigationScrollState.expand()
                            },
                            onReselectTab = { reselected ->
                                navigationScrollState.expand()
                                when (reselected) {
                                    VakitTab.TODAY -> viewModel.selectToday()
                                    VakitTab.QAZA -> scope.launch { qazaListState.animateScrollToItem(0) }
                                    VakitTab.SETTINGS -> scope.launch { settingsListState.animateScrollToItem(0) }
                                }
                            },
                            backdrop = overlayBackdrop,
                            hapticsEnabled = uiState.state.hapticsEnabled,
                            endInset = safeEnd,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    } else {
                        // Generous silky progressive blur + cubic fade behind bottom floating nav bar
                        VakitProgressiveEdgeVeil(
                            edge = ProgressiveEdge.BOTTOM,
                            backdrop = overlayBackdrop,
                            surfaceColor = colors.groupedBackground,
                            blurActive = needsLiveBackdrop && (bottomEdgeHasScrollableContent || activeTab != VakitTab.TODAY),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(bottomBarClearance + 28.dp),
                        )

                        VakitIosNavigationBar(
                            activeTab = activeTab,
                            onSelectTab = { selected ->
                                activeTab = selected
                                navigationScrollState.expand()
                            },
                            onReselectTab = { reselected ->
                                navigationScrollState.expand()
                                when (reselected) {
                                    VakitTab.TODAY -> viewModel.selectToday()
                                    VakitTab.QAZA -> scope.launch { qazaListState.animateScrollToItem(0) }
                                    VakitTab.SETTINGS -> scope.launch { settingsListState.animateScrollToItem(0) }
                                }
                            },
                            style = bottomBarStyle,
                            windowInsets = bottomBarInsets,
                            bottomMargin = bottomBarMargin,
                            backdrop = overlayBackdrop,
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
