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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.scenario.triggerevents

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.availability.IsTriggerEventCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.event.UiTriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.event.toUiTriggerEvent

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject


@OverlayViewModel
class TriggerEventListViewModel @Inject constructor(
    isTriggerEventCopyAvailableUseCase: IsTriggerEventCopyAvailableUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val events: Flow<List<UiTriggerEvent>> = editionRepository.editionState.editedTriggerEventsState
        .mapNotNull { triggerEventsState ->
            triggerEventsState.value?.map { triggerEvent ->
                triggerEvent.toUiTriggerEvent(inError = !triggerEvent.isComplete())
            }
        }

    /** Null while loading. */
    val uiState: StateFlow<TriggerEventListUiState?> =
        combine(events, isTriggerEventCopyAvailableUseCase()) { events, isCopyAvailable ->
            TriggerEventListUiState(events = events, isCopyVisible = isCopyAvailable)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Creates a new event item.
     * @param context the Android context.
     * @return the new event item.
     */
    fun createNewEvent(context: Context): TriggerEvent =
        editionRepository.editedItemsBuilder. createNewTriggerEvent(context)

    fun startEventEdition(event: TriggerEvent) = editionRepository.startEventEdition(event)

    /** Add or update an event. If the event id is unset, it will be added. If not, updated. */
    fun saveEventEdition() = editionRepository.upsertEditedEvent()

    /** Delete an event. */
    fun deleteEditedEvent() = editionRepository.deleteEditedEvent()

    /** Drop all changes made to the currently edited event. */
    fun dismissEditedEvent() = editionRepository.stopEventEdition()
}
