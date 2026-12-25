package com.salihkartal.vakit.ui

import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.ui.components.DefaultScrubOverscrollFactor
import com.salihkartal.vakit.ui.components.DefaultTabBoundaryHysteresis
import com.salihkartal.vakit.ui.components.FloatingNavBarBottomMargin
import com.salihkartal.vakit.ui.components.FloatingNavBarContentGap
import com.salihkartal.vakit.ui.components.FloatingNavBarHeight
import com.salihkartal.vakit.ui.components.FloatingNavRailContentGap
import com.salihkartal.vakit.ui.components.FloatingNavRailStartMargin
import com.salihkartal.vakit.ui.components.FloatingNavRailWidth
import com.salihkartal.vakit.ui.components.VakitDockOrientation
import com.salihkartal.vakit.ui.components.computeLiquidStretch
import com.salihkartal.vakit.ui.components.computeScrubPosition
import com.salihkartal.vakit.ui.components.computeTabProximity
import com.salihkartal.vakit.ui.components.dockLabel
import com.salihkartal.vakit.ui.components.floatingBarBottomClearance
import com.salihkartal.vakit.ui.components.floatingRailStartClearance
import com.salihkartal.vakit.ui.components.resolveScrubTabIndex
import com.salihkartal.vakit.ui.components.resolveScrubTabIndexWithHysteresis
import com.salihkartal.vakit.ui.components.resolveTapTabIndex
import com.salihkartal.vakit.ui.components.snackbarBottomPadding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavScrubLogicTest {

    @Test
    fun continuousScrubPositionMapsSlotCentersAndMidpointsExactlyInPortrait() {
        val portraitSpanPx = 900f // 3 slots x 300px
        val tabCount = 3

        assertEquals(0.0f, computeScrubPosition(150f, portraitSpanPx, tabCount), 1e-4f)
        assertEquals(0.5f, computeScrubPosition(300f, portraitSpanPx, tabCount), 1e-4f)
        assertEquals(1.0f, computeScrubPosition(450f, portraitSpanPx, tabCount), 1e-4f)
        assertEquals(1.5f, computeScrubPosition(600f, portraitSpanPx, tabCount), 1e-4f)
        assertEquals(2.0f, computeScrubPosition(750f, portraitSpanPx, tabCount), 1e-4f)
        assertEquals(0.25f, computeScrubPosition(225f, portraitSpanPx, tabCount), 1e-4f)
        assertEquals(1.75f, computeScrubPosition(675f, portraitSpanPx, tabCount), 1e-4f)
    }

    @Test
    fun continuousScrubPositionMapsVerticalLandscapeSpanAccurately() {
        val landscapeRailSpanPx = 588f // 3 slots x 196px
        val tabCount = 3

        assertEquals(0.0f, computeScrubPosition(98f, landscapeRailSpanPx, tabCount), 1e-4f)
        assertEquals(1.0f, computeScrubPosition(294f, landscapeRailSpanPx, tabCount), 1e-4f)
        assertEquals(2.0f, computeScrubPosition(490f, landscapeRailSpanPx, tabCount), 1e-4f)
        assertEquals(0.5f, computeScrubPosition(196f, landscapeRailSpanPx, tabCount), 1e-4f)
        assertEquals(1.5f, computeScrubPosition(392f, landscapeRailSpanPx, tabCount), 1e-4f)
    }

    @Test
    fun rubberBandOverscrollIsMonotonicSymmetricAndStrictlyBounded() {
        val spanPx = 900f
        val tabCount = 3
        val maxOverscroll = DefaultScrubOverscrollFactor

        val leftEdge = computeScrubPosition(0f, spanPx, tabCount, maxOverscroll)
        val leftFar = computeScrubPosition(-600f, spanPx, tabCount, maxOverscroll)
        val leftExtreme = computeScrubPosition(-50_000f, spanPx, tabCount, maxOverscroll)

        assertTrue("Left edge should pull slightly below 0", leftEdge < 0f)
        assertTrue("Rubber band should decrease monotonically past left edge", leftFar < leftEdge)
        assertTrue("Extreme left drag must remain strictly above -maxOverscroll", leftExtreme > -maxOverscroll)

        val rightEdge = computeScrubPosition(spanPx, spanPx, tabCount, maxOverscroll)
        val rightFar = computeScrubPosition(spanPx + 600f, spanPx, tabCount, maxOverscroll)
        val rightExtreme = computeScrubPosition(spanPx + 50_000f, spanPx, tabCount, maxOverscroll)

        assertTrue("Right edge should pull slightly above lastIndex", rightEdge > 2f)
        assertTrue("Rubber band should increase monotonically past right edge", rightFar > rightEdge)
        assertTrue("Extreme right drag must remain strictly below 2 + maxOverscroll", rightExtreme < 2f + maxOverscroll)

        // Symmetry check between both ends
        assertEquals(-leftEdge, rightEdge - 2f, 1e-4f)
        assertEquals(-leftFar, rightFar - 2f, 1e-4f)
    }

    @Test
    fun zeroOverscrollFactorHardClampsWithinTabBounds() {
        val spanPx = 600f
        assertEquals(0f, computeScrubPosition(-200f, spanPx, tabCount = 3, overscrollFactor = 0f), 1e-4f)
        assertEquals(0f, computeScrubPosition(0f, spanPx, tabCount = 3, overscrollFactor = 0f), 1e-4f)
        assertEquals(2f, computeScrubPosition(600f, spanPx, tabCount = 3, overscrollFactor = 0f), 1e-4f)
        assertEquals(2f, computeScrubPosition(950f, spanPx, tabCount = 3, overscrollFactor = 0f), 1e-4f)
    }

    @Test
    fun zeroSpanNegativeSpanInvalidTabCountAndNonFiniteInputsAreSafe() {
        assertEquals(0f, computeScrubPosition(100f, totalSpanPx = 0f, tabCount = 3), 1e-4f)
        assertEquals(0f, computeScrubPosition(100f, totalSpanPx = -300f, tabCount = 3), 1e-4f)
        assertEquals(0f, computeScrubPosition(100f, totalSpanPx = 900f, tabCount = 1), 1e-4f)
        assertEquals(0f, computeScrubPosition(100f, totalSpanPx = 900f, tabCount = 0), 1e-4f)
        assertEquals(0f, computeScrubPosition(Float.NaN, totalSpanPx = 900f, tabCount = 3), 1e-4f)
        assertEquals(0f, computeScrubPosition(Float.POSITIVE_INFINITY, totalSpanPx = 900f, tabCount = 3), 1e-4f)
        assertEquals(0f, computeScrubPosition(100f, totalSpanPx = Float.NaN, tabCount = 3), 1e-4f)

        assertEquals(0, resolveTapTabIndex(100f, totalSpanPx = 0f, tabCount = 3))
        assertEquals(0, resolveTapTabIndex(Float.NaN, totalSpanPx = 900f, tabCount = 3))
        assertEquals(0, resolveScrubTabIndex(Float.NaN, tabCount = 3))
        assertEquals(0, resolveScrubTabIndex(Float.NEGATIVE_INFINITY, tabCount = 3))
        assertEquals(2, resolveScrubTabIndex(Float.POSITIVE_INFINITY, tabCount = 3))
    }

    @Test
    fun resolveScrubTabIndexRoundsToNearestSlotAndClampsBounds() {
        assertEquals(0, resolveScrubTabIndex(-0.18f, tabCount = 3))
        assertEquals(0, resolveScrubTabIndex(0.0f, tabCount = 3))
        assertEquals(0, resolveScrubTabIndex(0.49f, tabCount = 3))
        assertEquals(1, resolveScrubTabIndex(0.50f, tabCount = 3))
        assertEquals(1, resolveScrubTabIndex(1.0f, tabCount = 3))
        assertEquals(1, resolveScrubTabIndex(1.49f, tabCount = 3))
        assertEquals(2, resolveScrubTabIndex(1.50f, tabCount = 3))
        assertEquals(2, resolveScrubTabIndex(2.18f, tabCount = 3))
        assertEquals(2, resolveScrubTabIndex(9.5f, tabCount = 3))
    }

    @Test
    fun tapIndexMappingMatchesSlotBucketsAcrossPortraitAndLandscapeSpans() {
        val spanPx = 900f
        assertEquals(0, resolveTapTabIndex(-20f, spanPx, tabCount = 3))
        assertEquals(0, resolveTapTabIndex(0f, spanPx, tabCount = 3))
        assertEquals(0, resolveTapTabIndex(299.9f, spanPx, tabCount = 3))
        assertEquals(1, resolveTapTabIndex(300.0f, spanPx, tabCount = 3))
        assertEquals(1, resolveTapTabIndex(599.9f, spanPx, tabCount = 3))
        assertEquals(2, resolveTapTabIndex(600.0f, spanPx, tabCount = 3))
        assertEquals(2, resolveTapTabIndex(900.0f, spanPx, tabCount = 3))
        assertEquals(2, resolveTapTabIndex(1200f, spanPx, tabCount = 3))
    }

    @Test
    fun tabBoundaryHysteresisPreventsMidpointJitterWhileAllowingFastMultiSlotJumps() {
        val h = DefaultTabBoundaryHysteresis // 0.08f

        // Starting on tab 0: hovering around 0.50..0.57 stays on tab 0
        assertEquals(0, resolveScrubTabIndexWithHysteresis(0.50f, currentIndex = 0, tabCount = 3, hysteresis = h))
        assertEquals(0, resolveScrubTabIndexWithHysteresis(0.57f, currentIndex = 0, tabCount = 3, hysteresis = h))
        // Crossing 0.58 switches cleanly to tab 1
        assertEquals(1, resolveScrubTabIndexWithHysteresis(0.59f, currentIndex = 0, tabCount = 3, hysteresis = h))

        // Now on tab 1: slight jitter back to 0.49..0.43 stays on tab 1
        assertEquals(1, resolveScrubTabIndexWithHysteresis(0.52f, currentIndex = 1, tabCount = 3, hysteresis = h))
        assertEquals(1, resolveScrubTabIndexWithHysteresis(0.43f, currentIndex = 1, tabCount = 3, hysteresis = h))
        // Crossing below 0.42 switches cleanly back to tab 0
        assertEquals(0, resolveScrubTabIndexWithHysteresis(0.41f, currentIndex = 1, tabCount = 3, hysteresis = h))

        // Upper boundary between tab 1 and tab 2
        assertEquals(1, resolveScrubTabIndexWithHysteresis(1.57f, currentIndex = 1, tabCount = 3, hysteresis = h))
        assertEquals(2, resolveScrubTabIndexWithHysteresis(1.59f, currentIndex = 1, tabCount = 3, hysteresis = h))
        assertEquals(2, resolveScrubTabIndexWithHysteresis(1.43f, currentIndex = 2, tabCount = 3, hysteresis = h))
        assertEquals(1, resolveScrubTabIndexWithHysteresis(1.41f, currentIndex = 2, tabCount = 3, hysteresis = h))

        // Fast jump straight from tab 0 to tab 2 (and back) in a single event
        assertEquals(2, resolveScrubTabIndexWithHysteresis(1.85f, currentIndex = 0, tabCount = 3, hysteresis = h))
        assertEquals(0, resolveScrubTabIndexWithHysteresis(0.15f, currentIndex = 2, tabCount = 3, hysteresis = h))
    }

    @Test
    fun tabProximityAndLiquidStretchBehaveSmoothlyAndStayBounded() {
        assertEquals(1.0f, computeTabProximity(0, thumbPosition = 0.0f), 1e-4f)
        assertEquals(0.5f, computeTabProximity(0, thumbPosition = 0.5f), 1e-4f)
        assertEquals(0.5f, computeTabProximity(1, thumbPosition = 0.5f), 1e-4f)
        assertEquals(0.0f, computeTabProximity(2, thumbPosition = 0.5f), 1e-4f)
        assertEquals(0.0f, computeTabProximity(0, thumbPosition = Float.NaN), 1e-4f)

        assertEquals(1.0f, computeLiquidStretch(0f), 1e-4f)
        val moderateStretch = computeLiquidStretch(4f)
        val fastStretch = computeLiquidStretch(24f)
        assertTrue(moderateStretch > 1.0f && moderateStretch < fastStretch)
        assertTrue(fastStretch <= 1.10f)
        assertEquals(moderateStretch, computeLiquidStretch(-4f), 1e-4f)
        assertEquals(1.0f, computeLiquidStretch(Float.NaN), 1e-4f)
    }

    @Test
    fun dockLabelsAndClearanceHelpersRespectPortraitAndLandscapeContracts() {
        assertEquals("Bugün", VakitTab.TODAY.dockLabel(VakitDockOrientation.HORIZONTAL_BOTTOM))
        assertEquals("Kaza Havuzu", VakitTab.QAZA.dockLabel(VakitDockOrientation.HORIZONTAL_BOTTOM))
        assertEquals("Ayarlar", VakitTab.SETTINGS.dockLabel(VakitDockOrientation.HORIZONTAL_BOTTOM))

        assertEquals("Bugün", VakitTab.TODAY.dockLabel(VakitDockOrientation.VERTICAL_START))
        assertEquals("Kaza", VakitTab.QAZA.dockLabel(VakitDockOrientation.VERTICAL_START))
        assertEquals("Ayarlar", VakitTab.SETTINGS.dockLabel(VakitDockOrientation.VERTICAL_START))

        assertEquals(
            24.dp + FloatingNavBarBottomMargin + FloatingNavBarHeight + FloatingNavBarContentGap,
            floatingBarBottomClearance(24.dp),
        )
        assertEquals(
            24.dp + FloatingNavBarBottomMargin + FloatingNavBarHeight + 10.dp,
            snackbarBottomPadding(24.dp),
        )
        assertEquals(
            32.dp + FloatingNavRailStartMargin + FloatingNavRailWidth + FloatingNavRailContentGap,
            floatingRailStartClearance(32.dp),
        )
    }
}
