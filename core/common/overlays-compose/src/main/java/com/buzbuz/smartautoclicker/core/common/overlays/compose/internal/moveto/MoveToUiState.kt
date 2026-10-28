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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.moveto

/** State of the [MoveToDialog]. */
internal data class MoveToUiState(
    /** The position entered by the user, starting at 1. */
    val position: String,
    /** The last valid position, the number of items. */
    val maxPosition: Int,
    /** True if [position] is between 1 and [maxPosition]. */
    val isPositionValid: Boolean,
)
