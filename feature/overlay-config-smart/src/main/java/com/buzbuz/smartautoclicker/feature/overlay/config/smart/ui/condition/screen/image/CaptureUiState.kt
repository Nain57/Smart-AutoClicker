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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.image

import android.graphics.Bitmap

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition

/** The steps of the creation of an image condition from a capture of the screen. */
sealed interface CaptureUiState {

    /**
     * The user is selecting the screen to capture.
     *
     * @param isCaptureFailed true if the last capture failed, until the failure is shown to the user.
     */
    data class ScreenSelection(val isCaptureFailed: Boolean = false) : CaptureUiState

    /** The menu is hidden while the screen is captured. */
    data object Capturing : CaptureUiState

    /**
     * The user is selecting the part of the [screenshot] to use as image condition.
     *
     * Saving is not a state of its own: the area selection must stay in the same place of the composition to keep the
     * zoom and selection of the user while the condition is created.
     *
     * @param isSaving true while the image condition is created from the selected part of the [screenshot].
     */
    data class AreaSelection(val screenshot: Bitmap, val isSaving: Boolean = false) : CaptureUiState

    /** The image condition is created, the menu must be closed. */
    data class Created(val condition: ScreenCondition.Image) : CaptureUiState
}
