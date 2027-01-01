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
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salihkartal.vakit.data.PrayerType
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
import com.salihkartal.vakit.ui.summary.SummaryScreen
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
import io.github.neoruaa.glasmio.scaffold.GlasmioNavigationScrollState
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarBottomMargin
import io.github.neoruaa.glasmio.scaffold.glasmioNavigationBarStyle
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioNavigationScrollState
import io.github.neoruaa.glasmio.ui.GlasmioNavigationBarStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.LocalDate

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
    // Decouple immediate Liquid Glass nav bar selection from displayed content tab:
    // Frame 0 only updates the nav bar so its glass lens lifts & launches cleanly at 120fps,
    // then 2 VSYNC frames later the retained tab RenderNode swaps into view with zero recomposition.
    val navSelectedTabState = rememberSaveable { mutableStateOf(VakitTab.TODAY) }
    val displayedTabState = rememberSaveable { mutableStateOf(VakitTab.TODAY) }
    val scope = rememberCoroutineScope()

    TabSelectionBridge(
        navSelectedTabState = navSelectedTabState,
        displayedTabState = displayedTabState,
    )

    val summaryListState = rememberLazyListState()
    val qazaListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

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

    VakitNavigationScrollHost(
        displayedTabState = displayedTabState,
        summaryListState = summaryListState,
        qazaListState = qazaListState,
        settingsListState = settingsListState,
    ) { navigationScrollState ->
        VakitShellContent(
            uiState = uiState,
            viewModel = viewModel,
            navSelectedTabState = navSelectedTabState,
            displayedTabState = displayedTabState,
            navigationScrollState = navigationScrollState,
            summaryListState = summaryListState,
            qazaListState = qazaListState,
            settingsListState = settingsListState,
            solidPageBackdrop = solidPageBackdrop,
            pageBackdrop = pageBackdrop,
            groupedBackground = colors.groupedBackground,
            bottomBarStyle = bottomBarStyle,
            bottomBarInsets = bottomBarInsets,
            bottomBarMargin = bottomBarMargin,
            safeStart = safeStart,
            statusBarTop = statusBarTop,
            safeEnd = safeEnd,
            safeBottom = safeBottom,
            bottomBarClearance = bottomBarClearance,
            scope = scope,
        )
    }
}

@Composable
private fun VakitShellContent(
    uiState: VakitUiState,
    viewModel: VakitViewModel,
    navSelectedTabState: MutableState<VakitTab>,
    displayedTabState: State<VakitTab>,
    navigationScrollState: GlasmioNavigationScrollState,
    summaryListState: LazyListState,
    qazaListState: LazyListState,
    settingsListState: LazyListState,
    solidPageBackdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    pageBackdrop: io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop,
    groupedBackground: ComposeColor,
    bottomBarStyle: GlasmioNavigationBarStyle,
    bottomBarInsets: WindowInsets,
    bottomBarMargin: Dp,
    safeStart: Dp,
    statusBarTop: Dp,
    safeEnd: Dp,
    safeBottom: Dp,
    bottomBarClearance: Dp,
    scope: kotlinx.coroutines.CoroutineScope,
) {
    val onExpandNav: () -> Unit = remember(navigationScrollState) {
        { navigationScrollState.expand() }
    }
    val onSelectTab: (VakitTab) -> Unit = remember(navigationScrollState) {
        { selected ->
            if (navSelectedTabState.value != selected) {
                navSelectedTabState.value = selected
            }
            navigationScrollState.expand()
        }
    }
    val onOpenQazaTab: () -> Unit = remember(onSelectTab) {
        { onSelectTab(VakitTab.QAZA) }
    }
    val onOpenDateInToday: (LocalDate) -> Unit = remember(viewModel, onSelectTab) {
        { date ->
            viewModel.selectDate(date)
            onSelectTab(VakitTab.TODAY)
        }
    }
    val onReselectTab: (VakitTab) -> Unit = remember(
        navigationScrollState,
        viewModel,
        summaryListState,
        qazaListState,
        settingsListState,
        scope,
    ) {
        { reselected ->
            navigationScrollState.expand()
            when (reselected) {
                VakitTab.TODAY -> viewModel.selectToday()
                VakitTab.SUMMARY -> scope.launch { summaryListState.animateScrollToItem(0) }
                VakitTab.QAZA -> scope.launch { qazaListState.animateScrollToItem(0) }
                VakitTab.SETTINGS -> scope.launch { settingsListState.animateScrollToItem(0) }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(groupedBackground),
    ) {
        val layoutMetrics = computeVakitLayoutMetrics(maxWidth, maxHeight)
        val isLandscape = layoutMetrics.isLandscape
        val rightRailClearance = 92.dp

        val contentPadding = remember(
            isLandscape,
            safeStart,
            statusBarTop,
            safeEnd,
            safeBottom,
            bottomBarClearance,
        ) {
            if (isLandscape) {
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
        }

        CompositionLocalProvider(LocalVakitLayoutMetrics provides layoutMetrics) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Layer 1: Full-bleed screen content, recorded once into pageBackdrop.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(pageBackdrop, reuseContent = true)
                        .trackBackdropPosition(pageBackdrop)
                        .background(groupedBackground)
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
                                navSelectedTabState = navSelectedTabState,
                                displayedTabState = displayedTabState,
                                uiState = uiState,
                                viewModel = viewModel,
                                summaryListState = summaryListState,
                                qazaListState = qazaListState,
                                settingsListState = settingsListState,
                                onOpenQazaTab = onOpenQazaTab,
                                onOpenDateInToday = onOpenDateInToday,
                                contentPadding = contentPadding,
                            )
                        }
                    }
                }

                // Layer 2 (Sibling outside pageBackdrop): Isolated edge blurs & authentic iOS 27 Liquid Glass nav.
                CompositionLocalProvider(
                    LocalGlassBackdrop provides pageBackdrop,
                    LocalBlurBackdrop provides pageBackdrop,
                ) {
                    VakitEdgeVeilsOverlay(
                        displayedTabState = displayedTabState,
                        summaryListState = summaryListState,
                        qazaListState = qazaListState,
                        settingsListState = settingsListState,
                        isLandscape = isLandscape,
                        pageBackdrop = pageBackdrop,
                        surfaceColor = groupedBackground,
                        statusBarTop = statusBarTop,
                        safeBottom = safeBottom,
                        bottomBarClearance = bottomBarClearance,
                    )

                    if (isLandscape) {
                        VakitLandscapeNavigationHost(
                            navSelectedTabState = navSelectedTabState,
                            onSelectTab = onSelectTab,
                            onReselectTab = onReselectTab,
                            backdrop = pageBackdrop,
                            hapticsEnabled = uiState.state.hapticsEnabled,
                            endInset = safeEnd,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    } else {
                        VakitPortraitNavigationHost(
                            navSelectedTabState = navSelectedTabState,
                            onSelectTab = onSelectTab,
                            onReselectTab = onReselectTab,
                            style = bottomBarStyle,
                            windowInsets = bottomBarInsets,
                            bottomMargin = bottomBarMargin,
                            backdrop = pageBackdrop,
                            compactProgress = navigationScrollState.compactProgress,
                            scrollHintProgress = navigationScrollState.scrollHintProgress,
                            onExpand = onExpandNav,
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Isolates reading [displayedTabState] for [rememberGlasmioNavigationScrollState] so tab switches
 * only re-bind the scroll state without forcing [VakitAppShell], [VakitRetainedTabHost], or
 * [VakitPortraitNavigationHost] to recompose.
 */
@Composable
private fun VakitNavigationScrollHost(
    displayedTabState: State<VakitTab>,
    summaryListState: LazyListState,
    qazaListState: LazyListState,
    settingsListState: LazyListState,
    content: @Composable (GlasmioNavigationScrollState) -> Unit,
) {
    val displayedTab = displayedTabState.value
    val activeScrollState = when (displayedTab) {
        VakitTab.TODAY -> null
        VakitTab.SUMMARY -> summaryListState
        VakitTab.QAZA -> qazaListState
        VakitTab.SETTINGS -> settingsListState
    }
    val navigationScrollState = rememberGlasmioNavigationScrollState(
        scrollState = activeScrollState,
        enabled = displayedTab != VakitTab.TODAY,
    )
    content(navigationScrollState)
}

/**
 * Isolated progressive edge blur overlay.
 * - While scrolling within the same tab, top/bottom blurs fade smoothly over 160ms.
 * - When switching tabs (especially into Today), edge blurs snap immediately so no 160ms
 *   two-pass AGSL progressive blur animation competes with the Liquid Glass nav lens leap.
 */
@Composable
private fun BoxScope.VakitEdgeVeilsOverlay(
    displayedTabState: State<VakitTab>,
    summaryListState: LazyListState,
    qazaListState: LazyListState,
    settingsListState: LazyListState,
    isLandscape: Boolean,
    pageBackdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    surfaceColor: ComposeColor,
    statusBarTop: Dp,
    safeBottom: Dp,
    bottomBarClearance: Dp,
) {
    val displayedTab = displayedTabState.value
    val activeScrollState = when (displayedTab) {
        VakitTab.TODAY -> null
        VakitTab.SUMMARY -> summaryListState
        VakitTab.QAZA -> qazaListState
        VakitTab.SETTINGS -> settingsListState
    }

    val topEdgeHasScrolledContent by remember(activeScrollState) {
        derivedStateOf { activeScrollState?.canScrollBackward == true }
    }
    val bottomEdgeHasScrollableContent by remember(activeScrollState) {
        derivedStateOf { activeScrollState?.canScrollForward == true }
    }
    val showBottomEdgeBlur = if (isLandscape) {
        bottomEdgeHasScrollableContent
    } else {
        bottomEdgeHasScrollableContent || displayedTab != VakitTab.TODAY
    }

    val topBlurAlpha = remember { Animatable(if (topEdgeHasScrolledContent) 1f else 0f) }
    val bottomBlurAlpha = remember { Animatable(if (showBottomEdgeBlur) 1f else 0f) }
    var lastObservedTab by remember { mutableStateOf(displayedTab) }

    LaunchedEffect(displayedTab, topEdgeHasScrolledContent, showBottomEdgeBlur) {
        val tabChanged = lastObservedTab != displayedTab
        lastObservedTab = displayedTab
        val topTarget = if (topEdgeHasScrolledContent) 1f else 0f
        val bottomTarget = if (showBottomEdgeBlur) 1f else 0f
        if (tabChanged) {
            topBlurAlpha.snapTo(topTarget)
            bottomBlurAlpha.snapTo(bottomTarget)
        } else {
            launch {
                if (topBlurAlpha.targetValue != topTarget) {
                    topBlurAlpha.animateTo(topTarget, animationSpec = tween(durationMillis = 160))
                }
            }
            launch {
                if (bottomBlurAlpha.targetValue != bottomTarget) {
                    bottomBlurAlpha.animateTo(bottomTarget, animationSpec = tween(durationMillis = 160))
                }
            }
        }
    }

    val isTopBlurActive by remember {
        derivedStateOf { topBlurAlpha.value > 0.005f }
    }
    val isBottomBlurActive by remember {
        derivedStateOf { bottomBlurAlpha.value > 0.005f }
    }

    VakitProgressiveEdgeVeil(
        edge = ProgressiveEdge.TOP,
        backdrop = pageBackdrop,
        surfaceColor = surfaceColor,
        blurActive = isTopBlurActive,
        blurAlphaProvider = { topBlurAlpha.value },
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .height(statusBarTop + 28.dp),
    )

    VakitProgressiveEdgeVeil(
        edge = ProgressiveEdge.BOTTOM,
        backdrop = pageBackdrop,
        surfaceColor = surfaceColor,
        blurActive = isBottomBlurActive,
        blurAlphaProvider = { bottomBlurAlpha.value },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(if (isLandscape) safeBottom + 28.dp else bottomBarClearance + 20.dp),
    )
}

@Composable
private fun TabSelectionBridge(
    navSelectedTabState: MutableState<VakitTab>,
    displayedTabState: MutableState<VakitTab>,
) {
    val target = navSelectedTabState.value
    LaunchedEffect(target) {
        if (displayedTabState.value != target) {
            // Give GlasmioNavigationBar 2 VSYNC frames (~16ms on 120Hz) to lift & launch
            // its Liquid Glass lens smoothly before swapping the active tab RenderNode.
            withFrameNanos { }
            withFrameNanos { }
            displayedTabState.value = target
        }
    }
}

@Composable
private fun VakitPortraitNavigationHost(
    navSelectedTabState: State<VakitTab>,
    onSelectTab: (VakitTab) -> Unit,
    onReselectTab: (VakitTab) -> Unit,
    style: GlasmioNavigationBarStyle,
    windowInsets: WindowInsets,
    bottomMargin: androidx.compose.ui.unit.Dp,
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    compactProgress: State<Float>,
    scrollHintProgress: State<Float>,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VakitIosNavigationBar(
        activeTab = navSelectedTabState.value,
        onSelectTab = onSelectTab,
        onReselectTab = onReselectTab,
        style = style,
        windowInsets = windowInsets,
        bottomMargin = bottomMargin,
        backdrop = backdrop,
        compactProgress = compactProgress,
        scrollHintProgress = scrollHintProgress,
        onExpand = onExpand,
        modifier = modifier,
    )
}

@Composable
private fun VakitLandscapeNavigationHost(
    navSelectedTabState: State<VakitTab>,
    onSelectTab: (VakitTab) -> Unit,
    onReselectTab: (VakitTab) -> Unit,
    backdrop: io.github.neoruaa.glasmio.glass.render.Backdrop,
    hapticsEnabled: Boolean,
    endInset: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    VakitRightVerticalNavigationBar(
        activeTab = navSelectedTabState.value,
        onSelectTab = onSelectTab,
        onReselectTab = onReselectTab,
        backdrop = backdrop,
        hapticsEnabled = hapticsEnabled,
        endInset = endInset,
        modifier = modifier,
    )
}

/**
 * Retained + silently pre-warmed root tab host that eliminates tap-to-switch micro-stutter
 * in BOTH directions (including leftward switches into heavier Qaza/Today screens):
 * - On cold launch (`prewarmStage == 0`), only the active tab composes for instant startup.
 * - ~280ms after first frame (`prewarmStage == 1`), the remaining tabs compose & upload their
 *   GPU shaders/display lists behind the active tab at `alpha = 0.001f` for 2 frames.
 * - Thereafter (`prewarmStage == 2`), inactive tabs stay attached via `graphicsLayer` parked
 *   off-screen (`alpha = 0f`, `translationX = 2 * width`, clipped by parent) — preserving their
 *   cached Android `RenderNode` display lists with ZERO overdraw, ZERO touch interception, and
 *   ZERO re-measure or re-recording when switching back left!
 */
@Composable
private fun VakitRetainedTabHost(
    navSelectedTabState: State<VakitTab>,
    displayedTabState: State<VakitTab>,
    uiState: VakitUiState,
    viewModel: VakitViewModel,
    summaryListState: LazyListState,
    qazaListState: LazyListState,
    settingsListState: LazyListState,
    onOpenQazaTab: () -> Unit,
    onOpenDateInToday: (LocalDate) -> Unit,
    contentPadding: PaddingValues,
) {
    // Never read displayedTabState.value in composition! Visibility switches happen purely in
    // graphicsLayer (draw phase) so tab switches trigger ZERO recomposition and ZERO relayout,
    // keeping every tab's Android RenderNode display list warm and untouched.
    var prewarmStage by remember { mutableIntStateOf(0) }
    var everMountedTabs by remember { mutableStateOf(setOf(displayedTabState.value)) }
    // Pause Today's sky clock on Frame 0 when leaving Today AND keep it paused while arriving.
    val isTodayActiveState = remember(navSelectedTabState, displayedTabState) {
        derivedStateOf {
            navSelectedTabState.value == VakitTab.TODAY && displayedTabState.value == VakitTab.TODAY
        }
    }
    val onCompleteSingleQaza = remember(viewModel) {
        { prayer: PrayerType -> viewModel.completeSingleQaza(prayer, 1) }
    }
    val onSendTestNotification = remember(viewModel) {
        { viewModel.sendTestNotification() }
    }

    LaunchedEffect(displayedTabState) {
        snapshotFlow { displayedTabState.value }
            .distinctUntilChanged()
            .collectLatest { tab ->
                if (tab !in everMountedTabs) {
                    everMountedTabs = everMountedTabs + tab
                }
            }
    }

    LaunchedEffect(Unit) {
        delay(280L)
        everMountedTabs = VakitTab.entries.toSet()
        prewarmStage = 1
        withFrameNanos { }
        withFrameNanos { }
        prewarmStage = 2
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) {
        // Order: secondary tabs first, TODAY last so during prewarm (stage 1) TODAY naturally
        // stays on top with zero dynamic zIndex changes (no parent Box placement invalidation).
        if (VakitTab.SUMMARY in everMountedTabs) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val currentActive = displayedTabState.value == VakitTab.SUMMARY
                        val prewarming = !currentActive && prewarmStage == 1
                        alpha = when {
                            currentActive -> 1f
                            prewarming -> 0.001f
                            else -> 0f
                        }
                        translationX = if (currentActive || prewarming) 0f else size.width * 2f
                    },
            ) {
                SummaryScreen(
                    uiState = uiState,
                    listState = summaryListState,
                    onOpenDateInToday = onOpenDateInToday,
                    contentPadding = contentPadding,
                )
            }
        }

        if (VakitTab.QAZA in everMountedTabs) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val currentActive = displayedTabState.value == VakitTab.QAZA
                        val prewarming = !currentActive && prewarmStage == 1
                        alpha = when {
                            currentActive -> 1f
                            prewarming -> 0.001f
                            else -> 0f
                        }
                        translationX = if (currentActive || prewarming) 0f else size.width * 2f
                    },
            ) {
                QazaScreen(
                    uiState = uiState,
                    listState = qazaListState,
                    onCompleteSingleQaza = onCompleteSingleQaza,
                    onCompleteFullDayQaza = viewModel::completeFullDayQaza,
                    onUndoLastQaza = viewModel::undoLastQazaCompletion,
                    onSetExactQaza = viewModel::setExactQazaCount,
                    onApplyCalculatedQaza = viewModel::applyCalculatedQaza,
                    contentPadding = contentPadding,
                )
            }
        }

        if (VakitTab.SETTINGS in everMountedTabs) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val currentActive = displayedTabState.value == VakitTab.SETTINGS
                        val prewarming = !currentActive && prewarmStage == 1
                        alpha = when {
                            currentActive -> 1f
                            prewarming -> 0.001f
                            else -> 0f
                        }
                        translationX = if (currentActive || prewarming) 0f else size.width * 2f
                    },
            ) {
                SettingsScreen(
                    uiState = uiState,
                    listState = settingsListState,
                    onReminderEnabledChange = viewModel::setReminderEnabled,
                    onReminderTimeChange = viewModel::setReminderTime,
                    onSkipReminderIfDoneChange = viewModel::setSkipReminderIfDone,
                    onSendTestNotification = onSendTestNotification,
                    onThemeModeChange = viewModel::setThemeMode,
                    onHapticsChange = viewModel::setHapticsEnabled,
                    onResetToday = viewModel::resetSelectedDay,
                    contentPadding = contentPadding,
                )
            }
        }

        if (VakitTab.TODAY in everMountedTabs) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val currentActive = displayedTabState.value == VakitTab.TODAY
                        val prewarming = !currentActive && prewarmStage == 1
                        alpha = when {
                            currentActive -> 1f
                            prewarming -> 0.001f
                            else -> 0f
                        }
                        translationX = if (currentActive || prewarming) 0f else size.width * 2f
                    },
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
                    isTabActiveState = isTodayActiveState,
                    contentPadding = contentPadding,
                )
            }
        }
    }
}
