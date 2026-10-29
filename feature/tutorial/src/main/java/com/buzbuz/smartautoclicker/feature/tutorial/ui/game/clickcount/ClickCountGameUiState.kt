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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.clickcount

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetType

internal sealed interface ClickCountGameUiState {

    data object Loading : ClickCountGameUiState

    /**
     * @property targets the targets to display, empty while the game is not started.
     * @property isMenuPlaceholderVisible true while the floating menu isn't displayed over its placeholder.
     */
    data class Loaded(
        @field:StringRes val instructionsRes: Int,
        val score: Int,
        val highScore: Int,
        val timeLeft: Long,
        val isGameStarted: Boolean,
        val targets: List<ClickCountGameTargetUiState>,
        val isMenuPlaceholderVisible: Boolean,
        val isCompletionDialogDisplayed: Boolean,
    ) : ClickCountGameUiState
}

/** A target of the game. Its center is at [x], [y], in ratio of the game area size. */
internal sealed interface ClickCountGameTargetUiState {

    val type: QuickClickGameTargetType
    val x: Float
    val y: Float

    data class Image(
        override val type: QuickClickGameTargetType,
        override val x: Float,
        override val y: Float,
        @field:DrawableRes val iconRes: Int,
    ) : ClickCountGameTargetUiState

    data class Label(
        override val type: QuickClickGameTargetType,
        override val x: Float,
        override val y: Float,
        @field:StringRes val textRes: Int,
    ) : ClickCountGameTargetUiState

    data class Number(
        override val type: QuickClickGameTargetType,
        override val x: Float,
        override val y: Float,
        val value: String,
    ) : ClickCountGameTargetUiState
}
