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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventGroupState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllEventStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [DebugEventsStatePage]. */
@OverlayViewModel
class DebugEventsStateContentViewModel @Inject constructor(
    destination: OverlayDestination,
    getOccurrenceEvent: GetOccurrenceEventUseCase,
    getAllEventState: GetDebugOccurrenceAllEventStateUseCase,
) : ViewModel() {

    private val args = destination as DebugReportEventOccurrenceDetailsDestination

    /** The expanded state chosen by the user for each group. Groups without a choice use the default state. */
    private val userExpandedGroups: MutableStateFlow<Map<Long, Boolean>> = MutableStateFlow(emptyMap())

    val uiState: StateFlow<DebugEventsStateContentUiState> =
        flow {
            getOccurrenceEvent(args.scenarioId, args.occurrence) ?: return@flow
            emitAll(
                combine(getAllEventState(args.occurrence), userExpandedGroups) { states, expandedGroups ->
                    states.toUiState(expandedGroups)
                }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DebugEventsStateContentUiState.Loading,
        )

    fun setGroupExpanded(groupId: Long, expanded: Boolean) {
        userExpandedGroups.update { expandedGroups -> expandedGroups + (groupId to expanded) }
    }

    /** Groups are expanded by default when they are alone, or when one of their events has changed. */
    private fun List<DebugEventOccurrenceEventGroupState>.toUiState(
        expandedGroups: Map<Long, Boolean>,
    ): DebugEventsStateContentUiState =
        if (isEmpty()) DebugEventsStateContentUiState.Empty
        else DebugEventsStateContentUiState.Available(
            groupsState = map { group ->
                val events = group.events.map { state ->
                    DebugEventStateItem(
                        eventId = state.eventId,
                        eventName = state.eventName,
                        isEnabled = state.currentValue,
                        haveChanged = state.previousValue != null,
                    )
                }

                DebugEventGroupStateItem(
                    groupId = group.groupId,
                    groupName = group.groupName,
                    isEnabled = group.currentValue,
                    haveChanged = group.previousValue != null,
                    isExpanded = expandedGroups[group.groupId] ?: (size == 1 || events.any { it.haveChanged }),
                    events = events,
                )
            },
        )
}
