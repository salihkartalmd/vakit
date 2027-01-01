package com.salihkartal.vakit.ui

import com.salihkartal.vakit.data.PrayerStatus
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.VakitReducer
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.today.SwipeDecision
import com.salihkartal.vakit.ui.today.SwipePhysicsConstants
import com.salihkartal.vakit.ui.today.TodayContentMode
import com.salihkartal.vakit.ui.today.TodayContentState
import com.salihkartal.vakit.ui.today.computeCardDragTransform
import com.salihkartal.vakit.ui.today.computeExitTrajectory
import com.salihkartal.vakit.ui.today.computeGrabAnchorY
import com.salihkartal.vakit.ui.today.computeStackCardPose
import com.salihkartal.vakit.ui.today.dampVerticalOffset
import com.salihkartal.vakit.ui.today.evaluateSparkleParticle
import com.salihkartal.vakit.ui.today.generateSparkleBurst
import com.salihkartal.vakit.ui.today.resolveSwipeCommit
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
        assertEquals(5, completed.prayedCount)
        assertEquals(0, completed.missedCount)
        assertTrue(loadedUiState.pendingPrayers.isEmpty())
    }

    @Test
    fun swipingAllFiveCardsTransitionsCleanlyFromNonEmptyDeckToCompleted() {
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
            assertEquals(5 - index, deck.pendingPrayers.size)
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
        assertEquals(2, completed.missedCount)
        assertEquals(2, completed.totalQazaRemaining)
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

        // Start on today (5 cards pending -> Deck)
        val todayUi = buildVakitUiState(state, today, today, emptyList(), isLoaded = true)
        val todayContent = todayUi.toTodayContentState()
        assertTrue(todayContent is TodayContentState.Deck)
        assertEquals(5, (todayContent as TodayContentState.Deck).pendingPrayers.size)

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
        assertEquals(4, completed.prayedCount)
        assertEquals(1, completed.missedCount)
        assertEquals(PrayerStatus.MISSED, completed.statuses[PrayerType.SABAH])
        assertEquals(PrayerStatus.PRAYED, completed.statuses[PrayerType.YATSI])
    }

    @Test
    fun switchingBackAndForthAcrossCompletedPartialAndEmptyDaysNeverProducesEmptyDeck() {
        var state = VakitState()
        // twoDaysAgo: completed (all prayed)
        state = completeAllPrayers(state, twoDaysAgo) { PrayerStatus.PRAYED }
        // yesterday: partial (2 done, 3 pending)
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
                    assertEquals(5, content.prayedCount + content.missedCount)
                }
                TodayContentState.Loading -> throw AssertionError("Expected loaded state")
            }
        }
    }

    @Test
    fun undoAndDayEndEditsOnCompletedDayTransitionBackToDeckAndSyncQaza() {
        var state = completeAllPrayers(VakitState(), yesterday) { PrayerStatus.PRAYED }
        val dateIso = yesterday.toString()

        // Edit YATSI from PRAYED -> MISSED while staying completed
        state = VakitReducer.setPrayerStatus(state, dateIso, PrayerType.YATSI, PrayerStatus.MISSED)
        val afterEditMissed = buildVakitUiState(state, yesterday, today, emptyList(), isLoaded = true)
            .toTodayContentState() as TodayContentState.Completed
        assertEquals(4, afterEditMissed.prayedCount)
        assertEquals(1, afterEditMissed.missedCount)
        assertEquals(1, afterEditMissed.totalQazaRemaining)

        // Undo / move YATSI back to PENDING -> transitions Completed -> Deck with 1 card
        state = VakitReducer.setPrayerStatus(state, dateIso, PrayerType.YATSI, PrayerStatus.PENDING)
        val afterUndo = buildVakitUiState(state, yesterday, today, emptyList(), isLoaded = true)
        assertFalse(afterUndo.isDayCompleted)
        assertEquals(0, afterUndo.state.totalQazaRemaining)
        val deck = afterUndo.toTodayContentState() as TodayContentState.Deck
        assertEquals(listOf(PrayerType.YATSI), deck.pendingPrayers)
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

    @Test
    fun resolveSwipeCommitHandlesDistanceThresholdsAndVelocityFlings() {
        val threshold = 100f

        // Full distance threshold commits even at zero velocity
        assertEquals(SwipeDecision.COMMIT_PRAYED, resolveSwipeCommit(105f, 0f, threshold))
        assertEquals(SwipeDecision.COMMIT_MISSED, resolveSwipeCommit(-105f, 0f, threshold))

        // Below threshold with slow velocity snaps back
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(55f, 200f, threshold))
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(-55f, -200f, threshold))

        // Brisk same-direction flick past minimum distance ratio commits cleanly
        assertEquals(SwipeDecision.COMMIT_PRAYED, resolveSwipeCommit(34f, 920f, threshold))
        assertEquals(SwipeDecision.COMMIT_MISSED, resolveSwipeCommit(-34f, -920f, threshold))

        // High velocity flick in the opposite direction of displacement must NOT commit
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(45f, -1300f, threshold))
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(-45f, 1300f, threshold))

        // Micro-jiggle below minimum fling distance must NOT commit even with high velocity
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(10f, 1500f, threshold))
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(-10f, -1500f, threshold))
    }

    @Test
    fun touchAnchorGrabReversesRotationPolarityBetweenTopAndBottomEdges() {
        assertEquals(-1f, computeGrabAnchorY(0f, 400f), 0.001f)
        assertEquals(0f, computeGrabAnchorY(200f, 400f), 0.001f)
        assertEquals(1f, computeGrabAnchorY(400f, 400f), 0.001f)

        // Dragging right: top grab tilts clockwise (+), bottom grab tilts subtly counter-clockwise (-)
        val topRight = computeCardDragTransform(
            offsetX = 120f,
            offsetY = 0f,
            grabAnchorY = -0.9f,
            cardWidthPx = 360f,
            swipeThresholdPx = 100f,
        )
        val centerRight = computeCardDragTransform(
            offsetX = 120f,
            offsetY = 0f,
            grabAnchorY = 0f,
            cardWidthPx = 360f,
            swipeThresholdPx = 100f,
        )
        val bottomRight = computeCardDragTransform(
            offsetX = 120f,
            offsetY = 0f,
            grabAnchorY = 0.9f,
            cardWidthPx = 360f,
            swipeThresholdPx = 100f,
        )

        assertTrue("Top grab dragging right must tilt clockwise", topRight.rotationZDeg > 0f)
        assertTrue("Center grab dragging right tilts gently clockwise", centerRight.rotationZDeg > 0f)
        assertTrue("Top grab tilts more strongly than center grab", topRight.rotationZDeg > centerRight.rotationZDeg)
        assertTrue("Bottom grab dragging right tilts opposite", bottomRight.rotationZDeg < 0f)
        assertTrue("3D rotationY responds to right drag", topRight.rotationYDeg > 0f)
        assertTrue("Sheen sweeps right on right drag", topRight.sheenPosition > 0f)
        assertEquals(1f, topRight.rightStrength, 0.001f)
        assertEquals(0f, topRight.leftStrength, 0.001f)

        // Dragging left: exact opposite polarity
        val topLeft = computeCardDragTransform(
            offsetX = -120f,
            offsetY = 0f,
            grabAnchorY = -0.9f,
            cardWidthPx = 360f,
            swipeThresholdPx = 100f,
        )
        val bottomLeft = computeCardDragTransform(
            offsetX = -120f,
            offsetY = 0f,
            grabAnchorY = 0.9f,
            cardWidthPx = 360f,
            swipeThresholdPx = 100f,
        )

        assertTrue("Top grab dragging left must tilt counter-clockwise", topLeft.rotationZDeg < 0f)
        assertTrue("Bottom grab dragging left tilts subtly clockwise", bottomLeft.rotationZDeg > 0f)
        assertTrue("3D rotationY responds negatively to left drag", topLeft.rotationYDeg < 0f)
    }

    @Test
    fun swipePhysicsSafelyHandlesNanInfinityAndZeroDimensions() {
        assertEquals(0f, computeGrabAnchorY(Float.NaN, 400f), 0.001f)
        assertEquals(0f, computeGrabAnchorY(150f, 0f), 0.001f)
        assertEquals(0f, computeGrabAnchorY(150f, -20f), 0.001f)

        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(Float.NaN, 1200f, 100f))
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(50f, Float.NaN, 100f))
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(200f, 0f, 0f))
        assertEquals(SwipeDecision.NONE, resolveSwipeCommit(200f, 0f, -50f))

        val transform = computeCardDragTransform(
            offsetX = Float.NaN,
            offsetY = Float.POSITIVE_INFINITY,
            grabAnchorY = Float.NEGATIVE_INFINITY,
            cardWidthPx = 0f,
            swipeThresholdPx = 0f,
        )
        assertTrue(transform.normalizedDragX.isFinite())
        assertTrue(transform.normalizedDragY.isFinite())
        assertTrue(transform.rotationZDeg.isFinite())
        assertTrue(transform.rotationYDeg.isFinite())
        assertTrue(transform.rotationXDeg.isFinite())
        assertTrue(transform.scale.isFinite())
        assertTrue(transform.sheenPosition.isFinite())
        assertEquals(0f, transform.dragProgress, 0.001f)
        assertEquals(1f, transform.scale, 0.001f)

        val dampedY = dampVerticalOffset(Float.NaN, Float.POSITIVE_INFINITY)
        assertTrue(dampedY.isFinite())
        assertTrue(kotlin.math.abs(dampedY) <= SwipePhysicsConstants.MAX_VERTICAL_OFFSET_PX)

        val exit = computeExitTrajectory(
            prayed = true,
            currentOffsetX = Float.NaN,
            currentOffsetY = Float.NEGATIVE_INFINITY,
            velocityX = Float.NaN,
            velocityY = Float.POSITIVE_INFINITY,
            containerWidthPx = 0f,
            containerHeightPx = -10f,
        )
        assertTrue(exit.targetX.isFinite() && exit.targetX > 0f)
        assertTrue(exit.targetY.isFinite())
        assertTrue(exit.extraRotationZDeg.isFinite())
        assertTrue(exit.durationMs in 170..270)
    }

    @Test
    fun stackCardPoseFansAlternatingMicroAnglesAndPromotesSmoothlyToFront() {
        val front = computeStackCardPose(depth = 0, dragProgress = 0f, isLandscape = false)
        assertEquals(1f, front.scale, 0.001f)
        assertEquals(0f, front.rotationZDeg, 0.001f)
        assertEquals(0f, front.translationYDp, 0.001f)

        val depth1Rest = computeStackCardPose(depth = 1, dragProgress = 0f, isLandscape = false)
        val depth2Rest = computeStackCardPose(depth = 2, dragProgress = 0f, isLandscape = false)
        assertEquals(-2.4f, depth1Rest.rotationZDeg, 0.001f)
        assertEquals(2.0f, depth2Rest.rotationZDeg, 0.001f)
        assertTrue(depth1Rest.scale < front.scale && depth2Rest.scale < depth1Rest.scale)
        assertTrue(depth2Rest.translationYDp > depth1Rest.translationYDp)

        // Landscape uses tighter vertical stack steps so fanned cards stay comfortably unclipped
        val depth1Landscape = computeStackCardPose(depth = 1, dragProgress = 0f, isLandscape = true)
        assertTrue(depth1Landscape.translationYDp < depth1Rest.translationYDp)

        // At dragProgress = 1f, depth 1 settles cleanly into front pose and depth 2 into depth 1's pose
        val depth1Promoted = computeStackCardPose(depth = 1, dragProgress = 1f, isLandscape = false)
        assertEquals(front.scale, depth1Promoted.scale, 0.001f)
        assertEquals(front.translationYDp, depth1Promoted.translationYDp, 0.001f)
        assertEquals(front.translationXDp, depth1Promoted.translationXDp, 0.001f)
        assertEquals(front.rotationZDeg, depth1Promoted.rotationZDeg, 0.001f)
        assertEquals(front.alpha, depth1Promoted.alpha, 0.001f)

        val depth2Promoted = computeStackCardPose(depth = 2, dragProgress = 1f, isLandscape = false)
        assertEquals(depth1Rest.scale, depth2Promoted.scale, 0.001f)
        assertEquals(depth1Rest.translationYDp, depth2Promoted.translationYDp, 0.001f)
        assertEquals(depth1Rest.rotationZDeg, depth2Promoted.rotationZDeg, 0.001f)

        // NaN drag progress safely returns resting pose
        val depth1Nan = computeStackCardPose(depth = 1, dragProgress = Float.NaN, isLandscape = false)
        assertEquals(depth1Rest, depth1Nan)
    }

    @Test
    fun exitTrajectoryAndSparkleBurstDistinguishPrayedAndMissedSwipes() {
        val prayedSlow = computeExitTrajectory(
            prayed = true,
            currentOffsetX = 0f,
            currentOffsetY = 0f,
            velocityX = 0f,
            velocityY = 0f,
            containerWidthPx = 400f,
            containerHeightPx = 500f,
        )
        val prayedFast = computeExitTrajectory(
            prayed = true,
            currentOffsetX = 80f,
            currentOffsetY = 0f,
            velocityX = 2000f,
            velocityY = 0f,
            containerWidthPx = 400f,
            containerHeightPx = 500f,
        )
        val missedSlow = computeExitTrajectory(
            prayed = false,
            currentOffsetX = 0f,
            currentOffsetY = 0f,
            velocityX = 0f,
            velocityY = 0f,
            containerWidthPx = 400f,
            containerHeightPx = 500f,
        )

        assertTrue(prayedSlow.targetX > 0f && prayedSlow.targetY < 0f)
        assertTrue(missedSlow.targetX < 0f && missedSlow.targetY > 0f)
        assertTrue("Fast flick exits briskly compared to slow button tap", prayedFast.durationMs < prayedSlow.durationMs)

        val prayedParticles = generateSparkleBurst(seed = 42L, prayed = true)
        val missedParticles = generateSparkleBurst(seed = 42L, prayed = false)
        assertEquals(18, prayedParticles.size)
        assertEquals(12, missedParticles.size)
        assertTrue(prayedParticles.all { it.startXFraction >= 0.75f })
        assertTrue(missedParticles.all { it.startXFraction <= 0.25f })

        val midFrame = evaluateSparkleParticle(prayedParticles.first(), 0.35f)
        val endFrame = evaluateSparkleParticle(prayedParticles.first(), 1f)
        val nanFrame = evaluateSparkleParticle(prayedParticles.first(), Float.NaN)
        assertTrue(midFrame.alpha > 0f && midFrame.scale > 0f)
        assertEquals(0f, endFrame.alpha, 0.001f)
        assertTrue(nanFrame.xFraction.isFinite() && nanFrame.alpha.isFinite())
    }
}
