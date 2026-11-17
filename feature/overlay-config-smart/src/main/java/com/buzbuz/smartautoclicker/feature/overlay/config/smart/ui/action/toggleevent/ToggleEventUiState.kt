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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent

/**
 * State of the [ToggleEventDialog].
 *
 * @param toggleAllType the type applied to all groups and events of the scenario, null if they are picked one by one.
 * While set, the list is locked and every row displays this type.
 * @param changesCount the number of groups and events with a picked type.
 * @param groups the groups of the scenario, with their events.
 */
data class ToggleEventUiState(
    val canBeSaved: Boolean,
    val name: String,
    val nameError: Boolean,
    val toggleAllType: ToggleEvent.ToggleType?,
    val changesCount: Int,
    val groups: List<GroupToggleUiItem>,
) {
    val isListLocked: Boolean
        get() = toggleAllType != null
}

/**
 * @param toggleType the type displayed on the group switch, null if its state is not changed.
 * @param hiddenChangesCount the number of changed events hidden because the group is collapsed. 0 when expanded, or
 * when the list is locked.
 */
data class GroupToggleUiItem(
    val groupId: Identifier,
    val name: String,
    val isExpanded: Boolean,
    val hiddenChangesCount: Int,
    val toggleType: ToggleEvent.ToggleType?,
    val events: List<EventToggleUiItem>,
)
