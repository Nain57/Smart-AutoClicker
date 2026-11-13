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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.eventgroup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.copy.CopyListEntry
import com.buzbuz.smartautoclicker.core.base.copy.CopySection
import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.copy.allItems
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.EventGroupsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetEventGroupsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [EventGroupCopyScreen]. */
@OverlayViewModel
class EventGroupCopyViewModel @Inject constructor(
    getEventGroupsForCopyUseCase: GetEventGroupsForCopyUseCase,
    private val getCopyListEntries: GetCopyListEntriesUseCase,
    private val isEventRelatedToUnreachableItemUseCase: IsEventRelatedToUnreachableItemUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    private val checkedForCopy: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    /** The groups available for copy, in their displayed order. */
    private val sortedGroupsToCopy: StateFlow<List<CopySection<EventGroup>>?> = getEventGroupsForCopyUseCase()
        .map { groups -> groups.toSortedSections() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uiState: StateFlow<EventGroupCopyUiState?> =
        combine(sortedGroupsToCopy, checkedForCopy, searchQuery) { sections, checked, query ->
            sections ?: return@combine null
            EventGroupCopyUiState(
                items = getCopyListEntries(sections, query, EventGroup::name).map { entry ->
                    when (entry) {
                        is CopyListEntry.Header -> EventGroupCopyItem.Header(entry.title)
                        is CopyListEntry.Item -> entry.value.toCopyItem(checked)
                    }
                },
                canBeCopied = sections.allItems().any { group -> group.id in checked },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun updateSearchQuery(query: String) {
        searchQuery.update { query }
    }

    fun toggleCheckedForCopy(group: EventGroup) {
        checkedForCopy.update { old ->
            if (group.id in old) old - group.id
            else old + group.id
        }
    }

    /**
     * @return a copy of each checked group and of its events, including the ones hidden by the search, in their
     * displayed order. The event toggles between the copied events target the copies.
     */
    fun getEventGroupsCopy(): List<EventGroup> {
        val checked = checkedForCopy.value
        val groupsToCopy = sortedGroupsToCopy.value?.allItems()
            ?.filter { group -> group.id in checked }
            ?: return emptyList()

        return editionRepository.editedItemsBuilder.createNewEventGroupsFrom(groupsToCopy)
    }

    fun eventGroupsCopyShouldWarnUser(copyGroups: List<EventGroup>): Boolean {
        val copyEvents = copyGroups.flatMap { group -> group.events }
        return copyEvents.any { event -> isEventRelatedToUnreachableItemUseCase(event, copyEvents) }
    }

    /** @return the copied groups, with their events replaced by their fixed version. */
    fun applyFixedEvents(copyGroups: List<EventGroup>, fixedEvents: List<Event>): List<EventGroup> {
        val fixedEventsById = fixedEvents.associateBy { event -> event.id }
        return copyGroups.map { group ->
            group.copy(events = group.events.map { event -> fixedEventsById[event.id] ?: event })
        }
    }

    fun saveCopyEventGroups(groupCopies: List<EventGroup>) {
        if (groupCopies.isEmpty()) return

        groupCopies.forEach { group ->
            editionRepository.startEventGroupEdition(group)
            editionRepository.upsertEditedEventGroup()
            editionRepository.stopEventGroupEdition()
        }

        val eventCopies = groupCopies.flatMap { group -> group.events }
        if (eventCopies.isEmpty()) return

        eventCopies.forEach { event ->
            editionRepository.startEventEdition(event)
            editionRepository.upsertEditedEvent()
        }
        editionRepository.stopEventEdition()
    }

    private fun EventGroupsForCopy.toSortedSections(): List<CopySection<EventGroup>> =
        listOf(
            CopySection(R.string.list_header_copy_event_group_this, thisScenario.sortedBy { it.name }),
            CopySection(R.string.list_header_copy_event_group_other, otherScenario.sortedBy { it.name }),
        )

    private fun EventGroup.toCopyItem(checked: Set<Identifier>): EventGroupCopyItem.GroupItem =
        EventGroupCopyItem.GroupItem(
            group = this,
            haveError = !isComplete(),
            checked = id in checked,
        )
}
