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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.backstack

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.DialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MenuDestination

/**
 * What each window should display for a given back stack.
 *
 * A window covered by an entry of the other window is hidden, but kept: going back to it restores its entries with
 * their saved states.
 *
 * @param menu the top-most menu entry. Null if the menu window should be removed.
 * @param isMenuShown true if the menu window is the top-most one.
 * @param dialogs the dialog entries to display, from the bottom-most to the top-most one: the top-most dialog entry,
 *                and the dialogs below it while they are displayed over their previous one. Empty if the dialog
 *                window should be removed.
 * @param isDialogShown true if the dialog window is the top-most one.
 */
internal data class OverlayWindowsState(
    val menu: OverlayEntry?,
    val isMenuShown: Boolean,
    val dialogs: List<OverlayEntry>,
    val isDialogShown: Boolean,
) {
    companion object {
        val EMPTY = OverlayWindowsState(null, false, emptyList(), false)
    }
}

internal fun List<OverlayEntry>.toWindowsState(): OverlayWindowsState {
    val top = lastOrNull() ?: return OverlayWindowsState.EMPTY

    return OverlayWindowsState(
        menu = lastOrNull { it.destination is MenuDestination },
        isMenuShown = top.destination is MenuDestination,
        dialogs = displayedDialogs(),
        isDialogShown = top.destination is DialogDestination,
    )
}

/** A menu between two dialogs stops the stack: it is displayed in the other window. */
private fun List<OverlayEntry>.displayedDialogs(): List<OverlayEntry> {
    val topIndex = indexOfLast { it.destination is DialogDestination }
    if (topIndex == -1) return emptyList()

    var bottomIndex = topIndex
    while (bottomIndex > 0) {
        if (!this[bottomIndex].isDisplayedOverPrevious || this[bottomIndex - 1].destination !is DialogDestination) break
        bottomIndex--
    }

    return subList(bottomIndex, topIndex + 1).toList()
}
