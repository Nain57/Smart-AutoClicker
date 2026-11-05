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
package com.buzbuz.smartautoclicker.core.ui.navigation

import com.buzbuz.smartautoclicker.core.common.overlays.navigation.AlertDestination

/**
 * An alert asking the user for the new position of an item in a list. The positions are displayed starting at 1, but
 * the destination arguments and the result are indexes, starting at 0.
 *
 * The alert is popped before calling [onIndexSelected]: it can navigate.
 * The overlay windows are not restored after a process death, holding [onIndexSelected] in the destination is safe.
 *
 * @param currentIndex the index of the item to move, displayed as the default position.
 * @param itemCount the number of items in the list.
 * @param onIndexSelected called with the selected index when the user confirms.
 */
class MoveToDialogDestination(
    val currentIndex: Int,
    val itemCount: Int,
    val onIndexSelected: (index: Int) -> Unit,
) : AlertDestination
