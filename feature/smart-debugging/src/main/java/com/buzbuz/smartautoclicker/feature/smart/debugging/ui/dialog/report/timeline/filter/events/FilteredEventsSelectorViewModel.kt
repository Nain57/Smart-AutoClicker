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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.GetLastReportScenarioUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.timeline.filter.DebugReportTimelineFilter

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [FilteredEventsSelectorScreen]. */
@OverlayViewModel
class FilteredEventsSelectorViewModel @Inject constructor(
    destination: OverlayDestination,
    getLastReportScenario: GetLastReportScenarioUseCase,
) : ViewModel() {

    private val args = destination as FilteredEventsSelectorDestination

    /** Contains the ids of the events to be filtered. Basically the inverse of the checkbox state. */
    private val filteredIds: MutableStateFlow<Set<Long>> = MutableStateFlow(args.eventsFilter.filteredIds)

    /** The events of the scenario referenced by the last debug report. Null if not found or no reports. */
    private val allEvents: Flow<List<Event>?> = when (args.eventsFilter) {
        is DebugReportTimelineFilter.Events.Image -> getLastReportScenario.screenEvents()
        is DebugReportTimelineFilter.Events.Trigger -> getLastReportScenario.triggerEvents()
    }

    /** Null while the events are loading. */
    val uiState: StateFlow<FilteredEventsSelectorUiState?> = combine(allEvents, filteredIds, ::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFilteredState(eventId: Long, state: Boolean) {
        filteredIds.update { ids -> if (state) ids - eventId else ids + eventId }
    }

    fun getFilter(): DebugReportTimelineFilter.Events =
        args.eventsFilter.copyFilter(filteredIds = filteredIds.value)

    private fun toUiState(events: List<Event>?, ids: Set<Long>): FilteredEventsSelectorUiState =
        FilteredEventsSelectorUiState(
            title = when (args.eventsFilter) {
                is DebugReportTimelineFilter.Events.Image -> R.string.field_debug_filter_image_events_title
                is DebugReportTimelineFilter.Events.Trigger -> R.string.field_debug_filter_trigger_events_title
            },
            items = events?.map { event ->
                FilteredEventsSelectorItem(
                    eventId = event.id.databaseId,
                    eventName = event.name,
                    eventState = !ids.contains(event.id.databaseId),
                )
            } ?: emptyList(),
        )
}
