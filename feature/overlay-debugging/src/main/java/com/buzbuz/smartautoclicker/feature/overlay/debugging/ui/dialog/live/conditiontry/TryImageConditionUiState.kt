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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.conditiontry

import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState

/**
 * @param threshold the threshold selected by the user, between [MIN_THRESHOLD] and [MAX_THRESHOLD].
 * @param thresholdText the minimum confidence rate matching the [threshold], formatted for display.
 * @param result the last detection result of the tried condition, evaluated with the [threshold]. Null if there is
 *               none to display.
 * @param isOverlayVisible false when the result is hidden from the screen to let the touches reach the application
 *                         below.
 */
data class TryImageConditionUiState(
    val threshold: Int,
    val thresholdText: String,
    val result: ScreenConditionResultUiState? = null,
    val isOverlayVisible: Boolean = true,
)
