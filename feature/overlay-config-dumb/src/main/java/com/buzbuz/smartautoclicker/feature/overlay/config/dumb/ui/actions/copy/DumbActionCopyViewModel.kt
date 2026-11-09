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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.copy.CopyListEntry
import com.buzbuz.smartautoclicker.core.base.copy.CopySection
import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [DumbActionCopyScreen]. The dumb scenario edition must be started before creating it. */
@OverlayViewModel
internal class DumbActionCopyViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val getCopyListEntries: GetCopyListEntriesUseCase,
    private val dumbEditionRepository: DumbEditionRepository,
) : ViewModel() {

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")

    /** The actions available for copy, in their displayed order. Empty while no scenario is edited. */
    private val sortedActionsToCopy: StateFlow<List<CopySection<DumbActionDetails>>?> =
        combine(dumbEditionRepository.actionsToCopy, dumbEditionRepository.editedDumbScenario) { actions, scenario ->
            scenario ?: return@combine emptyList()

            val (thisActions, otherActions) = actions
                .map { action -> action.toDumbActionDetails(context) }
                .distinctBy { details -> details.copyIdentity() }
                .partition { details -> details.action.scenarioId == scenario.id }

            listOf(
                CopySection(R.string.list_header_copy_dumb_action_this, thisActions.sortedBy { it.name }),
                CopySection(R.string.list_header_copy_dumb_action_all, otherActions.sortedBy { it.name }),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Null while loading. */
    val uiState: StateFlow<DumbActionCopyUiState?> =
        combine(sortedActionsToCopy, searchQuery) { sections, query ->
            sections ?: return@combine null
            DumbActionCopyUiState(
                items = getCopyListEntries(sections, query) { details -> details.name }.map { entry ->
                    when (entry) {
                        is CopyListEntry.Header -> DumbActionCopyItem.HeaderItem(entry.title)
                        is CopyListEntry.Item -> DumbActionCopyItem.DumbActionItem(entry.value)
                    }
                },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun updateSearchQuery(query: String) {
        searchQuery.update { query }
    }

    /** @return a copy of [action] for the edited dumb scenario, with new identifiers. */
    fun createDumbActionCopy(action: DumbAction): DumbAction =
        dumbEditionRepository.dumbActionBuilder.createNewDumbActionFrom(action)

    /** Actions displayed identically in the list are listed once. */
    private fun DumbActionDetails.copyIdentity(): List<Any?> =
        listOf(name, detailsText, icon, haveError, repeatCountText)
}
