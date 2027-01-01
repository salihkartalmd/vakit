package com.salihkartal.vakit.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

enum class SummaryPeriod(val label: String) {
    WEEKLY("Haftalık"),
    MONTHLY("Aylık"),
    YEARLY("Yıllık"),
}

data class DayPrayerSnapshot(
    val date: LocalDate,
    val prayedCount: Int,
    val missedCount: Int,
    val pendingCount: Int,
    val isFuture: Boolean,
) {
    val loggedCount: Int get() = prayedCount + missedCount
    val isPerfectDay: Boolean get() = !isFuture && prayedCount == PrayerType.ordered.size
    val hasAnyLog: Boolean get() = !isFuture && loggedCount > 0
    val prayedRatio: Float get() = if (loggedCount > 0) prayedCount.toFloat() / loggedCount.toFloat() else 0f
}

data class MonthSummaryBucket(
    val yearMonth: YearMonth,
    val prayedCount: Int,
    val missedCount: Int,
    val perfectDays: Int,
    val loggedDays: Int,
    val isFuture: Boolean,
) {
    val loggedCount: Int get() = prayedCount + missedCount
    val completionRate: Float get() = if (loggedCount > 0) prayedCount.toFloat() / loggedCount.toFloat() else 0f
}

data class PrayerTypeStat(
    val prayer: PrayerType,
    val prayedCount: Int,
    val missedCount: Int,
) {
    val loggedCount: Int get() = prayedCount + missedCount
    val completionRate: Float get() = if (loggedCount > 0) prayedCount.toFloat() / loggedCount.toFloat() else 0f
}

data class PeriodSummary(
    val period: SummaryPeriod,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val isCurrentPeriod: Boolean,
    val canNavigateForward: Boolean,
    val totalDaysInPeriod: Int,
    val elapsedDaysInPeriod: Int,
    val loggedDays: Int,
    val perfectDays: Int,
    val prayedCount: Int,
    val missedCount: Int,
    val pendingElapsedCount: Int,
    val prayerStats: List<PrayerTypeStat>,
    val daySnapshots: List<DayPrayerSnapshot>,
    val monthBuckets: List<MonthSummaryBucket>,
) {
    val loggedCount: Int get() = prayedCount + missedCount
    val completionRate: Float get() = if (loggedCount > 0) prayedCount.toFloat() / loggedCount.toFloat() else 0f
}

data class StreakSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val totalLoggedDaysAllTime: Int,
    val totalPerfectDaysAllTime: Int,
)

object VakitAnalytics {

    private val PRAYERS_PER_DAY: Int = PrayerType.ordered.size

    fun weekStartOf(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    fun periodRange(period: SummaryPeriod, anchorDate: LocalDate): Pair<LocalDate, LocalDate> = when (period) {
        SummaryPeriod.WEEKLY -> {
            val start = weekStartOf(anchorDate)
            start to start.plusDays(6)
        }
        SummaryPeriod.MONTHLY -> {
            val ym = YearMonth.from(anchorDate)
            ym.atDay(1) to ym.atEndOfMonth()
        }
        SummaryPeriod.YEARLY -> {
            LocalDate.of(anchorDate.year, 1, 1) to LocalDate.of(anchorDate.year, 12, 31)
        }
    }

    fun shiftAnchor(
        period: SummaryPeriod,
        anchorDate: LocalDate,
        delta: Long,
        today: LocalDate,
    ): LocalDate {
        val shifted = when (period) {
            SummaryPeriod.WEEKLY -> weekStartOf(anchorDate).plusWeeks(delta)
            SummaryPeriod.MONTHLY -> YearMonth.from(anchorDate).plusMonths(delta).atDay(1)
            SummaryPeriod.YEARLY -> LocalDate.of((anchorDate.year + delta.toInt()).coerceIn(1900, today.year), 1, 1)
        }
        val (currentStart, _) = periodRange(period, today)
        val (shiftedStart, _) = periodRange(period, shifted)
        return when {
            shiftedStart.isAfter(currentStart) -> currentStart
            shiftedStart.year < 1900 -> LocalDate.of(1900, 1, 1)
            else -> shiftedStart
        }
    }

    fun computePeriodSummary(
        state: VakitState,
        period: SummaryPeriod,
        anchorDate: LocalDate,
        today: LocalDate,
    ): PeriodSummary {
        val (startDate, endDate) = periodRange(period, anchorDate)
        val (currentStart, _) = periodRange(period, today)
        val isCurrentPeriod = startDate == currentStart
        val canNavigateForward = startDate.isBefore(currentStart)
        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1

        var elapsedDays = 0
        var loggedDays = 0
        var perfectDays = 0
        var totalPrayed = 0
        var totalMissed = 0
        var totalPendingElapsed = 0

        val prayedByType = IntArray(PRAYERS_PER_DAY)
        val missedByType = IntArray(PRAYERS_PER_DAY)

        val daySnapshots = if (period != SummaryPeriod.YEARLY) ArrayList<DayPrayerSnapshot>(totalDays) else emptyList()
        val monthPrayed = IntArray(12)
        val monthMissed = IntArray(12)
        val monthPerfect = IntArray(12)
        val monthLoggedDays = IntArray(12)

        var cursor = startDate
        while (!cursor.isAfter(endDate)) {
            val isFuture = cursor.isAfter(today)
            val monthIndex = cursor.monthValue - 1

            var dayPrayed = 0
            var dayMissed = 0
            if (!isFuture) {
                elapsedDays++
                val dayLog = state.dailyLogs[cursor.toString()]
                if (dayLog != null && dayLog.isNotEmpty()) {
                    for (prayer in PrayerType.ordered) {
                        when (dayLog[prayer]) {
                            PrayerStatus.PRAYED -> {
                                dayPrayed++
                                prayedByType[prayer.orderIndex]++
                            }
                            PrayerStatus.MISSED -> {
                                dayMissed++
                                missedByType[prayer.orderIndex]++
                            }
                            else -> Unit
                        }
                    }
                }
                val dayPending = (PRAYERS_PER_DAY - dayPrayed - dayMissed).coerceAtLeast(0)
                totalPrayed += dayPrayed
                totalMissed += dayMissed
                totalPendingElapsed += dayPending

                if (dayPrayed + dayMissed > 0) {
                    loggedDays++
                    monthLoggedDays[monthIndex]++
                }
                if (dayPrayed == PRAYERS_PER_DAY) {
                    perfectDays++
                    monthPerfect[monthIndex]++
                }
                monthPrayed[monthIndex] += dayPrayed
                monthMissed[monthIndex] += dayMissed

                if (daySnapshots is MutableList) {
                    daySnapshots += DayPrayerSnapshot(
                        date = cursor,
                        prayedCount = dayPrayed,
                        missedCount = dayMissed,
                        pendingCount = dayPending,
                        isFuture = false,
                    )
                }
            } else if (daySnapshots is MutableList) {
                daySnapshots += DayPrayerSnapshot(
                    date = cursor,
                    prayedCount = 0,
                    missedCount = 0,
                    pendingCount = PRAYERS_PER_DAY,
                    isFuture = true,
                )
            }

            cursor = cursor.plusDays(1)
        }

        val prayerStats = PrayerType.ordered.map { prayer ->
            PrayerTypeStat(
                prayer = prayer,
                prayedCount = prayedByType[prayer.orderIndex],
                missedCount = missedByType[prayer.orderIndex],
            )
        }

        val monthBuckets = if (period == SummaryPeriod.YEARLY) {
            val currentYm = YearMonth.from(today)
            (1..12).map { month ->
                val ym = YearMonth.of(startDate.year, month)
                val idx = month - 1
                MonthSummaryBucket(
                    yearMonth = ym,
                    prayedCount = monthPrayed[idx],
                    missedCount = monthMissed[idx],
                    perfectDays = monthPerfect[idx],
                    loggedDays = monthLoggedDays[idx],
                    isFuture = ym.isAfter(currentYm),
                )
            }
        } else {
            emptyList()
        }

        return PeriodSummary(
            period = period,
            startDate = startDate,
            endDate = endDate,
            isCurrentPeriod = isCurrentPeriod,
            canNavigateForward = canNavigateForward,
            totalDaysInPeriod = totalDays,
            elapsedDaysInPeriod = elapsedDays,
            loggedDays = loggedDays,
            perfectDays = perfectDays,
            prayedCount = totalPrayed,
            missedCount = totalMissed,
            pendingElapsedCount = totalPendingElapsed,
            prayerStats = prayerStats,
            daySnapshots = daySnapshots,
            monthBuckets = monthBuckets,
        )
    }

    fun computeStreaks(state: VakitState, today: LocalDate): StreakSummary {
        var totalLogged = 0
        val perfectDates = ArrayList<LocalDate>()

        for ((dateIso, dayMap) in state.dailyLogs) {
            if (dayMap.isEmpty()) continue
            val parsed = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: continue
            if (parsed.isAfter(today)) continue

            val prayed = PrayerType.ordered.count { dayMap[it] == PrayerStatus.PRAYED }
            val missed = PrayerType.ordered.count { dayMap[it] == PrayerStatus.MISSED }
            if (prayed + missed > 0) {
                totalLogged++
            }
            if (prayed == PRAYERS_PER_DAY) {
                perfectDates += parsed
            }
        }

        if (perfectDates.isEmpty()) {
            return StreakSummary(
                currentStreakDays = 0,
                longestStreakDays = 0,
                totalLoggedDaysAllTime = totalLogged,
                totalPerfectDaysAllTime = 0,
            )
        }

        val perfectSet = perfectDates.toHashSet()

        // Current streak: if today is already 6/6, start from today; otherwise keep yesterday's active streak alive.
        var cursor = if (today in perfectSet) today else today.minusDays(1)
        var currentStreak = 0
        while (cursor in perfectSet) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        perfectDates.sort()
        var longestStreak = 1
        var runLength = 1
        for (i in 1 until perfectDates.size) {
            if (perfectDates[i - 1].plusDays(1) == perfectDates[i]) {
                runLength++
                if (runLength > longestStreak) longestStreak = runLength
            } else {
                runLength = 1
            }
        }

        return StreakSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            totalLoggedDaysAllTime = totalLogged,
            totalPerfectDaysAllTime = perfectDates.size,
        )
    }
}
