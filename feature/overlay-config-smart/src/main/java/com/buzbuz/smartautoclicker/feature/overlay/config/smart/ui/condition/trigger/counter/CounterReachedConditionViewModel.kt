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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.counter

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.toDisplayValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.operation.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.CounterOperandUseCase

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [CounterReachedConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class CounterReachedConditionViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editionRepository: EditionRepository,
    private val editTriggerCondition: EditTriggerConditionUseCase,
    private val counterOperand: CounterOperandUseCase,
) : ViewModel() {

    private val editedConditionHasChanged: StateFlow<Boolean> = editTriggerCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editTriggerCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<CounterReachedConditionUiState?> = editTriggerCondition.editedConditionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun setName(name: String) {
        editTriggerCondition.setName(name)
    }

    /** Check the value of the counter named [counterName]. */
    fun setCounter(counterName: String) {
        updateEditedCondition { oldCondition -> oldCondition.copy(counterName = counterName) }
    }

    fun setComparisonOperation(item: ComparisonOperationDropdownItem) {
        updateEditedCondition { oldCondition -> oldCondition.copy(comparisonOperation = item.operation) }
    }

    /** Replace the operand with the default value of [type], if it is not already of this type. */
    fun setOperandType(type: CounterOperandType) {
        if (type == CounterOperandType.CONDITION) return

        val condition = editTriggerCondition.getEditedCondition() as? TriggerCondition.OnCounterCountReached ?: return
        val newValue = counterOperand.changeOperandType(condition.counterValue, type) ?: return
        updateEditedCondition { oldCondition -> oldCondition.copy(counterValue = newValue) }
    }

    /** Set the static value of the operand, as typed by the user. Ignored if it isn't a valid number yet. */
    fun setStaticValue(value: String) {
        val number = value.toDoubleOrNull() ?: return
        updateEditedCondition { oldCondition -> oldCondition.copy(counterValue = CounterOperationValue.Number(number)) }
    }

    /** Use the value of the counter named [counterName] as operand. */
    fun setOperandCounter(counterName: String) {
        updateEditedCondition { oldCondition ->
            oldCondition.copy(counterValue = CounterOperationValue.Counter(counterName))
        }
    }

    /** Add the edited condition to the event, or update it if it is already in it. Ends the condition edition. */
    fun saveCondition() {
        editTriggerCondition.saveEditedCondition()
    }

    /** Remove the edited condition from the event. Ends the condition edition. */
    fun deleteCondition() {
        editTriggerCondition.deleteEditedCondition()
    }

    /** Drop all changes made to the edited condition. Ends the condition edition. */
    fun discardCondition() {
        editTriggerCondition.discardEditedCondition()
    }

    private fun updateEditedCondition(
        closure: (oldValue: TriggerCondition.OnCounterCountReached) -> TriggerCondition.OnCounterCountReached,
    ) {
        editTriggerCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<TriggerCondition>.toUiState(): CounterReachedConditionUiState? {
        val condition = value as? TriggerCondition.OnCounterCountReached ?: return null
        val operand = counterOperand.toUiOperand(condition.counterValue)

        return CounterReachedConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            counter = editionRepository.editionState.getCounter(condition.counterName),
            operator = ComparisonOperationDropdownItem(condition.comparisonOperation),
            operand = operand,
            effectDescription = condition.comparisonOperation.toEffectDescription(
                context = context,
                counterName = condition.counterName,
                operand = operand.toDisplayValue(context),
            ),
        )
    }
}
