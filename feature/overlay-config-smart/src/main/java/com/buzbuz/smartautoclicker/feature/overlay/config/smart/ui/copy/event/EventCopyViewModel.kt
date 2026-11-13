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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.copy.CopyListEntry
import com.buzbuz.smartautoclicker.core.base.copy.CopySection
import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.copy.allItems
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.EventsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetEventsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase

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
    getEventsForCopyUseCase: GetEventsForCopyUseCase,
    private val getCopyListEntries: GetCopyListEntriesUseCase,
    private val isEventRelatedToUnreachableItemUseCase: IsEventRelatedToUnreachableItemUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val args = destination as EventCopyDestination

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    private val checkedForCopy: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    /** The events available for copy, in their displayed order. */
    private val sortedEventsToCopy: StateFlow<List<CopySection<Event>>?> = getEventsForCopyUseCase()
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

    /**
     * @return a copy of each checked event, including the ones hidden by the search, in their displayed order.
     * The copies belong to the destination group, and the event toggles between them target the copies.
     */
    fun getEventsCopy(): List<Event> {
        val checked = checkedForCopy.value
        val eventsToCopy = sortedEventsToCopy.value?.allItems()
            ?.filter { event -> event.id in checked }
            ?: return emptyList()

        return editionRepository.editedItemsBuilder.createNewEventsFrom(eventsToCopy, args.groupId)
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

    private fun EventsForCopy.toSortedSections(): List<CopySection<Event>> =
        listOf(
            CopySection(R.string.list_header_copy_event_this, thisScenario.sortedBy { it.name }),
            CopySection(R.string.list_header_copy_event_all, otherScenario.sortedBy { it.name }),
        )

    private fun Event.toCopyItem(checked: Set<Identifier>): EventCopyItem.EventItem =
        EventCopyItem.EventItem(
            uiEvent = toUiEvent(inError = !isComplete()),
            checked = id in checked,
        )
}
