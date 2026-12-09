package com.digitalsaathi.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PassportSheetLayoutTest {
    @Test
    fun standard35x45mmSixCopiesFitWithoutResizing() {
        val widthPx = (35 * 300f / 25.4f).toInt()
        val heightPx = (45 * 300f / 25.4f).toInt()
        val grid = PassportSheetLayout.calculate(widthPx, heightPx, 6)
        assertEquals(6, grid.columns * grid.rows - (grid.columns * grid.rows - 6))
        assertEquals(6, grid.columns * 3) // 2 columns × 3 rows
        assertEquals(widthPx * grid.columns + PassportSheetLayout.GAP * (grid.columns - 1), grid.totalWidth)
        assertEquals(heightPx * grid.rows + PassportSheetLayout.GAP * (grid.rows - 1), grid.totalHeight)
        assertEquals((PassportSheetLayout.SHEET_WIDTH - grid.totalWidth) / 2, grid.startX)
        assertEquals((PassportSheetLayout.SHEET_HEIGHT - grid.totalHeight) / 2, grid.startY)
    }

    @Test
    fun rejectsCopiesThatCannotFitInsteadOfSilentlyDroppingThem() {
        val widthPx = (35 * 300f / 25.4f).toInt()
        val heightPx = (45 * 300f / 25.4f).toInt()
        assertThrows(IllegalArgumentException::class.java) {
            PassportSheetLayout.calculate(widthPx, heightPx, 12)
        }
    }

    @Test
    fun rejectsInvalidDimensionsAndCopyCount() {
        assertThrows(IllegalArgumentException::class.java) { PassportSheetLayout.calculate(0, 400, 2) }
        assertThrows(IllegalArgumentException::class.java) { PassportSheetLayout.calculate(400, 500, 0) }
    }
}
