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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.timing

import androidx.annotation.StringRes

internal sealed interface TimingGameUiState {

    data object Loading : TimingGameUiState

    /**
     * @property cumulativeTimeDiffMs the signed sum of the time differences, in milliseconds.
     * @property lastTimeDiffMs the signed time difference of the last click, in milliseconds.
     * @property isTimingButtonEnabled false once the game is over, until it is reset.
     * @property isMenuPlaceholderVisible true while the floating menu isn't displayed over its placeholder.
     */
    data class Loaded(
        @field:StringRes val instructionsRes: Int,
        val clickCount: Int,
        val targetClickCount: Int,
        val targetTotalDiffMs: Long,
        val cumulativeTimeDiffMs: String,
        val lastTimeDiffMs: String,
        val isTimingButtonEnabled: Boolean,
        val isMenuPlaceholderVisible: Boolean,
        val isCompletionDialogDisplayed: Boolean,
    ) : TimingGameUiState
}
