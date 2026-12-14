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
package com.buzbuz.smartautoclicker.core.common.overlays.navigation

import android.content.res.Configuration

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

/**
 * The position of a menu window until the user moves it, see [MenuDestination.defaultMenuPosition].
 *
 * Computed again each time the size of the menu changes. The window is then kept inside [safeArea][getPosition].
 */
fun interface MenuDefaultPosition {

    /**
     * @param safeArea the area of the display not covered by the display cutout and the system bars, in pixels.
     * @param menuSize the size of the menu window, in pixels.
     * @param orientation the orientation of the display, one of the Configuration.ORIENTATION_* values.
     *
     * @return the position of the top left corner of the menu window, in pixels, in the display coordinates.
     */
    fun getPosition(safeArea: IntRect, menuSize: IntSize, orientation: Int): IntOffset

    companion object {

        /** Against the left edge, right above the vertical center. */
        val Left: MenuDefaultPosition = MenuDefaultPosition { safeArea, menuSize, _ ->
            IntOffset(
                x = safeArea.left,
                y = safeArea.center.y - menuSize.height,
            )
        }

        /**
         * In landscape, against the right edge and vertically centered: opposite to the item brief panel, which is on
         * the left. As [Left] in portrait.
         */
        val RightInLandscape: MenuDefaultPosition = MenuDefaultPosition { safeArea, menuSize, orientation ->
            if (orientation != Configuration.ORIENTATION_LANDSCAPE) {
                return@MenuDefaultPosition Left.getPosition(safeArea, menuSize, orientation)
            }

            IntOffset(
                x = safeArea.right - menuSize.width,
                y = safeArea.center.y - menuSize.height / 2,
            )
        }
    }
}
