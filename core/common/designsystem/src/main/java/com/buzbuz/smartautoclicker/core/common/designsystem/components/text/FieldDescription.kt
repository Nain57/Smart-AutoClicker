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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.text

import androidx.compose.runtime.Immutable


/** Description displayed below a title, see [TitleAndDescription]. */
@Immutable
sealed interface FieldDescription {

    data class Single(val text: String) : FieldDescription

    /**
     * One of several descriptions, displayed one at a time.
     * The height is the one of the tallest description, so the layout doesn't move when [selectedIndex] changes.
     */
    data class Stable(val texts: List<String>, val selectedIndex: Int) : FieldDescription
}
