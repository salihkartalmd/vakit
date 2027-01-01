package com.salihkartal.vakit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VakitAnalyticsTest {

    private fun fullDay(status: PrayerStatus = PrayerStatus.PRAYED): Map<PrayerType, PrayerStatus> =
        PrayerType.ordered.associateWith { status }

    @Test
    fun weeklySummarySpansMondayToSundayAndRespectsFutureDays() {
        // 2027-01-01 is Friday; Monday is 2026-12-28, Sunday is 2027-01-03
        val today = LocalDate.of(2027, 1, 1)
        val state = VakitState(
            dailyLogs = mapOf(
                "2026-12-28" to fullDay(PrayerStatus.PRAYED), // Mon: 6/6
                "2026-12-29" to mapOf(
                    PrayerType.SABAH to PrayerStatus.MISSED,
                    PrayerType.OGLE to PrayerStatus.PRAYED,
                    PrayerType.IKINDI to PrayerStatus.PRAYED,
                    PrayerType.AKSAM to PrayerStatus.PRAYED,
                    PrayerType.YATSI to PrayerStatus.PRAYED,
                    PrayerType.VITIR to PrayerStatus.PRAYED,
                ), // Tue: 5 prayed, 1 missed
                "2027-01-01" to mapOf(
                    PrayerType.SABAH to PrayerStatus.PRAYED,
                    PrayerType.OGLE to PrayerStatus.PRAYED,
                ), // Fri: 2 prayed, 4 pending
            ),
        )

        val summary = VakitAnalytics.computePeriodSummary(state, SummaryPeriod.WEEKLY, today, today)
        assertEquals(LocalDate.of(2026, 12, 28), summary.startDate)
        assertEquals(LocalDate.of(2027, 1, 3), summary.endDate)
        assertTrue(summary.isCurrentPeriod)
        assertFalse(summary.canNavigateForward)
        assertEquals(7, summary.daySnapshots.size)
        assertEquals(5, summary.elapsedDaysInPeriod) // Mon..Fri
        assertEquals(3, summary.loggedDays)
        assertEquals(1, summary.perfectDays)
        assertEquals(13, summary.prayedCount)
        assertEquals(1, summary.missedCount)
        assertEquals(13f / 14f, summary.completionRate, 0.001f)

        // Sat & Sun are future
        assertTrue(summary.daySnapshots[5].isFuture)
        assertTrue(summary.daySnapshots[6].isFuture)
        assertFalse(summary.daySnapshots[4].isFuture)

        // Sabah stat: 2 prayed, 1 missed
        val sabahStat = summary.prayerStats.first { it.prayer == PrayerType.SABAH }
        assertEquals(2, sabahStat.prayedCount)
        assertEquals(1, sabahStat.missedCount)
    }

    @Test
    fun monthlyAndYearlySummariesAggregateAccuratelyWithNavigationBounds() {
        val today = LocalDate.of(2027, 3, 15)
        val state = VakitState(
            dailyLogs = mapOf(
                "2027-01-10" to fullDay(PrayerStatus.PRAYED),
                "2027-01-11" to fullDay(PrayerStatus.MISSED),
                "2027-02-28" to fullDay(PrayerStatus.PRAYED),
                "2027-03-01" to fullDay(PrayerStatus.PRAYED),
            ),
        )

        // February 2027 (non-leap = 28 days, past period -> canNavigateForward = true)
        val feb = VakitAnalytics.computePeriodSummary(state, SummaryPeriod.MONTHLY, LocalDate.of(2027, 2, 10), today)
        assertEquals(28, feb.totalDaysInPeriod)
        assertEquals(28, feb.elapsedDaysInPeriod)
        assertFalse(feb.isCurrentPeriod)
        assertTrue(feb.canNavigateForward)
        assertEquals(1, feb.perfectDays)
        assertEquals(6, feb.prayedCount)
        assertEquals(0, feb.missedCount)

        // Yearly 2027 -> 12 buckets, April..December are future
        val year = VakitAnalytics.computePeriodSummary(state, SummaryPeriod.YEARLY, today, today)
        assertEquals(12, year.monthBuckets.size)
        assertEquals(18, year.prayedCount)
        assertEquals(6, year.missedCount)
        assertEquals(3, year.perfectDays)
        assertEquals(4, year.loggedDays)
        assertEquals(6, year.monthBuckets[0].prayedCount)
        assertEquals(6, year.monthBuckets[0].missedCount)
        assertFalse(year.monthBuckets[2].isFuture) // March
        assertTrue(year.monthBuckets[3].isFuture)  // April

        // Shifting forward past today clamps to current period start
        val clamped = VakitAnalytics.shiftAnchor(SummaryPeriod.MONTHLY, today, 5L, today)
        assertEquals(LocalDate.of(2027, 3, 1), clamped)
    }

    @Test
    fun streakCalculationKeepsActiveStreakWhenTodayIsInProgress() {
        val today = LocalDate.of(2027, 1, 10)
        val state = VakitState(
            dailyLogs = mapOf(
                // Past 4-day streak (Jan 1..4)
                "2027-01-01" to fullDay(),
                "2027-01-02" to fullDay(),
                "2027-01-03" to fullDay(),
                "2027-01-04" to fullDay(),
                // Break on Jan 5
                "2027-01-05" to mapOf(PrayerType.SABAH to PrayerStatus.MISSED),
                // Active 2-day streak ending yesterday (Jan 8..9), today only 2 prayed so far
                "2027-01-08" to fullDay(),
                "2027-01-09" to fullDay(),
                "2027-01-10" to mapOf(
                    PrayerType.SABAH to PrayerStatus.PRAYED,
                    PrayerType.OGLE to PrayerStatus.PRAYED,
                ),
            ),
        )

        val streaks = VakitAnalytics.computeStreaks(state, today)
        assertEquals(2, streaks.currentStreakDays)
        assertEquals(4, streaks.longestStreakDays)
        assertEquals(8, streaks.totalLoggedDaysAllTime)
        assertEquals(6, streaks.totalPerfectDaysAllTime)

        // Completing today extends current streak to 3
        val updatedState = state.copy(
            dailyLogs = state.dailyLogs + ("2027-01-10" to fullDay()),
        )
        val updatedStreaks = VakitAnalytics.computeStreaks(updatedState, today)
        assertEquals(3, updatedStreaks.currentStreakDays)
        assertEquals(4, updatedStreaks.longestStreakDays)
    }
}
