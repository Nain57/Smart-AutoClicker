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

import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.sortedByPriority
import com.buzbuz.smartautoclicker.core.domain.model.event.Event


/**
 * @param groupDbId the database identifier of the group containing this event. Default to the database identifier of
 * [Event.groupId], but must be provided if the group has not been inserted in the database yet.
 */
internal fun Event.toEntity(groupDbId: Long = groupId.databaseId): EventEntity =
    EventEntity(
        id = id.databaseId,
        groupId = groupDbId,
        name = name,
        conditionOperator = conditionOperator,
        priority = priority,
        keepDetecting = keepDetecting,
        enabledOnStart = enabledOnStart,
        detectionCooldownMs = cooldownMs,
    )

/** @return the complete event for this entity. */
internal fun CompleteEventEntity.toDomainEvent(cleanIds: Boolean = false): Event =
    Event(
        id = Identifier(id = event.id, asTemporary = cleanIds),
        groupId = Identifier(id = event.groupId, asTemporary = cleanIds),
        name= event.name,
        conditionOperator = event.conditionOperator,
        priority = event.priority,
        enabledOnStart = event.enabledOnStart,
        keepDetecting = event.keepDetecting == true,
        actions = actions.map { it.toDomain(cleanIds) }.sortedByPriority().toMutableList(),
        conditions = conditions.map { it.toDomain(cleanIds) }.sortedByPriority().toMutableList(),
        cooldownMs = event.detectionCooldownMs ?: 0L,
    )
