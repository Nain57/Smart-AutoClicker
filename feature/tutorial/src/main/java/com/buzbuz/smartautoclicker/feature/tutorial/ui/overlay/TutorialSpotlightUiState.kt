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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Rect

internal sealed interface TutorialSpotlightUiState {

    /** No instructions to display, the whole screen is dimmed. */
    data object Loading : TutorialSpotlightUiState

    /**
     * @property target the element to click to end the step, in screen coordinates. Null if there is none, or if it is
     *                  not displayed.
     * @property isInstructionsInTopHalf true to display the instructions in the top half of the screen, false for the
     *                                   bottom one. Always true when the next button is displayed.
     */
    data class Loaded(
        @field:StringRes val instructionsRes: Int,
        val image: TutorialInstructionsImageUiState?,
        val isNextButtonVisible: Boolean,
        val target: Rect?,
        val isInstructionsInTopHalf: Boolean,
    ) : TutorialSpotlightUiState
}

internal data class TutorialInstructionsImageUiState(
    @field:DrawableRes val imageRes: Int,
    @field:StringRes val descriptionRes: Int,
)
