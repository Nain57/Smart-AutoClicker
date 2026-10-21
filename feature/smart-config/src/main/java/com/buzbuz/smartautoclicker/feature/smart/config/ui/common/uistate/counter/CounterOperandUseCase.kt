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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.GetScreenConditionUiItemUseCase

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
    fun changeOperandType(current: CounterOperationValue, type: UiOperandType): CounterOperationValue? =
        when (type) {
            UiOperandType.STATIC ->
                if (current is CounterOperationValue.Number) null
                else CounterOperationValue.Number(0.0)

            UiOperandType.COUNTER ->
                if (current is CounterOperationValue.Counter) null
                else CounterOperationValue.Counter("")

            UiOperandType.CONDITION ->
                if (current is CounterOperationValue.Condition) null
                else CounterOperationValue.Condition(
                    conditionId = null,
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
    ): UiStaticOrCounterSelection =
        when (value) {
            is CounterOperationValue.Number -> UiStaticOrCounterSelection.StaticValue(value.value)

            is CounterOperationValue.Counter ->
                UiStaticOrCounterSelection.CounterValue(editionRepository.editionState.getCounter(value.counterName))

            is CounterOperationValue.Condition -> UiStaticOrCounterSelection.ConditionValue(
                condition = value.conditionId
                    ?.let { id -> availableConditions.find { it.id == id } }
                    ?.let { condition -> getScreenConditionUiItem(condition) },
                positionType = ConditionPositionTypeDropdownItem(value.positionType),
                hasAvailableConditions = availableConditions.isNotEmpty(),
            )
        }
}
