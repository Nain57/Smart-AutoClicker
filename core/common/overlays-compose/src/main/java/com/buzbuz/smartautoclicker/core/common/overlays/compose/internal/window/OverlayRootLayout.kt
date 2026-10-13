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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.window

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.widget.FrameLayout

/**
 * Root view of the overlay windows, dropping the touches while [isInputEnabled] is false: the content must not be
 * clicked during its show and hide animations.
 *
 * A gesture is accepted or dropped as a whole, from its first event. A gesture still in progress when the input is
 * disabled is cancelled for the content, and the rest of it is dropped: a click is never completed in a content that
 * started to hide.
 *
 * Dropped touches are consumed: the window is touchable, they must not reach the content below it.
 */
@SuppressLint("ViewConstructor") // Only created from code
internal open class OverlayRootLayout(
    context: Context,
    private val isInputEnabled: () -> Boolean,
) : FrameLayout(context) {

    private var isGestureAccepted: Boolean = false

    final override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            isGestureAccepted = isInputEnabled()
        } else if (isGestureAccepted && !isInputEnabled()) {
            isGestureAccepted = false
            val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
            dispatchAcceptedTouchEvent(cancel)
            cancel.recycle()
        }

        return if (isGestureAccepted) dispatchAcceptedTouchEvent(event) else true
    }

    /** The touch events of the accepted gestures. */
    protected open fun dispatchAcceptedTouchEvent(event: MotionEvent): Boolean =
        super.dispatchTouchEvent(event)
}
