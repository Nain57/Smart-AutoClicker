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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaSelectorHintsTests {

    @Test
    fun `all hints only show the arrows outside of the selection`() {
        val hints = getHints(AreaSelectorGesture.entries.toSet())

        assertEquals(
            listOf(
                hint(AreaSelectorHintIcon.LEFT, Offset(165f, 400f)),
                hint(AreaSelectorHintIcon.UP, Offset(400f, 265f)),
                hint(AreaSelectorHintIcon.RIGHT, Offset(635f, 400f)),
                hint(AreaSelectorHintIcon.DOWN, Offset(400f, 535f)),
                hint(AreaSelectorHintIcon.MOVE, Offset(400f, 400f)),
            ),
            hints,
        )
    }

    @Test
    fun `resize hint shows both arrows`() {
        assertEquals(
            listOf(
                hint(AreaSelectorHintIcon.UP, Offset(400f, 265f)),
                hint(AreaSelectorHintIcon.DOWN, Offset(400f, 335f)),
            ),
            getHints(setOf(AreaSelectorGesture.RESIZE_TOP)),
        )
        assertEquals(
            listOf(
                hint(AreaSelectorHintIcon.LEFT, Offset(565f, 400f)),
                hint(AreaSelectorHintIcon.RIGHT, Offset(635f, 400f)),
            ),
            getHints(setOf(AreaSelectorGesture.RESIZE_RIGHT)),
        )
    }

    @Test
    fun `arrows outside of the bounds are hidden`() {
        val hints = getHints(setOf(AreaSelectorGesture.RESIZE_TOP), selection = Rect(200f, 10f, 600f, 500f))

        assertEquals(listOf(hint(AreaSelectorHintIcon.DOWN, Offset(400f, 45f))), hints)
    }

    @Test
    fun `hints not fitting in a small selection are hidden`() {
        val hints = getHints(
            setOf(AreaSelectorGesture.MOVE, AreaSelectorGesture.RESIZE_LEFT),
            selection = Rect(200f, 200f, 220f, 220f),
        )

        assertTrue(hints.none { it.icon == AreaSelectorHintIcon.MOVE || it.icon == AreaSelectorHintIcon.RIGHT })
        assertEquals(listOf(hint(AreaSelectorHintIcon.LEFT, Offset(165f, 210f))), hints)
    }

    @Test
    fun `pinch hint is shown above the selection with all hints`() {
        val hints = getHints(AreaSelectorGesture.entries.toSet(), pinchIconMargin = PINCH_ICON_MARGIN)

        assertEquals(hint(AreaSelectorHintIcon.PINCH, Offset(400f, 200f)), hints.last())
    }

    @Test
    fun `pinch hint is not shown with a single gesture hint`() {
        val hints = getHints(setOf(AreaSelectorGesture.MOVE), pinchIconMargin = PINCH_ICON_MARGIN)

        assertTrue(hints.none { it.icon == AreaSelectorHintIcon.PINCH })
    }

    @Test
    fun `pinch hint is not shown without margin`() {
        val hints = getHints(AreaSelectorGesture.entries.toSet())

        assertTrue(hints.none { it.icon == AreaSelectorHintIcon.PINCH })
    }

    @Test
    fun `pinch hint outside of the bounds is hidden`() {
        val hints = getHints(
            AreaSelectorGesture.entries.toSet(),
            selection = Rect(200f, 50f, 600f, 500f),
            pinchIconMargin = PINCH_ICON_MARGIN,
        )

        assertTrue(hints.none { it.icon == AreaSelectorHintIcon.PINCH })
    }

    private fun getHints(gestures: Set<AreaSelectorGesture>, selection: Rect = SELECTION, pinchIconMargin: Float? = null) =
        getAreaSelectorHints(
            selection = selection,
            bounds = BOUNDS,
            shownGestures = gestures,
            iconSize = ICON_SIZE,
            iconMargin = ICON_MARGIN,
            pinchIconMargin = pinchIconMargin,
        )

    private fun hint(icon: AreaSelectorHintIcon, center: Offset) =
        AreaSelectorHint(icon, Rect(center = center, radius = ICON_SIZE / 2))
}

private val BOUNDS = Rect(0f, 0f, 1000f, 2000f)
private val SELECTION = Rect(200f, 300f, 600f, 500f)
private const val ICON_SIZE = 30f
private const val ICON_MARGIN = 20f
private const val PINCH_ICON_MARGIN = 100f
