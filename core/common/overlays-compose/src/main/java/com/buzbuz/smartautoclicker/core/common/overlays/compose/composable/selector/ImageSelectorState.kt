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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.toSize

import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

/**
 * The state is saved: it is kept while its destination is below another one in the back stack, as a tip.
 *
 * @param captureSize the size of the displayed capture, in pixels. A new state is created for each new size.
 */
@Composable
fun rememberImageSelectorState(captureSize: IntSize): ImageSelectorState {
    val style = KlickrTheme.overlay.imageSelector
    val defaultSelectionSize = with(LocalDensity.current) { style.area.defaultSize.toSize() }

    return rememberSaveable(
        captureSize, defaultSelectionSize, style.zoomRange,
        saver = ImageSelectorState.saver(captureSize.toSize(), style.zoomRange),
    ) {
        ImageSelectorState(captureSize.toSize(), defaultSelectionSize, style.zoomRange)
    }
}

/**
 * A capture of the screen displayed on an [ImageSelectorScreenOverlay], moved and zoomed by the user, with an area
 * selector over it to select a part of it.
 *
 * The capture is expected to be a capture of the whole screen: before any user interaction, a zoom level of 1 displays
 * it fullscreen.
 *
 * @param captureSize the size of the capture, in pixels.
 * @param defaultSelectionSize the size of the selection, centered on the screen, before any user interaction.
 * @param zoomRange the zoom levels allowed for the capture.
 */
@Stable
class ImageSelectorState private constructor(
    private val captureSize: Size,
    initialSelection: Rect,
    private val zoomRange: ClosedFloatingPointRange<Float>,
    initialZoomLevel: Float,
    initialCaptureArea: Rect,
    initialShowAnimationCompleted: Boolean,
    initialSelectorShowAnimationCompleted: Boolean,
) {

    constructor(
        captureSize: Size,
        defaultSelectionSize: Size,
        zoomRange: ClosedFloatingPointRange<Float>,
    ) : this(
        captureSize = captureSize,
        initialSelection = Rect(
            offset = captureSize.center - Offset(defaultSelectionSize.width / 2, defaultSelectionSize.height / 2),
            size = defaultSelectionSize,
        ),
        zoomRange = zoomRange,
        initialZoomLevel = 1f,
        initialCaptureArea = Rect(Offset.Zero, captureSize),
        initialShowAnimationCompleted = false,
        initialSelectorShowAnimationCompleted = false,
    )

    /** The selector over the capture, in screen positions. */
    val selector: AreaSelectorState = AreaSelectorState(
        initialArea = initialSelection,
        minimalSize = Size(captureSize.width * SELECTOR_MINIMUM_WIDTH_RATIO, captureSize.height * SELECTOR_MINIMUM_HEIGHT_RATIO),
        initialShowAnimationCompleted = initialSelectorShowAnimationCompleted,
    )

    var zoomLevel: Float by mutableFloatStateOf(initialZoomLevel)
        private set

    /** The area the capture is displayed in, in screen positions. Bigger than the screen when zoomed in. */
    var captureArea: Rect by mutableStateOf(initialCaptureArea)
        private set

    /** True once the capture has been zoomed out when first displayed, see [ImageSelectorScreenOverlay]. */
    internal var isShowAnimationCompleted: Boolean = initialShowAnimationCompleted
        private set

    internal fun onShowAnimationCompleted() {
        isShowAnimationCompleted = true
    }

    /** True if the selection covers enough of the capture to be used. */
    val isSelectionValid: Boolean by derivedStateOf {
        val selectedCapture = selector.selectedArea.intersect(captureArea)
        selectedCapture.width >= SELECTION_MINIMUM_SIZE && selectedCapture.height >= SELECTION_MINIMUM_SIZE
    }

    /** The area of the screen the capture is displayed in. */
    private var bounds: Rect = Rect(Offset.Zero, captureSize)

    fun setBounds(newBounds: Rect) {
        bounds = newBounds
    }

    /**
     * Zoom the capture to [level], kept in the allowed zoom range.
     *
     * @param pivot the position staying in place on the screen. Ignored when zooming out below 1, the capture is then
     *              kept centered on the screen.
     */
    fun zoomTo(level: Float, pivot: Offset = captureArea.center) {
        val newLevel = level.coerceIn(zoomRange)
        if (newLevel == zoomLevel) return

        val scalePivot = if (newLevel < 1f) bounds.center else pivot
        val scale = newLevel / zoomLevel
        captureArea = Rect(
            left = scalePivot.x + (captureArea.left - scalePivot.x) * scale,
            top = scalePivot.y + (captureArea.top - scalePivot.y) * scale,
            right = scalePivot.x + (captureArea.right - scalePivot.x) * scale,
            bottom = scalePivot.y + (captureArea.bottom - scalePivot.y) * scale,
        )
        zoomLevel = newLevel
    }

    /** Move the capture, ignoring the moves taking it too far away from the screen to be moved back. */
    fun moveCaptureBy(delta: Offset) {
        val horizontalMargin = bounds.width * CAPTURE_VISIBLE_MARGIN_RATIO
        val verticalMargin = bounds.height * CAPTURE_VISIBLE_MARGIN_RATIO

        val dx = when {
            delta.x > 0 && captureArea.left + delta.x > bounds.right - horizontalMargin -> 0f
            delta.x < 0 && captureArea.right + delta.x < bounds.left + horizontalMargin -> 0f
            else -> delta.x
        }
        val dy = when {
            delta.y > 0 && captureArea.top + delta.y > bounds.bottom - verticalMargin -> 0f
            delta.y < 0 && captureArea.bottom + delta.y < bounds.top + verticalMargin -> 0f
            else -> delta.y
        }

        if (dx == 0f && dy == 0f) return
        captureArea = captureArea.translate(dx, dy)
    }

    /** @return the selected part of the capture, in capture pixels. Null if the selection is not valid. */
    fun getSelectedCaptureArea(): IntRect? {
        if (!isSelectionValid) return null

        val selectedCapture = selector.selectedArea.intersect(captureArea)
        val selectedPixels = Rect(
            left = (selectedCapture.left - captureArea.left) / zoomLevel,
            top = (selectedCapture.top - captureArea.top) / zoomLevel,
            right = (selectedCapture.right - captureArea.left) / zoomLevel,
            bottom = (selectedCapture.bottom - captureArea.top) / zoomLevel,
        ).roundToIntRect().intersect(IntRect(0, 0, captureSize.width.toInt(), captureSize.height.toInt()))

        return selectedPixels.takeUnless { it.width <= 0 || it.height <= 0 }
    }

    internal companion object {

        fun saver(captureSize: Size, zoomRange: ClosedFloatingPointRange<Float>): Saver<ImageSelectorState, Any> = listSaver(
            save = { state ->
                listOf(state.zoomLevel, state.isShowAnimationCompleted, state.selector.isShowAnimationCompleted) +
                        state.captureArea.toList() + state.selector.selectedArea.toList()
            },
            restore = { values ->
                ImageSelectorState(
                    captureSize = captureSize,
                    initialSelection = values.toRect(fromIndex = 7),
                    zoomRange = zoomRange,
                    initialZoomLevel = values[0] as Float,
                    initialCaptureArea = values.toRect(fromIndex = 3),
                    initialShowAnimationCompleted = values[1] as Boolean,
                    initialSelectorShowAnimationCompleted = values[2] as Boolean,
                )
            },
        )

        private fun Rect.toList(): List<Float> = listOf(left, top, right, bottom)

        private fun List<Any>.toRect(fromIndex: Int): Rect = Rect(
            left = this[fromIndex] as Float,
            top = this[fromIndex + 1] as Float,
            right = this[fromIndex + 2] as Float,
            bottom = this[fromIndex + 3] as Float,
        )
    }
}

/** The minimal size of the selected part of the capture, in screen pixels. */
private const val SELECTION_MINIMUM_SIZE = 50f
/** The part of the screen the capture must keep covering when moved. */
private const val CAPTURE_VISIBLE_MARGIN_RATIO = 0.2f
private const val SELECTOR_MINIMUM_WIDTH_RATIO = 0.10f
private const val SELECTOR_MINIMUM_HEIGHT_RATIO = 0.05f
