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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiImageEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiTriggerEvent

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/**
 * View model for the [FixEventsCopyScreen].
 * The events are copied into the edited scenario, so its edition state is used as reference.
 */
@OverlayViewModel
class FixEventsCopyViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
    private val isEventRelatedToUnreachableItemUseCase: IsEventRelatedToUnreachableItemUseCase,
) : ViewModel() {

    private val args = destination as FixEventsCopyDestination

    private val eventsToCopy: MutableStateFlow<List<Event>> = MutableStateFlow(args.eventsToCopy)

    val uiState: StateFlow<FixEventsCopyUiState?> = eventsToCopy
        .map { events -> events.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun updateEvent(newEvent: Event) {
        eventsToCopy.update { old ->
            old.map { event -> if (event.id == newEvent.id) newEvent else event }
        }
    }

    fun getFixedEventsToCopy(): List<Event> =
        eventsToCopy.value

    /** @return the events of the scenario once the copy is saved. */
    fun getResultingEventList(): List<Event> =
        eventsToCopy.value.toResultingEventList()

    private fun List<Event>.toResultingEventList(): List<Event> =
        this + editionRepository.editionState.getAllEditedEvents()

    private fun List<Event>.toUiState(): FixEventsCopyUiState {
        val resultingEvents = toResultingEventList()

        val items = map { event ->
            val isValidForCopy = event.isComplete() && !isEventRelatedToUnreachableItemUseCase(event, resultingEvents)
            when (event) {
                is ScreenEvent -> FixEventCopyItem.Image(event.toUiImageEvent(inError = false), isValidForCopy)
                is TriggerEvent -> FixEventCopyItem.Trigger(event.toUiTriggerEvent(inError = false), isValidForCopy)
            }
        }

        return FixEventsCopyUiState(
            items = items,
            canBeCopied = items.all { item -> item.isValidForCopy },
        )
    }
}
