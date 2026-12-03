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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.changecounter

import android.content.Context
import android.graphics.Bitmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.toDisplayValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetDetectedScreenConditionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.CounterOperandUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.CounterOperationDropdownItem

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ChangeCounterScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class ChangeCounterViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editionRepository: EditionRepository,
    private val editAction: EditActionUseCase,
    private val counterOperand: CounterOperandUseCase,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    getDetectedScreenConditions: GetDetectedScreenConditionsUseCase,
) : ViewModel() {

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val detectedConditions: StateFlow<List<ScreenCondition>> = getDetectedScreenConditions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<ChangeCounterUiState?> = combine(
        editAction.editedActionState,
        detectedConditions,
    ) { actionState, conditions ->
        actionState.toUiState(conditions)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    /** @return the conditions of the edited event that can be used as operand. */
    fun getSelectableConditions(): List<ScreenCondition> =
        detectedConditions.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    /** Change the value of the counter named [counterName]. */
    fun setCounter(counterName: String) {
        editAction.updateEditedAction<ChangeCounter> { oldValue -> oldValue.copy(counterName = counterName) }
    }

    fun setOperation(item: CounterOperationDropdownItem) {
        editAction.updateEditedAction<ChangeCounter> { oldValue -> oldValue.copy(operation = item.operation) }
    }

    /** Replace the operand with the default value of [type], if it is not already of this type. */
    fun setOperandType(type: CounterOperandType) {
        val action = editAction.getEditedAction() as? ChangeCounter ?: return
        val newValue = counterOperand.changeOperandType(action.operationValue, type) ?: return
        editAction.updateEditedAction<ChangeCounter> { oldValue -> oldValue.copy(operationValue = newValue) }
    }

    /** Set the static value of the operand, as typed by the user. Ignored if it isn't a valid number yet. */
    fun setStaticValue(value: String) {
        val number = value.toDoubleOrNull() ?: return
        editAction.updateEditedAction<ChangeCounter> { oldValue ->
            oldValue.copy(operationValue = CounterOperationValue.Number(number))
        }
    }

    /** Use the value of the counter named [counterName] as operand. */
    fun setOperandCounter(counterName: String) {
        editAction.updateEditedAction<ChangeCounter> { oldValue ->
            oldValue.copy(operationValue = CounterOperationValue.Counter(counterName))
        }
    }

    /** Use the position of [condition] as operand, keeping the current position type if any. */
    fun setOperandCondition(condition: ScreenCondition) {
        setOperandConditionTarget(ConditionTarget.Specific(condition.id))
    }

    /** Use the position of the first detected condition as operand, keeping the current position type if any. */
    fun setOperandFirstDetectedCondition() {
        setOperandConditionTarget(ConditionTarget.FirstDetected)
    }

    /** Set which position of the condition is used as operand. Ignored if the operand isn't a condition. */
    fun setOperandConditionPositionType(item: ConditionPositionTypeDropdownItem) {
        editAction.updateEditedAction<ChangeCounter> { oldValue ->
            val value = oldValue.operationValue as? CounterOperationValue.Condition ?: return@updateEditedAction oldValue
            oldValue.copy(operationValue = value.copy(positionType = item.positionType))
        }
    }

    private fun setOperandConditionTarget(target: ConditionTarget) {
        editAction.updateEditedAction<ChangeCounter> { oldValue ->
            val positionType = (oldValue.operationValue as? CounterOperationValue.Condition)?.positionType
                ?: CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X

            oldValue.copy(operationValue = CounterOperationValue.Condition(target, positionType))
        }
    }

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    /** Add the edited action to the event, or update it if it is already in it. Ends the action edition. */
    fun saveAction() {
        editAction.saveEditedAction()
    }

    /** Remove the edited action from the event. Ends the action edition. */
    fun deleteAction() {
        editAction.deleteEditedAction()
    }

    /** Drop all changes made to the edited action. Ends the action edition. */
    fun discardAction() {
        editAction.discardEditedAction()
    }

    private fun EditedElementState<Action>.toUiState(
        detectedConditions: List<ScreenCondition>,
    ): ChangeCounterUiState? {
        val changeCounter = value as? ChangeCounter ?: return null
        val operand = counterOperand.toUiOperand(changeCounter.operationValue, detectedConditions)

        return ChangeCounterUiState(
            canBeSaved = canBeSaved,
            name = changeCounter.name ?: "",
            nameError = changeCounter.name.isNullOrEmpty(),
            counter = editionRepository.editionState.getCounter(changeCounter.counterName),
            operator = CounterOperationDropdownItem(changeCounter.operation),
            operand = operand,
            effectDescription = changeCounter.operation.toEffectDescription(
                context = context,
                counterName = changeCounter.counterName,
                operand = operand.toDisplayValue(context),
            ),
        )
    }
}
