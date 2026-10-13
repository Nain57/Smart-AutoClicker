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

import android.os.Build
import android.view.KeyEvent

import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class OverlayKeyEventHandlersTests {

    private val down = KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK)
    private val up = KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK)

    private lateinit var handlers: OverlayKeyEventHandlers

    @Before
    fun setUp() {
        handlers = OverlayKeyEventHandlers()
    }

    private fun recordingHandler(name: String, calls: MutableList<String>, consume: Boolean) =
        OverlayKeyEventHandlers.Handler { calls.add(name); consume }

    @Test
    fun `no handlers does not consume`() {
        assertNull(handlers.dispatchKeyPress(down))
    }

    @Test
    fun `last added handler is called first`() {
        val calls = mutableListOf<String>()
        handlers.add(recordingHandler("first", calls, consume = true))
        handlers.add(recordingHandler("second", calls, consume = true))

        assertNotNull(handlers.dispatchKeyPress(down))
        assertEquals(listOf("second"), calls)
    }

    @Test
    fun `not consumed key press is offered to the previous handlers`() {
        val calls = mutableListOf<String>()
        handlers.add(recordingHandler("first", calls, consume = false))
        handlers.add(recordingHandler("second", calls, consume = false))

        assertNull(handlers.dispatchKeyPress(down))
        assertEquals(listOf("second", "first"), calls)
    }

    @Test
    fun `disabled handler is skipped`() {
        val calls = mutableListOf<String>()
        handlers.add(recordingHandler("first", calls, consume = true))
        handlers.add(recordingHandler("second", calls, consume = true).apply { isEnabled = false })

        handlers.dispatchKeyPress(down)

        assertEquals(listOf("first"), calls)
    }

    @Test
    fun `consumer receives the rest of the key press`() {
        val events = mutableListOf<KeyEvent>()
        handlers.add(OverlayKeyEventHandlers.Handler { events.add(it); true })

        handlers.dispatchKeyPress(down)?.invoke(up)

        assertEquals(listOf(down, up), events)
    }

    @Test
    fun `removed handler no longer receives the rest of the key press`() {
        val events = mutableListOf<KeyEvent>()
        val handler = OverlayKeyEventHandlers.Handler { events.add(it); true }
        handlers.add(handler)

        val consumer = handlers.dispatchKeyPress(down)
        handlers.remove(handler)
        consumer?.invoke(up)

        assertEquals(listOf(down), events)
    }

    @Test
    fun `handler can remove itself while handling`() {
        lateinit var handler: OverlayKeyEventHandlers.Handler
        handler = OverlayKeyEventHandlers.Handler { handlers.remove(handler); true }
        handlers.add(handler)

        assertNotNull(handlers.dispatchKeyPress(down))
        assertNull(handlers.dispatchKeyPress(down))
    }
}
