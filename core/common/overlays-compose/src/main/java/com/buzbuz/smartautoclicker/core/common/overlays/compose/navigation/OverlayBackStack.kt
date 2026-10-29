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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation

import androidx.annotation.MainThread

import kotlinx.coroutines.flow.StateFlow

/**
 * The single back stack of the overlay UI, shared by all windows.
 *
 * Menus and dialogs are interleaved in it (menu -> dialog -> dialog -> menu -> ...): the window displaying each
 * destination is derived from its type. Changing it is synchronous, the windows follow it.
 *
 * The fullscreen destination is held next to it: displayed over all its destinations, it is not part of their
 * navigation.
 *
 * Each destination of the back stack owns its ViewModels: they are kept while it is covered by another destination,
 * and cleared once it is removed and its exit animation is completed.
 */
interface OverlayBackStack {

    /** The destination of the top entry, null if the back stack is empty. The fullscreen one is never part of it. */
    val topDestination: StateFlow<OverlayDestination?>

    /**
     * @param displayOverCurrent true to display the dialog [destination] over the current top entry, if it is a dialog.
     *                           False to hide the current dialog while [destination] is displayed. Only allowed for a
     *                           [DialogDestination]. Ignored for an [AlertDestination], always displayed over it.
     */
    @MainThread
    fun push(destination: OverlayDestination, displayOverCurrent: Boolean = false)

    /** @return true if an entry was popped, false if the back stack was empty. */
    @MainThread
    fun pop(): Boolean

    /**
     * Pop entries until the top-most one matching [predicate].
     *
     * @return true if a matching entry was found, false otherwise. Nothing is popped in that case.
     */
    @MainThread
    fun popUpTo(inclusive: Boolean = false, predicate: (OverlayDestination) -> Boolean): Boolean

    /**
     * Replace the top entry with [destination], or push it if the stack is empty.
     *
     * @param displayOverCurrent as for [push], relative to the entry below the replaced one.
     */
    @MainThread
    fun replaceTop(destination: OverlayDestination, displayOverCurrent: Boolean = false)

    /** Removes all entries, including the fullscreen one. */
    @MainThread
    fun clear()

    /** Display [destination] over the back stack, replacing the current fullscreen entry unless it is the same. */
    @MainThread
    fun setFullscreen(destination: FullscreenDestination)

    @MainThread
    fun removeFullscreen()
}
