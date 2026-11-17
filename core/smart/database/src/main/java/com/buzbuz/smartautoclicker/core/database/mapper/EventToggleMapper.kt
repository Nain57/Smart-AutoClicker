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
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget

internal fun EventToggle.toEntity(): EventToggleEntity =
    EventToggleEntity(
        id = id.databaseId,
        actionId = actionId.databaseId,
        targetType = toggleTarget.toEntity(),
        toggleTargetId = toggleTargetId!!.databaseId,
        type = toggleType.toEntity(),
    )

internal fun EventToggleEntity.toDomain(cleanIds: Boolean = false): EventToggle =
    EventToggle(
        id = Identifier(id, cleanIds),
        actionId = Identifier(actionId, cleanIds),
        toggleTarget = targetType.toDomain(),
        toggleTargetId = Identifier(toggleTargetId, cleanIds),
        toggleType = ToggleEvent.ToggleType.valueOf(type.name),
    )

private fun ToggleTarget.toEntity(): EventToggleTarget = when (this) {
    ToggleTarget.EVENT -> EventToggleTarget.EVENT
    ToggleTarget.EVENT_GROUP -> EventToggleTarget.EVENT_GROUP
}

private fun EventToggleTarget.toDomain(): ToggleTarget = when (this) {
    EventToggleTarget.EVENT -> ToggleTarget.EVENT
    EventToggleTarget.EVENT_GROUP -> ToggleTarget.EVENT_GROUP
}
