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

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/** @return the pixel of a capture of [captureSize] stretched over [bounds], at [position]. Kept in the capture. */
internal fun screenPositionToPixel(position: Offset, bounds: Size, captureSize: IntSize): IntOffset =
    IntOffset(
        x = floor(position.x * captureSize.width / bounds.width).toInt().coerceIn(0, captureSize.width - 1),
        y = floor(position.y * captureSize.height / bounds.height).toInt().coerceIn(0, captureSize.height - 1),
    )

/** @return the center of the [pixel] of a capture of [captureSize] stretched over [bounds]. */
internal fun pixelToScreenPosition(pixel: IntOffset, bounds: Size, captureSize: IntSize): Offset =
    Offset(
        x = (pixel.x + 0.5f) * bounds.width / captureSize.width,
        y = (pixel.y + 0.5f) * bounds.height / captureSize.height,
    )

internal enum class MagnifierPlacement { TOP, BOTTOM, START, END }

/**
 * The magnifier is displayed on the half of the screen not containing the [selectedPosition], to never hide it: above
 * or below it in portrait, on its sides in landscape.
 */
internal fun getMagnifierPlacement(selectedPosition: Offset, bounds: Size): MagnifierPlacement =
    if (bounds.width > bounds.height) {
        if (selectedPosition.x < bounds.width / 2) MagnifierPlacement.END else MagnifierPlacement.START
    } else {
        if (selectedPosition.y < bounds.height / 2) MagnifierPlacement.BOTTOM else MagnifierPlacement.TOP
    }

/**
 * The pixels of the capture displayed in a magnifier, with the selected one at its center.
 *
 * @param pixelSize the size of a capture pixel in the magnifier.
 * @param origin the position of the capture top left corner in the magnifier, out of it most of the time.
 * @param visiblePixels the pixels of the capture visible in the magnifier.
 */
internal data class MagnifierArea(
    val pixelSize: Int,
    val origin: IntOffset,
    val visiblePixels: IntRect,
) {

    /** The part of the magnifier displaying the [visiblePixels]. */
    val imageArea: IntRect
        get() = IntRect(pixelTopLeft(visiblePixels.left, visiblePixels.top), visiblePixels.size * pixelSize)

    /** @return the part of the magnifier displaying the [pixel]. */
    fun pixelArea(pixel: IntOffset): IntRect =
        IntRect(pixelTopLeft(pixel.x, pixel.y), IntSize(pixelSize, pixelSize))

    /** @return the pixel of a capture of [captureSize] at [position] in the magnifier. Kept in the capture. */
    fun pixelAt(position: Offset, captureSize: IntSize): IntOffset =
        IntOffset(
            x = floor((position.x - origin.x) / pixelSize).toInt().coerceIn(0, captureSize.width - 1),
            y = floor((position.y - origin.y) / pixelSize).toInt().coerceIn(0, captureSize.height - 1),
        )

    private fun pixelTopLeft(x: Int, y: Int): IntOffset =
        IntOffset(origin.x + x * pixelSize, origin.y + y * pixelSize)
}

/**
 * @param magnifierSize the size of the magnifier, in pixels.
 * @param pixelRatio the part of the magnifier width taken by one pixel of the capture.
 */
internal fun getMagnifierArea(
    magnifierSize: Size,
    selectedPixel: IntOffset,
    captureSize: IntSize,
    pixelRatio: Float,
): MagnifierArea {
    // Rounded to keep the pixels and the grid sharp
    val pixelSize = (magnifierSize.width * pixelRatio).roundToInt().coerceAtLeast(1)
    val origin = IntOffset(
        x = (magnifierSize.width / 2 - (selectedPixel.x + 0.5f) * pixelSize).roundToInt(),
        y = (magnifierSize.height / 2 - (selectedPixel.y + 0.5f) * pixelSize).roundToInt(),
    )

    return MagnifierArea(
        pixelSize = pixelSize,
        origin = origin,
        visiblePixels = IntRect(
            left = floor(-origin.x.toFloat() / pixelSize).toInt().coerceIn(0, captureSize.width),
            top = floor(-origin.y.toFloat() / pixelSize).toInt().coerceIn(0, captureSize.height),
            right = ceil((magnifierSize.width - origin.x) / pixelSize).toInt().coerceIn(0, captureSize.width),
            bottom = ceil((magnifierSize.height - origin.y) / pixelSize).toInt().coerceIn(0, captureSize.height),
        ),
    )
}
