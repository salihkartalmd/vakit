package com.salihkartal.vakit.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VakitStateCodecAndEdgeCasesTest {

    @Test
    fun decodeRecoversSafelyFromNullBlankAndCorruptJson() {
        assertEquals(VakitState(), VakitStateCodec.decode(null))
        assertEquals(VakitState(), VakitStateCodec.decode(""))
        assertEquals(VakitState(), VakitStateCodec.decode("   "))
        assertEquals(VakitState(), VakitStateCodec.decode("{not-valid-json"))
        assertEquals(VakitState(), VakitStateCodec.decode("{\"dailyLogs\": \"wrong_type\"}"))
    }

    @Test
    fun decodeIgnoresUnknownKeysAndNormalizesOutOfBoundsFields() {
        val raw = """
            {
              "schemaVersion": 1,
              "unknownFutureField": "ignored",
              "qazaPool": {
                "SABAH": -5,
                "OGLE": 12
              },
              "qazaCompletedTodayCount": -3,
              "totalQazaCompletedAllTime": -10,
              "reminderHour": 42,
              "reminderMinute": -7
            }
        """.trimIndent()

        val decoded = VakitStateCodec.decode(raw)
        assertEquals(0, decoded.qazaCountFor(PrayerType.SABAH))
        assertEquals(12, decoded.qazaCountFor(PrayerType.OGLE))
        assertEquals(0, decoded.qazaCountFor(PrayerType.YATSI))
        assertEquals(PrayerType.ordered.size, decoded.qazaPool.size)
        assertEquals(0, decoded.qazaCompletedTodayCount)
        assertEquals(0, decoded.totalQazaCompletedAllTime)
        assertEquals(23, decoded.reminderHour)
        assertEquals(0, decoded.reminderMinute)
    }

    @Test
    fun encodeDecodeRoundTripPreservesMultiDayLogsAndQazaPool() {
        var state = VakitState(
            reminderEnabled = false,
            reminderHour = 22,
            reminderMinute = 15,
            themeMode = ThemeMode.DARK,
            hapticsEnabled = false,
        )
        state = VakitReducer.setPrayerStatus(state, "2026-12-23", PrayerType.SABAH, PrayerStatus.MISSED)
        state = VakitReducer.setPrayerStatus(state, "2026-12-23", PrayerType.OGLE, PrayerStatus.PRAYED)
        state = VakitReducer.setPrayerStatus(state, "2026-12-24", PrayerType.YATSI, PrayerStatus.MISSED)

        val encoded = VakitStateCodec.encode(state)
        val decoded = VakitStateCodec.decode(encoded)

        assertEquals(state, decoded)
        assertEquals(PrayerStatus.MISSED, decoded.statusFor("2026-12-23", PrayerType.SABAH))
        assertEquals(PrayerStatus.PRAYED, decoded.statusFor("2026-12-23", PrayerType.OGLE))
        assertEquals(1, decoded.qazaCountFor(PrayerType.SABAH))
        assertEquals(1, decoded.qazaCountFor(PrayerType.YATSI))
        assertEquals(ThemeMode.DARK, decoded.themeMode)
    }

    @Test
    fun resetDayClearsOnlyTargetDayAndRevertsItsQazaContributions() {
        var state = VakitState()
        for (prayer in PrayerType.ordered) {
            state = VakitReducer.setPrayerStatus(state, "2026-12-23", prayer, PrayerStatus.MISSED)
            state = VakitReducer.setPrayerStatus(state, "2026-12-24", prayer, PrayerStatus.MISSED)
        }
        assertEquals(10, state.totalQazaRemaining)
        assertTrue(state.pendingPrayersFor("2026-12-23").isEmpty())

        val afterReset = VakitReducer.resetDay(state, "2026-12-23")
        assertEquals(5, afterReset.pendingPrayersFor("2026-12-23").size)
        assertTrue(afterReset.pendingPrayersFor("2026-12-24").isEmpty())
        assertEquals(5, afterReset.totalQazaRemaining)
        assertTrue(PrayerType.ordered.all { afterReset.qazaCountFor(it) == 1 })
    }

    @Test
    fun settingSameMissedStatusTwiceDoesNotDoubleCountQaza() {
        val once = VakitReducer.setPrayerStatus(
            VakitState(),
            "2026-12-24",
            PrayerType.AKSAM,
            PrayerStatus.MISSED,
        )
        val twice = VakitReducer.setPrayerStatus(
            once,
            "2026-12-24",
            PrayerType.AKSAM,
            PrayerStatus.MISSED,
        )
        assertEquals(once, twice)
        assertEquals(1, twice.qazaCountFor(PrayerType.AKSAM))
    }

    @Test
    fun decodePreservesExactV100JsonPayloadWithZeroDataLoss() {
        val exactV100Payload = """
            {
              "schemaVersion": 1,
              "dailyLogs": {
                "2025-11-15": {
                  "SABAH": "PRAYED",
                  "OGLE": "PRAYED",
                  "IKINDI": "MISSED",
                  "AKSAM": "PRAYED",
                  "YATSI": "PRAYED",
                  "VITIR": "MISSED"
                },
                "2026-12-22": {
                  "SABAH": "PRAYED",
                  "OGLE": "MISSED",
                  "IKINDI": "PRAYED",
                  "AKSAM": "PRAYED",
                  "YATSI": "PRAYED",
                  "VITIR": "PRAYED"
                },
                "2026-12-23": {
                  "SABAH": "PRAYED",
                  "OGLE": "PRAYED"
                },
                "2026-12-24": {
                  "VITIR": "PRAYED"
                }
              },
              "qazaPool": {
                "SABAH": 42,
                "OGLE": 38,
                "IKINDI": 45,
                "AKSAM": 27,
                "YATSI": 51,
                "VITIR": 50
              },
              "qazaCompletedTodayDate": "2026-12-23",
              "qazaCompletedTodayCount": 4,
              "totalQazaCompletedAllTime": 128,
              "reminderEnabled": true,
              "reminderHour": 22,
              "reminderMinute": 45,
              "skipReminderIfDone": false,
              "themeMode": "DARK",
              "hapticsEnabled": false
            }
        """.trimIndent()

        val decoded = VakitStateCodec.decode(exactV100Payload)

        assertEquals(1, decoded.schemaVersion)
        // Legacy VITIR-only day ("2026-12-24") is pruned; the other 3 days stay intact
        assertEquals(3, decoded.dailyLogs.size)
        assertEquals(PrayerStatus.MISSED, decoded.statusFor("2025-11-15", PrayerType.IKINDI))
        assertEquals(PrayerStatus.PRAYED, decoded.statusFor("2025-11-15", PrayerType.YATSI))
        assertTrue(decoded.pendingPrayersFor("2025-11-15").isEmpty())
        assertEquals(4, decoded.prayedCountFor("2026-12-22"))
        assertEquals(1, decoded.missedCountFor("2026-12-22"))
        assertEquals(3, decoded.pendingPrayersFor("2026-12-23").size)

        assertEquals(42, decoded.qazaCountFor(PrayerType.SABAH))
        assertEquals(38, decoded.qazaCountFor(PrayerType.OGLE))
        assertEquals(45, decoded.qazaCountFor(PrayerType.IKINDI))
        assertEquals(27, decoded.qazaCountFor(PrayerType.AKSAM))
        assertEquals(51, decoded.qazaCountFor(PrayerType.YATSI))
        assertEquals(5, decoded.qazaPool.size)
        assertEquals(203, decoded.totalQazaRemaining)

        assertEquals("2026-12-23", decoded.qazaCompletedTodayDate)
        assertEquals(4, decoded.qazaCompletedTodayCount)
        assertEquals(128, decoded.totalQazaCompletedAllTime)
        assertEquals(true, decoded.reminderEnabled)
        assertEquals(22, decoded.reminderHour)
        assertEquals(45, decoded.reminderMinute)
        assertEquals(false, decoded.skipReminderIfDone)
        assertEquals(ThemeMode.DARK, decoded.themeMode)
        assertEquals(false, decoded.hapticsEnabled)

        // Round-trip re-encoding preserves identical state
        assertEquals(decoded, VakitStateCodec.decode(VakitStateCodec.encode(decoded)))
    }

    @Test
    fun qazaCalculatorHandlesReversedSameAndExtremeRangesWithoutOverflow() {
        val d1 = LocalDate.of(2026, 12, 24)
        val d2 = LocalDate.of(2026, 12, 20)
        assertEquals(0, QazaCalculator.daysBetween(d1, d2))
        assertEquals(1, QazaCalculator.daysBetween(d1, d1))
        assertEquals(0, QazaCalculator.daysFromDuration(-5, -2, -1))
        assertEquals(Int.MAX_VALUE, QazaCalculator.daysFromDuration(Int.MAX_VALUE, 10, 10))
    }
}
