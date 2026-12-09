package com.digitalsaathi.app

import kotlin.math.ceil

data class PassportGrid(val columns: Int, val rows: Int, val totalWidth: Int, val totalHeight: Int, val startX: Int, val startY: Int)

object PassportSheetLayout {
    const val SHEET_WIDTH = 1200
    const val SHEET_HEIGHT = 1800
    const val MARGIN = 35
    const val GAP = 18

    /** Returns a centered, undistorted grid or fails if the requested number cannot fit. */
    fun calculate(photoWidth: Int, photoHeight: Int, copies: Int): PassportGrid {
        require(photoWidth > 0 && photoHeight > 0) { "Photo dimensions must be positive" }
        require(copies in 1..12) { "Copies must be between 1 and 12" }
        val availableWidth = SHEET_WIDTH - 2 * MARGIN
        val availableHeight = SHEET_HEIGHT - 2 * MARGIN
        var best: PassportGrid? = null
        var bestWaste = Long.MAX_VALUE
        for (columns in 1..copies) {
            val rows = ceil(copies.toDouble() / columns).toInt()
            val totalWidth = columns * photoWidth + (columns - 1) * GAP
            val totalHeight = rows * photoHeight + (rows - 1) * GAP
            if (totalWidth > availableWidth || totalHeight > availableHeight) continue
            val waste = availableWidth.toLong() * availableHeight - totalWidth.toLong() * totalHeight
            if (waste < bestWaste) {
                bestWaste = waste
                best = PassportGrid(columns, rows, totalWidth, totalHeight,
                    (SHEET_WIDTH - totalWidth) / 2, (SHEET_HEIGHT - totalHeight) / 2)
            }
        }
        return best ?: throw IllegalArgumentException("इस mm आकार में $copies कॉपी 4×6 शीट पर फिट नहीं होंगी। कॉपी कम करें या फोटो का आकार घटाएं।")
    }
}
