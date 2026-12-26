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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.salihkartal.vakit.ui.components.VakitIosNavigationBar
import com.salihkartal.vakit.ui.components.computeVakitLayoutMetrics
import com.salihkartal.vakit.ui.qaza.QazaScreen
import com.salihkartal.vakit.ui.settings.SettingsScreen
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.today.TodayScreen
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.LocalBlurBackdrop
import io.github.neoruaa.glasmio.glass.LocalGlassBackdrop
import io.github.neoruaa.glasmio.glass.progressiveBlurBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.layerBackdrop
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
    val bottomBarClearance = bottomBarInsets.asPaddingValues().calculateBottomPadding() +
        bottomBarStyle.surfaceHeight + bottomBarMargin + 14.dp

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

    // Dedicated recorded backdrop of the rendered pages for:
    // 1. The floating bottom iOS 27 Liquid Glass navigation bar & edge progressive blurs (sibling overlay)
    // 2. Cross-window modals (sheets, action sheets, alerts) via LocalBlurBackdrop.
    // Page-internal glass controls sample the solid/ambient host backdrop instead of this layer,
    // strictly preventing any recursive RenderNode backdrop feedback loop.
    val pageBackdrop = rememberLayerBackdrop()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.groupedBackground),
    ) {
        val layoutMetrics = computeVakitLayoutMetrics(maxWidth, maxHeight)
        val contentPadding = PaddingValues(
            start = safeStart,
            top = statusBarTop,
            end = safeEnd,
            bottom = bottomBarClearance,
        )

        CompositionLocalProvider(LocalVakitLayoutMetrics provides layoutMetrics) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Full-bleed screen content, recorded once into pageBackdrop
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(pageBackdrop, reuseContent = true)
                        .trackBackdropPosition(pageBackdrop)
                        .nestedScroll(navigationScrollState.nestedScrollConnection),
                ) {
                    GlasmioBackdropHost(
                        sampledColor = colors.groupedBackground,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CompositionLocalProvider(LocalBlurBackdrop provides pageBackdrop) {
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

                // Layer 2 (Sibling outside pageBackdrop): Live progressive edge blurs +
                // authentic 1:1 iOS 27 Liquid Glass Bottom Navigation Bar refracting real page pixels.
                CompositionLocalProvider(
                    LocalGlassBackdrop provides pageBackdrop,
                    LocalBlurBackdrop provides pageBackdrop,
                ) {
                    if (statusBarTop > 0.dp) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(statusBarTop + 14.dp)
                                .progressiveBlurBackdrop(
                                    backdrop = pageBackdrop,
                                    active = true,
                                    alpha = { 1f },
                                    bottomEdge = false,
                                ),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(bottomBarClearance + 8.dp)
                            .progressiveBlurBackdrop(
                                backdrop = pageBackdrop,
                                active = true,
                                alpha = { 1f },
                                bottomEdge = true,
                            ),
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
