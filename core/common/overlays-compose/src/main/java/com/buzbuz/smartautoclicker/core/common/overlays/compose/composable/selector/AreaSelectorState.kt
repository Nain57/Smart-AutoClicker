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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size

import kotlin.math.max
import kotlin.math.min

/** The gestures of the user on an area selector. The order is the priority when their touch areas overlap. */
enum class AreaSelectorGesture {
    RESIZE_LEFT,
    RESIZE_TOP,
    RESIZE_RIGHT,
    RESIZE_BOTTOM,
    MOVE,
}

/**
 * The state is saved: it is kept while its destination is below another one in the back stack, as a tip.
 *
 * @param initialArea the area selected when the selector is displayed, in screen positions.
 * @param minimalSize the minimal size of the selected area.
 */
@Composable
fun rememberAreaSelectorState(initialArea: Rect, minimalSize: Size): AreaSelectorState =
    rememberSaveable(initialArea, minimalSize, saver = AreaSelectorState.saver(minimalSize)) {
        AreaSelectorState(initialArea, minimalSize)
    }

/**
 * The area selected by the user on an [AreaSelectorScreenOverlay], moved and resized by touching it.
 *
 * @param initialArea the area selected before any user interaction.
 * @param minimalSize the minimal size of the selected area.
 */
@Stable
class AreaSelectorState internal constructor(
    initialArea: Rect,
    private val minimalSize: Size,
    initialShowAnimationCompleted: Boolean,
) {

    constructor(initialArea: Rect, minimalSize: Size) : this(initialArea, minimalSize, false)

    /** True once the selector has been shown with all its hints, see [rememberAreaSelectorAnimation]. */
    internal var isShowAnimationCompleted: Boolean = initialShowAnimationCompleted
        private set

    internal fun onShowAnimationCompleted() {
        isShowAnimationCompleted = true
    }

    /** The area currently selected, kept within the bounds once they are known. */
    var selectedArea: Rect by mutableStateOf(initialArea)
        private set

    /** The gesture currently executed by the user, null if there is none. */
    var currentGesture: AreaSelectorGesture? by mutableStateOf(null)
        private set

    /** The area the selection must stay in. Null until the selector is laid out. */
    private var bounds: Rect? = null

    fun setBounds(newBounds: Rect) {
        bounds = newBounds
        selectedArea = selectedArea.keptIn(newBounds)
    }

    /**
     * Start a new gesture.
     *
     * @param position the position of the touch starting the gesture.
     * @param handleSize the size of the touch area around the borders of the selection to resize it.
     * @return true if the touch starts a gesture on the selector, false if it is outside of it.
     */
    fun startGesture(position: Offset, handleSize: Float): Boolean {
        currentGesture = AreaSelectorGesture.entries.firstOrNull { gesture ->
            gesture.touchArea(selectedArea, handleSize).contains(position)
        }
        return currentGesture != null
    }

    /** Apply the move of the touch of the [currentGesture] to the selection. */
    fun onGestureMoved(delta: Offset) {
        val gesture = currentGesture ?: return
        val maxArea = bounds ?: return
        val area = selectedArea

        selectedArea = when (gesture) {
            AreaSelectorGesture.RESIZE_LEFT ->
                area.copy(left = max(maxArea.left, min(area.left + delta.x, area.right - minimalSize.width)))
            AreaSelectorGesture.RESIZE_TOP ->
                area.copy(top = max(maxArea.top, min(area.top + delta.y, area.bottom - minimalSize.height)))
            AreaSelectorGesture.RESIZE_RIGHT ->
                area.copy(right = min(maxArea.right, max(area.right + delta.x, area.left + minimalSize.width)))
            AreaSelectorGesture.RESIZE_BOTTOM ->
                area.copy(bottom = min(maxArea.bottom, max(area.bottom + delta.y, area.top + minimalSize.height)))
            AreaSelectorGesture.MOVE -> area.translate(
                translateX = max(maxArea.left - area.left, min(delta.x, maxArea.right - area.right)),
                translateY = max(maxArea.top - area.top, min(delta.y, maxArea.bottom - area.bottom)),
            )
        }
    }

    fun endGesture() {
        currentGesture = null
    }

    internal companion object {

        fun saver(minimalSize: Size): Saver<AreaSelectorState, Any> = listSaver(
            save = { state ->
                with(state.selectedArea) { listOf(state.isShowAnimationCompleted, left, top, right, bottom) }
            },
            restore = { values ->
                AreaSelectorState(
                    initialArea = Rect(values[1] as Float, values[2] as Float, values[3] as Float, values[4] as Float),
                    minimalSize = minimalSize,
                    initialShowAnimationCompleted = values[0] as Boolean,
                )
            },
        )
    }
}

/** @return the area to touch to start this gesture on the [selection]. */
internal fun AreaSelectorGesture.touchArea(selection: Rect, handleSize: Float): Rect {
    // On a small selection, the resize handles are kept outside, letting the move gesture inside
    val innerHandleSize =
        if (selection.width > handleSize && selection.height > handleSize) handleSize / INNER_HANDLE_RATIO
        else 0f

    return when (this) {
        AreaSelectorGesture.RESIZE_LEFT ->
            Rect(selection.left - handleSize, selection.top, selection.left + innerHandleSize, selection.bottom)
        AreaSelectorGesture.RESIZE_TOP ->
            Rect(selection.left, selection.top - handleSize, selection.right, selection.top + innerHandleSize)
        AreaSelectorGesture.RESIZE_RIGHT ->
            Rect(selection.right - innerHandleSize, selection.top, selection.right + handleSize, selection.bottom)
        AreaSelectorGesture.RESIZE_BOTTOM ->
            Rect(selection.left, selection.bottom - innerHandleSize, selection.right, selection.bottom + handleSize)
        AreaSelectorGesture.MOVE -> selection
    }
}

/** @return this area cropped to the [bounds], or moved into them if it is outside. */
private fun Rect.keptIn(bounds: Rect): Rect {
    val intersection = intersect(bounds)
    if (intersection.width > 0f && intersection.height > 0f) return intersection

    val keptSize = Size(min(width, bounds.width), min(height, bounds.height))
    return Rect(
        offset = Offset(
            x = left.coerceIn(bounds.left, bounds.right - keptSize.width),
            y = top.coerceIn(bounds.top, bounds.bottom - keptSize.height),
        ),
        size = keptSize,
    )
}

/** Ratio between the part of the resize handle outside of the selection, and the part inside. */
private const val INNER_HANDLE_RATIO = 3f
