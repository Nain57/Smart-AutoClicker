/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.common.designsystem.components.lists

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/**
 * Grid cells using as few columns as possible while keeping each cell at most [maxSize] wide. The cells share the
 * available width equally, so they are narrower than [maxSize] when it isn't a multiple of it.
 *
 * A column is never added if it would make the cells narrower than [minSize]: in that case, the cells are wider than
 * [maxSize]. With a single column, the cell takes the available width, even if it is narrower than [minSize].
 *
 * Opposite of [GridCells.Adaptive], which keeps the cells at least as wide as its size.
 */
class BoundedSizeGridCells(private val minSize: Dp, private val maxSize: Dp) : GridCells {

    init {
        require(minSize > Dp(0f)) { "Provided min size $minSize should be larger than zero." }
        require(minSize <= maxSize) { "Provided min size $minSize should not be larger than max size $maxSize." }
    }

    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val minSizePx = minSize.roundToPx()
        val maxSizePx = maxSize.roundToPx()

        val countForMaxSize = (availableSize + spacing + maxSizePx + spacing - 1) / (maxSizePx + spacing)
        val countForMinSize = (availableSize + spacing) / (minSizePx + spacing)
        val count = minOf(countForMaxSize, countForMinSize).coerceAtLeast(1)

        val gridSizeWithoutSpacing = availableSize - spacing * (count - 1)
        val slotSize = gridSizeWithoutSpacing / count
        val remainingPixels = gridSizeWithoutSpacing % count

        return List(count) { slotSize + if (it < remainingPixels) 1 else 0 }
    }

    override fun hashCode(): Int = 31 * minSize.hashCode() + maxSize.hashCode()

    override fun equals(other: Any?): Boolean =
        other is BoundedSizeGridCells && minSize == other.minSize && maxSize == other.maxSize
}
