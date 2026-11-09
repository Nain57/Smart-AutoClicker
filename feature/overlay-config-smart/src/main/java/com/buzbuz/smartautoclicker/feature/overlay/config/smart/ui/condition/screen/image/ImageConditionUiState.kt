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

import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.domain.model.DetectionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization

/** State of the [ImageConditionDialog]. */
data class ImageConditionUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    /** The bitmap is loaded by the UI, it is too large to be kept in the state. */
    val image: ScreenConditionVisualization.Image,
    val shouldBeDetected: Boolean,
    @param:DetectionType val detectionType: Int,
    /** The area the image is detected in, in screen coordinates. Only used by the IN_AREA detection type. */
    val detectionArea: Rect,
    val threshold: Int,
)
