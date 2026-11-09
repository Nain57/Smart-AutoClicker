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
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/**
 * ViewModel for the [EventTogglesScreen]. The action edition must be started before creating it, the toggles are
 * created for the edited action.
 */
@OverlayViewModel
class EventTogglesViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as EventTogglesDestination

    /** The toggle type selected for each event of the scenario, null for the events that are not changed. */
    private val selectedToggleTypes: MutableStateFlow<Map<Identifier, ToggleEvent.ToggleType?>> = MutableStateFlow(
        args.scenarioEvents.associate { event ->
            event.id to args.eventToggles.find { toggle -> toggle.targetEventId == event.id }?.toggleType
        }
    )

    val uiState: StateFlow<EventTogglesUiState?> = selectedToggleTypes
        .map { toggleTypes -> toUiState(toggleTypes) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** @param type the new change of the event state, null to not change it. */
    fun setEventToggleType(eventId: Identifier, type: ToggleEvent.ToggleType?) {
        selectedToggleTypes.update { toggleTypes ->
            if (!toggleTypes.containsKey(eventId)) return@update toggleTypes
            toggleTypes + (eventId to type)
        }
    }

    /**
     * @return the toggles of the events with a selected type. The existing toggles keep their identifier, so they are
     * updated instead of being recreated.
     */
    fun getEventToggles(): List<EventToggle> =
        args.scenarioEvents.mapNotNull { event ->
            val type = selectedToggleTypes.value[event.id] ?: return@mapNotNull null
            val existingToggle = args.eventToggles.find { toggle -> toggle.targetEventId == event.id }

            if (existingToggle != null) {
                editionRepository.editedItemsBuilder.createNewEventToggle(
                    id = existingToggle.id,
                    targetEventId = event.id,
                    toggleType = type,
                )
            } else {
                editionRepository.editedItemsBuilder.createNewEventToggle(
                    targetEventId = event.id,
                    toggleType = type,
                )
            }
        }

    private fun toUiState(toggleTypes: Map<Identifier, ToggleEvent.ToggleType?>): EventTogglesUiState {
        val screenSection = EventTogglesSection(
            title = R.string.list_header_image_events,
            items = args.scenarioEvents
                .filterIsInstance<ScreenEvent>()
                .sortedBy { it.priority }
                .map { it.toUiItem(toggleTypes[it.id]) },
        )
        val triggerSection = EventTogglesSection(
            title = R.string.list_header_trigger_events,
            items = args.scenarioEvents
                .filterIsInstance<TriggerEvent>()
                .map { it.toUiItem(toggleTypes[it.id]) },
        )

        val sections =
            if (editionRepository.editionState.getEditedEvent() is TriggerEvent) listOf(triggerSection, screenSection)
            else listOf(screenSection, triggerSection)

        return EventTogglesUiState(sections = sections.filter { it.items.isNotEmpty() })
    }
}

private fun Event.toUiItem(toggleType: ToggleEvent.ToggleType?): EventToggleUiItem =
    EventToggleUiItem(
        eventId = id,
        name = name,
        actionsCount = actions.size.toString(),
        conditionsCount = conditions.size.toString(),
        conditionIcon = when (this) {
            is ScreenEvent -> R.drawable.ic_condition
            is TriggerEvent -> R.drawable.ic_trigger_condition
        },
        toggleType = toggleType,
    )
