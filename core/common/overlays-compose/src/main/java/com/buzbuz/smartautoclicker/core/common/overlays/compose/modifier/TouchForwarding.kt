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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.modifier

import androidx.compose.ui.Modifier

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash.ForwardTouchesElement

/**
 * Forwards the gestures starting in the bounds of this element to the overlay window below the fullscreen one, at the
 * position of the gesture: the dialog window, the menu window, or the window of its ScreenOverlay. The whole gesture
 * is forwarded, as real touch events: the content below handles it as any other touch (ripple, long press, drag...).
 *
 * A gesture starting where no overlay window is displayed below is not forwarded, and is handled by the fullscreen
 * window. Touches can't be forwarded to other applications.
 *
 * Only usable in the content of a FullscreenDestination. If several elements are under the gesture, the last attached
 * one forwards it.
 *
 * @param onGestureEnd called at the end of each forwarded gesture, with true if it was completed (the last pointer was
 * released), false if it was cancelled.
 */
fun Modifier.forwardTouchesToWindowsBelow(onGestureEnd: (isCompleted: Boolean) -> Unit = {}): Modifier =
    this then ForwardTouchesElement(onGestureEnd)
