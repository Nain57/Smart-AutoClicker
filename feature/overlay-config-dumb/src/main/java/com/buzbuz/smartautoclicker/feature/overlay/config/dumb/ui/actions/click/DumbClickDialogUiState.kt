/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.click

import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState

/** State of the [DumbClickDialog]. */
internal data class DumbClickDialogUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    /** The press duration, in milliseconds. */
    val pressDuration: String,
    val pressDurationError: Boolean,
    val repeatCount: InfiniteValueUiState,
    /** The delay between two repetitions, in milliseconds. */
    val repeatDelay: String,
    val repeatDelayError: Boolean,
    val positionX: String,
    val positionY: String,
)
