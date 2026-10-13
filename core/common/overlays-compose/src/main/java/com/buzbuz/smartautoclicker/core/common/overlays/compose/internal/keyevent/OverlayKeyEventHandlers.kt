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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.keyevent

import android.view.KeyEvent

import androidx.compose.runtime.staticCompositionLocalOf

import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.OverlayKeyEventHandler

internal val LocalOverlayKeyEventHandlers = staticCompositionLocalOf<OverlayKeyEventHandlers> {
    error("No OverlayKeyEventHandlers provided: the composable is not displayed in an overlay window")
}

/** The [OverlayKeyEventHandler]s of a back stack entry. */
internal class OverlayKeyEventHandlers {

    private val handlers: MutableList<Handler> = mutableListOf()

    fun add(handler: Handler) {
        handlers.add(handler)
    }

    fun remove(handler: Handler) {
        handlers.remove(handler)
    }

    /**
     * Offer the first event of a key press to the handlers, from the most recently added one.
     *
     * @return the handler consuming the key press, to give the rest of it to, or null if none did. Once removed, the
     * handler no longer receives the events.
     */
    fun dispatchKeyPress(down: KeyEvent): ((KeyEvent) -> Unit)? {
        // Copy: a handler can be removed while handling the event
        val handler = handlers.toList().asReversed().firstOrNull { it.isEnabled && it.onKeyEvent(down) }
            ?: return null

        return { event -> if (handler in handlers) handler.onKeyEvent(event) }
    }

    class Handler(val onKeyEvent: (KeyEvent) -> Boolean) {
        var isEnabled: Boolean = true
    }
}
