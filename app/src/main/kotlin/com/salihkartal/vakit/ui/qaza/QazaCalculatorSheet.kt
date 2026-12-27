package com.salihkartal.vakit.ui.qaza

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.data.QazaCalculator
import com.salihkartal.vakit.ui.components.PrayerIosIconBadge
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.scaffold.rememberGlasmioHeaderScrollEdge
import io.github.neoruaa.glasmio.ui.GlasmioBottomSheet
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonDefaults
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioDatePicker
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerMode
import io.github.neoruaa.glasmio.ui.GlasmioDatePickerStyle
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSheetCardList
import io.github.neoruaa.glasmio.ui.GlasmioSheetTopToolbar
import io.github.neoruaa.glasmio.ui.GlasmioSheetToolbarButton
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioStepper
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import io.github.neoruaa.glasmio.ui.LocalGlasmioSheetContentPadding
import io.github.neoruaa.glasmio.ui.rememberGlasmioSheetState
import java.text.NumberFormat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.Locale
import kotlin.math.roundToInt

private enum class CalculatorTab(val label: String) {
    DURATION("Süre"),
    DATE_RANGE("Tarih"),
    MANUAL("Manuel"),
}

@Composable
fun QazaCalculatorSheet(
    visible: Boolean,
    currentPool: Map<PrayerType, Int>,
    onApply: (Map<PrayerType, Int>, QazaApplyMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val turkishLocale = remember { Locale.forLanguageTag("tr-TR") }
    val numberFormat = remember { NumberFormat.getIntegerInstance(turkishLocale) }

    var activeTab by remember { mutableStateOf(CalculatorTab.DURATION) }
    var applyMode by remember { mutableStateOf(QazaApplyMode.ADD_TO_POOL) }

    // Duration inputs (native iOS steppers)
    var years by remember { mutableIntStateOf(1) }
    var months by remember { mutableIntStateOf(0) }
    var days by remember { mutableIntStateOf(0) }

    // Date range inputs (native iOS compact calendar pickers)
    var startDateTime by remember {
        mutableStateOf(LocalDateTime.of(LocalDate.now().minusYears(1), LocalTime.NOON))
    }
    var endDateTime by remember {
        mutableStateOf(LocalDateTime.of(LocalDate.now(), LocalTime.NOON))
    }

    // Shared calculation controls
    var estimatedPrayedPercent by remember { mutableFloatStateOf(0f) }
    var selectedPrayers by remember { mutableStateOf(PrayerType.ordered.toSet()) }

    // Manual inputs
    val manualInputs = remember {
        mutableStateMapOf<PrayerType, String>().apply {
            PrayerType.ordered.forEach { put(it, "0") }
        }
    }

    val computedAdditions: Map<PrayerType, Int> = when (activeTab) {
        CalculatorTab.DURATION -> {
            val totalDays = QazaCalculator.daysFromDuration(
                years = years,
                months = months,
                days = days,
            )
            val preview = QazaCalculator.preview(
                totalDays = totalDays,
                estimatedPrayedPercent = estimatedPrayedPercent.roundToInt(),
                selectedPrayers = selectedPrayers,
            )
            PrayerType.ordered.associateWith { prayer ->
                if (prayer in selectedPrayers) preview.effectiveMissedDays else 0
            }
        }

        CalculatorTab.DATE_RANGE -> {
            val totalDays = QazaCalculator.daysBetween(
                startDateTime.toLocalDate(),
                endDateTime.toLocalDate(),
            )
            val preview = QazaCalculator.preview(
                totalDays = totalDays,
                estimatedPrayedPercent = estimatedPrayedPercent.roundToInt(),
                selectedPrayers = selectedPrayers,
            )
            PrayerType.ordered.associateWith { prayer ->
                if (prayer in selectedPrayers) preview.effectiveMissedDays else 0
            }
        }

        CalculatorTab.MANUAL -> {
            PrayerType.ordered.associateWith { prayer ->
                manualInputs[prayer]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            }
        }
    }

    val totalToApply = computedAdditions.values.sum()
    val currentTotal = remember(currentPool) { currentPool.values.sum() }
    val resultingTotal = when (applyMode) {
        QazaApplyMode.ADD_TO_POOL -> currentTotal + totalToApply
        QazaApplyMode.REPLACE_POOL -> totalToApply
    }

    val sheetListState = rememberLazyListState()
    val sheetEdgeProgress = rememberGlasmioHeaderScrollEdge(sheetListState)

    GlasmioBottomSheet(
        visible = visible,
        skipPartiallyExpanded = true,
        sheetState = rememberGlasmioSheetState(
            skipPartiallyExpanded = true,
        ),
        onDismissRequest = onDismiss,
        title = "Geçmiş Kaza Hesapla",
        topBarBlurProgress = sheetEdgeProgress,
        topBar = {
            GlasmioSheetTopToolbar(
                title = "Geçmiş Kaza Hesapla",
                actions = {
                    GlasmioSheetToolbarButton(onClick = onDismiss) {
                        SfIcon("xmark", "Kapat")
                    }
                },
            )
        },
    ) {
        val sheetPadding = LocalGlasmioSheetContentPadding.current
        val bottomInset = sheetPadding.calculateBottomPadding()
        val doneHeight = GlasmioButtonDefaults.LargeHeight
        val footerPadding = 16.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            GlasmioSheetCardList(
                modifier = Modifier.fillMaxSize(),
                state = sheetListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = sheetPadding.calculateTopPadding() + 8.dp,
                    end = 16.dp,
                    bottom = bottomInset + doneHeight + footerPadding * 2 + 8.dp,
                ),
            ) {
                // Mode selector (iOS 27 Liquid Glass Segmented Control)
                item(key = "calc_mode") {
                    GlasmioSegmentedControl(
                        items = CalculatorTab.entries.map { it to it.label },
                        selected = activeTab,
                        onSelected = { activeTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Inputs section by active tab
                item(key = "calc_inputs") {
                    when (activeTab) {
                        CalculatorTab.DURATION -> {
                            Column {
                                GlasmioPreferenceGroupTitle("Süre")
                                GlasmioGroupedList {
                                    GlasmioListRow(
                                        title = "Yıl",
                                        showTopSeparator = false,
                                        trailing = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Text(
                                                    text = years.toString(),
                                                    style = textStyles.body.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.content,
                                                )
                                                GlasmioStepper(
                                                    value = years,
                                                    onValueChange = { years = it },
                                                    range = 0..80,
                                                )
                                            }
                                        },
                                    )
                                    GlasmioListRow(
                                        title = "Ay",
                                        trailing = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Text(
                                                    text = months.toString(),
                                                    style = textStyles.body.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.content,
                                                )
                                                GlasmioStepper(
                                                    value = months,
                                                    onValueChange = { months = it },
                                                    range = 0..11,
                                                )
                                            }
                                        },
                                    )
                                    GlasmioListRow(
                                        title = "Gün",
                                        trailing = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Text(
                                                    text = days.toString(),
                                                    style = textStyles.body.copy(fontWeight = FontWeight.SemiBold),
                                                    color = colors.content,
                                                )
                                                GlasmioStepper(
                                                    value = days,
                                                    onValueChange = { days = it },
                                                    range = 0..30,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        CalculatorTab.DATE_RANGE -> {
                            Column {
                                GlasmioPreferenceGroupTitle("Tarih Aralığı")
                                GlasmioGroupedList {
                                    GlasmioListRow(
                                        title = "Başlangıç",
                                        showTopSeparator = false,
                                        trailing = {
                                            GlasmioDatePicker(
                                                date = startDateTime,
                                                onDateChange = { picked ->
                                                    startDateTime = picked
                                                    if (picked.toLocalDate().isAfter(endDateTime.toLocalDate())) {
                                                        endDateTime = picked
                                                    }
                                                },
                                                mode = GlasmioDatePickerMode.Date,
                                                style = GlasmioDatePickerStyle.Compact,
                                                maximumDate = LocalDateTime.now(),
                                                locale = turkishLocale,
                                            )
                                        },
                                    )
                                    GlasmioListRow(
                                        title = "Bitiş",
                                        trailing = {
                                            GlasmioDatePicker(
                                                date = endDateTime,
                                                onDateChange = { picked ->
                                                    endDateTime = picked
                                                    if (picked.toLocalDate().isBefore(startDateTime.toLocalDate())) {
                                                        startDateTime = picked
                                                    }
                                                },
                                                mode = GlasmioDatePickerMode.Date,
                                                style = GlasmioDatePickerStyle.Compact,
                                                maximumDate = LocalDateTime.now(),
                                                locale = turkishLocale,
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        CalculatorTab.MANUAL -> {
                            Column {
                                GlasmioPreferenceGroupTitle("Vakit Bazlı Sayı")
                                GlasmioGroupedList {
                                    PrayerType.ordered.forEachIndexed { index, prayer ->
                                        GlasmioListRow(
                                            title = prayer.displayName,
                                            leading = { PrayerIosIconBadge(prayer = prayer, size = 28.dp, iconSize = 14.dp) },
                                            showTopSeparator = index > 0,
                                            trailing = {
                                                Box(modifier = Modifier.width(104.dp)) {
                                                    GlasmioTextField(
                                                        value = manualInputs[prayer] ?: "0",
                                                        onValueChange = { incoming ->
                                                            manualInputs[prayer] = incoming.filter { it.isDigit() }.take(5)
                                                        },
                                                        placeholder = "0",
                                                    )
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Shared slider + prayer selection for Duration & Date Range modes
                if (activeTab != CalculatorTab.MANUAL) {
                    item(key = "calc_estimated_slider") {
                        Column {
                            GlasmioPreferenceGroupTitle("Tahmini Kılınan Oran")
                            GlasmioGroupedList {
                                GlasmioListRow(
                                    title = "Bu dönemde kılınan: %${estimatedPrayedPercent.roundToInt()}",
                                    showTopSeparator = false,
                                    adjustment = {
                                        GlasmioSlider(
                                            value = estimatedPrayedPercent,
                                            onValueChange = { estimatedPrayedPercent = it },
                                            valueRange = 0f..90f,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    item(key = "calc_prayer_filter") {
                        Column {
                            GlasmioPreferenceGroupTitle("Dahil Edilecek Vakitler")
                            GlasmioGroupedList {
                                PrayerType.ordered.forEachIndexed { index, prayer ->
                                    val isSelected = prayer in selectedPrayers
                                    GlasmioListRow(
                                        title = prayer.displayName,
                                        leading = { PrayerIosIconBadge(prayer = prayer, size = 28.dp, iconSize = 14.dp) },
                                        showTopSeparator = index > 0,
                                        showDisclosure = false,
                                        trailing = {
                                            if (isSelected) {
                                                SfIcon(
                                                    systemName = "checkmark",
                                                    contentDescription = "Seçili",
                                                    size = 16.dp,
                                                    tint = colors.accent,
                                                    weight = FontWeight.SemiBold,
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedPrayers = if (isSelected) {
                                                if (selectedPrayers.size > 1) selectedPrayers - prayer else selectedPrayers
                                            } else {
                                                selectedPrayers + prayer
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Apply mode & live preview
                item(key = "calc_apply_mode") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlasmioPreferenceGroupTitle("Havuz Uygulama Şekli")
                        GlasmioSegmentedControl(
                            items = listOf(
                                QazaApplyMode.ADD_TO_POOL to "Havuza Ekle",
                                QazaApplyMode.REPLACE_POOL to "Havuzu Değiştir",
                            ),
                            selected = applyMode,
                            onSelected = { applyMode = it },
                            modifier = Modifier.fillMaxWidth(),
                        )

                        GlasmioCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Hesaplanan",
                                        style = textStyles.subheadline,
                                        color = colors.secondaryContent,
                                    )
                                    Text(
                                        text = "${numberFormat.format(totalToApply)} vakit",
                                        style = textStyles.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.content,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Uygulama sonrası toplam",
                                        style = textStyles.subheadline,
                                        color = colors.secondaryContent,
                                    )
                                    Text(
                                        text = "${numberFormat.format(resultingTotal)} vakit",
                                        style = textStyles.headline,
                                        color = colors.accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Soft progressive fade veil behind the floating bottom CTA so scrolling cards never clip harshly
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(bottomInset + doneHeight + footerPadding * 2 + 24.dp)
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.25f to colors.groupedBackground.copy(alpha = 0.14f),
                                0.55f to colors.groupedBackground.copy(alpha = 0.56f),
                                0.82f to colors.groupedBackground.copy(alpha = 0.88f),
                                1.00f to colors.groupedBackground.copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            )

            // Floating Prominent Liquid Glass CTA at bottom of sheet
            GlasmioButton(
                onClick = { onApply(computedAdditions, applyMode) },
                enabled = totalToApply > 0 || applyMode == QazaApplyMode.REPLACE_POOL,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset + footerPadding)
                    .padding(horizontal = footerPadding)
                    .fillMaxWidth(),
                emphasis = GlassEmphasis.Prominent,
                size = GlasmioButtonSize.Large,
            ) {
                val buttonLabel = when (applyMode) {
                    QazaApplyMode.ADD_TO_POOL -> "+${numberFormat.format(totalToApply)} Vakit Ekle"
                    QazaApplyMode.REPLACE_POOL -> "Havuzu ${numberFormat.format(totalToApply)} Yap"
                }
                Text(buttonLabel)
            }
        }
    }
}
