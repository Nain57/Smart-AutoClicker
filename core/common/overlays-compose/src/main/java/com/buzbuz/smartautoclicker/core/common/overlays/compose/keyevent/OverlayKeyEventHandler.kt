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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.keyevent

import android.view.KeyEvent

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Receives the key events filtered by the accessibility service, while the destination it is composed in is the top
 * of the back stack and is displayed, show animations completed (RESUMED). The overlay windows never receive key events
 * themselves.
 *
 * The most recently composed handler is called first. Returning true for an [KeyEvent.ACTION_DOWN] consumes the whole
 * key press: this handler then receives its repeated [KeyEvent.ACTION_DOWN] and its [KeyEvent.ACTION_UP], and they are
 * consumed whatever it returns. Other handlers, and the default behaviour, don't receive any of them.
 *
 * When no handler consumes the back key, a dialog goes back and a menu lets it reach the application below. To
 * override back in a dialog, prefer BackHandler: it also receives the back gesture, which is not a key event.
 *
 * @param enabled false to ignore the new key presses. A key press already consumed is still received until its end.
 * @param onKeyEvent true to consume the key event.
 */
@Composable
fun OverlayKeyEventHandler(enabled: Boolean = true, onKeyEvent: (KeyEvent) -> Boolean) {
    val handlers = LocalOverlayKeyEventHandlers.current
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)
    val handler = remember { OverlayKeyEventHandlers.Handler { event -> currentOnKeyEvent(event) } }

    SideEffect { handler.isEnabled = enabled }
    DisposableEffect(handlers, handler) {
        handlers.add(handler)
        onDispose { handlers.remove(handler) }
    }
}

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
