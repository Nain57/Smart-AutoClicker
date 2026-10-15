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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

import org.junit.Assert.assertEquals
import org.junit.Test

class PixelSelectorGeometryTests {

    @Test
    fun `screen position is converted to the capture pixel below it`() {
        assertEquals(IntOffset(25, 50), screenPositionToPixel(Offset(50.5f, 101f), SCREEN_BOUNDS, CAPTURE_SIZE))
    }

    @Test
    fun `screen position out of the capture is kept in it`() {
        assertEquals(IntOffset(0, 199), screenPositionToPixel(Offset(-5f, 500f), SCREEN_BOUNDS, CAPTURE_SIZE))
    }

    @Test
    fun `pixel is converted to the screen position of its center`() {
        assertEquals(Offset(51f, 101f), pixelToScreenPosition(IntOffset(25, 50), SCREEN_BOUNDS, CAPTURE_SIZE))
    }

    @Test
    fun `magnifier is above or below the selection in portrait`() {
        val bounds = Size(1000f, 2000f)

        assertEquals(MagnifierPlacement.BOTTOM, getMagnifierPlacement(Offset(500f, 500f), bounds))
        assertEquals(MagnifierPlacement.TOP, getMagnifierPlacement(Offset(500f, 1500f), bounds))
    }

    @Test
    fun `magnifier is beside the selection in landscape`() {
        val bounds = Size(2000f, 1000f)

        assertEquals(MagnifierPlacement.END, getMagnifierPlacement(Offset(500f, 500f), bounds))
        assertEquals(MagnifierPlacement.START, getMagnifierPlacement(Offset(1500f, 500f), bounds))
    }

    @Test
    fun `selected pixel is at the center of the magnifier`() {
        val area = getMagnifierArea(MAGNIFIER_SIZE, IntOffset(50, 60), CAPTURE_SIZE, PIXEL_RATIO)

        assertEquals(26, area.pixelSize)
        assertEquals(IntRect(IntOffset(117, 117), IntSize(26, 26)), area.pixelArea(IntOffset(50, 60)))
    }

    @Test
    fun `magnifier displays the pixels around the selected one`() {
        val area = getMagnifierArea(MAGNIFIER_SIZE, IntOffset(50, 60), CAPTURE_SIZE, PIXEL_RATIO)

        assertEquals(IntRect(45, 55, 56, 66), area.visiblePixels)
        assertEquals(IntRect(IntOffset(-13, -13), IntSize(286, 286)), area.imageArea)
    }

    @Test
    fun `magnifier only displays the pixels of the capture`() {
        val area = getMagnifierArea(MAGNIFIER_SIZE, IntOffset(0, 0), CAPTURE_SIZE, PIXEL_RATIO)

        assertEquals(IntRect(0, 0, 6, 6), area.visiblePixels)
        assertEquals(IntRect(IntOffset(117, 117), IntSize(156, 156)), area.imageArea)
    }

    @Test
    fun `magnifier position is converted to the pixel displayed at it`() {
        val area = getMagnifierArea(MAGNIFIER_SIZE, IntOffset(50, 60), CAPTURE_SIZE, PIXEL_RATIO)

        assertEquals(IntOffset(50, 60), area.pixelAt(Offset(130f, 130f), CAPTURE_SIZE))
        assertEquals(IntOffset(45, 55), area.pixelAt(Offset(0f, 0f), CAPTURE_SIZE))
    }

    @Test
    fun `magnifier position out of the capture is kept in it`() {
        val area = getMagnifierArea(MAGNIFIER_SIZE, IntOffset(0, 0), CAPTURE_SIZE, PIXEL_RATIO)

        assertEquals(IntOffset(0, 0), area.pixelAt(Offset(0f, 0f), CAPTURE_SIZE))
    }
}

private val CAPTURE_SIZE = IntSize(100, 200)
private val SCREEN_BOUNDS = Size(200f, 400f)
private val MAGNIFIER_SIZE = Size(260f, 260f)
private const val PIXEL_RATIO = 0.1f
