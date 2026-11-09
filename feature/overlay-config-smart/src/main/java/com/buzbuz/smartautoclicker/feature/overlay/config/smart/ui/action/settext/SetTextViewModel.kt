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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.settext

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.actions.text.appendCounterReference
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [SetTextScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class SetTextViewModel @Inject constructor(
    private val editAction: EditActionUseCase,
) : ViewModel() {

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<SetTextUiState?> = editAction.editedActionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    fun setTextToWrite(text: String) {
        editAction.updateEditedAction<SetText> { oldValue -> oldValue.copy(text = text) }
    }

    /**
     * Insert a reference to a counter in the text, replaced by the counter value when the text is written.
     * @param atIndex the position of the reference in the text. Appended at the end if out of the text.
     */
    fun insertCounterReference(counterName: String, atIndex: Int) {
        editAction.updateEditedAction<SetText> { oldValue ->
            oldValue.copy(text = oldValue.text.appendCounterReference(counterName, atIndex))
        }
    }

    fun setValidateInput(validateInput: Boolean) {
        editAction.updateEditedAction<SetText> { oldValue -> oldValue.copy(validateInput = validateInput) }
    }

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

    private fun EditedElementState<Action>.toUiState(): SetTextUiState? {
        val setText = value as? SetText ?: return null

        return SetTextUiState(
            canBeSaved = canBeSaved,
            name = setText.name ?: "",
            nameError = setText.name.isNullOrEmpty(),
            textToWrite = setText.text,
            validateInput = setText.validateInput,
        )
    }
}
