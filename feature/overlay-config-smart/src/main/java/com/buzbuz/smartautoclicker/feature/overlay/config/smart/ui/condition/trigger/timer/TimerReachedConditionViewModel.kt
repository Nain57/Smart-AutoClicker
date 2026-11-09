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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.findAppropriateTimeUnit
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.formatDuration
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.toDurationMs
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [TimerReachedConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class TimerReachedConditionViewModel @Inject constructor(
    private val editTriggerCondition: EditTriggerConditionUseCase,
) : ViewModel() {

    /** The unit selected by the user for the duration. It can't be deduced from the duration, 60s and 1min are equals. */
    private val durationUnit: MutableStateFlow<TimeUnitDropdownItem> = MutableStateFlow(
        (editTriggerCondition.getEditedCondition() as? TriggerCondition.OnTimerReached)?.durationMs
            .findAppropriateTimeUnit()
    )

    private val editedConditionHasChanged: StateFlow<Boolean> = editTriggerCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editTriggerCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<TimerReachedConditionUiState?> =
        combine(editTriggerCondition.editedConditionState, durationUnit) { state, unit -> state.toUiState(unit) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun setName(name: String) {
        editTriggerCondition.setName(name)
    }

    /**
     * @param value the new duration, in the selected unit. An empty value removes the duration, and anything else that
     * isn't a number is ignored.
     */
    fun setDuration(value: String) {
        val newDurationMs =
            if (value.isEmpty()) null.toDurationMs(durationUnit.value)
            else value.toLongOrNull()?.toDurationMs(durationUnit.value) ?: return

        updateEditedCondition { oldValue -> oldValue.copy(durationMs = newDurationMs) }
    }

    fun setTimeUnit(unit: TimeUnitDropdownItem) {
        durationUnit.value = unit
    }

    fun toggleRestartWhenReached() {
        updateEditedCondition { oldValue -> oldValue.copy(restartWhenReached = !oldValue.restartWhenReached) }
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
        closure: (oldValue: TriggerCondition.OnTimerReached) -> TriggerCondition.OnTimerReached,
    ) {
        editTriggerCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<TriggerCondition>.toUiState(
        unit: TimeUnitDropdownItem,
    ): TimerReachedConditionUiState? {
        val condition = value as? TriggerCondition.OnTimerReached ?: return null

        return TimerReachedConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            duration = if (condition.durationMs > 0) unit.formatDuration(condition.durationMs) else "",
            durationError = condition.durationMs <= 0,
            unit = unit,
            restartWhenReached = condition.restartWhenReached,
        )
    }
}
