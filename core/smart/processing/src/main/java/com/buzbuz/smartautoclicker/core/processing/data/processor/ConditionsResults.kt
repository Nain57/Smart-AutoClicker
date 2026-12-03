/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.processing.data.processor

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.canBeTargeted
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult


internal class ConditionsResults {

    private val _results: MutableMap<Identifier, ProcessedConditionResult> = mutableMapOf()

    var fulfilled: Boolean? = null
        private set

    fun getAllConditionsResults(): List<ProcessedConditionResult> =
        _results.values.toList()

    fun getScreenConditionResult(conditionId: Identifier): ProcessedConditionResult.Screen? =
        _results[conditionId]?.let { result -> result as? ProcessedConditionResult.Screen }

    /**
     * Get the result of the condition targeted by [target].
     *
     * @param target the targeted condition.
     * @param conditions the conditions of the event, in list order.
     *
     * @return the result of the targeted condition, or null if it has not been evaluated, or not detected.
     */
    fun getTargetedConditionResult(
        target: ConditionTarget,
        conditions: List<Condition>,
    ): ProcessedConditionResult.Screen? =
        when (target) {
            ConditionTarget.FirstDetected -> conditions.firstNotNullOfOrNull { condition ->
                getDetectedTargetableResult(condition)
            }
            is ConditionTarget.Specific -> conditions
                .find { condition -> condition.id == target.conditionId }
                ?.let(::getDetectedTargetableResult)
        }

    private fun getDetectedTargetableResult(condition: Condition): ProcessedConditionResult.Screen? {
        if (!condition.canBeTargeted()) return null
        val result = getScreenConditionResult(condition.id) ?: return null
        return if (result.haveBeenDetected) result else null
    }

    /**
     * Get the coordinate of the detected screen condition targeted by [value], as defined by its position type.
     *
     * @param value the condition operand.
     * @param conditions the conditions of the event, in list order.
     *
     * @return the coordinate in pixels, or null if the operand has no target, or if the targeted condition hasn't
     * been processed or detected.
     */
    fun getDetectedConditionCoordinate(value: CounterOperationValue.Condition, conditions: List<Condition>): Double? {
        val target = value.target ?: return null
        val result = getTargetedConditionResult(target, conditions) ?: return null

        val center = result.position ?: return null
        val size = result.size ?: return null

        val coordinate = when (value.positionType) {
            CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X -> center.x
            CounterOperationValue.Condition.PositionType.CONDITION_CENTER_Y -> center.y
            CounterOperationValue.Condition.PositionType.CONDITION_LEFT -> center.x - size.x / 2
            CounterOperationValue.Condition.PositionType.CONDITION_RIGHT -> center.x + size.x / 2
            CounterOperationValue.Condition.PositionType.CONDITION_TOP -> center.y - size.y / 2
            CounterOperationValue.Condition.PositionType.CONDITION_BOTTOM -> center.y + size.y / 2
        }

        return coordinate.toDouble()
    }

    fun reset() {
        _results.clear()
        fulfilled = null
    }

    fun addResult(conditionId: Identifier, result: ProcessedConditionResult) {
        if (fulfilled != null) return
        _results[conditionId] = result
    }

    fun setFulfilledState(state: Boolean) {
        fulfilled = state
    }
}