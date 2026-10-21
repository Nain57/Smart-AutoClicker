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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable

import android.view.MotionEvent

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInteropFilter

import com.buzbuz.smartautoclicker.core.common.designsystem.components.overlay.OverlayMenuButton
import com.buzbuz.smartautoclicker.core.common.overlays.compose.LocalOverlayMenuWindow
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayMenuWindow

/**
 * Drags the menu window it is displayed in. Hidden while the menu position is locked, as for the View based menus.
 *
 * Only usable in the content of a MenuDestination.
 *
 * @param enabled false to display the button as disabled, ignoring the drags.
 */
@Composable
fun OverlayMenuMoveButton(
    @DrawableRes icon: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val window = LocalOverlayMenuWindow.current
    if (window.isPositionLocked) return

    OverlayMenuButton(
        icon = icon,
        contentDescription = contentDescription,
        modifier = if (enabled) modifier.moveMenuWindowOnDrag(window) else modifier,
        enabled = enabled,
    )
}

/**
 * The pointer positions given by Compose are local to the window, and the window moves under the finger: use the raw
 * screen positions of the MotionEvents to compute the deltas instead.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Modifier.moveMenuWindowOnDrag(window: OverlayMenuWindow): Modifier {
    val lastRawPosition = remember { FloatArray(2) }

    return pointerInteropFilter { event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastRawPosition[0] = event.rawX
                lastRawPosition[1] = event.rawY
                true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - lastRawPosition[0]).toInt()
                val dy = (event.rawY - lastRawPosition[1]).toInt()
                if (dx != 0 || dy != 0) {
                    // Only consume the integer part, or slow drags would never move the window
                    lastRawPosition[0] += dx
                    lastRawPosition[1] += dy
                    window.moveBy(dx, dy)
                }
                true
            }

            else -> false
        }
    }
}
