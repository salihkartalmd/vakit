package com.salihkartal.vakit.ui.qaza

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.data.QazaCalculator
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Geçmiş Kaza Hesapla",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Süre veya tarih aralığıyla hesapla ya da vakit bazlı tek tek ekle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Tab selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CalculatorTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = CalculatorTab.entries.size,
                        ),
                        label = { Text(tab.label, maxLines = 1) },
                    )
                }
            }

            when (activeTab) {
                CalculatorTab.DURATION -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        NumericField(
                            label = "Yıl",
                            value = yearsText,
                            onValueChange = { yearsText = it },
                            maxDigits = 2,
                            modifier = Modifier.weight(1f),
                        )
                        NumericField(
                            label = "Ay",
                            value = monthsText,
                            onValueChange = { monthsText = it },
                            maxDigits = 2,
                            modifier = Modifier.weight(1f),
                        )
                        NumericField(
                            label = "Gün",
                            value = daysText,
                            onValueChange = { daysText = it },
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
                        OutlinedButton(
                            onClick = { pickingStartDate = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text("Başlangıç", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = startDate.format(dateFormatter),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { pickingEndDate = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text("Bitiş", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    text = endDate.format(dateFormatter),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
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
                                    NumericField(
                                        label = prayer.displayName,
                                        value = manualInputs[prayer] ?: "0",
                                        onValueChange = { manualInputs[prayer] = it },
                                        maxDigits = 5,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Shared controls for Duration & Date Range
            if (activeTab != CalculatorTab.MANUAL) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Bu sürede tahmini kılınan oran",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "%${estimatedPrayedPercent.roundToInt()}",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Slider(
                        value = estimatedPrayedPercent,
                        onValueChange = { estimatedPrayedPercent = it },
                        valueRange = 0f..95f,
                        steps = 18,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Dahil edilecek vakitler",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        PrayerType.ordered.forEach { prayer ->
                            val isSelected = prayer in selectedPrayers
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedPrayers = if (isSelected) {
                                        selectedPrayers - prayer
                                    } else {
                                        selectedPrayers + prayer
                                    }
                                },
                                label = { Text(prayer.displayName) },
                            )
                        }
                    }
                }
            }

            // Apply mode selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = applyMode == QazaApplyMode.ADD_TO_POOL,
                    onClick = { applyMode = QazaApplyMode.ADD_TO_POOL },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    label = { Text("Havuza Ekle") },
                )
                SegmentedButton(
                    selected = applyMode == QazaApplyMode.REPLACE_POOL,
                    onClick = { applyMode = QazaApplyMode.REPLACE_POOL },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    label = { Text("Havuzu Değiştir") },
                )
            }

            // Live Preview Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                val perPrayerDays = if (activeTab != CalculatorTab.MANUAL && selectedPrayers.isNotEmpty()) {
                    computedAdditions[selectedPrayers.first()] ?: 0
                } else {
                    0
                }
                val currentTotal = currentPool.values.sum()
                val resultingTotal = when (applyMode) {
                    QazaApplyMode.ADD_TO_POOL -> currentTotal + totalToApply
                    QazaApplyMode.REPLACE_POOL -> totalToApply
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (activeTab != CalculatorTab.MANUAL) {
                            "${numberFormat.format(perPrayerDays)} gün × ${selectedPrayers.size} vakit = ${numberFormat.format(totalToApply)} kaza"
                        } else {
                            "Toplam ${numberFormat.format(totalToApply)} kaza namazı"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "İşlem sonrası toplam havuz: ${numberFormat.format(resultingTotal)} vakit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                ) {
                    Text("İptal")
                }

                Button(
                    onClick = { onApply(computedAdditions, applyMode) },
                    enabled = totalToApply > 0 || applyMode == QazaApplyMode.REPLACE_POOL,
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                ) {
                    Text(
                        if (applyMode == QazaApplyMode.ADD_TO_POOL) "Havuza Ekle" else "Havuzu Güncelle",
                    )
                }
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

@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    maxDigits: Int,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(raw.filter { it.isDigit() }.take(maxDigits))
        },
        label = { Text(label) },
        singleLine = true,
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
