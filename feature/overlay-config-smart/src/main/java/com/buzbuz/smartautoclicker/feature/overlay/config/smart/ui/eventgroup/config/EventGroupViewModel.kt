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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.eventgroup.config

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [EventGroupScreen]. The event group edition must be started before creating it. */
@OverlayViewModel
class EventGroupViewModel @Inject constructor(
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val editedGroupHasChanged: StateFlow<Boolean> = editionRepository.editionState.editedEventGroupState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing an event group. If that's not the case, dialog should be closed. */
    val isEditingEventGroup: Flow<Boolean> = editionRepository.isEditingEventGroup

    /** Null while loading. */
    val uiState: StateFlow<EventGroupUiState?> = editionRepository.editionState.editedEventGroupState
        .map { it.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedGroupHasChanged.value

    fun getGroupEventCount(): Int =
        editionRepository.editionState.getEditedEventGroup()?.events?.size ?: 0

    /** Tells if deleting the edited group will also delete actions of other groups referencing its events. */
    fun isGroupHaveRelatedActions(): Boolean =
        editionRepository.editionState.isEditedEventGroupReferencedByAction()

    fun setName(name: String) {
        updateEditedGroup { oldValue -> oldValue.copy(name = name) }
    }

    fun toggleEnabledOnStart() {
        updateEditedGroup { oldValue -> oldValue.copy(enabledOnStart = !oldValue.enabledOnStart) }
    }

    /** Add the edited group to the scenario, or update it if it is already in it. Ends the group edition. */
    fun saveGroup() {
        editionRepository.upsertEditedEventGroup()
    }

    /** Remove the edited group and its events from the scenario. Ends the group edition. */
    fun deleteGroup() {
        editionRepository.deleteEditedEventGroup()
    }

    /** Drop all changes made to the edited group. Ends the group edition. */
    fun discardGroup() {
        editionRepository.stopEventGroupEdition()
    }

    private fun updateEditedGroup(closure: (oldValue: EventGroup) -> EventGroup) {
        editionRepository.editionState.getEditedEventGroup()?.let { group ->
            editionRepository.updateEditedEventGroup(closure(group))
        }
    }

    private fun EditedElementState<EventGroup>.toUiState(): EventGroupUiState? {
        val group = value ?: return null

        return EventGroupUiState(
            canBeSaved = canBeSaved,
            name = group.name,
            nameError = group.name.isEmpty(),
            enabledOnStart = group.enabledOnStart,
        )
    }
}
