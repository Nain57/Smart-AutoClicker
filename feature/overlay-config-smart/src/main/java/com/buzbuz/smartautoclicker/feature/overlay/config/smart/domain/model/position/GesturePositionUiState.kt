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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem

/** The position of a click or of a gesture motion, in the Compose UI. */
sealed interface GesturePositionUiState {

    /** @param x the x coordinate as displayed: a number, or a counter reference as `{name}`. */
    data class Coordinates(
        val x: String,
        val y: String,
    ) : GesturePositionUiState

    /**
     * @param condition the condition to click on. Null when it is the first detected one, or when the selected condition
     * doesn't exist anymore or can't be clicked on.
     * @param isFirstDetected true when the position is the one of the first condition detected, whichever it is.
     */
    data class OnCondition(
        val condition: ScreenConditionUiItem?,
        val isFirstDetected: Boolean,
        val inError: Boolean,
    ) : GesturePositionUiState
}
