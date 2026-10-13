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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class KeyPressDispatcherTests {

    private val offeredEvents = mutableListOf<KeyEvent>()
    private val consumedEvents = mutableListOf<KeyEvent>()
    private var consumedKeyCodes: Set<Int> = emptySet()

    private lateinit var dispatcher: KeyPressDispatcher

    @Before
    fun setUp() {
        dispatcher = KeyPressDispatcher { down ->
            offeredEvents.add(down)
            if (down.keyCode in consumedKeyCodes) consumedEvents::add else null
        }
    }

    private fun down(keyCode: Int, repeat: Int = 0) =
        KeyEvent(0, 0, KeyEvent.ACTION_DOWN, keyCode, repeat)

    private fun up(keyCode: Int) =
        KeyEvent(0, 0, KeyEvent.ACTION_UP, keyCode, 0)

    @Test
    fun `consumed key press gives all its events to the consumer`() {
        consumedKeyCodes = setOf(KeyEvent.KEYCODE_VOLUME_DOWN)
        val events = listOf(
            down(KeyEvent.KEYCODE_VOLUME_DOWN),
            down(KeyEvent.KEYCODE_VOLUME_DOWN, repeat = 1),
            up(KeyEvent.KEYCODE_VOLUME_DOWN),
        )

        events.forEach { assertTrue(dispatcher.dispatch(it)) }

        assertEquals(events.take(1), offeredEvents)
        assertEquals(events.drop(1), consumedEvents)
    }

    @Test
    fun `not consumed key press is not consumed until its end`() {
        assertFalse(dispatcher.dispatch(down(KeyEvent.KEYCODE_BACK)))
        consumedKeyCodes = setOf(KeyEvent.KEYCODE_BACK)

        assertFalse(dispatcher.dispatch(down(KeyEvent.KEYCODE_BACK, repeat = 1)))
        assertFalse(dispatcher.dispatch(up(KeyEvent.KEYCODE_BACK)))
        assertEquals(1, offeredEvents.size)
        assertTrue(consumedEvents.isEmpty())
    }

    @Test
    fun `key presses of different keys are independent`() {
        consumedKeyCodes = setOf(KeyEvent.KEYCODE_VOLUME_DOWN)

        assertTrue(dispatcher.dispatch(down(KeyEvent.KEYCODE_VOLUME_DOWN)))
        assertFalse(dispatcher.dispatch(down(KeyEvent.KEYCODE_VOLUME_UP)))
        assertFalse(dispatcher.dispatch(up(KeyEvent.KEYCODE_VOLUME_UP)))
        assertTrue(dispatcher.dispatch(up(KeyEvent.KEYCODE_VOLUME_DOWN)))
    }

    @Test
    fun `clear drops the key presses in progress`() {
        consumedKeyCodes = setOf(KeyEvent.KEYCODE_BACK)
        dispatcher.dispatch(down(KeyEvent.KEYCODE_BACK))

        dispatcher.clear()

        assertFalse(dispatcher.dispatch(up(KeyEvent.KEYCODE_BACK)))
        assertTrue(consumedEvents.isEmpty())
    }
}
