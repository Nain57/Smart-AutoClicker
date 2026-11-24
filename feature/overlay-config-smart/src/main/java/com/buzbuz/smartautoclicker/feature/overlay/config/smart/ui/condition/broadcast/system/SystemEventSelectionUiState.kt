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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcastCategory

/**
 * State of the [SystemEventSelectionDialog].
 *
 * @param categories the categories the events can be filtered with.
 * @param selectedCategory the category displayed, null for all of them.
 * @param groups the events found, by category.
 * @param selectedEvent the event already selected, null if there is none.
 */
data class SystemEventSelectionUiState(
    val categories: List<SystemBroadcastCategory>,
    val selectedCategory: SystemBroadcastCategory?,
    val groups: List<SystemEventGroup>,
    val selectedEvent: SystemBroadcast?,
)

data class SystemEventGroup(
    val category: SystemBroadcastCategory,
    val events: List<SystemBroadcast>,
)
