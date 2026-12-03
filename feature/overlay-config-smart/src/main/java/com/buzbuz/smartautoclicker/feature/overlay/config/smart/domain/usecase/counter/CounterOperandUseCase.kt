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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter

import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem
import javax.inject.Inject

/** The operand of a counter operation, shared by the dialogs comparing or changing a counter value. */
class CounterOperandUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
    private val getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
) {

    /**
     * @return the operand replacing [current] when the user selects the operand [type], with its default value. Null
     * if [current] is already of this type, as its value must be kept.
     */
    fun changeOperandType(current: CounterOperationValue, type: CounterOperandType): CounterOperationValue? =
        when (type) {
            CounterOperandType.STATIC ->
                if (current is CounterOperationValue.Number) null
                else CounterOperationValue.Number(0.0)

            CounterOperandType.COUNTER ->
                if (current is CounterOperationValue.Counter) null
                else CounterOperationValue.Counter("")

            CounterOperandType.CONDITION ->
                if (current is CounterOperationValue.Condition) null
                else CounterOperationValue.Condition(
                    target = null,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                )
        }

    /**
     * @param availableConditions the conditions that can be selected as a condition operand.
     * @return the operand [value] to display, with its counter from the edited scenario.
     */
    fun toUiOperand(
        value: CounterOperationValue,
        availableConditions: List<ScreenCondition> = emptyList(),
    ): CounterOperandUiItem =
        when (value) {
            is CounterOperationValue.Number -> CounterOperandUiItem.StaticValue(value.value)

            is CounterOperationValue.Counter ->
                CounterOperandUiItem.CounterValue(editionRepository.editionState.getCounter(value.counterName))

            is CounterOperationValue.Condition -> CounterOperandUiItem.ConditionValue(
                condition = (value.target as? ConditionTarget.Specific)
                    ?.let { target -> availableConditions.find { it.id == target.conditionId } }
                    ?.let { condition -> getScreenConditionUiItem(condition) },
                isFirstDetected = value.target == ConditionTarget.FirstDetected,
                positionType = ConditionPositionTypeDropdownItem(value.positionType),
                hasAvailableConditions = availableConditions.isNotEmpty(),
            )
        }
}