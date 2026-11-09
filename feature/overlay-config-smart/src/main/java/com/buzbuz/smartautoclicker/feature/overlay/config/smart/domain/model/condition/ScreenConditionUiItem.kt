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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition

/** A screen condition, displayed as a card with a preview of what is detected. */
data class ScreenConditionUiItem(
    val id: Identifier,
    val name: String,
    @param:DrawableRes val shouldBeDetectedIcon: Int,
    /** Null when the detection type can't be configured for this condition. */
    @param:DrawableRes val detectionTypeIcon: Int?,
    val thresholdText: String,
    val visualization: ScreenConditionVisualization,
    val isInError: Boolean,
)

/** What a screen condition is looking for on the screen. */
sealed interface ScreenConditionVisualization {
    data class Color(@param:ColorInt val color: Int) : ScreenConditionVisualization
    /** The bitmap is loaded by the UI, it is too large to be kept in the state. */
    data class Image(val condition: ScreenCondition.Image) : ScreenConditionVisualization
    data class Text(val text: String) : ScreenConditionVisualization
}
