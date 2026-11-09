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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent

/** State of the [EventTogglesDialog]. Sections without events are not displayed. */
data class EventTogglesUiState(
    val sections: List<EventTogglesSection>,
)

/** The events of one type, screen or trigger. */
data class EventTogglesSection(
    @param:StringRes val title: Int,
    val items: List<EventToggleUiItem>,
)

/** @param toggleType the change of the event state, null if it is not changed. */
data class EventToggleUiItem(
    val eventId: Identifier,
    val name: String,
    val actionsCount: String,
    val conditionsCount: String,
    @param:DrawableRes val conditionIcon: Int,
    val toggleType: ToggleEvent.ToggleType?,
)
