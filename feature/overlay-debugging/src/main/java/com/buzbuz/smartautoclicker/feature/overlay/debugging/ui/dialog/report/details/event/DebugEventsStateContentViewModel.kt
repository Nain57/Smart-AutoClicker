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
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllEventStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [DebugEventsStatePage]. */
@OverlayViewModel
class DebugEventsStateContentViewModel @Inject constructor(
    destination: OverlayDestination,
    getOccurrenceEvent: GetOccurrenceEventUseCase,
    getAllEventState: GetDebugOccurrenceAllEventStateUseCase,
) : ViewModel() {

    private val args = destination as DebugReportEventOccurrenceDetailsDestination

    val uiState: StateFlow<DebugEventsStateContentUiState> =
        flow {
            getOccurrenceEvent(args.scenarioId, args.occurrence) ?: return@flow
            emitAll(getAllEventState(args.occurrence).map { states -> states.toUiState() })
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DebugEventsStateContentUiState.Loading,
        )

    private fun List<DebugEventOccurrenceEventState>.toUiState(): DebugEventsStateContentUiState =
        if (isEmpty()) DebugEventsStateContentUiState.Empty
        else DebugEventsStateContentUiState.Available(
            eventsState = map { state ->
                DebugEventStateItem(
                    eventId = state.eventId,
                    eventName = state.eventName,
                    isEnabled = state.currentValue,
                    haveChanged = state.previousValue != null,
                )
            },
        )
}
