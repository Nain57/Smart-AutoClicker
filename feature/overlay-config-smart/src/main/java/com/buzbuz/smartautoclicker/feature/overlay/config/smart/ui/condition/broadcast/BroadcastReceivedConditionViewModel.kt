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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [BroadcastReceivedConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class BroadcastReceivedConditionViewModel @Inject constructor(
    private val editTriggerCondition: EditTriggerConditionUseCase,
) : ViewModel() {

    private val editedConditionHasChanged: StateFlow<Boolean> = editTriggerCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editTriggerCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<BroadcastReceivedConditionUiState?> = editTriggerCondition.editedConditionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun setName(name: String) {
        editTriggerCondition.setName(name)
    }

    fun getIntentAction(): String? =
        (editTriggerCondition.getEditedCondition() as? TriggerCondition.OnBroadcastReceived)?.intentAction

    fun setIntentAction(action: String) {
        updateEditedCondition { oldValue ->
            oldValue.copy(
                source = if (SystemBroadcast.fromAction(action) != null) BroadcastSource.SYSTEM else BroadcastSource.RAW,
                intentAction = action,
            )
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
        closure: (oldValue: TriggerCondition.OnBroadcastReceived) -> TriggerCondition.OnBroadcastReceived,
    ) {
        editTriggerCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<TriggerCondition>.toUiState(): BroadcastReceivedConditionUiState? {
        val condition = value as? TriggerCondition.OnBroadcastReceived ?: return null

        return BroadcastReceivedConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            intentAction = condition.intentAction,
            intentActionError = condition.intentAction.isEmpty(),
        )
    }
}
