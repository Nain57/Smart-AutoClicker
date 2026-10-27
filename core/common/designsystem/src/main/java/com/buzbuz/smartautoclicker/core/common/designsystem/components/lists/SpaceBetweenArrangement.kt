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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * Places the children like [Arrangement.SpaceBetween], but reports [minSpacing] as its spacing. With
 * [GridCells.FixedSize], the grid fits as many columns as possible while keeping at least [minSpacing] between them,
 * and the columns span the whole width even when a line isn't full.
 */
class SpaceBetweenArrangement(private val minSpacing: Dp) : Arrangement.Horizontal {

    override val spacing: Dp
        get() = minSpacing

    override fun Density.arrange(
        totalSize: Int,
        sizes: IntArray,
        layoutDirection: LayoutDirection,
        outPositions: IntArray,
    ) {
        with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, layoutDirection, outPositions) }
    }

    override fun hashCode(): Int = minSpacing.hashCode()

    override fun equals(other: Any?): Boolean = other is SpaceBetweenArrangement && minSpacing == other.minSpacing
}
