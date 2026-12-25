package com.salihkartal.vakit

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.salihkartal.vakit.ui.VakitTab
import com.salihkartal.vakit.ui.VakitViewModel
import com.salihkartal.vakit.ui.components.BottomProgressiveBlur
import com.salihkartal.vakit.ui.components.FloatingGlassNavBar
import com.salihkartal.vakit.ui.components.FloatingNavBarBottomMargin
import com.salihkartal.vakit.ui.components.TopProgressiveBlur
import com.salihkartal.vakit.ui.components.floatingBarBottomClearance
import com.salihkartal.vakit.ui.components.snackbarBottomPadding
import com.salihkartal.vakit.ui.qaza.QazaScreen
import com.salihkartal.vakit.ui.settings.SettingsScreen
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.today.TodayScreen
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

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

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentPadding = PaddingValues(
        top = statusBarTop,
        bottom = floatingBarBottomClearance(navBarBottom),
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Full-bleed edge-to-edge screen content captured as backdrop blur source.
        // Putting background AFTER hazeSource ensures the captured source layer is opaque
        // with zero transparent-edge halo artifacts when blurred.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when (activeTab) {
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
                    onCompleteSingleQaza = { prayer -> viewModel.completeSingleQaza(prayer, 1) },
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

        // Slim top progressive blur staying at status bar level
        TopProgressiveBlur(
            hazeState = hazeState,
            statusBarTop = statusBarTop,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Slim bottom progressive blur extending downward underneath the floating bar
        BottomProgressiveBlur(
            hazeState = hazeState,
            navBarBottom = navBarBottom,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        // Floating frosted glass navigation bar
        FloatingGlassNavBar(
            activeTab = activeTab,
            onSelectTab = { activeTab = it },
            hazeState = hazeState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarBottom + FloatingNavBarBottomMargin),
        )

        // Undo/feedback Snackbar hovering cleanly above the floating bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = snackbarBottomPadding(navBarBottom),
                ),
        )
    }
}
