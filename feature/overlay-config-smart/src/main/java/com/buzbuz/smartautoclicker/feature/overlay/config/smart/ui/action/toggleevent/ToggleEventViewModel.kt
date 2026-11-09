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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ToggleEventScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class ToggleEventViewModel @Inject constructor(
    private val editAction: EditActionUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<ToggleEventUiState?> = editAction.editedActionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    /** @return the events of the edited scenario, that can be toggled by the action. */
    fun getScenarioEvents(): List<Event> =
        editionRepository.editionState.getAllEditedEvents()

    /** @return the events toggles of the edited action, null if the edited action isn't a toggle event. */
    fun getEventToggles(): List<EventToggle>? =
        (editAction.getEditedAction() as? ToggleEvent)?.eventToggles

    fun setName(name: String) {
        editAction.setName(name)
    }

    /** @param type the type applied to all events, or null to select the events toggles manually. */
    fun setToggleAllType(type: ToggleEvent.ToggleType?) {
        val toggleEvent = editAction.getEditedAction() as? ToggleEvent ?: return
        if (type == toggleEvent.toggleAllType) return

        editAction.updateEditedAction<ToggleEvent> { oldValue ->
            oldValue.copy(toggleAll = type != null, toggleAllType = type)
        }
    }

    /** Replace the events toggles of the action. The type of the toggle all is reset, toggles are manual now. */
    fun setEventToggles(toggles: List<EventToggle>) {
        editAction.updateEditedAction<ToggleEvent> { oldValue ->
            oldValue.copy(toggleAll = false, toggleAllType = null, eventToggles = toggles)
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

    private fun EditedElementState<Action>.toUiState(): ToggleEventUiState? {
        val toggleEvent = value as? ToggleEvent ?: return null

        return ToggleEventUiState(
            canBeSaved = canBeSaved,
            name = toggleEvent.name ?: "",
            nameError = toggleEvent.name.isNullOrEmpty(),
            toggleAllType = if (toggleEvent.toggleAll) toggleEvent.toggleAllType else null,
            eventToggles = EventTogglesSummary(
                isEnabled = !toggleEvent.toggleAll,
                enableCount = toggleEvent.eventToggles.count { it.toggleType == ToggleEvent.ToggleType.ENABLE },
                toggleCount = toggleEvent.eventToggles.count { it.toggleType == ToggleEvent.ToggleType.TOGGLE },
                disableCount = toggleEvent.eventToggles.count { it.toggleType == ToggleEvent.ToggleType.DISABLE },
            ),
        )
    }
}
