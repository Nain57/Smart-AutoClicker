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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.GetScreenEventsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.GetTriggerEventsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.copy.EventsForCopy
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.event.toUiImageEvent
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.event.toUiTriggerEvent
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.CopyListEntry
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.CopySection
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.allItems

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [EventCopyScreen]. */
@OverlayViewModel
class EventCopyViewModel @Inject constructor(
    destination: OverlayDestination,
    getScreenEventsForCopyUseCase: GetScreenEventsForCopyUseCase,
    getTriggerEventsForCopyUseCase: GetTriggerEventsForCopyUseCase,
    private val getCopyListEntries: GetCopyListEntriesUseCase,
    private val isEventRelatedToUnreachableItemUseCase: IsEventRelatedToUnreachableItemUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as EventCopyDestination

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    private val checkedForCopy: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    /** The events available for copy, in their displayed order. */
    private val sortedEventsToCopy: StateFlow<List<CopySection<Event>>?> =
        (if (args.requestTriggerEvents) getTriggerEventsForCopyUseCase() else getScreenEventsForCopyUseCase())
            .map { events -> events.toSortedSections() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uiState: StateFlow<EventCopyUiState?> =
        combine(sortedEventsToCopy, checkedForCopy, searchQuery) { sections, checked, query ->
            sections ?: return@combine null
            EventCopyUiState(
                items = getCopyListEntries(sections, query, Event::name).map { entry ->
                    when (entry) {
                        is CopyListEntry.Header -> EventCopyItem.Header(entry.title)
                        is CopyListEntry.Item -> entry.value.toCopyItem(checked)
                    }
                },
                canBeCopied = sections.allItems().any { event -> event.id in checked },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun updateSearchQuery(query: String) {
        searchQuery.update { query }
    }

    fun toggleCheckedForCopy(event: Event) {
        checkedForCopy.update { old ->
            if (event.id in old) old - event.id
            else old + event.id
        }
    }

    /** @return a copy of each checked event, including the ones hidden by the search, in their displayed order. */
    fun getEventsCopy(): List<Event> {
        val checked = checkedForCopy.value
        return sortedEventsToCopy.value?.allItems()
            ?.filter { event -> event.id in checked }
            ?.map { event -> event.createCopy() }
            ?: emptyList()
    }

    fun eventsCopyShouldWarnUser(copyEvents: List<Event>): Boolean =
        copyEvents.any { event -> isEventRelatedToUnreachableItemUseCase(event, copyEvents) }

    fun saveCopyEvents(eventCopies: List<Event>) {
        if (eventCopies.isEmpty()) return

        eventCopies.forEach { event ->
            editionRepository.startEventEdition(event)
            editionRepository.upsertEditedEvent()
        }
        editionRepository.stopEventEdition()
    }

    private fun Event.createCopy(): Event =
        when (this) {
            is ScreenEvent -> editionRepository.editedItemsBuilder.createNewImageEventFrom(this)
            is TriggerEvent -> editionRepository.editedItemsBuilder.createNewTriggerEventFrom(this)
        }

    private fun EventsForCopy<out Event>.toSortedSections(): List<CopySection<Event>> =
        listOf(
            CopySection(R.string.list_header_copy_event_this, thisScenario.sortedBy { it.name }),
            CopySection(R.string.list_header_copy_event_all, otherScenario.sortedBy { it.name }),
        )

    private fun Event.toCopyItem(checked: Set<Identifier>): EventCopyItem.EventItem =
        when (this) {
            is ScreenEvent -> EventCopyItem.EventItem.Image(
                uiEvent = toUiImageEvent(inError = !isComplete()),
                checked = id in checked,
            )

            is TriggerEvent -> EventCopyItem.EventItem.Trigger(
                uiEvent = toUiTriggerEvent(inError = !isComplete()),
                checked = id in checked,
            )
        }
}
