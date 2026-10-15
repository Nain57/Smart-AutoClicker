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

/** The icons showing the user how to move and resize an area selector. */
internal enum class AreaSelectorHintIcon {
    MOVE,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    PINCH,
}

internal data class AreaSelectorHint(
    val icon: AreaSelectorHintIcon,
    val bounds: Rect,
)

/**
 * Get the hints to display around the [selection].
 *
 * A resize hint is a pair of arrows on each side of its border. When all the hints are displayed, only the arrows
 * outside of the selection are kept, to avoid cluttering it. A hint not fitting in its area (the selection for the
 * arrows inside of it, the [bounds] for the others) is not displayed.
 *
 * @param shownGestures the gestures to display the hints of.
 * @param iconSize the size of a hint icon.
 * @param iconMargin the distance between a resize arrow and the border.
 * @param pinchIconMargin the distance between the top of the selection and the center of the pinch hint, shown with
 *                        all the hints only. Null if the content below the selector can't be zoomed.
 */
internal fun getAreaSelectorHints(
    selection: Rect,
    bounds: Rect,
    shownGestures: Set<AreaSelectorGesture>,
    iconSize: Float,
    iconMargin: Float,
    pinchIconMargin: Float? = null,
): List<AreaSelectorHint> {
    val allShown = shownGestures.size == AreaSelectorGesture.entries.size
    val arrowOffset = iconMargin + iconSize / 2

    return buildList {
        fun addHint(icon: AreaSelectorHintIcon, center: Offset, isInSelection: Boolean, isHidden: Boolean = false) {
            if (isHidden) return

            val hintBounds = Rect(center = center, radius = iconSize / 2)
            if (!(if (isInSelection) selection else bounds).containsRect(hintBounds)) return
            add(AreaSelectorHint(icon, hintBounds))
        }

        val centerX = selection.center.x
        val centerY = selection.center.y
        shownGestures.forEach { gesture ->
            when (gesture) {
                AreaSelectorGesture.MOVE ->
                    addHint(AreaSelectorHintIcon.MOVE, selection.center, isInSelection = true)

                AreaSelectorGesture.RESIZE_TOP -> {
                    val top = selection.top
                    addHint(AreaSelectorHintIcon.UP, Offset(centerX, top - arrowOffset), isInSelection = false)
                    addHint(AreaSelectorHintIcon.DOWN, Offset(centerX, top + arrowOffset), true, isHidden = allShown)
                }

                AreaSelectorGesture.RESIZE_BOTTOM -> {
                    val bottom = selection.bottom
                    addHint(AreaSelectorHintIcon.UP, Offset(centerX, bottom - arrowOffset), true, isHidden = allShown)
                    addHint(AreaSelectorHintIcon.DOWN, Offset(centerX, bottom + arrowOffset), isInSelection = false)
                }

                AreaSelectorGesture.RESIZE_LEFT -> {
                    val left = selection.left
                    addHint(AreaSelectorHintIcon.LEFT, Offset(left - arrowOffset, centerY), isInSelection = false)
                    addHint(AreaSelectorHintIcon.RIGHT, Offset(left + arrowOffset, centerY), true, isHidden = allShown)
                }

                AreaSelectorGesture.RESIZE_RIGHT -> {
                    val right = selection.right
                    addHint(AreaSelectorHintIcon.LEFT, Offset(right - arrowOffset, centerY), true, isHidden = allShown)
                    addHint(AreaSelectorHintIcon.RIGHT, Offset(right + arrowOffset, centerY), isInSelection = false)
                }
            }
        }

        if (allShown && pinchIconMargin != null) {
            addHint(AreaSelectorHintIcon.PINCH, Offset(centerX, selection.top - pinchIconMargin), isInSelection = false)
        }
    }
}

private fun Rect.containsRect(other: Rect): Boolean =
    other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom
