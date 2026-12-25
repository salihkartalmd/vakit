package com.salihkartal.vakit.data

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
enum class PrayerType(
    val displayName: String,
    val shortName: String,
    val rakatLabel: String,
    val phaseLabel: String,
    val orderIndex: Int,
) {
    SABAH("Sabah", "Sabah", "2 rekât farz", "Fecir & Tan", 0),
    OGLE("Öğle", "Öğle", "4 rekât farz", "Gün Ortası", 1),
    IKINDI("İkindi", "İkindi", "4 rekât farz", "İkindi Güneşi", 2),
    AKSAM("Akşam", "Akşam", "3 rekât farz", "Gün Batımı", 3),
    YATSI("Yatsı", "Yatsı", "4 rekât farz", "Gece", 4),
    VITIR("Vitir", "Vitir", "3 rekât vacip", "Gece Huzuru", 5);

    companion object {
        val ordered: List<PrayerType> = entries.sortedBy { it.orderIndex }
    }
}

@Serializable
enum class PrayerStatus {
    PENDING,
    PRAYED,
    MISSED,
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu"),
}

@Serializable
data class VakitState(
    val schemaVersion: Int = 1,
    val dailyLogs: Map<String, Map<PrayerType, PrayerStatus>> = emptyMap(),
    val qazaPool: Map<PrayerType, Int> = defaultQazaPool(),
    val qazaCompletedTodayDate: String = "",
    val qazaCompletedTodayCount: Int = 0,
    val totalQazaCompletedAllTime: Int = 0,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 30,
    val skipReminderIfDone: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hapticsEnabled: Boolean = true,
) {
    fun statusFor(dateIso: String, prayer: PrayerType): PrayerStatus {
        return dailyLogs[dateIso]?.get(prayer) ?: PrayerStatus.PENDING
    }

    fun pendingPrayersFor(dateIso: String): List<PrayerType> {
        return PrayerType.ordered.filter { statusFor(dateIso, it) == PrayerStatus.PENDING }
    }

    fun prayedCountFor(dateIso: String): Int {
        return PrayerType.ordered.count { statusFor(dateIso, it) == PrayerStatus.PRAYED }
    }

    fun missedCountFor(dateIso: String): Int {
        return PrayerType.ordered.count { statusFor(dateIso, it) == PrayerStatus.MISSED }
    }

    fun qazaCountFor(prayer: PrayerType): Int {
        return (qazaPool[prayer] ?: 0).coerceAtLeast(0)
    }

    val totalQazaRemaining: Int
        get() = PrayerType.ordered.sumOf { qazaCountFor(it) }

    val fullQazaDaysRemaining: Int
        get() = PrayerType.ordered.minOf { qazaCountFor(it) }

    fun completedQazaOn(dateIso: String): Int {
        return if (qazaCompletedTodayDate == dateIso) qazaCompletedTodayCount else 0
    }

    companion object {
        fun defaultQazaPool(): Map<PrayerType, Int> =
            PrayerType.ordered.associateWith { 0 }
    }
}

enum class QazaApplyMode {
    ADD_TO_POOL,
    REPLACE_POOL,
}

data class QazaCalculationPreview(
    val totalDays: Int,
    val effectiveMissedDays: Int,
    val selectedPrayers: Set<PrayerType>,
) {
    val totalPrayersToAdd: Int
        get() = effectiveMissedDays * selectedPrayers.size
}

object QazaCalculator {
    fun daysFromDuration(years: Int, months: Int, days: Int): Int {
        val safeYears = years.coerceAtLeast(0).toLong()
        val safeMonths = months.coerceAtLeast(0).toLong()
        val safeDays = days.coerceAtLeast(0).toLong()
        val total = (safeYears * 365L) + (safeMonths * 30L) + safeDays
        return total.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    fun daysBetween(startDate: LocalDate, endDate: LocalDate): Int {
        if (endDate.isBefore(startDate)) return 0
        val diff = ChronoUnit.DAYS.between(startDate, endDate)
        return diff.coerceIn(0L, Int.MAX_VALUE.toLong() - 1L).toInt() + 1
    }

    fun preview(
        totalDays: Int,
        estimatedPrayedPercent: Int,
        selectedPrayers: Set<PrayerType>,
    ): QazaCalculationPreview {
        val clampedDays = totalDays.coerceAtLeast(0)
        val clampedPercent = estimatedPrayedPercent.coerceIn(0, 100)
        val missedRatio = (100 - clampedPercent) / 100.0
        val effectiveDays = (clampedDays * missedRatio).roundToInt().coerceAtLeast(0)
        return QazaCalculationPreview(
            totalDays = clampedDays,
            effectiveMissedDays = effectiveDays,
            selectedPrayers = selectedPrayers,
        )
    }
}

/**
 * Pure, atomic state transitions that keep daily logs and the qaza pool strictly synchronized.
 */
object VakitReducer {

    fun setPrayerStatus(
        state: VakitState,
        dateIso: String,
        prayer: PrayerType,
        newStatus: PrayerStatus,
    ): VakitState {
        val previousStatus = state.statusFor(dateIso, prayer)
        if (previousStatus == newStatus) return state

        val updatedDay = state.dailyLogs[dateIso].orEmpty().toMutableMap()
        if (newStatus == PrayerStatus.PENDING) {
            updatedDay.remove(prayer)
        } else {
            updatedDay[prayer] = newStatus
        }

        val updatedLogs = state.dailyLogs.toMutableMap()
        if (updatedDay.isEmpty()) {
            updatedLogs.remove(dateIso)
        } else {
            updatedLogs[dateIso] = updatedDay
        }

        val qazaDelta = when {
            previousStatus != PrayerStatus.MISSED && newStatus == PrayerStatus.MISSED -> 1
            previousStatus == PrayerStatus.MISSED && newStatus != PrayerStatus.MISSED -> -1
            else -> 0
        }

        val updatedPool = if (qazaDelta != 0) {
            state.qazaPool.toMutableMap().apply {
                val current = (this[prayer] ?: 0).coerceAtLeast(0)
                this[prayer] = max(0, current + qazaDelta)
            }
        } else {
            state.qazaPool
        }

        return state.copy(
            dailyLogs = updatedLogs,
            qazaPool = updatedPool,
        )
    }

    fun completeQaza(
        state: VakitState,
        prayer: PrayerType,
        amount: Int = 1,
        todayIso: String,
    ): VakitState {
        val current = state.qazaCountFor(prayer)
        val actualDecrement = amount.coerceIn(0, current)
        if (actualDecrement == 0) return state

        val updatedPool = state.qazaPool.toMutableMap().apply {
            this[prayer] = current - actualDecrement
        }

        val todayCount = if (state.qazaCompletedTodayDate == todayIso) {
            state.qazaCompletedTodayCount + actualDecrement
        } else {
            actualDecrement
        }

        return state.copy(
            qazaPool = updatedPool,
            qazaCompletedTodayDate = todayIso,
            qazaCompletedTodayCount = todayCount,
            totalQazaCompletedAllTime = state.totalQazaCompletedAllTime + actualDecrement,
        )
    }

    fun completeFullDayQaza(
        state: VakitState,
        todayIso: String,
    ): Pair<VakitState, Map<PrayerType, Int>> {
        val decremented = mutableMapOf<PrayerType, Int>()
        val updatedPool = state.qazaPool.toMutableMap()
        var totalRemoved = 0

        for (prayer in PrayerType.ordered) {
            val current = (updatedPool[prayer] ?: 0).coerceAtLeast(0)
            if (current > 0) {
                updatedPool[prayer] = current - 1
                decremented[prayer] = 1
                totalRemoved += 1
            }
        }

        if (totalRemoved == 0) return state to emptyMap()

        val todayCount = if (state.qazaCompletedTodayDate == todayIso) {
            state.qazaCompletedTodayCount + totalRemoved
        } else {
            totalRemoved
        }

        val nextState = state.copy(
            qazaPool = updatedPool,
            qazaCompletedTodayDate = todayIso,
            qazaCompletedTodayCount = todayCount,
            totalQazaCompletedAllTime = state.totalQazaCompletedAllTime + totalRemoved,
        )
        return nextState to decremented
    }

    fun undoQazaCompletion(
        state: VakitState,
        restoredCounts: Map<PrayerType, Int>,
        todayIso: String,
    ): VakitState {
        val totalRestored = restoredCounts.values.sum().coerceAtLeast(0)
        if (totalRestored == 0) return state

        val updatedPool = state.qazaPool.toMutableMap()
        for ((prayer, count) in restoredCounts) {
            if (count > 0) {
                updatedPool[prayer] = (updatedPool[prayer] ?: 0).coerceAtLeast(0) + count
            }
        }

        val updatedTodayCount = if (state.qazaCompletedTodayDate == todayIso) {
            max(0, state.qazaCompletedTodayCount - totalRestored)
        } else {
            state.qazaCompletedTodayCount
        }

        return state.copy(
            qazaPool = updatedPool,
            qazaCompletedTodayCount = updatedTodayCount,
            totalQazaCompletedAllTime = max(0, state.totalQazaCompletedAllTime - totalRestored),
        )
    }

    fun setQazaCount(
        state: VakitState,
        prayer: PrayerType,
        exactCount: Int,
    ): VakitState {
        val updatedPool = state.qazaPool.toMutableMap().apply {
            this[prayer] = exactCount.coerceAtLeast(0)
        }
        return state.copy(qazaPool = updatedPool)
    }

    fun applyCalculatedQaza(
        state: VakitState,
        additions: Map<PrayerType, Int>,
        mode: QazaApplyMode,
    ): VakitState {
        val updatedPool = when (mode) {
            QazaApplyMode.ADD_TO_POOL -> {
                state.qazaPool.toMutableMap().apply {
                    for (prayer in PrayerType.ordered) {
                        val delta = (additions[prayer] ?: 0).coerceAtLeast(0)
                        this[prayer] = (this[prayer] ?: 0).coerceAtLeast(0) + delta
                    }
                }
            }
            QazaApplyMode.REPLACE_POOL -> {
                PrayerType.ordered.associateWith { prayer ->
                    (additions[prayer] ?: 0).coerceAtLeast(0)
                }
            }
        }
        return state.copy(qazaPool = updatedPool)
    }

    fun resetDay(state: VakitState, dateIso: String): VakitState {
        var current = state
        for (prayer in PrayerType.ordered) {
            current = setPrayerStatus(current, dateIso, prayer, PrayerStatus.PENDING)
        }
        return current
    }
}
