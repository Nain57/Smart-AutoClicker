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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pause

import android.content.Context
import android.content.SharedPreferences

import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.findAppropriateTimeUnit
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.formatDuration
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.toDurationMs
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.putPauseDurationConfig

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [PauseScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class PauseViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val editAction: EditActionUseCase,
) : ViewModel() {

    /** Event configuration shared preferences, keeping the last saved duration as default for the next pauses. */
    private val sharedPreferences: SharedPreferences = context.getEventConfigPreferences()

    /** The unit selected by the user for the duration. It can't be deduced from the duration, 60s and 1min are equals. */
    private val durationUnit: MutableStateFlow<TimeUnitDropdownItem> = MutableStateFlow(
        (editAction.getEditedAction() as? Pause)?.pauseDuration.findAppropriateTimeUnit()
    )

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<PauseUiState?> =
        combine(editAction.editedActionState, durationUnit) { state, unit -> state.toUiState(unit) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    /**
     * @param value the new duration, in the selected unit. An empty value removes the duration, and anything else that
     * isn't a number is ignored.
     */
    fun setDuration(value: String) {
        val newDurationMs =
            if (value.isEmpty()) null
            else value.toLongOrNull()?.toDurationMs(durationUnit.value) ?: return

        editAction.updateEditedAction<Pause> { oldValue -> oldValue.copy(pauseDuration = newDurationMs) }
    }

    fun setTimeUnit(unit: TimeUnitDropdownItem) {
        durationUnit.value = unit
    }

    /**
     * Add the edited action to the event, or update it if it is already in it. Ends the action edition.
     * The duration of the pause is kept as default for the next ones.
     */
    fun saveAction() {
        (editAction.getEditedAction() as? Pause)?.let { pause ->
            sharedPreferences.edit { putPauseDurationConfig(pause.pauseDuration ?: 0) }
        }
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

    private fun EditedElementState<Action>.toUiState(unit: TimeUnitDropdownItem): PauseUiState? {
        val pause = value as? Pause ?: return null
        val durationMs = pause.pauseDuration ?: -1

        return PauseUiState(
            canBeSaved = canBeSaved,
            name = pause.name ?: "",
            nameError = pause.name.isNullOrEmpty(),
            duration = if (durationMs > 0) unit.formatDuration(durationMs) else "",
            durationError = durationMs <= 0,
            unit = unit,
        )
    }
}
