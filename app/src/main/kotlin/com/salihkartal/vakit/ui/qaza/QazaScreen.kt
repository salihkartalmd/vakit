package com.salihkartal.vakit.ui.qaza

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.VakitTheme
import com.salihkartal.vakit.ui.theme.palette
import com.salihkartal.vakit.ui.today.icon
import java.text.NumberFormat
import java.util.Locale

@Composable
fun QazaScreen(
    uiState: VakitUiState,
    onCompleteSingleQaza: (PrayerType) -> Unit,
    onCompleteFullDayQaza: () -> Unit,
    onSetExactQaza: (PrayerType, Int) -> Unit,
    onApplyCalculatedQaza: (Map<PrayerType, Int>, QazaApplyMode) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isDark = LocalIsDarkTheme.current
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val haptic = LocalHapticFeedback.current
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")) }

    var showCalculator by remember { mutableStateOf(false) }
    var editingPrayer by remember { mutableStateOf<PrayerType?>(null) }

    val state = uiState.state
    val totalRemaining = state.totalQazaRemaining
    val approxDays = totalRemaining / PrayerType.ordered.size
    val completedToday = state.completedQazaOn(uiState.todayDateIso)
    val nonZeroPrayersCount = PrayerType.ordered.count { state.qazaCountFor(it) > 0 }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = contentPadding.calculateTopPadding() + 14.dp,
            bottom = contentPadding.calculateBottomPadding() + 8.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Kaza Havuzu",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        // Hero Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Toplam Kalan Kaza",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = numberFormat.format(totalRemaining),
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (totalRemaining == 0) {
                                    "Havuzun tertemiz · kaza borcu görünmüyor"
                                } else {
                                    "Yaklaşık ${numberFormat.format(approxDays)} tam gün (${PrayerType.ordered.size} vakit)"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (completedToday > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = prayedColor.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = prayedColor,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Bugün -$completedToday",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = prayedColor,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { showCalculator = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Calculate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kaza Hesapla")
                        }

                        OutlinedButton(
                            onClick = {
                                if (state.hapticsEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onCompleteFullDayQaza()
                            },
                            enabled = nonZeroPrayersCount > 0,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("1 Gün Düş (-$nonZeroPrayersCount)")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Vakit Bazlı Havuz",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Düzenlemek için sayıya dokun",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 6 Prayer Qaza Rows
        items(PrayerType.ordered, key = { it.name }) { prayer ->
            val count = state.qazaCountFor(prayer)
            val palette = prayer.palette(isDark)

            PrayerQazaCard(
                prayer = prayer,
                count = count,
                formattedCount = numberFormat.format(count),
                accentColor = palette.accent,
                prayedColor = prayedColor,
                onDecrement = {
                    if (state.hapticsEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    onCompleteSingleQaza(prayer)
                },
                onEdit = { editingPrayer = prayer },
            )
        }

        item { Spacer(modifier = Modifier.height(4.dp)) }
    }

    if (showCalculator) {
        QazaCalculatorSheet(
            currentPool = state.qazaPool,
            onApply = { additions, mode ->
                onApplyCalculatedQaza(additions, mode)
                showCalculator = false
            },
            onDismiss = { showCalculator = false },
        )
    }

    editingPrayer?.let { prayer ->
        EditSingleQazaDialog(
            prayer = prayer,
            currentCount = state.qazaCountFor(prayer),
            onSave = { newValue ->
                onSetExactQaza(prayer, newValue)
                editingPrayer = null
            },
            onDismiss = { editingPrayer = null },
        )
    }
}

@Composable
private fun PrayerQazaCard(
    prayer: PrayerType,
    count: Int,
    formattedCount: String,
    accentColor: Color,
    prayedColor: Color,
    onDecrement: () -> Unit,
    onEdit: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Vakit color accent pill
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor),
                )

                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = prayer.icon(),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column {
                    Text(
                        text = prayer.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = prayer.rakatLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onEdit,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = formattedCount,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Düzenle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                FilledTonalButton(
                    onClick = onDecrement,
                    enabled = count > 0,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = prayedColor.copy(alpha = 0.16f),
                        contentColor = prayedColor,
                    ),
                ) {
                    Text(
                        text = "-1 Kıldım",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditSingleQazaDialog(
    prayer: PrayerType,
    currentCount: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var inputText by remember(currentCount) { mutableStateOf(currentCount.toString()) }
    val parsed = inputText.toIntOrNull()?.coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${prayer.displayName} kaza sayısı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        inputText = digits
                    },
                    label = { Text("Kalan kaza adedi") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(-10, -1, 1, 10).forEach { delta ->
                        OutlinedButton(
                            onClick = {
                                val next = ((parsed ?: 0) + delta).coerceAtLeast(0)
                                inputText = next.toString()
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(if (delta > 0) "+$delta" else "$delta")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(parsed ?: 0) },
                enabled = parsed != null,
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("İptal")
            }
        },
    )
}

@Preview(showBackground = true, name = "Kaza Havuzu - Açık Tema")
@Composable
private fun QazaScreenPreview() {
    VakitTheme {
        Surface(color = MaterialTheme.colorScheme.background) {
            QazaScreen(
                uiState = VakitUiState(
                    state = VakitState(
                        qazaPool = mapOf(
                            PrayerType.SABAH to 42,
                            PrayerType.OGLE to 38,
                            PrayerType.IKINDI to 45,
                            PrayerType.AKSAM to 27,
                            PrayerType.YATSI to 51,
                            PrayerType.VITIR to 51,
                        ),
                        qazaCompletedTodayDate = java.time.LocalDate.now().toString(),
                        qazaCompletedTodayCount = 3,
                    ),
                    isLoaded = true,
                ),
                onCompleteSingleQaza = {},
                onCompleteFullDayQaza = {},
                onSetExactQaza = { _, _ -> },
                onApplyCalculatedQaza = { _, _ -> },
            )
        }
    }
}
