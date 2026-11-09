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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent

/**
 * State of the [ToggleEventDialog].
 *
 * @param toggleAllType the type applied to all events of the scenario, null if the events toggles are selected manually.
 */
data class ToggleEventUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val toggleAllType: ToggleEvent.ToggleType?,
    val eventToggles: EventTogglesSummary,
)

/** The number of events toggles of each type. The toggles can only be selected when not toggling all events. */
data class EventTogglesSummary(
    val isEnabled: Boolean,
    val enableCount: Int,
    val toggleCount: Int,
    val disableCount: Int,
) {
    val totalCount: Int
        get() = enableCount + toggleCount + disableCount
}
