/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.database.mapper

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleEntity
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget

internal fun EventToggle.toEntity(): EventToggleEntity {
    val targetDbId = toggleTargetId!!.databaseId
    return EventToggleEntity(
        id = id.databaseId,
        actionId = actionId.databaseId,
        toggleEventId = targetDbId.takeIf { toggleTarget == ToggleTarget.EVENT },
        toggleEventGroupId = targetDbId.takeIf { toggleTarget == ToggleTarget.EVENT_GROUP },
        type = toggleType.toEntity(),
    )
}

internal fun EventToggleEntity.toDomain(cleanIds: Boolean = false): EventToggle {
    val (target, targetDbId) = when {
        toggleEventId != null && toggleEventGroupId == null -> ToggleTarget.EVENT to toggleEventId
        toggleEventGroupId != null && toggleEventId == null -> ToggleTarget.EVENT_GROUP to toggleEventGroupId
        else -> throw IllegalStateException("Event toggle $id must target either an event or an event group: $this")
    }

    return EventToggle(
        id = Identifier(id, cleanIds),
        actionId = Identifier(actionId, cleanIds),
        toggleTarget = target,
        toggleTargetId = Identifier(targetDbId!!, cleanIds),
        toggleType = ToggleEvent.ToggleType.valueOf(type.name),
    )
}
