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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.number

import android.content.Context
import android.graphics.Rect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toAreaDisplayText
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.formatters.toEffectDescription
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.UiNumberFormatDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.toDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.toNumberFormatType
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.ComparisonOperationDropdownItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.CounterOperandUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.counter.UiOperandType

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [NumberConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class NumberConditionViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editScreenCondition: EditScreenConditionUseCase,
    private val counterOperand: CounterOperandUseCase,
) : ViewModel() {

    private val editedConditionHasChanged: StateFlow<Boolean> = editScreenCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editScreenCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<NumberConditionUiState?> = editScreenCondition.editedConditionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun isConditionRelatedToClick(): Boolean =
        editScreenCondition.isReferencedByAction()

    fun setName(name: String) {
        editScreenCondition.setName(name)
    }

    fun setComparisonOperation(item: ComparisonOperationDropdownItem) {
        updateEditedCondition { oldCondition -> oldCondition.copy(comparisonOperation = item.operation) }
    }

    /** Replace the operand with the default value of [type], if it is not already of this type. */
    fun setOperandType(type: UiOperandType) {
        if (type == UiOperandType.CONDITION) return

        val condition = editScreenCondition.getEditedCondition() as? ScreenCondition.Number ?: return
        val newValue = counterOperand.changeOperandType(condition.counterValue, type) ?: return
        updateEditedCondition { oldCondition -> oldCondition.copy(counterValue = newValue) }
    }

    /** Set the static value of the operand, as typed by the user. Ignored if it isn't a valid number yet. */
    fun setStaticValue(value: String) {
        val number = value.toDoubleOrNull() ?: return
        updateEditedCondition { oldCondition -> oldCondition.copy(counterValue = CounterOperationValue.Number(number)) }
    }

    /** Use the value of the counter named [counterName] as operand. */
    fun setCounter(counterName: String) {
        updateEditedCondition { oldCondition ->
            oldCondition.copy(counterValue = CounterOperationValue.Counter(counterName))
        }
    }

    fun setNumberFormat(item: UiNumberFormatDropdownItem) {
        updateEditedCondition { oldCondition -> oldCondition.copy(numberFormatType = item.toNumberFormatType()) }
    }

    /** Set the area to detect the number in, in screen pixels. */
    fun setDetectionArea(area: Rect) {
        updateEditedCondition { oldCondition -> oldCondition.copy(detectionArea = area) }
    }

    fun setThreshold(value: Int) {
        editScreenCondition.setThreshold(value)
    }

    /** Add the edited condition to the event, or update it if it is already in it. Ends the condition edition. */
    fun saveCondition() {
        editScreenCondition.saveEditedCondition()
    }

    /** Remove the edited condition from the event. Ends the condition edition. */
    fun deleteCondition() {
        editScreenCondition.deleteEditedCondition()
    }

    /** Drop all changes made to the edited condition. Ends the condition edition. */
    fun discardCondition() {
        editScreenCondition.discardEditedCondition()
    }

    private fun updateEditedCondition(closure: (oldValue: ScreenCondition.Number) -> ScreenCondition.Number) {
        editScreenCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<ScreenCondition>.toUiState(): NumberConditionUiState? {
        val condition = value as? ScreenCondition.Number ?: return null

        return NumberConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            operator = ComparisonOperationDropdownItem(condition.comparisonOperation),
            operand = counterOperand.toUiOperand(condition.counterValue),
            effectDescription = condition.counterValue.toEffectDescription(context, condition.comparisonOperation),
            numberFormat = condition.numberFormatType.toDropdownItem(),
            detectionAreaDescription = condition.detectionArea.toAreaDisplayText(context),
            detectionAreaError = condition.detectionArea.isEmpty,
            threshold = condition.threshold,
        )
    }
}
