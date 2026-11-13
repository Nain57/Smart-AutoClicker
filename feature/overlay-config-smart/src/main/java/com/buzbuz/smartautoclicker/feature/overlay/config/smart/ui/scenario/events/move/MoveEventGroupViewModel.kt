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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.move

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.UiEventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events.toUiEventGroup

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [MoveEventGroupDialog]. */
@OverlayViewModel
class MoveEventGroupViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as MoveEventGroupDestination

    /** Null while loading. */
    val uiState: StateFlow<MoveEventGroupUiState?> = editionRepository.editionState.allEditedEventGroupsFlow
        .map { groups ->
            MoveEventGroupUiState(
                groups = groups
                    .filter { group -> group.id != args.sourceGroupId }
                    .map { group -> group.toUiEventGroup() },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Start the edition of a new event group, before displaying its configuration. */
    fun startNewEventGroupEdition() {
        editionRepository.startEventGroupEdition(
            editionRepository.editedItemsBuilder.createNewEventGroup(context)
        )
    }

    /** Move the events of the destination to the end of [group]. */
    fun moveEventsTo(group: UiEventGroup) {
        editionRepository.moveEventsToGroup(args.eventIds, group.group.id)
    }
}
