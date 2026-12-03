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
package com.buzbuz.smartautoclicker.core.domain.model.event

import androidx.annotation.CallSuper
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.base.interfaces.Completable
import com.buzbuz.smartautoclicker.core.base.interfaces.Identifiable
import com.buzbuz.smartautoclicker.core.base.interfaces.Prioritizable
import com.buzbuz.smartautoclicker.core.base.interfaces.areComplete
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.isConditionExpressionValid


/**
 *
 * @param id The unique identifier of the event.
 * @param groupId The identifier of the [EventGroup] containing this event.
 * @param name The name of the event.
 * @param enabledOnStart Tells if the event should be evaluated with the scenario, or if it should be enabled by an action.
 * @param actions The list of action to execute when the [conditions] have been fulfilled.
 * @param conditions The list of conditions to fulfill to execute the [actions].
 * @param executionFlow What the processor does once this event is fulfilled and its [actions] executed.
 *
 */
data class Event(
    override val id: Identifier,
    val groupId: Identifier,
    val name: String,
    val enabledOnStart: Boolean,
    val actions: List<Action>,
    val conditions: List<Condition>,
    val executionFlow: EventExecutionFlow,
    val cooldownMs: Long,
    override var priority: Int,
): Identifiable, Completable, Prioritizable {

    @CallSuper
    override fun isComplete(): Boolean {
        if (!(name.isNotEmpty() && actions.isNotEmpty() && actions.areComplete() &&
            conditions.isNotEmpty() && conditions.areComplete())) return false

        if (!conditions.isConditionExpressionValid()) return false

        // TODO: There is more validity check to update here
        actions.forEach { action ->
            when (action) {
                is Click -> if (!action.isClickOnConditionValid(conditions)) return false
                is Gesture -> if (!action.areConditionTargetsValid(conditions)) return false
                is ChangeCounter -> if (!action.isConditionOperandValidIn(conditions)) return false
                else -> Unit
            }
        }

        return true
    }

}
