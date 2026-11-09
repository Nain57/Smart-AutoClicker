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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.timer

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem

/** State of the [TimerReachedConditionDialog]. */
data class TimerReachedConditionUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    /** The duration, in the selected [unit]. Empty if there is no valid duration. */
    val duration: String,
    val durationError: Boolean,
    val unit: TimeUnitDropdownItem,
    val restartWhenReached: Boolean,
)
