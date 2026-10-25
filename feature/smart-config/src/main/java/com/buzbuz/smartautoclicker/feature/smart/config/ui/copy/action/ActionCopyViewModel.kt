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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.copy.action

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.feature.smart.config.R
import com.buzbuz.smartautoclicker.feature.smart.config.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.GetActionsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.copy.ActionsForCopy
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.copy.unreachable.IsActionRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.action.GetActionUiItemUseCase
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

/** ViewModel for the [ActionCopyScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class ActionCopyViewModel @Inject constructor(
    getActionsForCopyUseCase: GetActionsForCopyUseCase,
    private val getCopyListEntries: GetCopyListEntriesUseCase,
    private val getActionUiItem: GetActionUiItemUseCase,
    private val isActionRelatedToUnreachableItemUseCase: IsActionRelatedToUnreachableItemUseCase,
    private val editionRepository: EditionRepository,
) : ViewModel() {

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")
    private val checkedForCopy: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    /** The actions available for copy, in their displayed order. */
    private val sortedActionsToCopy: StateFlow<List<CopySection<Action>>?> = getActionsForCopyUseCase()
        .map { actions -> actions.toSortedSections() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val uiState: StateFlow<ActionCopyUiState?> =
        combine(sortedActionsToCopy, checkedForCopy, searchQuery) { sections, checked, query ->
            sections ?: return@combine null
            ActionCopyUiState(
                items = getCopyListEntries(sections, query) { action -> action.name.orEmpty() }.map { entry ->
                    when (entry) {
                        is CopyListEntry.Header -> ActionCopyItem.HeaderItem(entry.title)
                        is CopyListEntry.Item -> entry.value.toCopyItem(checked)
                    }
                },
                canBeCopied = sections.allItems().any { action -> action.id in checked },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)


    fun updateSearchQuery(query: String) {
        searchQuery.update { query }
    }

    fun toggleCheckedForCopy(actionId: Identifier) {
        checkedForCopy.update { old ->
            if (actionId in old) old - actionId
            else old + actionId
        }
    }

    /** @return a copy of each checked action, including the ones hidden by the search, in their displayed order. */
    fun getActionsCopy(): List<Action> {
        val checked = checkedForCopy.value
        return sortedActionsToCopy.value?.allItems()
            ?.filter { action -> action.id in checked }
            ?.map { action -> editionRepository.editedItemsBuilder.createNewActionFrom(action) }
            ?: emptyList()
    }

    fun actionsCopyShouldWarnUser(copyActions: List<Action>): Boolean =
        copyActions.any { action -> isActionRelatedToUnreachableItemUseCase(action) }

    /** Add the copies to the edited event. */
    fun saveCopyActions(actionCopies: List<Action>) {
        actionCopies.forEach { action ->
            editionRepository.startActionEdition(action)
            editionRepository.upsertEditedAction()
        }
    }

    private fun ActionsForCopy.toSortedSections(): List<CopySection<Action>> =
        listOf(
            CopySection(R.string.list_header_copy_action_this, thisEvent.sortedBy { it.name.orEmpty() }),
            CopySection(R.string.list_header_copy_action_this_scenario, thisScenario.sortedBy { it.name.orEmpty() }),
            CopySection(R.string.list_header_copy_action_all, otherScenario.sortedBy { it.name.orEmpty() }),
        )

    private fun Action.toCopyItem(checked: Set<Identifier>): ActionCopyItem.ActionItem =
        ActionCopyItem.ActionItem(
            uiAction = getActionUiItem(action = this, parent = null),
            checked = id in checked,
        )
}
