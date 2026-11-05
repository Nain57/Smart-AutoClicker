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
package com.buzbuz.smartautoclicker.core.common.overlays

import android.content.Context
import android.graphics.Point
import android.view.KeyEvent

import androidx.annotation.MainThread

import com.buzbuz.smartautoclicker.core.base.Dumpable

import kotlinx.coroutines.flow.StateFlow

/**
 * Keeps the overlay windows in sync with the [com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayBackStack].
 *
 * Windows are created when the back stack first contains an entry for them, hidden while an entry of the other
 * window is on top, and removed once the back stack contains no more entries for them. Showing, hiding and removing
 * are animated by the windows themselves.
 *
 * The fullscreen window exists while the back stack has a fullscreen entry, and is kept over the other windows.
 *
 * All windows are hidden while the keyguard is visible, unless the user allowed them on the lock screen.
 *
 * The UI of each destination is given by the [com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayEntries] bound by the module declaring it.
 */
interface OverlayWindowsController : Dumpable {

    /** True while the windows are hidden by [setSuspended]. Hiding because of the keyguard is not reflected here. */
    val isSuspended: StateFlow<Boolean>

    /** @param context the accessibility service: its WindowManager is required to add the overlay windows. */
    @MainThread
    fun start(context: Context)

    @MainThread
    fun stop()

    /** Hides the menu and dialog windows without touching the back stack. The fullscreen window stays shown. */
    @MainThread
    fun setSuspended(suspended: Boolean)

    /**
     * Key events filtered by the accessibility service, the overlay windows never receive them.
     *
     * Given first to the [com.buzbuz.smartautoclicker.core.common.overlays.composable.OverlayKeyEventHandler]s of the fullscreen entry, then of the top entry, if they are
     * RESUMED. Then, back is consumed while a dialog is shown: with the menu, it goes to the visible application below.
     *
     * @return true if the event was consumed.
     */
    @MainThread
    fun onKeyEvent(event: KeyEvent): Boolean

    /** Keeps the floating menu at [position], in screen coordinates, until [unlockMenuPosition]. */
    fun lockMenuPosition(position: Point)

    fun unlockMenuPosition()
}
