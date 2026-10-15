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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.selector

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AreaSelectorStateTests {

    private lateinit var state: AreaSelectorState

    @Before
    fun setUp() {
        state = AreaSelectorState(INITIAL_AREA, MINIMAL_SIZE)
        state.setBounds(BOUNDS)
    }

    @Test
    fun `initial area is selected`() {
        assertEquals(INITIAL_AREA, state.selectedArea)
        assertNull(state.currentGesture)
    }

    @Test
    fun `initial area is cropped to the bounds`() {
        state = AreaSelectorState(Rect(900f, 1900f, 1200f, 2200f), MINIMAL_SIZE)
        state.setBounds(BOUNDS)

        assertEquals(Rect(900f, 1900f, 1000f, 2000f), state.selectedArea)
    }

    @Test
    fun `initial area outside of the bounds is moved into them`() {
        state = AreaSelectorState(Rect(1500f, 100f, 1700f, 300f), MINIMAL_SIZE)
        state.setBounds(BOUNDS)

        assertEquals(Rect(800f, 100f, 1000f, 300f), state.selectedArea)
    }

    @Test
    fun `touch in the selection starts a move`() {
        assertTrue(state.startGesture(INITIAL_AREA.center, HANDLE_SIZE))
        assertEquals(AreaSelectorGesture.MOVE, state.currentGesture)
    }

    @Test
    fun `touch outside of the selection and its handles starts nothing`() {
        assertFalse(state.startGesture(Offset(10f, 10f), HANDLE_SIZE))
        assertNull(state.currentGesture)
    }

    @Test
    fun `touch around the borders starts their resize`() {
        val center = INITIAL_AREA.center
        val expected = mapOf(
            Offset(INITIAL_AREA.left - 10f, center.y) to AreaSelectorGesture.RESIZE_LEFT,
            Offset(center.x, INITIAL_AREA.top - 10f) to AreaSelectorGesture.RESIZE_TOP,
            Offset(INITIAL_AREA.right + 10f, center.y) to AreaSelectorGesture.RESIZE_RIGHT,
            Offset(center.x, INITIAL_AREA.bottom + 10f) to AreaSelectorGesture.RESIZE_BOTTOM,
        )

        expected.forEach { (position, gesture) ->
            assertTrue(state.startGesture(position, HANDLE_SIZE))
            assertEquals(gesture, state.currentGesture)
            state.endGesture()
        }
    }

    @Test
    fun `touch just inside a border of a big selection starts its resize`() {
        assertTrue(state.startGesture(Offset(INITIAL_AREA.left + 5f, INITIAL_AREA.center.y), HANDLE_SIZE))
        assertEquals(AreaSelectorGesture.RESIZE_LEFT, state.currentGesture)
    }

    @Test
    fun `touch just inside a border of a small selection starts a move`() {
        val smallArea = Rect(100f, 100f, 140f, 140f)
        state = AreaSelectorState(smallArea, Size(10f, 10f))
        state.setBounds(BOUNDS)

        assertTrue(state.startGesture(Offset(smallArea.left + 5f, smallArea.center.y), HANDLE_SIZE))
        assertEquals(AreaSelectorGesture.MOVE, state.currentGesture)
    }

    @Test
    fun `move translates the selection`() {
        state.startGesture(INITIAL_AREA.center, HANDLE_SIZE)
        state.onGestureMoved(Offset(50f, -20f))

        assertEquals(INITIAL_AREA.translate(50f, -20f), state.selectedArea)
    }

    @Test
    fun `move is stopped at the bounds`() {
        state.startGesture(INITIAL_AREA.center, HANDLE_SIZE)
        state.onGestureMoved(Offset(-1000f, 5000f))

        assertEquals(Rect(0f, 1800f, 400f, 2000f), state.selectedArea)
    }

    @Test
    fun `resize moves only the border`() {
        state.startGesture(Offset(INITIAL_AREA.right + 10f, INITIAL_AREA.center.y), HANDLE_SIZE)
        state.onGestureMoved(Offset(100f, 30f))

        assertEquals(INITIAL_AREA.copy(right = INITIAL_AREA.right + 100f), state.selectedArea)
    }

    @Test
    fun `resize is stopped at the minimal size`() {
        state.startGesture(Offset(INITIAL_AREA.left - 10f, INITIAL_AREA.center.y), HANDLE_SIZE)
        state.onGestureMoved(Offset(1000f, 0f))

        assertEquals(INITIAL_AREA.copy(left = INITIAL_AREA.right - MINIMAL_SIZE.width), state.selectedArea)
    }

    @Test
    fun `resize is stopped at the bounds`() {
        state.startGesture(Offset(INITIAL_AREA.center.x, INITIAL_AREA.top - 10f), HANDLE_SIZE)
        state.onGestureMoved(Offset(0f, -1000f))

        assertEquals(INITIAL_AREA.copy(top = 0f), state.selectedArea)
    }

    @Test
    fun `moves without gesture are ignored`() {
        state.onGestureMoved(Offset(50f, 50f))

        assertEquals(INITIAL_AREA, state.selectedArea)
    }

    @Test
    fun `moves after the gesture end are ignored`() {
        state.startGesture(INITIAL_AREA.center, HANDLE_SIZE)
        state.endGesture()
        state.onGestureMoved(Offset(50f, 50f))

        assertNull(state.currentGesture)
        assertEquals(INITIAL_AREA, state.selectedArea)
    }

    @Test
    fun `moves before the bounds are known are ignored`() {
        state = AreaSelectorState(INITIAL_AREA, MINIMAL_SIZE)
        state.startGesture(INITIAL_AREA.center, HANDLE_SIZE)
        state.onGestureMoved(Offset(50f, 50f))

        assertEquals(INITIAL_AREA, state.selectedArea)
    }

    @Test
    fun `smaller bounds crop the selection`() {
        state.setBounds(Rect(0f, 0f, 500f, 500f))

        assertEquals(Rect(200f, 300f, 500f, 500f), state.selectedArea)
    }
}

private val BOUNDS = Rect(0f, 0f, 1000f, 2000f)
private val INITIAL_AREA = Rect(200f, 300f, 600f, 500f)
private val MINIMAL_SIZE = Size(100f, 50f)
private const val HANDLE_SIZE = 50f
