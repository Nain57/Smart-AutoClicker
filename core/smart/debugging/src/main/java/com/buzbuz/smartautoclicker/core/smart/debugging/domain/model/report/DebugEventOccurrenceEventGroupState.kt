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
package com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report

/**
 * The state of an event group, and of its events, after an event occurrence.
 * The events are processed only if their group is enabled, whatever their own state.
 *
 * @param groupId the unique identifier of the group.
 * @param groupName the name of the group.
 * @param currentValue the group state after the execution of the event occurrence.
 * @param previousValue the group state before the execution of the event occurrence. Null if the value was not changed
 * by this event occurrence.
 * @param events the state of the events of this group, ordered by priority.
 */
data class DebugEventOccurrenceEventGroupState(
    val groupId: Long,
    val groupName: String,
    val currentValue: Boolean,
    val previousValue: Boolean? = null,
    val events: List<DebugEventOccurrenceEventState>,
)
