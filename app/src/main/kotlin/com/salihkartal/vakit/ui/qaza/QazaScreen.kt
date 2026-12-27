package com.salihkartal.vakit.ui.qaza

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.IosLargeTitleHeader
import com.salihkartal.vakit.ui.components.PrayerIosIconBadge
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.palette
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.glass.GlassEmphasis
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.scaffold.GlasmioListPage
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import io.github.neoruaa.glasmio.ui.GlasmioAlertFieldGroup
import io.github.neoruaa.glasmio.ui.GlasmioAlertTextField
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioButtonSize
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import java.text.NumberFormat
import java.util.Locale

@Composable
fun QazaScreen(
    uiState: VakitUiState,
    onCompleteSingleQaza: (PrayerType) -> Unit,
    onCompleteFullDayQaza: () -> Unit,
    onUndoLastQaza: () -> Unit,
    onSetExactQaza: (PrayerType, Int) -> Unit,
    onApplyCalculatedQaza: (Map<PrayerType, Int>, QazaApplyMode) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isDark = LocalIsDarkTheme.current
    val layoutDirection = LocalLayoutDirection.current
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val haptic = LocalHapticFeedback.current
    val numberFormat = remember { NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr-TR")) }

    var showCalculator by remember { mutableStateOf(false) }
    var editingPrayer by remember { mutableStateOf<PrayerType?>(null) }
    var lastEditedPrayer by remember { mutableStateOf<PrayerType?>(null) }
    var editInput by remember { mutableStateOf(TextFieldValue("")) }

    val state = uiState.state
    val totalRemaining = state.totalQazaRemaining
    val approxDays = totalRemaining / PrayerType.ordered.size
    val completedToday = state.completedQazaOn(uiState.todayDateIso)
    val nonZeroPrayersCount = PrayerType.ordered.count { state.qazaCountFor(it) > 0 }
    val poolCounts = remember(state.qazaPool) {
        PrayerType.ordered.associateWith { state.qazaCountFor(it) }
    }

    val startInset = contentPadding.calculateStartPadding(layoutDirection)
    val endInset = contentPadding.calculateEndPadding(layoutDirection)
    val topInset = contentPadding.calculateTopPadding()
    val bottomInset = contentPadding.calculateBottomPadding()

    val triggerHaptic = {
        if (state.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    GlasmioListPage(
        modifier = modifier,
        state = listState,
        contentPadding = PaddingValues(
            start = startInset + 20.dp,
            end = endInset + 20.dp,
            top = topInset + 6.dp,
            bottom = bottomInset + 14.dp,
        ),
    ) {
        item(key = "qaza_large_header") {
            IosLargeTitleHeader(
                title = "Kaza Havuzu",
                subtitle = if (totalRemaining == 0) {
                    "Kalan kaza borcu yok"
                } else {
                    "Yaklaşık ${numberFormat.format(approxDays)} gün · $nonZeroPrayersCount vakitte"
                },
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedVisibility(
                            visible = uiState.canUndoQaza,
                            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.85f),
                            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.85f),
                        ) {
                            GlasmioIconButton(onClick = {
                                triggerHaptic()
                                onUndoLastQaza()
                            }) {
                                SfIcon(
                                    systemName = "arrow.uturn.backward",
                                    contentDescription = "Son kaza işlemini geri al",
                                    size = 18.dp,
                                    tint = colors.content,
                                )
                            }
                        }

                        GlasmioIconButton(onClick = { showCalculator = true }) {
                            SfIcon(
                                systemName = "plus",
                                contentDescription = "Geçmiş kaza hesapla",
                                size = 19.dp,
                                tint = colors.content,
                                weight = FontWeight.Medium,
                            )
                        }
                    }
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        item(key = "qaza_summary_card") {
            GlasmioCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "TOPLAM KALAN",
                                style = textStyles.caption1.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.6.sp,
                                ),
                                color = colors.secondaryContent,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = numberFormat.format(totalRemaining),
                                style = textStyles[IosTextStyle.LargeTitle, IosTextVariant.Emphasized].copy(
                                    fontSize = 42.sp,
                                    lineHeight = 46.sp,
                                ),
                                color = colors.content,
                            )
                        }

                        if (completedToday > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(prayedColor.copy(alpha = if (isDark) 0.22f else 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    SfIcon(
                                        systemName = "checkmark.circle.fill",
                                        contentDescription = null,
                                        size = 14.dp,
                                        tint = prayedColor,
                                    )
                                    Text(
                                        text = "Bugün -$completedToday",
                                        style = textStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                                        color = prayedColor,
                                    )
                                }
                            }
                        }
                    }

                    // Proportional 6-vakit stacked iOS bar with soft rounded segments
                    if (totalRemaining > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(colors.separator.copy(alpha = 0.22f)),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            PrayerType.ordered.forEach { prayer ->
                                val count = poolCounts[prayer] ?: 0
                                if (count > 0) {
                                    val weight = (count.toFloat() / totalRemaining.toFloat()).coerceAtLeast(0.03f)
                                    Box(
                                        modifier = Modifier
                                            .weight(weight)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(prayer.palette(isDark).accent),
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        GlasmioButton(
                            onClick = {
                                triggerHaptic()
                                onCompleteFullDayQaza()
                            },
                            enabled = nonZeroPrayersCount > 0,
                            modifier = Modifier.weight(1f),
                            emphasis = GlassEmphasis.Prominent,
                            size = GlasmioButtonSize.Large,
                        ) {
                            SfIcon("checkmark.circle.fill", null, size = 16.dp, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("1 Gün Düş", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        GlasmioButton(
                            onClick = { showCalculator = true },
                            modifier = Modifier.weight(1f),
                            emphasis = GlassEmphasis.Regular,
                            size = GlasmioButtonSize.Large,
                        ) {
                            SfIcon("calendar.badge.plus", null, size = 16.dp, tint = colors.content)
                            Spacer(Modifier.width(6.dp))
                            Text("Hesapla", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "qaza_vakit_title") {
            Spacer(modifier = Modifier.height(20.dp))
            GlasmioPreferenceGroupTitle("Vakitlere Göre")
        }

        item(key = "qaza_vakit_grouped_list") {
            GlasmioGroupedList {
                PrayerType.ordered.forEachIndexed { index, prayer ->
                    val count = state.qazaCountFor(prayer)
                    GlasmioListRow(
                        title = prayer.displayName,
                        subtitle = if (count == 0) "Kaza kalmadı" else "${numberFormat.format(count)} vakit kalan",
                        leading = { PrayerIosIconBadge(prayer = prayer) },
                        showTopSeparator = index > 0,
                        onClick = {
                            editingPrayer = prayer
                            lastEditedPrayer = prayer
                            editInput = TextFieldValue(count.toString())
                        },
                        trailing = {
                            if (count > 0) {
                                GlasmioButton(
                                    onClick = {
                                        triggerHaptic()
                                        onCompleteSingleQaza(prayer)
                                    },
                                    size = GlasmioButtonSize.Small,
                                    emphasis = GlassEmphasis.Regular,
                                ) {
                                    Text(
                                        text = "-1 Kıldım",
                                        style = textStyles.footnote.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                SfIcon(
                                    systemName = "checkmark.circle.fill",
                                    contentDescription = "Tamamlandı",
                                    size = 20.dp,
                                    tint = prayedColor,
                                )
                            }
                        },
                    )
                }
            }
        }

        item(key = "qaza_hint_footer") {
            Text(
                text = "Bir vaktin tam sayısını değiştirmek için satıra dokun.",
                style = textStyles.footnote,
                color = colors.secondaryContent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }

    // Authentic iOS 27 Liquid Glass Bottom Sheet Calculator
    QazaCalculatorSheet(
        visible = showCalculator,
        currentPool = poolCounts,
        onApply = { additions, mode ->
            triggerHaptic()
            onApplyCalculatedQaza(additions, mode)
            showCalculator = false
        },
        onDismiss = { showCalculator = false },
    )

    // Authentic iOS 27 Liquid Glass Input Alert Dialog for editing exact count
    val dialogPrayer = editingPrayer ?: lastEditedPrayer
    val parsedValue = editInput.text.trim().toIntOrNull()
    GlasmioAlertDialog(
        visible = editingPrayer != null && dialogPrayer != null,
        onDismissRequest = { editingPrayer = null },
        title = "${dialogPrayer?.displayName.orEmpty()} Kaza Sayısı",
        message = "Bu vakit için kalan toplam kaza sayısını gir.",
        buttons = listOf(
            GlasmioAlertButtonSpec(
                label = "Vazgeç",
                onClick = { editingPrayer = null },
                role = GlasmioAlertButtonRole.Cancel,
            ),
            GlasmioAlertButtonSpec(
                label = "Kaydet",
                onClick = {
                    val target = dialogPrayer
                    val value = parsedValue
                    if (target != null && value != null) {
                        onSetExactQaza(target, value.coerceAtLeast(0))
                    }
                    editingPrayer = null
                },
                enabled = parsedValue != null && parsedValue >= 0,
            ),
        ),
    ) {
        GlasmioAlertFieldGroup {
            GlasmioAlertTextField(
                value = editInput,
                onValueChange = { incoming ->
                    val digitsOnly = incoming.text.filter { it.isDigit() }.take(6)
                    editInput = incoming.copy(text = digitsOnly)
                },
                placeholder = "0",
            )
        }
    }
}
