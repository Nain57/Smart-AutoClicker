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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.capture

import android.graphics.Bitmap
import android.graphics.Point
import androidx.annotation.ColorInt

/** The steps of the selection of a color on a capture of the screen. */
sealed interface ColorCaptureUiState {

    /**
     * The user is selecting the screen to capture.
     *
     * @param isCaptureFailed true if the last capture failed, until the failure is shown to the user.
     */
    data class ScreenSelection(val isCaptureFailed: Boolean = false) : ColorCaptureUiState

    /** The menu is hidden while the screen is captured. */
    data object Capturing : ColorCaptureUiState

    /**
     * The user is selecting a pixel of the [screenshot].
     *
     * @param selectedPixel the selected pixel, in screenshot pixels.
     * @param selectedColor the color of the [selectedPixel].
     * @param selectedColorText the [selectedColor] as displayed to the user.
     */
    data class PixelSelection(
        val screenshot: Bitmap,
        val selectedPixel: Point,
        @param:ColorInt val selectedColor: Int,
        val selectedColorText: String,
    ) : ColorCaptureUiState
}
