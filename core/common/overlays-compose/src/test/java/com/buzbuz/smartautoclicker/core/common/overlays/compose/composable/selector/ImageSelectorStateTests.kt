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
import androidx.compose.ui.unit.IntRect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ImageSelectorStateTests {

    private lateinit var state: ImageSelectorState

    @Before
    fun setUp() {
        state = ImageSelectorState(CAPTURE_SIZE, DEFAULT_SELECTION_SIZE, ZOOM_RANGE)
        state.setBounds(BOUNDS)
        state.selector.setBounds(BOUNDS)
    }

    @Test
    fun `capture is initially displayed fullscreen`() {
        assertEquals(1f, state.zoomLevel)
        assertEquals(BOUNDS, state.captureArea)
    }

    @Test
    fun `selection is initially centered with the default size`() {
        assertEquals(Rect(400f, 900f, 600f, 1100f), state.selector.selectedArea)
        assertTrue(state.isSelectionValid)
    }

    @Test
    fun `selected capture area at zoom 1 is the selection`() {
        assertEquals(IntRect(400, 900, 600, 1100), state.getSelectedCaptureArea())
    }

    @Test
    fun `zoom in scales the capture around the pivot`() {
        state.zoomTo(2f, pivot = Offset(500f, 1000f))

        assertEquals(2f, state.zoomLevel)
        assertEquals(Rect(-500f, -1000f, 1500f, 3000f), state.captureArea)
    }

    @Test
    fun `zoom out below 1 keeps the capture centered on the screen`() {
        state.zoomTo(0.5f, pivot = Offset(0f, 0f))

        assertEquals(Rect(250f, 500f, 750f, 1500f), state.captureArea)
    }

    @Test
    fun `zoom is kept in the allowed range`() {
        state.zoomTo(100f)
        assertEquals(ZOOM_RANGE.endInclusive, state.zoomLevel)

        state.zoomTo(0.01f)
        assertEquals(ZOOM_RANGE.start, state.zoomLevel)
    }

    @Test
    fun `selected capture area is converted to capture pixels when zoomed`() {
        state.zoomTo(2f, pivot = Offset(500f, 1000f))

        // Selection 400..600 x 900..1100 on a capture displayed from -500, -1000, twice bigger
        assertEquals(IntRect(450, 950, 550, 1050), state.getSelectedCaptureArea())
    }

    @Test
    fun `move translates the capture`() {
        state.moveCaptureBy(Offset(100f, -200f))

        assertEquals(Rect(100f, -200f, 1100f, 1800f), state.captureArea)
        assertEquals(IntRect(300, 1100, 500, 1300), state.getSelectedCaptureArea())
    }

    @Test
    fun `move taking the capture too far away is ignored`() {
        state.moveCaptureBy(Offset(900f, 0f))
        assertEquals(BOUNDS, state.captureArea)

        state.moveCaptureBy(Offset(-900f, 0f))
        assertEquals(BOUNDS, state.captureArea)

        state.moveCaptureBy(Offset(0f, 1700f))
        assertEquals(BOUNDS, state.captureArea)

        state.moveCaptureBy(Offset(0f, -1700f))
        assertEquals(BOUNDS, state.captureArea)
    }

    @Test
    fun `selected capture area is cropped to the capture`() {
        state.moveCaptureBy(Offset(500f, 0f))

        // Only the right half of the selection is over the capture, at its left border
        assertEquals(IntRect(0, 900, 100, 1100), state.getSelectedCaptureArea())
    }

    @Test
    fun `selection barely over the capture is not valid`() {
        state.moveCaptureBy(Offset(560f, 0f))

        assertFalse(state.isSelectionValid)
        assertNull(state.getSelectedCaptureArea())
    }

    @Test
    fun `minimal selection size depends on the capture size`() {
        state.selector.startGesture(Offset(395f, 1000f), HANDLE_SIZE)
        state.selector.onGestureMoved(Offset(1000f, 0f))
        state.selector.endGesture()

        assertEquals(Rect(500f, 900f, 600f, 1100f), state.selector.selectedArea)
    }
}

private val CAPTURE_SIZE = Size(1000f, 2000f)
private val BOUNDS = Rect(Offset.Zero, CAPTURE_SIZE)
private val DEFAULT_SELECTION_SIZE = Size(200f, 200f)
private val ZOOM_RANGE = 0.5f..4f
private const val HANDLE_SIZE = 30f
