package com.salihkartal.vakit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VakitReducerTest {

    @Test
    fun swipeRightMarksPrayedWithoutChangingQazaPool() {
        val initial = VakitState()
        val updated = VakitReducer.setPrayerStatus(
            state = initial,
            dateIso = "2026-12-22",
            prayer = PrayerType.SABAH,
            newStatus = PrayerStatus.PRAYED,
        )

        assertEquals(PrayerStatus.PRAYED, updated.statusFor("2026-12-22", PrayerType.SABAH))
        assertEquals(0, updated.qazaCountFor(PrayerType.SABAH))
        assertEquals(5, updated.pendingPrayersFor("2026-12-22").size)
    }

    @Test
    fun swipeLeftAddsToQazaAndUndoRevertsCleanly() {
        val initial = VakitState()
        val missed = VakitReducer.setPrayerStatus(
            state = initial,
            dateIso = "2026-12-22",
            prayer = PrayerType.IKINDI,
            newStatus = PrayerStatus.MISSED,
        )
        assertEquals(1, missed.qazaCountFor(PrayerType.IKINDI))
        assertEquals(1, missed.totalQazaRemaining)

        val undone = VakitReducer.setPrayerStatus(
            state = missed,
            dateIso = "2026-12-22",
            prayer = PrayerType.IKINDI,
            newStatus = PrayerStatus.PENDING,
        )
        assertEquals(PrayerStatus.PENDING, undone.statusFor("2026-12-22", PrayerType.IKINDI))
        assertEquals(0, undone.qazaCountFor(PrayerType.IKINDI))
        assertEquals(0, undone.totalQazaRemaining)
    }

    @Test
    fun toggleMissedToPrayedSyncsQazaPool() {
        val missed = VakitReducer.setPrayerStatus(
            state = VakitState(),
            dateIso = "2026-12-22",
            prayer = PrayerType.VITIR,
            newStatus = PrayerStatus.MISSED,
        )
        assertEquals(1, missed.qazaCountFor(PrayerType.VITIR))

        val corrected = VakitReducer.setPrayerStatus(
            state = missed,
            dateIso = "2026-12-22",
            prayer = PrayerType.VITIR,
            newStatus = PrayerStatus.PRAYED,
        )
        assertEquals(PrayerStatus.PRAYED, corrected.statusFor("2026-12-22", PrayerType.VITIR))
        assertEquals(0, corrected.qazaCountFor(PrayerType.VITIR))
    }

    @Test
    fun completeFullDayAndUndoPreservesCounts() {
        val start = VakitState(
            qazaPool = mapOf(
                PrayerType.SABAH to 3,
                PrayerType.OGLE to 0,
                PrayerType.IKINDI to 2,
                PrayerType.AKSAM to 1,
                PrayerType.YATSI to 4,
                PrayerType.VITIR to 4,
            ),
        )

        val (afterDay, decremented) = VakitReducer.completeFullDayQaza(start, "2026-12-22")
        assertEquals(5, decremented.values.sum())
        assertEquals(2, afterDay.qazaCountFor(PrayerType.SABAH))
        assertEquals(0, afterDay.qazaCountFor(PrayerType.OGLE))
        assertEquals(5, afterDay.completedQazaOn("2026-12-22"))
        assertEquals(5, afterDay.totalQazaCompletedAllTime)

        val restored = VakitReducer.undoQazaCompletion(afterDay, decremented, "2026-12-22")
        assertEquals(start.qazaPool, restored.qazaPool)
        assertEquals(0, restored.completedQazaOn("2026-12-22"))
        assertEquals(0, restored.totalQazaCompletedAllTime)
    }

    @Test
    fun calculatorComputesDurationDateRangeAndPercentage() {
        val days = QazaCalculator.daysFromDuration(years = 1, months = 2, days = 5)
        assertEquals(430, days)

        val preview = QazaCalculator.preview(
            totalDays = 100,
            estimatedPrayedPercent = 25,
            selectedPrayers = PrayerType.ordered.toSet(),
        )
        assertEquals(75, preview.effectiveMissedDays)
        assertEquals(450, preview.totalPrayersToAdd)

        val rangeDays = QazaCalculator.daysBetween(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 10),
        )
        assertEquals(10, rangeDays)
    }

    @Test
    fun applyCalculatedQazaSupportsAddAndReplaceModes() {
        val base = VakitState(
            qazaPool = PrayerType.ordered.associateWith { 10 },
        )
        val additions = PrayerType.ordered.associateWith { 30 }

        val added = VakitReducer.applyCalculatedQaza(base, additions, QazaApplyMode.ADD_TO_POOL)
        assertTrue(PrayerType.ordered.all { added.qazaCountFor(it) == 40 })

        val replaced = VakitReducer.applyCalculatedQaza(base, additions, QazaApplyMode.REPLACE_POOL)
        assertTrue(PrayerType.ordered.all { replaced.qazaCountFor(it) == 30 })
    }
}
