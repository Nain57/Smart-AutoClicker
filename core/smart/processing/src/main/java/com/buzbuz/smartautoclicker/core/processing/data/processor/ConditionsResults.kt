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
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.processing.domain.model.ProcessedConditionResult


internal class ConditionsResults {

    private val _results: MutableMap<Identifier, ProcessedConditionResult> = mutableMapOf()

    var fulfilled: Boolean? = null
        private set

    fun getScreenConditionResult(conditionId: Identifier): ProcessedConditionResult.Screen? =
        _results[conditionId]?.let { result -> result as? ProcessedConditionResult.Screen }

    fun getFirstScreenConditionDetectedResult(): ProcessedConditionResult.Screen? =
        _results.values.find { it is ProcessedConditionResult.Screen && it.isFulfilled && it.condition.shouldBeDetected }
                as ProcessedConditionResult.Screen?

    /**
     * Get the coordinate of a detected screen condition, as defined by [value].
     *
     * @return the coordinate in pixels, or null if the condition hasn't been processed or detected.
     */
    fun getDetectedConditionCoordinate(value: CounterOperationValue.Condition): Double? {
        val result = _results.values.find { result ->
            result is ProcessedConditionResult.Screen && result.condition.id == value.conditionId
        } as ProcessedConditionResult.Screen? ?: return null
        if (!result.haveBeenDetected) return null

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

    fun getAllTriggerConditionsResults(): List<ProcessedConditionResult.Trigger> =
        _results.mapNotNull { it.value as? ProcessedConditionResult.Trigger }

    fun getAllScreenConditionsResults(): List<ProcessedConditionResult.Screen> =
        _results.mapNotNull { it.value as? ProcessedConditionResult.Screen }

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