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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsEventCopyAvailableUseCase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [EventsPage]. */
@OverlayViewModel
class EventsViewModel @Inject constructor(
    isEventCopyAvailableUseCase: IsEventCopyAvailableUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    /**
     * The group whose events are displayed. Selecting a group doesn't start its edition, it is only browsed: its
     * events are edited one by one.
     */
    private val selectedGroupId: MutableStateFlow<Identifier?> = MutableStateFlow(null)

    private val groups: Flow<List<UiEventGroup>> = editionRepository.editionState.allEditedEventGroupsFlow
        .map { groups -> groups.map { it.toUiEventGroup() } }

    /** Null while loading. */
    val uiState: StateFlow<EventsUiState?> =
        combine(groups, selectedGroupId, isEventCopyAvailableUseCase()) { groups, selectedId, isCopyAvailable ->
            EventsUiState(
                groups = groups,
                selectedGroup = selectedId?.let { id -> groups.find { it.group.id == id } },
                scenarioHasEvents = groups.any { it.eventsCount > 0 },
                isCopyVisible = isCopyAvailable,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Display the events of a group, or the groups list if [group] is null. */
    fun selectGroup(group: UiEventGroup?) {
        selectedGroupId.value = group?.group?.id
    }

    /** Update the priority of the groups in the scenario. */
    fun updateGroupsPriority(groups: List<UiEventGroup>) =
        editionRepository.updateEventGroupsOrder(groups.map { it.group })

    /** Update the priority of the events in [group]. */
    fun updateEventsPriority(group: UiEventGroup, events: List<UiGroupEvent>) =
        editionRepository.updateGroupEventsOrder(group.group.id, events.map { it.event })
}
