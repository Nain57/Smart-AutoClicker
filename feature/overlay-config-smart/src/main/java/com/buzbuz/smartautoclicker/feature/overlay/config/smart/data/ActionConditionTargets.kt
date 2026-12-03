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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.data

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Positionable
import com.buzbuz.smartautoclicker.core.domain.model.action.position.canBeTargeted
import com.buzbuz.smartautoclicker.core.domain.model.action.position.isValidIn
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue

/**
 * @return the condition targets of this action: the positions and offsets on a condition of a click or a gesture, and
 * the condition operand of a change counter. Empty if it can't have any.
 */
internal fun Action.getConditionTargets(): List<ConditionTarget> =
    when (this) {
        is Click -> listOfNotNull(position.conditionTarget(), offset.conditionTarget())
        is Gesture -> fingers.flatMap { finger ->
            finger.motions.filterIsInstance<Positionable>().flatMap { motion ->
                listOfNotNull(motion.position.conditionTarget(), motion.offset.conditionTarget())
            }
        }
        is ChangeCounter -> listOfNotNull((operationValue as? CounterOperationValue.Condition)?.target)
        else -> emptyList()
    }

/** @return the identifiers of the conditions specifically targeted by this action. */
internal fun Action.getTargetedConditionIds(): Set<Identifier> =
    getConditionTargets().mapNotNullTo(mutableSetOf()) { target ->
        (target as? ConditionTarget.Specific)?.conditionId
    }

/**
 * @param conditions the conditions of the event owning this action.
 * @return true if every condition target of this action is valid in [conditions]. A first detected target needs at
 * least one condition that can be targeted.
 */
internal fun Action.areConditionTargetsValidIn(conditions: List<Condition>): Boolean {
    val targets = getConditionTargets()
    if (targets.isEmpty()) return true
    if (conditions.none { it.canBeTargeted() }) return false

    return targets.all { it.isValidIn(conditions) }
}

private fun Position?.conditionTarget(): ConditionTarget? =
    (this as? Position.Condition)?.target
