package com.salihkartal.vakit.ui

import com.salihkartal.vakit.data.PrayerType
import com.salihkartal.vakit.data.VakitState
import com.salihkartal.vakit.ui.components.sfSymbolName
import com.salihkartal.vakit.ui.components.vakitTabItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NavScrubLogicTest {

    @Test
    fun vakitRootTabItemsMatchIosNavigationOrderAndLabels() {
        val items = vakitTabItems()
        assertEquals(3, items.size)
        assertEquals(VakitTab.TODAY, items[0].key)
        assertEquals("Bugün", items[0].label)
        assertEquals(VakitTab.QAZA, items[1].key)
        assertEquals("Kaza", items[1].label)
        assertEquals(VakitTab.SETTINGS, items[2].key)
        assertEquals("Ayarlar", items[2].label)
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
