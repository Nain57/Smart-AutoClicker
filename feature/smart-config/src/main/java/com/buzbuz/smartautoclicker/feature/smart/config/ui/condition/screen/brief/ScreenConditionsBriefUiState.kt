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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.brief

import android.graphics.Point
import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionUiItem

/** State of the [ScreenConditionsBriefMenu]. */
data class ScreenConditionsBriefUiState(
    val conditions: List<ScreenConditionUiItem>,
    /** The index of the condition displayed in the brief. 0 when there is no conditions. */
    val focusedIndex: Int,
    /** The focused condition on the screen. Null when there is no conditions. */
    val visualization: ScreenConditionBriefVisualization?,
    /** False while a tutorial is running: the brief panel must stay displayed for its instructions. */
    val isAutoHideEnabled: Boolean,
)

/** Where a screen condition is looking on the screen. All positions are in screen coordinates. */
sealed interface ScreenConditionBriefVisualization {

    /** @param position the pixel checked by the condition. */
    data class Color(val position: Point) : ScreenConditionBriefVisualization

    /**
     * The bitmap is loaded by the UI, it is too large to be kept in the state.
     *
     * @param imageArea where the image is displayed.
     * @param detectionArea where the image is detected. Null when detected on the whole screen.
     */
    data class Image(
        val condition: ScreenCondition.Image,
        val imageArea: Rect,
        val detectionArea: Rect?,
    ) : ScreenConditionBriefVisualization

    data class Text(
        val text: String,
        val detectionArea: Rect,
    ) : ScreenConditionBriefVisualization
}
