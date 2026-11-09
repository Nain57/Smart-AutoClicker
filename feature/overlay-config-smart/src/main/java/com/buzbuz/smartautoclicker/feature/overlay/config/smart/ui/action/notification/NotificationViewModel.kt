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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.actions.text.appendCounterReference
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [NotificationScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class NotificationViewModel @Inject constructor(
    private val editAction: EditActionUseCase,
) : ViewModel() {

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<NotificationUiState?> = editAction.editedActionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    fun setMessage(message: String) {
        editAction.updateEditedAction<Notification> { oldValue -> oldValue.copy(messageText = message) }
    }

    /**
     * Insert a reference to a counter in the message, replaced by the counter value when the notification is shown.
     * @param atIndex the position of the reference in the message. Appended at the end if out of the message.
     */
    fun insertCounterReference(counterName: String, atIndex: Int) {
        editAction.updateEditedAction<Notification> { oldValue ->
            oldValue.copy(messageText = oldValue.messageText.appendCounterReference(counterName, atIndex))
        }
    }

    fun setImportance(importance: NotificationImportanceItem) {
        editAction.updateEditedAction<Notification> { oldValue ->
            oldValue.copy(channelImportance = importance.toNotificationImportance())
        }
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

    private fun EditedElementState<Action>.toUiState(): NotificationUiState? {
        val notification = value as? Notification ?: return null

        return NotificationUiState(
            canBeSaved = canBeSaved,
            name = notification.name ?: "",
            nameError = notification.name.isNullOrEmpty(),
            message = notification.messageText,
            messageError = notification.messageText.isEmpty(),
            importance = notification.channelImportance.toImportanceItem(),
        )
    }
}
