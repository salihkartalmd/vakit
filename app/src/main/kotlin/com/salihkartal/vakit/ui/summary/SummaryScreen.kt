package com.salihkartal.vakit.ui.summary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.salihkartal.vakit.data.DayPrayerSnapshot
import com.salihkartal.vakit.data.MonthSummaryBucket
import com.salihkartal.vakit.data.PeriodSummary
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.StreakSummary
import com.salihkartal.vakit.data.SummaryPeriod
import com.salihkartal.vakit.data.VakitAnalytics
import com.salihkartal.vakit.ui.VakitUiState
import com.salihkartal.vakit.ui.components.IosIconBadge
import com.salihkartal.vakit.ui.components.IosLargeTitleHeader
import com.salihkartal.vakit.ui.components.PrayerIosIconBadge
import com.salihkartal.vakit.ui.theme.BrassGoldDark
import com.salihkartal.vakit.ui.theme.BrassGoldLight
import com.salihkartal.vakit.ui.theme.LocalIsDarkTheme
import com.salihkartal.vakit.ui.theme.MissedTerracottaDark
import com.salihkartal.vakit.ui.theme.MissedTerracottaLight
import com.salihkartal.vakit.ui.theme.PrayedGreenDark
import com.salihkartal.vakit.ui.theme.PrayedGreenLight
import com.salihkartal.vakit.ui.theme.palette
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.IosTextStyle
import io.github.neoruaa.glasmio.core.IosTextVariant
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.preference.GlasmioPreferenceGroupTitle
import io.github.neoruaa.glasmio.scaffold.GlasmioListPage
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioGroupedList
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioListRow
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val TURKISH_WEEKDAYS_SHORT = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
private val TURKISH_MONTHS_SHORT = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")

@Composable
fun SummaryScreen(
    uiState: VakitUiState,
    onOpenDateInToday: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isDark = LocalIsDarkTheme.current
    val layoutDirection = LocalLayoutDirection.current
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val haptic = LocalHapticFeedback.current

    val prayedColor = if (isDark) PrayedGreenDark else PrayedGreenLight
    val missedColor = if (isDark) MissedTerracottaDark else MissedTerracottaLight
    val goldColor = if (isDark) BrassGoldDark else BrassGoldLight

    val turkishLocale = remember { Locale.forLanguageTag("tr-TR") }
    val numberFormat = remember(turkishLocale) { NumberFormat.getIntegerInstance(turkishLocale) }
    val dayMonthFmt = remember(turkishLocale) { DateTimeFormatter.ofPattern("d MMM", turkishLocale) }
    val monthYearFmt = remember(turkishLocale) { DateTimeFormatter.ofPattern("MMMM yyyy", turkishLocale) }

    val today = uiState.todayDate
    var selectedPeriod by rememberSaveable { mutableStateOf(SummaryPeriod.WEEKLY) }
    var anchorIso by rememberSaveable { mutableStateOf(today.toString()) }
    val anchorDate = remember(anchorIso, today) {
        runCatching { LocalDate.parse(anchorIso) }.getOrDefault(today)
    }

    val summary = remember(uiState.state.dailyLogs, selectedPeriod, anchorDate, today) {
        VakitAnalytics.computePeriodSummary(
            state = uiState.state,
            period = selectedPeriod,
            anchorDate = anchorDate,
            today = today,
        )
    }
    val streaks = remember(uiState.state.dailyLogs, today) {
        VakitAnalytics.computeStreaks(uiState.state, today)
    }

    val triggerHaptic = {
        if (uiState.state.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val periodTitle = remember(summary, dayMonthFmt, monthYearFmt) {
        when (summary.period) {
            SummaryPeriod.WEEKLY -> {
                val startStr = summary.startDate.format(dayMonthFmt)
                val endStr = summary.endDate.format(dayMonthFmt)
                if (summary.startDate.year != summary.endDate.year) {
                    "$startStr ${summary.startDate.year} – $endStr ${summary.endDate.year}"
                } else {
                    "$startStr – $endStr"
                }
            }
            SummaryPeriod.MONTHLY -> {
                summary.startDate.format(monthYearFmt).replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(turkishLocale) else it.toString()
                }
            }
            SummaryPeriod.YEARLY -> "${summary.startDate.year}"
        }
    }

    val periodSubtitle = remember(summary) {
        when {
            summary.isCurrentPeriod && summary.period == SummaryPeriod.WEEKLY -> "Bu Hafta"
            summary.isCurrentPeriod && summary.period == SummaryPeriod.MONTHLY -> "Bu Ay"
            summary.isCurrentPeriod && summary.period == SummaryPeriod.YEARLY -> "Bu Yıl"
            summary.period == SummaryPeriod.WEEKLY -> "${summary.startDate.year}"
            summary.period == SummaryPeriod.MONTHLY -> "${summary.loggedDays} / ${summary.totalDaysInPeriod} kayıtlı gün"
            else -> "${summary.loggedDays} kayıtlı gün"
        }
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
            bottom = bottomInset + 20.dp,
        ),
    ) {
        item(key = "summary_header") {
            IosLargeTitleHeader(
                title = "Özet",
                subtitle = if (summary.loggedCount > 0) {
                    "${numberFormat.format(summary.prayedCount)} kılındı · ${numberFormat.format(summary.missedCount)} kaza"
                } else {
                    "Haftalık, aylık ve yıllık takip"
                },
                trailing = {
                    if (!summary.isCurrentPeriod) {
                        GlasmioIconButton(onClick = {
                            triggerHaptic()
                            anchorIso = today.toString()
                        }) {
                            SfIcon(
                                systemName = "arrow.counterclockwise",
                                contentDescription = "Güncel döneme dön",
                                size = 17.dp,
                                tint = colors.content,
                            )
                        }
                    }
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        // Period Segmented Control + Navigator
        item(key = "summary_period_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                GlasmioSegmentedControl(
                    items = listOf(
                        SummaryPeriod.WEEKLY to SummaryPeriod.WEEKLY.label,
                        SummaryPeriod.MONTHLY to SummaryPeriod.MONTHLY.label,
                        SummaryPeriod.YEARLY to SummaryPeriod.YEARLY.label,
                    ),
                    selected = selectedPeriod,
                    onSelected = { next ->
                        triggerHaptic()
                        selectedPeriod = next
                        if (next == SummaryPeriod.YEARLY && anchorDate.year > today.year) {
                            anchorIso = today.toString()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    GlasmioIconButton(onClick = {
                        triggerHaptic()
                        anchorIso = VakitAnalytics.shiftAnchor(selectedPeriod, anchorDate, -1L, today).toString()
                    }) {
                        SfIcon(
                            systemName = "chevron.left",
                            contentDescription = "Önceki dönem",
                            size = 16.dp,
                            tint = colors.content,
                            weight = FontWeight.SemiBold,
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !summary.isCurrentPeriod) {
                                triggerHaptic()
                                anchorIso = today.toString()
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = periodTitle,
                            style = textStyles.headline,
                            color = colors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = periodSubtitle,
                            style = textStyles.caption1,
                            color = colors.secondaryContent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    GlasmioIconButton(
                        onClick = {
                            if (summary.canNavigateForward) {
                                triggerHaptic()
                                anchorIso = VakitAnalytics.shiftAnchor(selectedPeriod, anchorDate, 1L, today).toString()
                            }
                        },
                        enabled = summary.canNavigateForward,
                    ) {
                        SfIcon(
                            systemName = "chevron.right",
                            contentDescription = "Sonraki dönem",
                            size = 16.dp,
                            tint = if (summary.canNavigateForward) colors.content else colors.secondaryContent.copy(alpha = 0.35f),
                            weight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Hero Completion Card
        item(key = "summary_hero_card") {
            SummaryHeroCard(
                summary = summary,
                prayedColor = prayedColor,
                missedColor = missedColor,
                goldColor = goldColor,
                numberFormat = numberFormat,
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Period Visualization Card (Weekly bars / Monthly heatmap / Yearly 12-month bars)
        item(key = "summary_period_chart") {
            when (summary.period) {
                SummaryPeriod.WEEKLY -> WeeklyBreakdownCard(
                    days = summary.daySnapshots,
                    today = today,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    onSelectDay = { date ->
                        triggerHaptic()
                        onOpenDateInToday(date)
                    },
                )
                SummaryPeriod.MONTHLY -> MonthlyHeatmapCard(
                    yearMonth = YearMonth.from(summary.startDate),
                    days = summary.daySnapshots,
                    today = today,
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    goldColor = goldColor,
                    onSelectDay = { date ->
                        triggerHaptic()
                        onOpenDateInToday(date)
                    },
                )
                SummaryPeriod.YEARLY -> YearlyMonthsCard(
                    buckets = summary.monthBuckets,
                    currentYm = YearMonth.from(today),
                    prayedColor = prayedColor,
                    missedColor = missedColor,
                    onSelectMonth = { ym ->
                        triggerHaptic()
                        anchorIso = ym.atDay(1).toString()
                        selectedPeriod = SummaryPeriod.MONTHLY
                    },
                )
            }
        }

        // Prayer-by-prayer distribution
        item(key = "summary_vakit_title") {
            Spacer(modifier = Modifier.height(20.dp))
            GlasmioPreferenceGroupTitle("Vakitlere Göre (${summary.period.label})")
        }

        item(key = "summary_vakit_list") {
            GlasmioGroupedList {
                summary.prayerStats.forEachIndexed { index, stat ->
                    val pct = (stat.completionRate * 100f).roundToInt()
                    val prayerAccent = stat.prayer.palette(isDark).accent
                    GlasmioListRow(
                        title = stat.prayer.displayName,
                        subtitle = if (stat.loggedCount > 0) {
                            "${numberFormat.format(stat.prayedCount)} kılındı · ${numberFormat.format(stat.missedCount)} kaza"
                        } else {
                            "Bu dönemde kayıt yok"
                        },
                        leading = { PrayerIosIconBadge(prayer = stat.prayer) },
                        showTopSeparator = index > 0,
                        trailing = {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.width(74.dp),
                            ) {
                                Text(
                                    text = if (stat.loggedCount > 0) "%$pct" else "—",
                                    style = textStyles.subheadline.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (stat.loggedCount > 0) colors.content else colors.secondaryContent,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(colors.separator.copy(alpha = 0.28f)),
                                ) {
                                    if (stat.loggedCount > 0 && stat.prayedCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(stat.completionRate.coerceIn(0.06f, 1f))
                                                .clip(CircleShape)
                                                .background(prayerAccent),
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        // Streaks & Overview
        item(key = "summary_streak_title") {
            Spacer(modifier = Modifier.height(20.dp))
            GlasmioPreferenceGroupTitle("Seri ve Genel Bakış")
        }

        item(key = "summary_streak_list") {
            StreakOverviewList(
                summary = summary,
                streaks = streaks,
                totalQazaCompletedAllTime = uiState.state.totalQazaCompletedAllTime,
                prayedColor = prayedColor,
                goldColor = goldColor,
                numberFormat = numberFormat,
            )
        }
    }
}

@Composable
private fun SummaryHeroCard(
    summary: PeriodSummary,
    prayedColor: Color,
    missedColor: Color,
    goldColor: Color,
    numberFormat: NumberFormat,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val pct = (summary.completionRate * 100f).roundToInt()
    val trackColor = colors.separator.copy(alpha = 0.26f)

    GlasmioCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KILINMA ORANI",
                        style = textStyles.caption1.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                        ),
                        color = colors.secondaryContent,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (summary.loggedCount > 0) "%$pct" else "—",
                        style = textStyles[IosTextStyle.LargeTitle, IosTextVariant.Emphasized].copy(
                            fontSize = 42.sp,
                            lineHeight = 46.sp,
                        ),
                        color = colors.content,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (summary.loggedCount > 0) {
                            "${numberFormat.format(summary.loggedCount)} işaretli vakit · ${summary.loggedDays}/${summary.elapsedDaysInPeriod} gün"
                        } else {
                            "Bu dönemde işaretlenmiş vakit yok"
                        },
                        style = textStyles.footnote,
                        color = colors.secondaryContent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Circular completion ring
                Box(
                    modifier = Modifier.size(76.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 8.dp.toPx()
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )

                        if (summary.loggedCount > 0) {
                            val prayedSweep = 360f * summary.completionRate
                            val missedSweep = 360f - prayedSweep

                            if (missedSweep > 1f) {
                                drawArc(
                                    color = missedColor.copy(alpha = 0.78f),
                                    startAngle = -90f + prayedSweep,
                                    sweepAngle = missedSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }
                            if (prayedSweep > 1f) {
                                drawArc(
                                    color = prayedColor,
                                    startAngle = -90f,
                                    sweepAngle = prayedSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = numberFormat.format(summary.perfectDays),
                            style = textStyles.headline.copy(fontSize = 18.sp),
                            color = colors.content,
                        )
                        Text(
                            text = "tam gün",
                            style = textStyles.caption2,
                            color = colors.secondaryContent,
                        )
                    }
                }
            }

            // Proportional prayed / missed bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(trackColor),
            ) {
                if (summary.loggedCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (summary.prayedCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(summary.prayedCount.toFloat())
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(prayedColor),
                            )
                        }
                        if (summary.missedCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(summary.missedCount.toFloat())
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(missedColor),
                            )
                        }
                    }
                }
            }

            // Compact 3-column metrics strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HeroMetricCell(
                    label = "Kılındı",
                    value = numberFormat.format(summary.prayedCount),
                    dotColor = prayedColor,
                    modifier = Modifier.weight(1f),
                )
                HeroMetricCell(
                    label = "Kaza",
                    value = numberFormat.format(summary.missedCount),
                    dotColor = missedColor,
                    modifier = Modifier.weight(1f),
                )
                HeroMetricCell(
                    label = "Tam (5/5)",
                    value = "${numberFormat.format(summary.perfectDays)} gün",
                    dotColor = goldColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroMetricCell(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = textStyles.caption1,
                color = colors.secondaryContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = value,
            style = textStyles.headline.copy(fontSize = 17.sp),
            color = colors.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WeeklyBreakdownCard(
    days: List<DayPrayerSnapshot>,
    today: LocalDate,
    prayedColor: Color,
    missedColor: Color,
    onSelectDay: (LocalDate) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val totalPerDay = PrayerType.ordered.size
    val emptySlotColor = colors.separator.copy(alpha = 0.25f)

    GlasmioCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "GÜNLÜK DAĞILIM",
                    style = textStyles.caption1.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
                    color = colors.secondaryContent,
                )
                Text(
                    text = "Güne dokun → düzenle",
                    style = textStyles.caption2,
                    color = colors.secondaryContent,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEachIndexed { idx, day ->
                    val isToday = day.date == today
                    val label = TURKISH_WEEKDAYS_SHORT.getOrElse(idx) { "" }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(ContinuousRoundedRectangle(12.dp))
                            .clickable(enabled = !day.isFuture) { onSelectDay(day.date) }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = when {
                                day.isFuture -> "·"
                                day.hasAnyLog -> "${day.prayedCount}/$totalPerDay"
                                else -> "0"
                            },
                            style = textStyles.caption2.copy(
                                fontWeight = if (day.isPerfectDay) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = when {
                                day.isFuture -> colors.secondaryContent.copy(alpha = 0.35f)
                                day.isPerfectDay -> prayedColor
                                day.missedCount > 0 -> missedColor
                                else -> colors.secondaryContent
                            },
                            maxLines = 1,
                        )

                        // 5 stacked prayer blocks (bottom = prayed, middle = missed, top = pending)
                        Column(
                            modifier = Modifier
                                .width(22.dp)
                                .height(84.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.Bottom),
                        ) {
                            val pendingSlots = (totalPerDay - day.prayedCount - day.missedCount).coerceAtLeast(0)
                            repeat(pendingSlots) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (day.isFuture) emptySlotColor.copy(alpha = 0.45f) else emptySlotColor,
                                        ),
                                )
                            }
                            repeat(day.missedCount) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(missedColor),
                                )
                            }
                            repeat(day.prayedCount) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(prayedColor),
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = label,
                                style = textStyles.caption2.copy(
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (isToday) colors.accent else colors.secondaryContent,
                            )
                            Text(
                                text = "${day.date.dayOfMonth}",
                                style = textStyles.caption2.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                ),
                                color = if (isToday) colors.accent else colors.secondaryContent.copy(alpha = 0.72f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyHeatmapCard(
    yearMonth: YearMonth,
    days: List<DayPrayerSnapshot>,
    today: LocalDate,
    prayedColor: Color,
    missedColor: Color,
    goldColor: Color,
    onSelectDay: (LocalDate) -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles

    // Monday = 0 .. Sunday = 6
    val leadingBlanks = yearMonth.atDay(1).dayOfWeek.value - 1
    val cells: List<DayPrayerSnapshot?> = remember(leadingBlanks, days) {
        buildList {
            repeat(leadingBlanks) { add(null) }
            addAll(days)
            while (size % 7 != 0) add(null)
        }
    }
    val weeks = remember(cells) { cells.chunked(7) }

    GlasmioCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AYLIK TAKVİM",
                    style = textStyles.caption1.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
                    color = colors.secondaryContent,
                )
                Text(
                    text = "Güne dokun → düzenle",
                    style = textStyles.caption2,
                    color = colors.secondaryContent,
                )
            }

            // Weekday header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TURKISH_WEEKDAYS_SHORT.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = textStyles.caption2.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.secondaryContent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Calendar week rows
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEach { snap ->
                            if (snap == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val isToday = snap.date == today
                                val cellBg = when {
                                    snap.isFuture -> colors.separator.copy(alpha = 0.10f)
                                    snap.isPerfectDay -> prayedColor
                                    snap.hasAnyLog && snap.missedCount == 0 ->
                                        prayedColor.copy(alpha = if (isDark) 0.42f else 0.34f)
                                    snap.hasAnyLog && snap.prayedCount >= snap.missedCount ->
                                        goldColor.copy(alpha = if (isDark) 0.48f else 0.40f)
                                    snap.hasAnyLog ->
                                        missedColor.copy(alpha = if (isDark) 0.62f else 0.52f)
                                    else -> colors.separator.copy(alpha = 0.22f)
                                }
                                val textColor = when {
                                    snap.isFuture -> colors.secondaryContent.copy(alpha = 0.35f)
                                    snap.isPerfectDay -> Color.White
                                    snap.hasAnyLog && snap.missedCount > snap.prayedCount -> Color.White
                                    else -> colors.content
                                }
                                val cellShape = ContinuousRoundedRectangle(10.dp)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(cellShape)
                                        .background(cellBg)
                                        .then(
                                            if (isToday) Modifier.border(1.5.dp, colors.accent, cellShape)
                                            else Modifier,
                                        )
                                        .clickable(enabled = !snap.isFuture) { onSelectDay(snap.date) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${snap.date.dayOfMonth}",
                                        style = textStyles.footnote.copy(
                                            fontWeight = if (isToday || snap.isPerfectDay) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = textColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CalendarLegendChip("Tam 5/5", prayedColor)
                CalendarLegendChip("Kısmi", prayedColor.copy(alpha = 0.38f))
                CalendarLegendChip("Karma", goldColor.copy(alpha = 0.48f))
                CalendarLegendChip("Kaza", missedColor.copy(alpha = 0.60f))
            }
        }
    }
}

@Composable
private fun CalendarLegendChip(label: String, color: Color) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = textStyles.caption2,
            color = colors.secondaryContent,
        )
    }
}

@Composable
private fun YearlyMonthsCard(
    buckets: List<MonthSummaryBucket>,
    currentYm: YearMonth,
    prayedColor: Color,
    missedColor: Color,
    onSelectMonth: (YearMonth) -> Unit,
) {
    val colors = GlasmioTheme.colors
    val textStyles = GlasmioTheme.textStyles
    val emptyColor = colors.separator.copy(alpha = 0.24f)

    GlasmioCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "AYLIK PERFORMANS",
                    style = textStyles.caption1.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp),
                    color = colors.secondaryContent,
                )
                Text(
                    text = "Aya dokun → detay",
                    style = textStyles.caption2,
                    color = colors.secondaryContent,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                buckets.forEachIndexed { idx, bucket ->
                    val isCurrent = bucket.yearMonth == currentYm
                    val pct = (bucket.completionRate * 100f).roundToInt()
                    val monthShort = TURKISH_MONTHS_SHORT.getOrElse(idx) { "" }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = !bucket.isFuture) { onSelectMonth(bucket.yearMonth) }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Text(
                            text = if (bucket.loggedCount > 0) "$pct" else "",
                            style = textStyles.caption2.copy(fontSize = 9.sp),
                            color = colors.secondaryContent,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(14.dp)
                                .weight(1f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (bucket.isFuture) emptyColor.copy(alpha = 0.45f) else emptyColor),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (bucket.loggedCount > 0) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    val missedFrac = (bucket.missedCount.toFloat() / bucket.loggedCount.toFloat()).coerceIn(0f, 1f)
                                    val prayedFrac = (bucket.prayedCount.toFloat() / bucket.loggedCount.toFloat()).coerceIn(0f, 1f)
                                    if (missedFrac > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(missedFrac)
                                                .background(missedColor.copy(alpha = if (isCurrent) 0.95f else 0.72f)),
                                        )
                                    }
                                    if (prayedFrac > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(prayedFrac)
                                                .background(prayedColor.copy(alpha = if (isCurrent) 1f else 0.78f)),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = monthShort,
                            style = textStyles.caption2.copy(
                                fontSize = 10.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isCurrent) colors.accent else colors.secondaryContent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakOverviewList(
    summary: PeriodSummary,
    streaks: StreakSummary,
    totalQazaCompletedAllTime: Int,
    prayedColor: Color,
    goldColor: Color,
    numberFormat: NumberFormat,
) {
    GlasmioGroupedList {
        GlasmioListRow(
            title = "Güncel Seri",
            subtitle = "Kesintisiz 5/5 tam kılınan gün",
            leading = {
                IosIconBadge(
                    systemName = "sparkles",
                    containerColor = prayedColor,
                )
            },
            detail = "${numberFormat.format(streaks.currentStreakDays)} gün",
            showTopSeparator = false,
        )
        GlasmioListRow(
            title = "En Uzun Seri",
            subtitle = "Tüm zamanların rekoru",
            leading = {
                IosIconBadge(
                    systemName = "star.fill",
                    containerColor = goldColor,
                )
            },
            detail = "${numberFormat.format(streaks.longestStreakDays)} gün",
        )
        GlasmioListRow(
            title = "Dönemde Kayıtlı Gün",
            subtitle = "${summary.period.label} görünümünde",
            leading = {
                IosIconBadge(
                    systemName = "calendar",
                    containerColor = Color(0xFF30B0C7),
                )
            },
            detail = "${numberFormat.format(summary.loggedDays)} / ${numberFormat.format(summary.elapsedDaysInPeriod)} gün",
        )
        GlasmioListRow(
            title = "Kılınan Toplam Kaza",
            subtitle = "Tüm zamanlar",
            leading = {
                IosIconBadge(
                    systemName = "checkmark.seal.fill",
                    containerColor = Color(0xFF5856D6),
                )
            },
            detail = "${numberFormat.format(totalQazaCompletedAllTime)} vakit",
        )
    }
}
