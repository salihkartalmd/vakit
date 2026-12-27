package com.salihkartal.vakit.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.BuildConfig
import com.salihkartal.vakit.data.ThemeMode
import com.salihkartal.vakit.notification.ReminderScheduler
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.IosIconBadge
import com.salihkartal.vakit.ui.components.IosLargeTitleHeader
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.preference.GlasmioSwitchPreference
import io.github.neoruaa.glasmio.scaffold.GlasmioListPage
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioListRowText
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale

@Composable
fun SettingsScreen(
    uiState: VakitUiState,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderTimeChange: (Int, Int) -> Unit,
    onSkipReminderIfDoneChange: (Boolean) -> Unit,
    onSendTestNotification: () -> Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onResetToday: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val layoutDirection = LocalLayoutDirection.current
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val turkishLocale = remember { Locale.forLanguageTag("tr-TR") }
    val numberFormat = remember { NumberFormat.getIntegerInstance(turkishLocale) }

    val state = uiState.state
    var showResetDialog by remember { mutableStateOf(false) }
    var showPermissionDeniedDialog by remember { mutableStateOf(false) }
    var testNotificationStatus by remember { mutableStateOf<String?>(null) }
    var pendingTestNotification by remember { mutableStateOf(false) }

    LaunchedEffect(testNotificationStatus) {
        if (testNotificationStatus != null) {
            delay(2_400L)
            testNotificationStatus = null
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onReminderEnabledChange(true)
            if (pendingTestNotification) {
                pendingTestNotification = false
                val sent = onSendTestNotification()
                testNotificationStatus = if (sent) "Gönderildi" else null
            }
        } else {
            pendingTestNotification = false
            showPermissionDeniedDialog = true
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

    val reminderDateTime = remember(state.reminderHour, state.reminderMinute) {
        LocalDateTime.of(
            LocalDate.now(),
            LocalTime.of(
                state.reminderHour.coerceIn(0, 23),
                state.reminderMinute.coerceIn(0, 59),
            ),
        )
    }

    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    GlasmioListPage(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(
            start = startInset + 20.dp,
            end = endInset + 20.dp,
            top = topInset + 6.dp,
            bottom = bottomInset + 26.dp,
        ),
    ) {
        item(key = "settings_header") {
            IosLargeTitleHeader(title = "Ayarlar")
            Spacer(modifier = Modifier.height(6.dp))
        }

        // Section 1: Görünüm & Deneyim
        item(key = "section_appearance") {
            Column {
                GlasmioPreferenceGroupTitle("Görünüm")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "Tema",
                        showTopSeparator = false,
                        adjustment = {
                            GlasmioSegmentedControl(
                                items = listOf(
                                    ThemeMode.SYSTEM to "Sistem",
                                    ThemeMode.LIGHT to "Açık",
                                    ThemeMode.DARK to "Koyu",
                                ),
                                selected = state.themeMode,
                                onSelected = onThemeModeChange,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                    )
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText("Dokunsal Geri Bildirim", modifier = Modifier.fillMaxWidth()) },
                        description = "Kart kaydırma ve aksiyonlarda hafif titreşim",
                        icon = {
                            IosIconBadge(
                                systemName = "iphone.radiowaves.left.and.right",
                                containerColor = Color(0xFF5856D6),
                            )
                        },
                        checked = state.hapticsEnabled,
                        onCheckedChange = onHapticsChange,
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Section 2: Akşam Hatırlatması (with real iOS Compact Time Picker wheel!)
        item(key = "section_reminder") {
            Column {
                GlasmioPreferenceGroupTitle("Akşam Hatırlatması")
                GlasmioGroupedList {
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText("Günlük Hatırlatma", modifier = Modifier.fillMaxWidth()) },
                        description = "Eksik vakit varsa her akşam bildir",
                        icon = {
                            IosIconBadge(
                                systemName = "bell.badge.fill",
                                containerColor = Color(0xFFFF3B30),
                            )
                        },
                        checked = state.reminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                requestPermissionThen(isTest = false) {
                                    onReminderEnabledChange(true)
                                }
                            } else {
                                onReminderEnabledChange(false)
                            }
                        },
                        showTopSeparator = false,
                    )
                    GlasmioListRow(
                        title = "Hatırlatma Saati",
                        leading = {
                            IosIconBadge(
                                systemName = "clock.fill",
                                containerColor = Color(0xFFFF9500),
                            )
                        },
                        enabled = state.reminderEnabled,
                        trailing = {
                            GlasmioDatePicker(
                                date = reminderDateTime,
                                onDateChange = { updated ->
                                    onReminderTimeChange(updated.hour, updated.minute)
                                },
                                mode = GlasmioDatePickerMode.Time,
                                style = GlasmioDatePickerStyle.Compact,
                                is24Hour = true,
                                locale = turkishLocale,
                                enabled = state.reminderEnabled,
                            )
                        },
                    )
                    GlasmioSwitchPreference(
                        title = { GlasmioListRowText("Gün Tamamsa Sessiz Kal", modifier = Modifier.fillMaxWidth()) },
                        description = "6 vakit işaretlendiyse bildirim gönderme",
                        icon = {
                            IosIconBadge(
                                systemName = "moon.fill",
                                containerColor = Color(0xFF34C759),
                            )
                        },
                        checked = state.skipReminderIfDone,
                        onCheckedChange = onSkipReminderIfDoneChange,
                        isEnabled = state.reminderEnabled,
                    )
                    GlasmioListRow(
                        title = "Test Bildirimi Gönder",
                        leading = {
                            IosIconBadge(
                                systemName = "paperplane.fill",
                                containerColor = Color(0xFF007AFF),
                            )
                        },
                        showDisclosure = testNotificationStatus == null,
                        trailing = if (testNotificationStatus != null) {
                            {
                                Text(
                                    text = testNotificationStatus!!,
                                    style = textStyles.subheadline.copy(fontWeight = FontWeight.Medium),
                                    color = prayedColor,
                                )
                            }
                        } else null,
                        onClick = {
                            requestPermissionThen(isTest = true) {
                                val sent = onSendTestNotification()
                                if (sent) {
                                    testNotificationStatus = "Gönderildi"
                                } else {
                                    showPermissionDeniedDialog = true
                                }
                            }
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // Section 3: Özet ve Bakım
        item(key = "section_data") {
            Column {
                GlasmioPreferenceGroupTitle("Veri ve Bakım")
                GlasmioGroupedList {
                    GlasmioListRow(
                        title = "Kayıtlı Günler",
                        leading = {
                            IosIconBadge(
                                systemName = "calendar",
                                containerColor = Color(0xFF30B0C7),
                            )
                        },
                        detail = "${numberFormat.format(state.dailyLogs.size)} gün",
                        showTopSeparator = false,
                    )
                    GlasmioListRow(
                        title = "Kılınan Toplam Kaza",
                        leading = {
                            IosIconBadge(
                                systemName = "checkmark.seal.fill",
                                containerColor = prayedColor,
                            )
                        },
                        detail = "${numberFormat.format(state.totalQazaCompletedAllTime)} vakit",
                    )
                    GlasmioListRow(
                        title = "Seçili Günü Sıfırla",
                        titleColor = colors.destructive,
                        showDisclosure = false,
                        onClick = { showResetDialog = true },
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Footer version caption
        item(key = "settings_footer") {
            Text(
                text = "Vakit ${BuildConfig.VERSION_NAME} · Tüm veriler cihazında saklanır",
                style = textStyles.footnote,
                color = colors.secondaryContent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
    }

    // Native iOS 27 Liquid Glass Reset Confirmation Dialog
    GlasmioAlertDialog(
        visible = showResetDialog,
        onDismissRequest = { showResetDialog = false },
        title = "Seçili günü sıfırla?",
        message = "O gün işaretlenen tüm vakitler tekrar bekleyen sıraya alınır ve o güne ait kaza değişiklikleri geri çekilir.",
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = "Vazgeç",
                onClick = { showResetDialog = false },
                role = GlasmioAlertButtonRole.Cancel,
            ),
            GlasmioAlertButtonSpec(
                label = "Sıfırla",
                onClick = {
                    onResetToday()
                    showResetDialog = false
                },
                role = GlasmioAlertButtonRole.Destructive,
            ),
        ),
    )

    // Notification permission dialog
    GlasmioAlertDialog(
        visible = showPermissionDeniedDialog,
        onDismissRequest = { showPermissionDeniedDialog = false },
        title = "Bildirim İzni Gerekli",
        message = "Hatırlatma alabilmek için sistem ayarlarından Vakit için bildirimlere izin ver.",
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = "Tamam",
                onClick = { showPermissionDeniedDialog = false },
                role = GlasmioAlertButtonRole.Cancel,
            ),
        ),
    )
}
