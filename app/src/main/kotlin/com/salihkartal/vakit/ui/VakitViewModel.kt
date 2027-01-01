package com.salihkartal.vakit.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.salihkartal.vakit.data.PrayerStatus
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.QazaApplyMode
import com.salihkartal.vakit.data.ThemeMode
import com.salihkartal.vakit.data.VakitReducer
import com.salihkartal.vakit.data.VakitRepository
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.notification.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class VakitTab(val label: String) {
    TODAY("Bugün"),
    SUMMARY("Özet"),
    QAZA("Kaza"),
    SETTINGS("Ayarlar"),
}

sealed interface UndoRecord {
    data class SwipeUndo(
        val dateIso: String,
        val prayer: PrayerType,
        val previousStatus: PrayerStatus,
    ) : UndoRecord

    data class QazaCompletionUndo(
        val dateIso: String,
        val decremented: Map<PrayerType, Int>,
    ) : UndoRecord
}

@Immutable
data class VakitUiState(
    val state: VakitState = VakitState(),
    val selectedDate: LocalDate = LocalDate.now(),
    val todayDate: LocalDate = LocalDate.now(),
    val canUndoSwipe: Boolean = false,
    val canUndoQaza: Boolean = false,
    val isLoaded: Boolean = false,
) {
    val selectedDateIso: String get() = selectedDate.toString()
    val todayDateIso: String get() = todayDate.toString()
    val isViewingToday: Boolean get() = selectedDate == todayDate

    val pendingPrayers: List<PrayerType>
        get() = state.pendingPrayersFor(selectedDateIso)

    val prayedCount: Int
        get() = state.prayedCountFor(selectedDateIso)

    val missedCount: Int
        get() = state.missedCountFor(selectedDateIso)

    val isDayCompleted: Boolean
        get() = pendingPrayers.isEmpty()

    val canNavigateForward: Boolean
        get() = selectedDate.isBefore(todayDate)
}

internal fun buildVakitUiState(
    state: VakitState,
    selectedDate: LocalDate,
    today: LocalDate,
    undoStack: List<UndoRecord>,
    isLoaded: Boolean,
): VakitUiState {
    val effectiveSelectedDate = if (selectedDate.isAfter(today)) today else selectedDate
    val selectedIso = effectiveSelectedDate.toString()
    val hasSwipeUndoForDay = undoStack.any {
        it is UndoRecord.SwipeUndo && it.dateIso == selectedIso
    } || state.pendingPrayersFor(selectedIso).size < PrayerType.ordered.size
    val hasQazaUndo = undoStack.any { it is UndoRecord.QazaCompletionUndo }

    return VakitUiState(
        state = state,
        selectedDate = effectiveSelectedDate,
        todayDate = today,
        canUndoSwipe = hasSwipeUndoForDay,
        canUndoQaza = hasQazaUndo,
        isLoaded = isLoaded,
    )
}

class VakitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VakitRepository(application)
    private val selectedDateFlow = MutableStateFlow(LocalDate.now())
    private val undoStackFlow = MutableStateFlow<List<UndoRecord>>(emptyList())
    private val isLoadedFlow = MutableStateFlow(false)

    val uiState: StateFlow<VakitUiState> = combine(
        repository.stateFlow,
        selectedDateFlow,
        undoStackFlow,
        isLoadedFlow,
    ) { state, selectedDate, undoStack, loaded ->
        buildVakitUiState(
            state = state,
            selectedDate = selectedDate,
            today = LocalDate.now(),
            undoStack = undoStack,
            isLoaded = loaded,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VakitUiState(),
    )

    init {
        viewModelScope.launch {
            val initial = runCatching { repository.getSnapshot() }.getOrDefault(VakitState())
            isLoadedFlow.value = true
            if (initial.reminderEnabled) {
                runCatching {
                    ReminderScheduler.scheduleDailyReminder(
                        context = getApplication(),
                        hour = initial.reminderHour,
                        minute = initial.reminderMinute,
                    )
                }
            }
        }
    }

    fun selectPreviousDay() {
        selectedDateFlow.update { current ->
            val prev = current.minusDays(1)
            if (prev.isBefore(MIN_SELECTABLE_DATE)) MIN_SELECTABLE_DATE else prev
        }
    }

    fun selectNextDay() {
        val today = LocalDate.now()
        selectedDateFlow.update { current ->
            val next = current.plusDays(1)
            if (next.isAfter(today)) today else next
        }
    }

    fun selectToday() {
        selectedDateFlow.value = LocalDate.now()
    }

    fun selectDate(date: LocalDate) {
        val today = LocalDate.now()
        selectedDateFlow.value = when {
            date.isAfter(today) -> today
            date.isBefore(MIN_SELECTABLE_DATE) -> MIN_SELECTABLE_DATE
            else -> date
        }
    }

    fun swipePrayer(prayer: PrayerType, prayed: Boolean) {
        swipePrayerForDate(selectedDateFlow.value.toString(), prayer, prayed)
    }

    fun swipePrayerForDate(dateIso: String, prayer: PrayerType, prayed: Boolean) {
        val targetStatus = if (prayed) PrayerStatus.PRAYED else PrayerStatus.MISSED

        viewModelScope.launch {
            var before = targetStatus
            var changed = false
            repository.updateState { current ->
                before = current.statusFor(dateIso, prayer)
                if (before == targetStatus) {
                    changed = false
                    current
                } else {
                    changed = true
                    VakitReducer.setPrayerStatus(current, dateIso, prayer, targetStatus)
                }
            }
            if (!changed) return@launch
            pushUndo(UndoRecord.SwipeUndo(dateIso, prayer, before))
        }
    }

    fun updateDayPrayerStatus(prayer: PrayerType, newStatus: PrayerStatus) {
        updateDayPrayerStatusForDate(selectedDateFlow.value.toString(), prayer, newStatus)
    }

    fun updateDayPrayerStatusForDate(dateIso: String, prayer: PrayerType, newStatus: PrayerStatus) {
        viewModelScope.launch {
            var before = newStatus
            var changed = false
            repository.updateState { current ->
                before = current.statusFor(dateIso, prayer)
                if (before == newStatus) {
                    changed = false
                    current
                } else {
                    changed = true
                    VakitReducer.setPrayerStatus(current, dateIso, prayer, newStatus)
                }
            }
            if (!changed) return@launch
            pushUndo(UndoRecord.SwipeUndo(dateIso, prayer, before))
        }
    }

    fun undoLastSwipeOnCurrentDay() {
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            var popped: UndoRecord.SwipeUndo? = null
            undoStackFlow.update { stack ->
                popped = null
                val matchingIndex = stack.indexOfLast {
                    it is UndoRecord.SwipeUndo && it.dateIso == dateIso
                }
                if (matchingIndex >= 0) {
                    popped = stack[matchingIndex] as UndoRecord.SwipeUndo
                    stack.toMutableList().apply { removeAt(matchingIndex) }
                } else {
                    stack
                }
            }
            val record = popped
            if (record != null) {
                repository.updateState { current ->
                    VakitReducer.setPrayerStatus(
                        current,
                        record.dateIso,
                        record.prayer,
                        record.previousStatus,
                    )
                }
            } else {
                repository.updateState { state ->
                    val lastCompleted = PrayerType.ordered.lastOrNull {
                        state.statusFor(dateIso, it) != PrayerStatus.PENDING
                    }
                    if (lastCompleted != null) {
                        VakitReducer.setPrayerStatus(state, dateIso, lastCompleted, PrayerStatus.PENDING)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun undoLastQazaCompletion() {
        viewModelScope.launch {
            var popped: UndoRecord.QazaCompletionUndo? = null
            undoStackFlow.update { stack ->
                popped = null
                val matchingIndex = stack.indexOfLast { it is UndoRecord.QazaCompletionUndo }
                if (matchingIndex >= 0) {
                    popped = stack[matchingIndex] as UndoRecord.QazaCompletionUndo
                    stack.toMutableList().apply { removeAt(matchingIndex) }
                } else {
                    stack
                }
            }
            val record = popped ?: return@launch
            repository.updateState { current ->
                VakitReducer.undoQazaCompletion(
                    current,
                    record.decremented,
                    record.dateIso,
                )
            }
        }
    }

    fun undoLastAction() {
        viewModelScope.launch {
            var popped: UndoRecord? = null
            undoStackFlow.update { stack ->
                popped = stack.lastOrNull()
                if (stack.isEmpty()) stack else stack.dropLast(1)
            }
            val record = popped ?: return@launch

            when (record) {
                is UndoRecord.SwipeUndo -> {
                    repository.updateState { current ->
                        VakitReducer.setPrayerStatus(
                            current,
                            record.dateIso,
                            record.prayer,
                            record.previousStatus,
                        )
                    }
                }

                is UndoRecord.QazaCompletionUndo -> {
                    repository.updateState { current ->
                        VakitReducer.undoQazaCompletion(
                            current,
                            record.decremented,
                            record.dateIso,
                        )
                    }
                }
            }
        }
    }

    fun completeSingleQaza(prayer: PrayerType, amount: Int = 1) {
        val todayIso = LocalDate.now().toString()
        viewModelScope.launch {
            var actual = 0
            repository.updateState { current ->
                val before = current.qazaCountFor(prayer)
                actual = amount.coerceIn(0, before)
                if (actual == 0) {
                    current
                } else {
                    VakitReducer.completeQaza(current, prayer, actual, todayIso)
                }
            }
            if (actual == 0) return@launch
            pushUndo(UndoRecord.QazaCompletionUndo(todayIso, mapOf(prayer to actual)))
        }
    }

    fun completeFullDayQaza() {
        val todayIso = LocalDate.now().toString()
        viewModelScope.launch {
            var decremented: Map<PrayerType, Int> = emptyMap()
            repository.updateState { current ->
                val (next, removed) = VakitReducer.completeFullDayQaza(current, todayIso)
                decremented = removed
                next
            }
            val total = decremented.values.sum()
            if (total > 0) {
                pushUndo(UndoRecord.QazaCompletionUndo(todayIso, decremented))
            }
        }
    }

    fun setExactQazaCount(prayer: PrayerType, exactCount: Int) {
        viewModelScope.launch {
            repository.updateState { current ->
                VakitReducer.setQazaCount(current, prayer, exactCount)
            }
        }
    }

    fun applyCalculatedQaza(additions: Map<PrayerType, Int>, mode: QazaApplyMode) {
        viewModelScope.launch {
            repository.updateState { current ->
                VakitReducer.applyCalculatedQaza(current, additions, mode)
            }
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val updated = repository.updateState { it.copy(reminderEnabled = enabled) }
            runCatching {
                if (enabled) {
                    ReminderScheduler.scheduleDailyReminder(
                        context = getApplication(),
                        hour = updated.reminderHour,
                        minute = updated.reminderMinute,
                    )
                } else {
                    ReminderScheduler.cancelDailyReminder(getApplication())
                }
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            val updated = repository.updateState {
                it.copy(
                    reminderHour = hour.coerceIn(0, 23),
                    reminderMinute = minute.coerceIn(0, 59),
                    reminderEnabled = true,
                )
            }
            runCatching {
                ReminderScheduler.scheduleDailyReminder(
                    context = getApplication(),
                    hour = updated.reminderHour,
                    minute = updated.reminderMinute,
                )
            }
        }
    }

    fun setSkipReminderIfDone(skip: Boolean) {
        viewModelScope.launch {
            repository.updateState { it.copy(skipReminderIfDone = skip) }
        }
    }

    fun sendTestNotification(): Boolean {
        val state = uiState.value.state
        val pending = state.pendingPrayersFor(LocalDate.now().toString()).size
        return ReminderScheduler.showReminderNotification(
            context = getApplication(),
            pendingCount = pending,
            isTest = true,
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateState { it.copy(themeMode = mode) }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateState { it.copy(hapticsEnabled = enabled) }
        }
    }

    fun resetSelectedDay() {
        val dateIso = selectedDateFlow.value.toString()
        viewModelScope.launch {
            repository.updateState { current ->
                VakitReducer.resetDay(current, dateIso)
            }
            undoStackFlow.update { stack ->
                stack.filterNot { it is UndoRecord.SwipeUndo && it.dateIso == dateIso }
            }
        }
    }

    private fun pushUndo(record: UndoRecord) {
        undoStackFlow.update { (it + record).takeLast(30) }
    }

    companion object {
        internal val MIN_SELECTABLE_DATE: LocalDate = LocalDate.of(1900, 1, 1)
    }
}
