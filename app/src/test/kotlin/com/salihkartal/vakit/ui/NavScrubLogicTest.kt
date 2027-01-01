package com.salihkartal.vakit.ui

import androidx.compose.ui.unit.dp
import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.components.VakitDockOrientation
import com.salihkartal.vakit.ui.components.computeVakitLayoutMetrics
import com.salihkartal.vakit.ui.components.resolveVerticalNavTargetIndex
import com.salihkartal.vakit.ui.components.sfSymbolName
import com.salihkartal.vakit.ui.components.vakitTabItems
import com.salihkartal.vakit.ui.theme.palette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NavScrubLogicTest {

    @Test
    fun vakitRootTabItemsMatchIosNavigationOrderAndLabels() {
        val items = vakitTabItems()
        assertEquals(4, items.size)
        assertEquals(VakitTab.TODAY, items[0].key)
        assertEquals("Bugün", items[0].label)
        assertEquals(VakitTab.SUMMARY, items[1].key)
        assertEquals("Özet", items[1].label)
        assertEquals(VakitTab.QAZA, items[2].key)
        assertEquals("Kaza", items[2].label)
        assertEquals(VakitTab.SETTINGS, items[3].key)
        assertEquals("Ayarlar", items[3].label)
    }

    @Test
    fun landscapeUsesRightVerticalDockAndPortraitUsesBottomDock() {
        val portrait = computeVakitLayoutMetrics(widthDp = 412.dp, heightDp = 915.dp)
        assertFalse(portrait.isLandscape)
        assertEquals(VakitDockOrientation.HORIZONTAL_BOTTOM, portrait.dockOrientation)

        val landscape = computeVakitLayoutMetrics(widthDp = 915.dp, heightDp = 412.dp)
        assertTrue(landscape.isLandscape)
        assertEquals(VakitDockOrientation.VERTICAL_END, landscape.dockOrientation)
    }

    @Test
    fun verticalRightNavScrubClampsSafelyAcrossAllItems() {
        val itemHeight = 180f
        assertEquals(0, resolveVerticalNavTargetIndex(-40f, itemHeight, 4))
        assertEquals(0, resolveVerticalNavTargetIndex(50f, itemHeight, 4))
        assertEquals(1, resolveVerticalNavTargetIndex(210f, itemHeight, 4))
        assertEquals(2, resolveVerticalNavTargetIndex(420f, itemHeight, 4))
        assertEquals(3, resolveVerticalNavTargetIndex(600f, itemHeight, 4))
        assertEquals(3, resolveVerticalNavTargetIndex(999f, itemHeight, 4))
        assertEquals(0, resolveVerticalNavTargetIndex(Float.NaN, itemHeight, 4))
        assertEquals(0, resolveVerticalNavTargetIndex(100f, 0f, 4))
    }

    @Test
    fun everyPrayerHasDistinctLightAndDarkAnimatedCardPalettes() {
        PrayerType.ordered.forEach { prayer ->
            val light = prayer.palette(darkTheme = false)
            val dark = prayer.palette(darkTheme = true)
            assertNotEquals("${prayer.name} light & dark sky start should differ", light.gradientStart, dark.gradientStart)
            assertNotEquals("${prayer.name} light & dark sky end should differ", light.gradientEnd, dark.gradientEnd)
            assertNotEquals("${prayer.name} light & dark bottom veil should differ", light.bottomVeil, dark.bottomVeil)
        }
    }

    @Test
    fun everyPrayerHasDistinctNonBlankSfSymbolName() {
        val names = PrayerType.ordered.map { it.sfSymbolName() }
        assertEquals(6, names.size)
        assertTrue(names.all { it.isNotBlank() })
        assertEquals(6, names.toSet().size)
    }

    @Test
    fun qazaUndoAvailabilityReflectsUndoStackWithoutSnackbarDependency() {
        val today = LocalDate.of(2026, 12, 26)
        val noUndo = buildVakitUiState(
            state = VakitState(),
            selectedDate = today,
            today = today,
            undoStack = emptyList(),
            isLoaded = true,
        )
        assertFalse(noUndo.canUndoQaza)

        val withQazaUndo = buildVakitUiState(
            state = VakitState(),
            selectedDate = today,
            today = today,
            undoStack = listOf(
                UndoRecord.QazaCompletionUndo(
                    dateIso = today.toString(),
                    decremented = mapOf(PrayerType.SABAH to 1),
                ),
            ),
            isLoaded = true,
        )
        assertTrue(withQazaUndo.canUndoQaza)
    }
}
