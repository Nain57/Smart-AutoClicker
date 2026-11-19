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
package com.buzbuz.smartautoclicker.core.domain.model.action.position

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition

/** The condition whose detected position is used by a [Position.Condition]. */
sealed interface ConditionTarget {

    /** The first screen condition, in list order, evaluated and detected during the event evaluation. */
    data object FirstDetected : ConditionTarget

    /** @param conditionId the identifier of the targeted condition. */
    data class Specific(val conditionId: Identifier) : ConditionTarget
}

/** @return true if this condition has a position when fulfilled, and thus can be the target of a position. */
fun Condition.canBeTargeted(): Boolean =
    this is ScreenCondition && shouldBeDetected

/**
 * @param conditions the conditions of the event owning the target.
 * @return true if this target is [ConditionTarget.FirstDetected], or targets a condition of [conditions] that
 * [canBeTargeted].
 */
fun ConditionTarget.isValidIn(conditions: List<Condition>): Boolean =
    when (this) {
        ConditionTarget.FirstDetected -> true
        is ConditionTarget.Specific -> conditions.any { it.id == conditionId && it.canBeTargeted() }
    }

/** @return true if this position is not on a condition, or if its target [isValidIn] [conditions]. */
fun Position?.isConditionTargetValidIn(conditions: List<Condition>): Boolean =
    this !is Position.Condition || target.isValidIn(conditions)
