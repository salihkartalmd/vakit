package com.salihkartal.vakit.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.BuildConfig
import com.salihkartal.vakit.data.ThemeMode
import com.salihkartal.vakit.notification.ReminderScheduler
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.VakitEditorialCard
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.MissedTerracottaDark
import com.salihkartal.vakit.ui.theme.MissedTerracottaLight
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.VakitDisplayFontFamily
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: VakitUiState,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onSkipReminderIfDoneChange: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onResetToday: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val layout = LocalVakitLayoutMetrics.current
    val layoutDirection = LocalLayoutDirection.current
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val destructiveTint = if (isDark) MissedTerracottaDark else MissedTerracottaLight
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")) }

    val state = uiState.state
    var showTimePicker by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var pendingTestNotification by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onReminderEnabledChange(true)
            if (pendingTestNotification) {
                pendingTestNotification = false
                onSendTestNotification()
            }
        } else {
            pendingTestNotification = false
        }
    }

    fun requestPermissionThen(isTest: Boolean, onGranted: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderScheduler.hasNotificationPermission(context)
        ) {
            pendingTestNotification = isTest
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onGranted()
        }
    }

    val formattedTime = remember(state.reminderHour, state.reminderMinute) {
        "%02d:%02d".format(state.reminderHour, state.reminderMinute)
    }

    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = startInset + if (layout.isLandscape) 14.dp else 20.dp,
                end = endInset + if (layout.isLandscape) 16.dp else 20.dp,
                top = topInset + if (layout.isLandscape) 10.dp else 14.dp,
                bottom = bottomInset + 12.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (layout.isLandscape) 12.dp else 16.dp),
    ) {
        Text(
            text = "Ayarlar",
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = VakitDisplayFontFamily,
                fontSize = if (layout.isLandscape) 23.sp else 28.sp,
                lineHeight = if (layout.isLandscape) 28.sp else 34.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (layout.isLandscape) {
            // Adaptive Two-Column Landscape Grid:
            // Left Column = Akşam Hatırlatması; Right Column = Görünüm & Deneyim + Özet & Bakım
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(0.47f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ReminderSectionCard(
                        reminderEnabled = state.reminderEnabled,
                        formattedTime = formattedTime,
                        skipReminderIfDone = state.skipReminderIfDone,
                        isDark = isDark,
                        compact = true,
                        onReminderEnabledToggle = { enabled ->
                            if (enabled) {
                                requestPermissionThen(isTest = false) {
                                    onReminderEnabledChange(true)
                                }
                            } else {
                                onReminderEnabledChange(false)
                            }
                        },
                        onPickTime = { showTimePicker = true },
                        onSkipIfDoneToggle = onSkipReminderIfDoneChange,
                        onSendTest = {
                            requestPermissionThen(isTest = true) {
                                onSendTestNotification()
                            }
                        },
                    )
                }

                Column(
                    modifier = Modifier.weight(0.53f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppearanceSectionCard(
                        selectedTheme = state.themeMode,
                        hapticsEnabled = state.hapticsEnabled,
                        isDark = isDark,
                        compact = true,
                        onThemeModeChange = onThemeModeChange,
                        onHapticsChange = onHapticsChange,
                    )

                    SummaryMaintenanceSectionCard(
                        loggedDaysFormatted = numberFormat.format(state.dailyLogs.size),
                        completedQazaFormatted = numberFormat.format(state.totalQazaCompletedAllTime),
                        hasCompletedQaza = state.totalQazaCompletedAllTime > 0,
                        prayedColor = prayedColor,
                        destructiveTint = destructiveTint,
                        isDark = isDark,
                        compact = true,
                        onRequestReset = { showResetDialog = true },
                    )
                }
            }
        } else {
            // Portrait Vertical Editorial Flow
            ReminderSectionCard(
                reminderEnabled = state.reminderEnabled,
                formattedTime = formattedTime,
                skipReminderIfDone = state.skipReminderIfDone,
                isDark = isDark,
                compact = false,
                onReminderEnabledToggle = { enabled ->
                    if (enabled) {
                        requestPermissionThen(isTest = false) {
                            onReminderEnabledChange(true)
                        }
                    } else {
                        onReminderEnabledChange(false)
                    }
                },
                onPickTime = { showTimePicker = true },
                onSkipIfDoneToggle = onSkipReminderIfDoneChange,
                onSendTest = {
                    requestPermissionThen(isTest = true) {
                        onSendTestNotification()
                    }
                },
            )

            AppearanceSectionCard(
                selectedTheme = state.themeMode,
                hapticsEnabled = state.hapticsEnabled,
                isDark = isDark,
                compact = false,
                onThemeModeChange = onThemeModeChange,
                onHapticsChange = onHapticsChange,
            )

            SummaryMaintenanceSectionCard(
                loggedDaysFormatted = numberFormat.format(state.dailyLogs.size),
                completedQazaFormatted = numberFormat.format(state.totalQazaCompletedAllTime),
                hasCompletedQaza = state.totalQazaCompletedAllTime > 0,
                prayedColor = prayedColor,
                destructiveTint = destructiveTint,
                isDark = isDark,
                compact = false,
                onRequestReset = { showResetDialog = true },
            )
        }

        Text(
            text = "Vakit · v${BuildConfig.VERSION_NAME} · 6 Vakit (Vitir dahil)",
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.3.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 6.dp),
        )
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = state.reminderHour,
            initialMinute = state.reminderMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Hatırlatma saati seç",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = VakitDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (layout.isCompactHeight) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onReminderTimeChange(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("İptal")
                }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = {
                Text(
                    text = "Günün kartları sıfırlansın mı?",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = VakitDisplayFontFamily,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            },
            text = {
                Text(
                    text = "Bu günde kazaya eklenen vakitler de havuzdan geri düşülür ve 6 kart tekrar sıraya alınır.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetToday()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = destructiveTint),
                ) {
                    Text("Sıfırla")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("İptal")
                }
            },
        )
    }
}

@Composable
private fun ReminderSectionCard(
    reminderEnabled: Boolean,
    formattedTime: String,
    skipReminderIfDone: Boolean,
    isDark: Boolean,
    compact: Boolean,
    onReminderEnabledToggle: (Boolean) -> Unit,
    onPickTime: () -> Unit,
    onSkipIfDoneToggle: (Boolean) -> Unit,
    onSendTest: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary

    SettingsEditorialSection(
        title = "Akşam Hatırlatması",
        icon = Icons.Rounded.NotificationsActive,
        accentTint = accent,
        compact = compact,
    ) {
        // Daily toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Günlük bildirim",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Her akşam belirlediğin saatte kartlarını hatırlatır",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = reminderEnabled,
                onCheckedChange = onReminderEnabledToggle,
            )
        }

        // Sculptural Reminder Timepiece Card
        val clockInteraction = remember { MutableInteractionSource() }
        val clockPressed by clockInteraction.collectIsPressedAsState()
        val clockScale by animateFloatAsState(
            targetValue = if (clockPressed) 0.975f else 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
            label = "clockCardScale",
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.56f else 0.52f),
            border = BorderStroke(
                width = 1.dp,
                color = if (reminderEnabled) {
                    accent.copy(alpha = if (isDark) 0.30f else 0.22f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (reminderEnabled) 1f else 0.52f)
                .graphicsLayer {
                    scaleX = clockScale
                    scaleY = clockScale
                }
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    enabled = reminderEnabled,
                    interactionSource = clockInteraction,
                    indication = LocalIndication.current,
                    onClick = onPickTime,
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = if (compact) 11.dp else 13.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    SettingsIconMedallion(
                        icon = Icons.Rounded.Schedule,
                        tint = accent,
                        size = 34.dp,
                        isDark = isDark,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Hatırlatma saati",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Değiştirmek için dokun",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Refined Sculptural Timepiece Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF15342C), Color(0xFF1E473D))
                                } else {
                                    listOf(Color(0xFF153E34), Color(0xFF1F574A))
                                },
                            ),
                        )
                        .border(
                            width = 0.85.dp,
                            color = if (isDark) Color(0x4D7FD4B8) else Color(0x40EFE2C6),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = VakitDisplayFontFamily,
                            fontSize = if (compact) 21.sp else 24.sp,
                            lineHeight = if (compact) 24.sp else 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        color = Color(0xFFF6F2E9),
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )

        // Skip if done toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (reminderEnabled) 1f else 0.52f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Tamamladıysam gönderme",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "O günün 6 kartı da işaretlendiyse bildirim atmaz",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = skipReminderIfDone,
                enabled = reminderEnabled,
                onCheckedChange = onSkipIfDoneToggle,
            )
        }

        // Test notification button
        OutlinedButton(
            onClick = onSendTest,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = accent.copy(alpha = if (isDark) 0.10f else 0.06f),
                contentColor = accent,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = "Test Bildirimi Gönder",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun AppearanceSectionCard(
    selectedTheme: ThemeMode,
    hapticsEnabled: Boolean,
    isDark: Boolean,
    compact: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary

    SettingsEditorialSection(
        title = "Görünüm & Deneyim",
        icon = Icons.Rounded.Palette,
        accentTint = accent,
        compact = compact,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Tema",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = selectedTheme.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }

            // 3 Tactile Miniature Visual Theme Swatch Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    VisualThemeSwatchCard(
                        mode = mode,
                        selected = selectedTheme == mode,
                        isDarkApp = isDark,
                        compact = compact,
                        onClick = { onThemeModeChange(mode) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                SettingsIconMedallion(
                    icon = Icons.Rounded.Vibration,
                    tint = accent,
                    size = 34.dp,
                    isDark = isDark,
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "Titreşim geri bildirimi",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Kart kaydırırken ve kaza düşerken hafif dokunuş",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Switch(
                checked = hapticsEnabled,
                onCheckedChange = onHapticsChange,
            )
        }
    }
}

@Composable
private fun VisualThemeSwatchCard(
    mode: ThemeMode,
    selected: Boolean,
    isDarkApp: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(220),
        label = "swatchBorderW_${mode.name}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            primaryColor
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        },
        animationSpec = tween(220),
        label = "swatchBorderC_${mode.name}",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            primaryColor.copy(alpha = if (isDarkApp) 0.14f else 0.08f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDarkApp) 0.42f else 0.36f)
        },
        animationSpec = tween(220),
        label = "swatchBg_${mode.name}",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "swatchScale_${mode.name}",
    )

    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(containerColor)
            .border(borderWidth, borderColor, cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 54.dp else 64.dp)
                .clip(RoundedCornerShape(11.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (mode) {
                    ThemeMode.LIGHT -> drawLightThemePreview()
                    ThemeMode.DARK -> drawDarkThemePreview()
                    ThemeMode.SYSTEM -> drawSystemSplitPreview()
                }
            }

            // Animated emerald/accent checkmark badge on selected mode
            androidx.compose.animation.AnimatedVisibility(
                visible = selected,
                enter = scaleIn(
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
                ) + fadeIn(tween(150)),
                exit = scaleOut(tween(120)) + fadeOut(tween(120)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(primaryColor)
                        .border(1.2.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Seçili",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }

        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp,
            ),
            color = if (selected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 2.dp),
        )
    }
}

private fun DrawScope.drawLightThemePreview() {
    // Warm Alabaster parchment sky
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF6F2E9), Color(0xFFEBE4D6)),
        ),
    )

    // Dawn sun halo + golden orb top-left
    val sunCenter = Offset(size.width * 0.24f, size.height * 0.26f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x55E9B46B), Color.Transparent),
            center = sunCenter,
            radius = size.height * 0.42f,
        ),
        center = sunCenter,
        radius = size.height * 0.42f,
    )
    drawCircle(
        color = Color(0xFFDFA154),
        radius = 4.dp.toPx(),
        center = sunCenter,
    )

    // Miniature alabaster card with emerald-dawn band
    val cardW = size.width * 0.56f
    val cardH = size.height * 0.52f
    val cardLeft = (size.width - cardW) * 0.5f
    val cardTop = size.height * 0.22f
    drawRoundRect(
        color = Color(0xFFFFFFFF),
        topLeft = Offset(cardLeft, cardTop),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
    )
    drawRoundRect(
        color = Color(0xFFD5CFC0),
        topLeft = Offset(cardLeft, cardTop),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(width = 0.7.dp.toPx()),
    )
    // Colored top header stripe inside mini card
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF185347), Color(0xFFC46B52))),
        topLeft = Offset(cardLeft + 3.dp.toPx(), cardTop + 3.dp.toPx()),
        size = Size(cardW - 6.dp.toPx(), cardH * 0.34f),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
    )
    // Two crisp ink text strokes
    drawLine(
        color = Color(0xFF2B2A24),
        start = Offset(cardLeft + 5.dp.toPx(), cardTop + cardH * 0.62f),
        end = Offset(cardLeft + cardW * 0.72f, cardTop + cardH * 0.62f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF9C9688),
        start = Offset(cardLeft + 5.dp.toPx(), cardTop + cardH * 0.80f),
        end = Offset(cardLeft + cardW * 0.50f, cardTop + cardH * 0.80f),
        strokeWidth = 1.3.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // Bottom frosted glass pill silhouette
    val dockW = size.width * 0.44f
    val dockH = 5.5.dp.toPx()
    drawRoundRect(
        color = Color(0xEAFFFFFF),
        topLeft = Offset((size.width - dockW) * 0.5f, size.height - dockH - 4.dp.toPx()),
        size = Size(dockW, dockH),
        cornerRadius = CornerRadius(99f, 99f),
    )
    drawCircle(
        color = Color(0xFF1E5649),
        radius = 1.6.dp.toPx(),
        center = Offset(size.width * 0.5f, size.height - dockH * 0.5f - 4.dp.toPx()),
    )
}

private fun DrawScope.drawDarkThemePreview() {
    // Deep nocturnal obsidian sky
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0C0F14), Color(0xFF182030)),
        ),
    )

    // Crescent moon & starlight
    val moonCenter = Offset(size.width * 0.74f, size.height * 0.25f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x4569C9A9), Color.Transparent),
            center = moonCenter,
            radius = size.height * 0.36f,
        ),
        center = moonCenter,
        radius = size.height * 0.36f,
    )
    drawCircle(
        color = Color(0xFFDAB46C),
        radius = 3.8.dp.toPx(),
        center = moonCenter,
    )
    drawCircle(
        color = Color(0xFF111621),
        radius = 3.1.dp.toPx(),
        center = Offset(moonCenter.x + 1.8.dp.toPx(), moonCenter.y - 0.8.dp.toPx()),
    )

    // Tiny golden stars
    listOf(
        Offset(size.width * 0.16f, size.height * 0.20f) to 1.0f,
        Offset(size.width * 0.28f, size.height * 0.14f) to 0.75f,
        Offset(size.width * 0.86f, size.height * 0.44f) to 0.9f,
        Offset(size.width * 0.14f, size.height * 0.56f) to 0.7f,
    ).forEach { (pt, r) ->
        drawCircle(
            color = Color(0xFFF2E6C8).copy(alpha = 0.85f),
            radius = r.dp.toPx(),
            center = pt,
        )
    }

    // Miniature obsidian card with luminous nocturnal header
    val cardW = size.width * 0.56f
    val cardH = size.height * 0.52f
    val cardLeft = (size.width - cardW) * 0.5f
    val cardTop = size.height * 0.22f
    drawRoundRect(
        color = Color(0xFF1F2636),
        topLeft = Offset(cardLeft, cardTop),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
    )
    drawRoundRect(
        color = Color(0x4A69C5A8),
        topLeft = Offset(cardLeft, cardTop),
        size = Size(cardW, cardH),
        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        style = Stroke(width = 0.75.dp.toPx()),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF1A473B), Color(0xFF2F4378))),
        topLeft = Offset(cardLeft + 3.dp.toPx(), cardTop + 3.dp.toPx()),
        size = Size(cardW - 6.dp.toPx(), cardH * 0.34f),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
    )
    drawLine(
        color = Color(0xFFEBE8DF),
        start = Offset(cardLeft + 5.dp.toPx(), cardTop + cardH * 0.62f),
        end = Offset(cardLeft + cardW * 0.72f, cardTop + cardH * 0.62f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = Color(0xFF8B93A3),
        start = Offset(cardLeft + 5.dp.toPx(), cardTop + cardH * 0.80f),
        end = Offset(cardLeft + cardW * 0.50f, cardTop + cardH * 0.80f),
        strokeWidth = 1.3.dp.toPx(),
        cap = StrokeCap.Round,
    )

    // Bottom dark glass pill silhouette
    val dockW = size.width * 0.44f
    val dockH = 5.5.dp.toPx()
    drawRoundRect(
        color = Color(0xD8293142),
        topLeft = Offset((size.width - dockW) * 0.5f, size.height - dockH - 4.dp.toPx()),
        size = Size(dockW, dockH),
        cornerRadius = CornerRadius(99f, 99f),
    )
    drawCircle(
        color = Color(0xFF69C5A8),
        radius = 1.6.dp.toPx(),
        center = Offset(size.width * 0.5f, size.height - dockH * 0.5f - 4.dp.toPx()),
    )
}

private fun DrawScope.drawSystemSplitPreview() {
    val topSplitX = size.width * 0.64f
    val bottomSplitX = size.width * 0.36f

    // Left / top-left warm alabaster dawn half
    val lightClip = Path().apply {
        moveTo(0f, 0f)
        lineTo(topSplitX, 0f)
        lineTo(bottomSplitX, size.height)
        lineTo(0f, size.height)
        close()
    }
    clipPath(lightClip) {
        drawLightThemePreview()
    }

    // Right / bottom-right deep obsidian starlight half
    val darkClip = Path().apply {
        moveTo(topSplitX, 0f)
        lineTo(size.width, 0f)
        lineTo(size.width, size.height)
        lineTo(bottomSplitX, size.height)
        close()
    }
    clipPath(darkClip) {
        drawDarkThemePreview()
    }

    // Crisp luminous diagonal seam
    drawLine(
        color = Color.White.copy(alpha = 0.55f),
        start = Offset(topSplitX, 0f),
        end = Offset(bottomSplitX, size.height),
        strokeWidth = 1.dp.toPx(),
    )
}

@Composable
private fun SummaryMaintenanceSectionCard(
    loggedDaysFormatted: String,
    completedQazaFormatted: String,
    hasCompletedQaza: Boolean,
    prayedColor: Color,
    destructiveTint: Color,
    isDark: Boolean,
    compact: Boolean,
    onRequestReset: () -> Unit,
) {
    SettingsEditorialSection(
        title = "Özet & Bakım",
        icon = Icons.Rounded.RestartAlt,
        accentTint = MaterialTheme.colorScheme.primary,
        compact = compact,
    ) {
        // Editorial Summary Strip: Two crisp side-by-side metric tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EditorialMetricTile(
                label = "Kayıtlı gün",
                value = loggedDaysFormatted,
                valueColor = MaterialTheme.colorScheme.onSurface,
                isDark = isDark,
                compact = compact,
                modifier = Modifier.weight(1f),
            )

            EditorialMetricTile(
                label = "Toplam kılınan kaza",
                value = completedQazaFormatted,
                valueColor = if (hasCompletedQaza) prayedColor else MaterialTheme.colorScheme.onSurface,
                isDark = isDark,
                compact = compact,
                modifier = Modifier.weight(1f),
            )
        }

        OutlinedButton(
            onClick = onRequestReset,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, destructiveTint.copy(alpha = if (isDark) 0.42f else 0.34f)),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = destructiveTint.copy(alpha = if (isDark) 0.10f else 0.06f),
                contentColor = destructiveTint,
            ),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Seçili Günün Kartlarını Sıfırla",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EditorialMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    isDark: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.52f else 0.50f),
        border = BorderStroke(
            width = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 11.dp else 13.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label.uppercase(Locale.forLanguageTag("tr-TR")),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.55.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = VakitDisplayFontFamily,
                    fontSize = if (compact) 26.sp else 30.sp,
                    lineHeight = if (compact) 30.sp else 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsEditorialSection(
    title: String,
    icon: ImageVector,
    accentTint: Color,
    compact: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    VakitEditorialCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = if (compact) 22.dp else 24.dp,
        accentTint = accentTint,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 15.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsIconMedallion(
                    icon = icon,
                    tint = accentTint,
                    size = 32.dp,
                    isDark = isDark,
                )
                Text(
                    text = title.uppercase(Locale.forLanguageTag("tr-TR")),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        letterSpacing = 0.9.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = accentTint,
                )
            }
            content()
        }
    }
}

@Composable
private fun SettingsIconMedallion(
    icon: ImageVector,
    tint: Color,
    size: Dp,
    isDark: Boolean,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = if (isDark) 0.16f else 0.11f))
            .border(0.75.dp, tint.copy(alpha = if (isDark) 0.30f else 0.22f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}
