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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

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

    /** The expanded state chosen by the user for each group. Groups without a choice use the default state. */
    private val userExpandedGroups: MutableStateFlow<Map<Identifier, Boolean>> = MutableStateFlow(emptyMap())

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<ToggleEventUiState?> = combine(
        editAction.editedActionState,
        editionRepository.editionState.allEditedEventGroupsFlow,
        editionRepository.editionState.allEditedEventsFlow,
        userExpandedGroups,
    ) { actionState, groups, events, expandedGroups ->
        actionState.toUiState(groups, events, expandedGroups)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    /**
     * Set the type applied to all groups and events. The types picked one by one are kept, and applied again once
     * the type is removed.
     *
     * @param type the type applied to all groups and events, or null to pick them one by one.
     */
    fun setToggleAllType(type: ToggleEvent.ToggleType?) {
        val toggleEvent = editAction.getEditedAction() as? ToggleEvent ?: return
        if (type == toggleEvent.toggleAllType) return

        editAction.updateEditedAction<ToggleEvent> { oldValue ->
            oldValue.copy(toggleAll = type != null, toggleAllType = type)
        }
    }

    /** @param type the change of the group own state, null to not change it. Has no effect on its events. */
    fun setGroupToggleType(groupId: Identifier, type: ToggleEvent.ToggleType?) {
        setTargetToggleType(ToggleTarget.EVENT_GROUP, groupId, type)
    }

    /** @param type the change of the event state, null to not change it. */
    fun setEventToggleType(eventId: Identifier, type: ToggleEvent.ToggleType?) {
        setTargetToggleType(ToggleTarget.EVENT, eventId, type)
    }

    fun setGroupExpanded(groupId: Identifier, expanded: Boolean) {
        userExpandedGroups.update { expandedGroups -> expandedGroups + (groupId to expanded) }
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

    /** The list is locked while all groups and events are changed, so the picks can't be modified. */
    private fun setTargetToggleType(target: ToggleTarget, targetId: Identifier, type: ToggleEvent.ToggleType?) {
        val toggleEvent = editAction.getEditedAction() as? ToggleEvent ?: return
        if (toggleEvent.toggleAll) return

        val existingToggle = toggleEvent.eventToggles.find { toggle -> toggle.isTargeting(target, targetId) }
        if (existingToggle?.toggleType == type) return

        val newToggles = when {
            type == null -> toggleEvent.eventToggles.filterNot { toggle -> toggle === existingToggle }
            existingToggle != null -> toggleEvent.eventToggles.map { toggle ->
                if (toggle === existingToggle) toggle.copy(toggleType = type) else toggle
            }
            else -> toggleEvent.eventToggles + editionRepository.editedItemsBuilder.createNewEventToggle(
                toggleTarget = target,
                toggleTargetId = targetId,
                toggleType = type,
            )
        }

        editAction.updateEditedAction<ToggleEvent> { oldValue -> oldValue.copy(eventToggles = newToggles) }
    }

    private fun EditedElementState<Action>.toUiState(
        groups: List<EventGroup>,
        events: List<Event>,
        userExpandedGroups: Map<Identifier, Boolean>,
    ): ToggleEventUiState? {
        val toggleEvent = value as? ToggleEvent ?: return null
        val toggleAllType = if (toggleEvent.toggleAll) toggleEvent.toggleAllType else null

        val groupPicks = toggleEvent.eventToggles.picksOf(ToggleTarget.EVENT_GROUP)
        val eventPicks = toggleEvent.eventToggles.picksOf(ToggleTarget.EVENT)
        val eventsByGroup = events.groupBy { event -> event.groupId }
        val isExpandedByDefault = groups.size == 1

        val groupItems = groups.map { group ->
            val groupEvents = eventsByGroup[group.id].orEmpty()
            val isExpanded = userExpandedGroups[group.id] ?: isExpandedByDefault

            GroupToggleUiItem(
                groupId = group.id,
                name = group.name,
                isExpanded = isExpanded,
                hiddenChangesCount =
                    if (isExpanded || toggleAllType != null) 0
                    else groupEvents.count { event -> event.id in eventPicks },
                toggleType = toggleAllType ?: groupPicks[group.id],
                events = groupEvents.map { event -> event.toUiItem(toggleAllType ?: eventPicks[event.id]) },
            )
        }

        // Toggles targeting a removed group or event are not displayed, so they are not counted.
        val changesCount = groups.count { group -> group.id in groupPicks } +
                groups.sumOf { group -> eventsByGroup[group.id].orEmpty().count { event -> event.id in eventPicks } }

        return ToggleEventUiState(
            canBeSaved = canBeSaved && (toggleAllType != null || changesCount > 0),
            name = toggleEvent.name ?: "",
            nameError = toggleEvent.name.isNullOrEmpty(),
            toggleAllType = toggleAllType,
            changesCount = changesCount,
            groups = groupItems,
        )
    }
}

private fun EventToggle.isTargeting(target: ToggleTarget, targetId: Identifier): Boolean =
    toggleTarget == target && toggleTargetId == targetId

private fun List<EventToggle>.picksOf(target: ToggleTarget): Map<Identifier, ToggleEvent.ToggleType> =
    mapNotNull { toggle ->
        val targetId = toggle.toggleTargetId
        if (toggle.toggleTarget != target || targetId == null) null else targetId to toggle.toggleType
    }.toMap()
