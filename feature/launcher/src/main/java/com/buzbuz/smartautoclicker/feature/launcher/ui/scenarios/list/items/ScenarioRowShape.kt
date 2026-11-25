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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.items

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** Position of a row in the grouped list of its column. */
@Immutable
internal data class ScenarioRowPosition(val isFirst: Boolean, val isLast: Boolean)

/** Position of an item in the grid. */
internal data class GridCell(val index: Int, val lane: Int)

/**
 * Get the indexes of the first row of each column.
 * The first scenarios are always below a full width item or at the top of the list, where all columns are level.
 */
internal fun getFirstRows(firstScenarioIndex: Int, columnCount: Int): IntRange =
    firstScenarioIndex until firstScenarioIndex + columnCount

/**
 * Get the indexes of the last row of each column.
 *
 * With several columns, the column of a row is only known once laid out. But as a row is always added to the shortest
 * column, the last row of every column is displayed when the last item is, and only then.
 *
 * @param visibleCells the cells of the items currently displayed.
 * @param firstScenarioIndex the index of the first scenario.
 * @param lastIndex the index of the last item.
 * @param columnCount the number of columns.
 */
internal fun getLastRows(
    visibleCells: List<GridCell>,
    firstScenarioIndex: Int,
    lastIndex: Int,
    columnCount: Int,
): Set<Int> {
    if (columnCount == 1) return setOf(lastIndex)
    if (visibleCells.none { cell -> cell.index == lastIndex }) return emptySet()

    return visibleCells
        .filter { cell -> cell.index in firstScenarioIndex..lastIndex }
        .groupBy { cell -> cell.lane }
        .values
        .mapTo(mutableSetOf()) { laneCells -> laneCells.maxOf { cell -> cell.index } }
}

/** Shape of a row: the corners at both ends of a column are rounder than the ones between two rows. */
@Composable
internal fun scenarioRowShape(position: ScenarioRowPosition): Shape {
    val topCorner by animateDpAsState(if (position.isFirst) OuterCorner else InnerCorner)
    val bottomCorner by animateDpAsState(if (position.isLast) OuterCorner else InnerCorner)

    return RoundedCornerShape(
        topStart = topCorner,
        topEnd = topCorner,
        bottomStart = bottomCorner,
        bottomEnd = bottomCorner,
    )
}

private val OuterCorner = 20.dp
private val InnerCorner = 4.dp
