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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionTargetType
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionEntity
import com.buzbuz.smartautoclicker.core.database.mapper.isOnCondition
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR

/**
 * Converts a scenario serialized before the condition expressions, the same way the database migration from v26 to
 * v27 does it.
 *
 * @param legacyOperators the condition operator of each event, by event id. Events without one use AND.
 */
internal fun CompleteScenario.withLegacyConditionOperators(legacyOperators: Map<Long, Int>): CompleteScenario =
    copy(
        eventGroups = eventGroups.map { completeGroup ->
            completeGroup.copy(
                events = completeGroup.events.map { completeEvent ->
                    completeEvent.withLegacyConditionOperator(legacyOperators[completeEvent.event.id] ?: AND)
                },
            )
        },
    )

/**
 * * each condition operator takes the event operator, parentheses are 0.
 * * motions on a condition target the first detected condition on OR events. On AND events, they keep their
 *   condition, or target the first detected one if they have none.
 */
internal fun CompleteEventEntity.withLegacyConditionOperator(legacyOperator: Int): CompleteEventEntity {
    val isOrEvent = legacyOperator == OR

    return copy(
        conditions = conditions.map { condition ->
            condition.copy(
                operator = if (isOrEvent) OR else AND,
                openingParentheses = 0,
                closingParentheses = 0,
            )
        },
        actions = actions.map { completeAction ->
            completeAction.copy(
                gestureFingers = completeAction.gestureFingers.map { fingerWithMotions ->
                    fingerWithMotions.copy(
                        motions = fingerWithMotions.motions.map { motion -> motion.withLegacyConditionTarget(isOrEvent) },
                    )
                },
            )
        },
    )
}

private fun GestureFingerMotionEntity.withLegacyConditionTarget(isOrEvent: Boolean): GestureFingerMotionEntity {
    if (!isOnCondition()) return copy(conditionId = null, conditionTargetType = null)

    val targetType =
        if (isOrEvent || conditionId == null) ConditionTargetType.FIRST_DETECTED
        else ConditionTargetType.SPECIFIC

    return copy(
        conditionId = if (targetType == ConditionTargetType.SPECIFIC) conditionId else null,
        conditionTargetType = targetType,
    )
}
