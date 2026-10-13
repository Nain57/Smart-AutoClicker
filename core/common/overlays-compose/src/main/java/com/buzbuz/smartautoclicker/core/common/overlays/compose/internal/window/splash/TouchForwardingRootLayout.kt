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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.splash

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent

import com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window.OverlayRootLayout

/** Gives the accepted touch events to the [TouchForwarder] before the content. */
@SuppressLint("ViewConstructor") // Only created from code
internal class TouchForwardingRootLayout(
    context: Context,
    isInputEnabled: () -> Boolean,
    private val touchForwarder: TouchForwarder,
) : OverlayRootLayout(context, isInputEnabled) {

    override fun dispatchAcceptedTouchEvent(event: MotionEvent): Boolean =
        touchForwarder.onTouchEvent(event) || super.dispatchAcceptedTouchEvent(event)
}