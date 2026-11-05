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
package com.buzbuz.smartautoclicker.core.common.overlays.compose

import androidx.compose.runtime.staticCompositionLocalOf

/** Gives the menus control over the window they are displayed in. */
interface OverlayMenuWindow {
    /** Move the window. Must be done on the window, as it wraps its content: an offset modifier would be clipped. */
    fun moveBy(dx: Int, dy: Int)

    /** True while the position is locked by OverlayMenuPositionDataSource.lockPosition: the window can't be moved. */
    val isPositionLocked: Boolean
}

val LocalOverlayMenuWindow = staticCompositionLocalOf<OverlayMenuWindow> {
    error("No OverlayMenuWindow provided: the composable is not displayed in a menu window")
}
