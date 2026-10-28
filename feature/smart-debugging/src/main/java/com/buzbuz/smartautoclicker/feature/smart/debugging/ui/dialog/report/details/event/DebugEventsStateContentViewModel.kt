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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugEventOccurrenceEventState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllScreenEventStateUseCase
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugOccurrenceAllTriggerEventStateUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.R
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [DebugEventsStatePage]. */
@OverlayViewModel
class DebugEventsStateContentViewModel @Inject constructor(
    destination: OverlayDestination,
    getOccurrenceEvent: GetOccurrenceEventUseCase,
    getAllImgEvtState: GetDebugOccurrenceAllScreenEventStateUseCase,
    getAllTrigEvtState: GetDebugOccurrenceAllTriggerEventStateUseCase,
) : ViewModel() {

    private val args = destination as DebugReportEventOccurrenceDetailsDestination

    val uiState: StateFlow<DebugEventsStateContentUiState> =
        flow {
            getOccurrenceEvent(args.scenarioId, args.occurrence) ?: return@flow
            emitAll(
                combine(getAllImgEvtState(args.occurrence), getAllTrigEvtState(args.occurrence)) { imgStates, trigStates ->
                    toUiState(imgStates.toUiItems(IMAGE_EVENT_KEY_PREFIX), trigStates.toUiItems(TRIGGER_EVENT_KEY_PREFIX))
                }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DebugEventsStateContentUiState.Loading,
        )

    private fun List<DebugEventOccurrenceEventState>.toUiItems(keyPrefix: String): List<DebugEventStateItem.EventState> =
        map { state ->
            DebugEventStateItem.EventState(
                key = "$keyPrefix${state.eventId}",
                eventName = state.eventName,
                isEnabled = state.currentValue,
                haveChanged = state.previousValue != null,
            )
        }

    private fun toUiState(
        imgItems: List<DebugEventStateItem>,
        trigItems: List<DebugEventStateItem>,
    ): DebugEventsStateContentUiState {
        if (imgItems.isEmpty() && trigItems.isEmpty()) return DebugEventsStateContentUiState.Empty

        return DebugEventsStateContentUiState.Available(
            eventsState = buildList {
                if (imgItems.isNotEmpty()) {
                    add(getImageEventsHeader())
                    addAll(imgItems)
                }

                if (trigItems.isNotEmpty()) {
                    add(getTriggerEventsHeader())
                    addAll(trigItems)
                }
            },
        )
    }

    private fun getImageEventsHeader(): DebugEventStateItem.Header =
        DebugEventStateItem.Header(
            title = R.string.item_event_state_header_image,
            icon = R.drawable.ic_condition,
        )

    private fun getTriggerEventsHeader(): DebugEventStateItem.Header =
        DebugEventStateItem.Header(
            title = R.string.item_event_state_header_trigger,
            icon = R.drawable.ic_trigger_event,
        )
}

private const val IMAGE_EVENT_KEY_PREFIX = "image_"
private const val TRIGGER_EVENT_KEY_PREFIX = "trigger_"
