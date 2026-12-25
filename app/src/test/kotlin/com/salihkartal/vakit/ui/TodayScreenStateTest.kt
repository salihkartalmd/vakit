package com.salihkartal.vakit.ui

import com.salihkartal.vakit.data.PrayerStatus
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.VakitReducer
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.today.TodayContentMode
import com.salihkartal.vakit.ui.today.TodayContentState
import com.salihkartal.vakit.ui.today.toTodayContentState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TodayScreenStateTest {

    private val today = LocalDate.of(2026, 12, 24)
    private val yesterday = today.minusDays(1)
    private val twoDaysAgo = today.minusDays(2)

    private fun completeAllPrayers(
        initial: VakitState,
        date: LocalDate,
        statusFor: (PrayerType) -> PrayerStatus = { PrayerStatus.PRAYED },
    ): VakitState {
        var state = initial
        for (prayer in PrayerType.ordered) {
            state = VakitReducer.setPrayerStatus(state, date.toString(), prayer, statusFor(prayer))
        }
        return state
    }

    @Test
    fun unloadedCompletedDayStaysInLoadingModeWithoutEnteringEmptyDeck() {
        val completedToday = completeAllPrayers(VakitState(), today)
        val loadingUiState = buildVakitUiState(
            state = completedToday,
            selectedDate = today,
            today = today,
            undoStack = emptyList(),
            isLoaded = false,
        )

        assertEquals(TodayContentState.Loading, loadingUiState.toTodayContentState())
        assertEquals(TodayContentMode.LOADING, loadingUiState.toTodayContentState().mode)

        val loadedUiState = buildVakitUiState(
            state = completedToday,
            selectedDate = today,
            today = today,
            undoStack = emptyList(),
            isLoaded = true,
        )
        val content = loadedUiState.toTodayContentState()
        assertTrue(content is TodayContentState.Completed)
        val completed = content as TodayContentState.Completed
        assertEquals(today.toString(), completed.dateIso)
        assertEquals(6, completed.prayedCount)
        assertEquals(0, completed.missedCount)
        assertTrue(loadedUiState.pendingPrayers.isEmpty())
    }

    @Test
    fun swipingAllSixCardsTransitionsCleanlyFromNonEmptyDeckToCompleted() {
        var state = VakitState()
        val dateIso = today.toString()

        PrayerType.ordered.forEachIndexed { index, prayer ->
            val beforeUi = buildVakitUiState(
                state = state,
                selectedDate = today,
                today = today,
                undoStack = emptyList(),
                isLoaded = true,
            )
            val beforeContent = beforeUi.toTodayContentState()
            assertTrue(beforeContent is TodayContentState.Deck)
            val deck = beforeContent as TodayContentState.Deck
            assertEquals(6 - index, deck.pendingPrayers.size)
            assertEquals(prayer, deck.pendingPrayers.first())

            val status = if (index % 2 == 0) PrayerStatus.PRAYED else PrayerStatus.MISSED
            state = VakitReducer.setPrayerStatus(state, dateIso, prayer, status)
        }

        val finalUi = buildVakitUiState(
            state = state,
            selectedDate = today,
            today = today,
            undoStack = emptyList(),
            isLoaded = true,
        )
        assertTrue(finalUi.isDayCompleted)
        assertTrue(finalUi.pendingPrayers.isEmpty())

        val finalContent = finalUi.toTodayContentState()
        assertTrue(finalContent is TodayContentState.Completed)
        val completed = finalContent as TodayContentState.Completed
        assertEquals(3, completed.prayedCount)
        assertEquals(3, completed.missedCount)
        assertEquals(3, completed.totalQazaRemaining)
        assertEquals(PrayerType.ordered.size, completed.statuses.size)
        assertTrue(completed.canUndoSwipe)
    }

    @Test
    fun navigatingToPreviousDayWithZeroRemainingCardsProducesValidCompletedSnapshot() {
        val state = completeAllPrayers(
            initial = VakitState(),
            date = yesterday,
            statusFor = { if (it == PrayerType.SABAH) PrayerStatus.MISSED else PrayerStatus.PRAYED },
        )

        // Start on today (6 cards pending -> Deck)
        val todayUi = buildVakitUiState(state, today, today, emptyList(), isLoaded = true)
        val todayContent = todayUi.toTodayContentState()
        assertTrue(todayContent is TodayContentState.Deck)
        assertEquals(6, (todayContent as TodayContentState.Deck).pendingPrayers.size)

        // Switch to yesterday (0 cards pending -> Completed)
        val yesterdayUi = buildVakitUiState(state, yesterday, today, emptyList(), isLoaded = true)
        assertTrue(yesterdayUi.isDayCompleted)
        assertTrue(yesterdayUi.pendingPrayers.isEmpty())
        assertTrue(yesterdayUi.canNavigateForward)
        assertFalse(yesterdayUi.isViewingToday)

        val yesterdayContent = yesterdayUi.toTodayContentState()
        assertTrue(yesterdayContent is TodayContentState.Completed)
        val completed = yesterdayContent as TodayContentState.Completed
        assertEquals(yesterday.toString(), completed.dateIso)
        assertEquals(5, completed.prayedCount)
        assertEquals(1, completed.missedCount)
        assertEquals(PrayerStatus.MISSED, completed.statuses[PrayerType.SABAH])
        assertEquals(PrayerStatus.PRAYED, completed.statuses[PrayerType.VITIR])
    }

    @Test
    fun switchingBackAndForthAcrossCompletedPartialAndEmptyDaysNeverProducesEmptyDeck() {
        var state = VakitState()
        // twoDaysAgo: completed (all prayed)
        state = completeAllPrayers(state, twoDaysAgo) { PrayerStatus.PRAYED }
        // yesterday: partial (2 done, 4 pending)
        state = VakitReducer.setPrayerStatus(state, yesterday.toString(), PrayerType.SABAH, PrayerStatus.PRAYED)
        state = VakitReducer.setPrayerStatus(state, yesterday.toString(), PrayerType.OGLE, PrayerStatus.MISSED)
        // today: completed (all missed)
        state = completeAllPrayers(state, today) { PrayerStatus.MISSED }

        val dateSequence = listOf(today, yesterday, twoDaysAgo, yesterday, today, twoDaysAgo, today.minusDays(3))
        for (date in dateSequence) {
            val ui = buildVakitUiState(state, date, today, emptyList(), isLoaded = true)
            when (val content = ui.toTodayContentState()) {
                is TodayContentState.Deck -> {
                    assertTrue("Deck must never have empty pendingPrayers", content.pendingPrayers.isNotEmpty())
                    assertEquals(date.toString(), content.dateIso)
                }
                is TodayContentState.Completed -> {
                    assertTrue(ui.pendingPrayers.isEmpty())
                    assertEquals(date.toString(), content.dateIso)
                    assertEquals(6, content.prayedCount + content.missedCount)
                }
                TodayContentState.Loading -> throw AssertionError("Expected loaded state")
            }
        }
    }

    @Test
    fun undoAndDayEndEditsOnCompletedDayTransitionBackToDeckAndSyncQaza() {
        var state = completeAllPrayers(VakitState(), yesterday) { PrayerStatus.PRAYED }
        val dateIso = yesterday.toString()

        // Edit VITIR from PRAYED -> MISSED while staying completed
        state = VakitReducer.setPrayerStatus(state, dateIso, PrayerType.VITIR, PrayerStatus.MISSED)
        val afterEditMissed = buildVakitUiState(state, yesterday, today, emptyList(), isLoaded = true)
            .toTodayContentState() as TodayContentState.Completed
        assertEquals(5, afterEditMissed.prayedCount)
        assertEquals(1, afterEditMissed.missedCount)
        assertEquals(1, afterEditMissed.totalQazaRemaining)

        // Undo / move VITIR back to PENDING -> transitions Completed -> Deck with 1 card
        state = VakitReducer.setPrayerStatus(state, dateIso, PrayerType.VITIR, PrayerStatus.PENDING)
        val afterUndo = buildVakitUiState(state, yesterday, today, emptyList(), isLoaded = true)
        assertFalse(afterUndo.isDayCompleted)
        assertEquals(0, afterUndo.state.totalQazaRemaining)
        val deck = afterUndo.toTodayContentState() as TodayContentState.Deck
        assertEquals(listOf(PrayerType.VITIR), deck.pendingPrayers)
    }

    @Test
    fun futureSelectedDateClampsToTodayBeforeComputingUndoAvailability() {
        val futureDate = today.plusDays(2)
        val state = VakitReducer.setPrayerStatus(
            VakitState(),
            today.toString(),
            PrayerType.SABAH,
            PrayerStatus.PRAYED,
        )
        val ui = buildVakitUiState(
            state = state,
            selectedDate = futureDate,
            today = today,
            undoStack = emptyList(),
            isLoaded = true,
        )

        assertEquals(today, ui.selectedDate)
        assertTrue(ui.isViewingToday)
        assertFalse(ui.canNavigateForward)
        assertTrue(ui.canUndoSwipe)
    }

    @Test
    fun undoAvailabilityIsScopedToSelectedDate() {
        val state = VakitReducer.setPrayerStatus(
            VakitState(),
            today.toString(),
            PrayerType.SABAH,
            PrayerStatus.PRAYED,
        )
        val undoStack = listOf(
            UndoRecord.SwipeUndo(today.toString(), PrayerType.SABAH, PrayerStatus.PENDING),
        )

        val todayUi = buildVakitUiState(state, today, today, undoStack, isLoaded = true)
        val untouchedYesterdayUi = buildVakitUiState(state, yesterday, today, undoStack, isLoaded = true)

        assertTrue(todayUi.canUndoSwipe)
        assertFalse(untouchedYesterdayUi.canUndoSwipe)
    }
}
