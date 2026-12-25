package com.salihkartal.vakit.ui.qaza

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.data.QazaCalculator
import com.salihkartal.vakit.ui.components.LocalVakitLayoutMetrics
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.VakitDisplayFontFamily
import com.salihkartal.vakit.ui.theme.palette
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class CalculatorTab(val label: String) {
    DURATION("Süre"),
    DATE_RANGE("Tarih Aralığı"),
    MANUAL("Manuel"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QazaCalculatorSheet(
    currentPool: Map<PrayerType, Int>,
    onApply: (Map<PrayerType, Int>, QazaApplyMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val layout = LocalVakitLayoutMetrics.current
    val isWideLandscape = layout.isLandscape && layout.screenWidthDp >= 640.dp
    val isCompact = layout.isLandscape || layout.isCompactHeight

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val turkishLocale = remember { Locale.forLanguageTag("tr-TR") }
    val numberFormat = remember { NumberFormat.getIntegerInstance(turkishLocale) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("d MMM yyyy", turkishLocale) }

    var activeTab by remember { mutableStateOf(CalculatorTab.DURATION) }
    var applyMode by remember { mutableStateOf(QazaApplyMode.ADD_TO_POOL) }

    // Duration inputs
    var yearsText by remember { mutableStateOf("1") }
    var monthsText by remember { mutableStateOf("0") }
    var daysText by remember { mutableStateOf("0") }

    // Date range inputs
    var startDate by remember { mutableStateOf(LocalDate.now().minusYears(1)) }
    var endDate by remember { mutableStateOf(LocalDate.now()) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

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
                years = yearsText.toIntOrNull() ?: 0,
                months = monthsText.toIntOrNull() ?: 0,
                days = daysText.toIntOrNull() ?: 0,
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
            val totalDays = QazaCalculator.daysBetween(startDate, endDate)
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
    val perPrayerDays = if (activeTab != CalculatorTab.MANUAL && selectedPrayers.isNotEmpty()) {
        computedAdditions[selectedPrayers.first()] ?: 0
    } else {
        0
    }
    val currentTotal = remember(currentPool) { currentPool.values.sum() }
    val resultingTotal = when (applyMode) {
        QazaApplyMode.ADD_TO_POOL -> currentTotal + totalToApply
        QazaApplyMode.REPLACE_POOL -> totalToApply
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = if (isWideLandscape) 780.dp else BottomSheetDefaults.SheetMaxWidth,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = {
            if (isWideLandscape) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, bottom = 6.dp)
                        .size(width = 34.dp, height = 3.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                )
            } else {
                BottomSheetDefaults.DragHandle(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isWideLandscape) 24.dp else 20.dp)
                .imePadding()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(if (isWideLandscape) 8.dp else if (isCompact) 11.dp else 16.dp),
        ) {
            // Header + Mode Selector
            if (isWideLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Geçmiş Kaza Hesapla",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = VakitDisplayFontFamily,
                            fontSize = 21.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    EditorialSegmentedPill(
                        options = CalculatorTab.entries,
                        selected = activeTab,
                        labelOf = { it.label },
                        onSelect = { activeTab = it },
                        compact = true,
                        modifier = Modifier.width(318.dp),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Geçmiş Kaza Hesapla",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = VakitDisplayFontFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Süre veya tarih aralığıyla hesapla ya da vakit bazlı tek tek ekle.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                EditorialSegmentedPill(
                    options = CalculatorTab.entries,
                    selected = activeTab,
                    labelOf = { it.label },
                    onSelect = { activeTab = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (isWideLandscape) {
                // Wide Landscape: Two-column side-by-side Inputs & Live Preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        modifier = Modifier.weight(1.12f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CalculatorInputsSection(
                            activeTab = activeTab,
                            yearsText = yearsText,
                            onYearsChange = { yearsText = it },
                            monthsText = monthsText,
                            onMonthsChange = { monthsText = it },
                            daysText = daysText,
                            onDaysChange = { daysText = it },
                            startDateFormatted = startDate.format(dateFormatter),
                            endDateFormatted = endDate.format(dateFormatter),
                            onPickStartDate = { pickingStartDate = true },
                            onPickEndDate = { pickingEndDate = true },
                            manualInputs = manualInputs,
                            estimatedPrayedPercent = estimatedPrayedPercent,
                            onEstimatedPercentChange = { estimatedPrayedPercent = it },
                            selectedPrayers = selectedPrayers,
                            onTogglePrayer = { prayer ->
                                selectedPrayers = if (prayer in selectedPrayers) {
                                    selectedPrayers - prayer
                                } else {
                                    selectedPrayers + prayer
                                }
                            },
                            isDark = isDark,
                            compact = true,
                        )
                    }

                    Column(
                        modifier = Modifier.weight(0.88f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EditorialSegmentedPill(
                            options = listOf(QazaApplyMode.ADD_TO_POOL, QazaApplyMode.REPLACE_POOL),
                            selected = applyMode,
                            labelOf = {
                                when (it) {
                                    QazaApplyMode.ADD_TO_POOL -> "Havuza Ekle"
                                    QazaApplyMode.REPLACE_POOL -> "Havuzu Değiştir"
                                }
                            },
                            onSelect = { applyMode = it },
                            compact = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        CalculatorPreviewBanner(
                            isManual = activeTab == CalculatorTab.MANUAL,
                            perPrayerDays = perPrayerDays,
                            selectedCount = selectedPrayers.size,
                            totalToApply = totalToApply,
                            resultingTotal = resultingTotal,
                            numberFormat = numberFormat,
                            isDark = isDark,
                            compact = true,
                        )

                        CalculatorActionButtons(
                            applyMode = applyMode,
                            applyEnabled = totalToApply > 0 || applyMode == QazaApplyMode.REPLACE_POOL,
                            onDismiss = onDismiss,
                            onApply = { onApply(computedAdditions, applyMode) },
                            compact = true,
                        )
                    }
                }
            } else {
                // Portrait / Narrow Sheet: Single-column editorial flow
                CalculatorInputsSection(
                    activeTab = activeTab,
                    yearsText = yearsText,
                    onYearsChange = { yearsText = it },
                    monthsText = monthsText,
                    onMonthsChange = { monthsText = it },
                    daysText = daysText,
                    onDaysChange = { daysText = it },
                    startDateFormatted = startDate.format(dateFormatter),
                    endDateFormatted = endDate.format(dateFormatter),
                    onPickStartDate = { pickingStartDate = true },
                    onPickEndDate = { pickingEndDate = true },
                    manualInputs = manualInputs,
                    estimatedPrayedPercent = estimatedPrayedPercent,
                    onEstimatedPercentChange = { estimatedPrayedPercent = it },
                    selectedPrayers = selectedPrayers,
                    onTogglePrayer = { prayer ->
                        selectedPrayers = if (prayer in selectedPrayers) {
                            selectedPrayers - prayer
                        } else {
                            selectedPrayers + prayer
                        }
                    },
                    isDark = isDark,
                    compact = isCompact,
                )

                EditorialSegmentedPill(
                    options = listOf(QazaApplyMode.ADD_TO_POOL, QazaApplyMode.REPLACE_POOL),
                    selected = applyMode,
                    labelOf = {
                        when (it) {
                            QazaApplyMode.ADD_TO_POOL -> "Havuza Ekle"
                            QazaApplyMode.REPLACE_POOL -> "Havuzu Değiştir"
                        }
                    },
                    onSelect = { applyMode = it },
                    modifier = Modifier.fillMaxWidth(),
                )

                CalculatorPreviewBanner(
                    isManual = activeTab == CalculatorTab.MANUAL,
                    perPrayerDays = perPrayerDays,
                    selectedCount = selectedPrayers.size,
                    totalToApply = totalToApply,
                    resultingTotal = resultingTotal,
                    numberFormat = numberFormat,
                    isDark = isDark,
                    compact = isCompact,
                )

                CalculatorActionButtons(
                    applyMode = applyMode,
                    applyEnabled = totalToApply > 0 || applyMode == QazaApplyMode.REPLACE_POOL,
                    onDismiss = onDismiss,
                    onApply = { onApply(computedAdditions, applyMode) },
                    compact = isCompact,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }
    }

    if (pickingStartDate) {
        VakitDatePickerDialog(
            initialDate = startDate,
            onConfirm = { picked ->
                startDate = picked
                if (endDate.isBefore(picked)) endDate = picked
                pickingStartDate = false
            },
            onDismiss = { pickingStartDate = false },
        )
    }

    if (pickingEndDate) {
        VakitDatePickerDialog(
            initialDate = endDate,
            onConfirm = { picked ->
                endDate = picked
                if (picked.isBefore(startDate)) startDate = picked
                pickingEndDate = false
            },
            onDismiss = { pickingEndDate = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalculatorInputsSection(
    activeTab: CalculatorTab,
    yearsText: String,
    onYearsChange: (String) -> Unit,
    monthsText: String,
    onMonthsChange: (String) -> Unit,
    daysText: String,
    onDaysChange: (String) -> Unit,
    startDateFormatted: String,
    endDateFormatted: String,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    manualInputs: MutableMap<PrayerType, String>,
    estimatedPrayedPercent: Float,
    onEstimatedPercentChange: (Float) -> Unit,
    selectedPrayers: Set<PrayerType>,
    onTogglePrayer: (PrayerType) -> Unit,
    isDark: Boolean,
    compact: Boolean,
) {
    when (activeTab) {
        CalculatorTab.DURATION -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NumericField(
                    label = "Yıl",
                    value = yearsText,
                    onValueChange = onYearsChange,
                    maxDigits = 2,
                    modifier = Modifier.weight(1f),
                )
                NumericField(
                    label = "Ay",
                    value = monthsText,
                    onValueChange = onMonthsChange,
                    maxDigits = 2,
                    modifier = Modifier.weight(1f),
                )
                NumericField(
                    label = "Gün",
                    value = daysText,
                    onValueChange = onDaysChange,
                    maxDigits = 3,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        CalculatorTab.DATE_RANGE -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DateRangeTile(
                    label = "Başlangıç",
                    formattedDate = startDateFormatted,
                    onClick = onPickStartDate,
                    modifier = Modifier.weight(1f),
                )
                DateRangeTile(
                    label = "Bitiş",
                    formattedDate = endDateFormatted,
                    onClick = onPickEndDate,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        CalculatorTab.MANUAL -> {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PrayerType.ordered.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { prayer ->
                            val accent = prayer.palette(isDark).accent
                            NumericField(
                                label = prayer.displayName,
                                value = manualInputs[prayer] ?: "0",
                                onValueChange = { manualInputs[prayer] = it },
                                maxDigits = 5,
                                leadingDotColor = accent,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }

    if (activeTab != CalculatorTab.MANUAL) {
        // Estimated prayed ratio slider
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Bu sürede tahmini kılınan oran",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (compact) 12.5.sp else 13.5.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                ) {
                    Text(
                        text = "%${estimatedPrayedPercent.roundToInt()}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = if (compact) 12.sp else 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                    )
                }
            }
            Slider(
                value = estimatedPrayedPercent,
                onValueChange = onEstimatedPercentChange,
                valueRange = 0f..95f,
                steps = 18,
                modifier = if (compact) Modifier.height(34.dp) else Modifier,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            )
        }

        // Vakit color chips
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)) {
            Text(
                text = "Dahil edilecek vakitler",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (compact) 12.5.sp else 13.5.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            ) {
                PrayerType.ordered.forEach { prayer ->
                    val isSelected = prayer in selectedPrayers
                    val accent = prayer.palette(isDark).accent
                    VakitAccentChip(
                        label = prayer.displayName,
                        accentColor = accent,
                        selected = isSelected,
                        isDark = isDark,
                        compact = compact,
                        onClick = { onTogglePrayer(prayer) },
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> EditorialSegmentedPill(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(if (compact) 14.dp else 16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.75f))
            .border(
                width = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) {
                    if (isDark) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                } else {
                    Color.Transparent
                },
                animationSpec = tween(200),
                label = "segPillBg",
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) {
                    if (isDark) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(200),
                label = "segPillFg",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(if (compact) 11.dp else 13.dp))
                    .background(containerColor)
                    .then(
                        if (isSelected && !isDark) {
                            Modifier.border(
                                0.75.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                RoundedCornerShape(if (compact) 11.dp else 13.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(option) }
                    .padding(vertical = if (compact) 7.dp else 9.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelOf(option),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.5.sp,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun VakitAccentChip(
    label: String,
    accentColor: Color,
    selected: Boolean,
    isDark: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            accentColor.copy(alpha = if (isDark) 0.22f else 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        animationSpec = tween(180),
        label = "chipBg_$label",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            accentColor.copy(alpha = if (isDark) 0.62f else 0.48f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(180),
        label = "chipBorder_$label",
    )

    val chipShape = RoundedCornerShape(if (compact) 11.dp else 12.dp)
    Row(
        modifier = Modifier
            .clip(chipShape)
            .background(bgColor)
            .border(1.dp, borderColor, chipShape)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(
                horizontal = if (compact) 10.dp else 11.dp,
                vertical = if (compact) 6.dp else 7.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 7.dp else 8.dp)
                .clip(CircleShape)
                .background(if (selected) accentColor else accentColor.copy(alpha = 0.35f)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (compact) 12.5.sp else 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(if (compact) 12.dp else 13.dp),
            )
        }
    }
}

@Composable
private fun DateRangeTile(
    label: String,
    formattedDate: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CalculatorPreviewBanner(
    isManual: Boolean,
    perPrayerDays: Int,
    selectedCount: Int,
    totalToApply: Int,
    resultingTotal: Int,
    numberFormat: NumberFormat,
    isDark: Boolean,
    compact: Boolean,
) {
    val bannerShape = RoundedCornerShape(18.dp)
    val gradient = if (isDark) {
        listOf(Color(0xFF132924), Color(0xFF1A3A33))
    } else {
        listOf(Color(0xFF143C33), Color(0xFF1D4F43))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(bannerShape)
            .background(Brush.horizontalGradient(gradient))
            .border(
                1.dp,
                if (isDark) Color(0x4069C5A8) else Color(0x30EFE3C8),
                bannerShape,
            )
            .padding(horizontal = 16.dp, vertical = if (compact) 12.dp else 14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "HESAPLANAN TOPLAM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.9.sp,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color(0xFFBBD7CE),
                )

                if (!isManual) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.13f),
                    ) {
                        Text(
                            text = "${numberFormat.format(perPrayerDays)} gün × $selectedCount vakit",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color(0xFFE7F2EC),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Text(
                text = "${numberFormat.format(totalToApply)} kaza",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = VakitDisplayFontFamily,
                    fontSize = if (compact) 24.sp else 28.sp,
                    lineHeight = if (compact) 28.sp else 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFF7F4EC),
                maxLines = 1,
            )

            Text(
                text = "İşlem sonrası toplam havuz: ${numberFormat.format(resultingTotal)} vakit",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFC8E2D8),
            )
        }
    }
}

@Composable
private fun CalculatorActionButtons(
    applyMode: QazaApplyMode,
    applyEnabled: Boolean,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = if (compact) 11.dp else 13.dp),
        ) {
            Text("İptal")
        }

        Button(
            onClick = onApply,
            enabled = applyEnabled,
            modifier = Modifier.weight(1.45f),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(vertical = if (compact) 11.dp else 13.dp),
        ) {
            Text(
                text = if (applyMode == QazaApplyMode.ADD_TO_POOL) "Havuza Ekle" else "Havuzu Güncelle",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    maxDigits: Int,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(raw.filter { it.isDigit() }.take(maxDigits))
        },
        label = {
            if (leadingDotColor != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(leadingDotColor),
                    )
                    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else {
                Text(label, maxLines = 1)
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(
            fontFeatureSettings = "tnum",
            fontWeight = FontWeight.SemiBold,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VakitDatePickerDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMillis = remember(initialDate) {
        initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    val picked = if (millis != null) {
                        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    } else {
                        initialDate
                    }
                    onConfirm(picked)
                },
            ) {
                Text("Seç")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}
