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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.core.common.backup.ImportedScenariosHolder
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.toGraceReminder
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioList
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ScenarioListViewModel @Inject constructor(
    @param:Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
    filteredScenarioListUseCase: FilteredScenarioListUseCase,
    private val settingsRepository: SettingsRepository,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
    private val qsTileRepository: QSTileRepository,
    private val importedScenariosHolder: ImportedScenariosHolder,
    revenueRepository: IRevenueRepository,
) : ViewModel() {

    /** Current state type of the ui. */
    private val uiStateType = MutableStateFlow(ScenarioListUiState.Type.SELECTION)

    /** The expanded state chosen by the user for each item key, overriding the default one. */
    private val expandedOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** The currently searched action name. Null if no is. */
    private val searchQuery = MutableStateFlow<String?>(null)

    /** The dialog currently displayed. Null if there is none. */
    private val dialog = MutableStateFlow<ScenarioListUiState.Dialog?>(null)

    private val listContent = combine(
        uiStateType,
        filteredScenarioListUseCase(searchQuery),
        expandedOverrides,
        importedScenariosHolder.importedScenarios.map { keys -> keys.mapTo(HashSet()) { it.toItemKey() } },
    ) { stateType, scenarioList, expanded, importedKeys ->
        ListContent(
            type = stateType,
            isSearchAvailable = scenarioList.items.isNotEmpty(),
            displayedItems = scenarioList.toDisplayedItems(expanded, importedKeys),
        )
    }

    private val proGraceReminder = combine(
        revenueRepository.proStatus,
        settingsRepository.proGraceReminderDismissedAtMs,
    ) { proStatus, dismissedAtMs ->
        proStatus.toGraceReminder(dismissedAtMs, nowMs = System.currentTimeMillis())
    }

    /** The state of the ui. Null while loading. */
    val uiState: StateFlow<ScenarioListUiState?> = combine(
        listContent,
        dialog,
        smartRepository.legacyConditionsCount.map { it != 0 },
        proGraceReminder,
    ) { content, currentDialog, needsMigration, graceReminder ->
        ScenarioListUiState(
            type = content.type,
            isSearchAvailable = content.isSearchAvailable,
            listContent = content.displayedItems,
            dialog = currentDialog,
            needsConditionMigration = needsMigration,
            proGraceReminder = graceReminder,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )

    fun startSearch() {
        setUiStateType(ScenarioListUiState.Type.SEARCH)
        searchQuery.update { "" }
    }

    /**
     * Update the action search query.
     * @param query the new query.
     */
    fun updateSearchQuery(query: String) {
        if (uiStateType.value != ScenarioListUiState.Type.SEARCH) return
        searchQuery.update { query }
    }

    fun stopSearch() {
        searchQuery.update { null }
        setUiStateType(ScenarioListUiState.Type.SELECTION)
    }

    fun updateSortType(type: ScenarioSortType) {
        settingsRepository.setScenarioSortType(type)
    }

    fun updateSortOrder(isChecked: Boolean) {
        settingsRepository.setScenarioSortOrder(isChecked)
    }

    fun updateDumbVisible(show: Boolean) {
        settingsRepository.setScenarioSortShowDumb(show)
    }

    fun updateSmartVisible(show: Boolean) {
        settingsRepository.setScenarioSortShowSmart(show)
    }

    /** Expand or collapse the details of a scenario. */
    fun expandCollapseItem(item: Item.ScenarioItem) {
        expandedOverrides.update { overrides -> overrides + (item.key to !item.expanded) }
    }

    /** Ask the user to confirm the deletion of a scenario. */
    fun requestScenarioDeletion(item: Item.ScenarioItem) {
        dialog.value = ScenarioListUiState.Dialog.DeleteScenario(item)
    }

    /**
     * Delete the scenario of the deletion dialog.
     * This will also delete all child entities associated with the scenario.
     */
    fun confirmScenarioDeletion() {
        val deleteDialog = dialog.value as? ScenarioListUiState.Dialog.DeleteScenario ?: return
        dismissDialog()

        val item = deleteDialog.item

        viewModelScope.launch(ioDispatcher) {
            qsTileRepository.unbindScenarioTile(item.scenario.id.databaseId, item is Item.ScenarioItem.Smart)
            when (val scenario = item.scenario) {
                is DumbScenario -> dumbRepository.deleteDumbScenario(scenario)
                is Scenario -> smartRepository.deleteScenario(scenario.id)
            }
        }
    }

    fun dismissDialog() {
        dialog.value = null
    }

    /** Hide the Pro grace period reminder for a day. */
    fun dismissProGraceReminder() {
        settingsRepository.setProGraceReminderDismissedAt(System.currentTimeMillis())
    }

    /** Stop highlighting the scenarios inserted by the last backup import, once the user has left the list. */
    fun clearImportHighlight() {
        importedScenariosHolder.clear()
    }

    /**
     * Change the ui state type.
     * @param state the new state.
     */
    private fun setUiStateType(state: ScenarioListUiState.Type) {
        uiStateType.value = state
    }

    /** A scenario alone is expanded by default, to show that the rows can be. */
    private fun FilteredScenarioList.toDisplayedItems(
        overrides: Map<String, Boolean>,
        importedKeys: Set<String>,
    ): List<Item> =
        items.map { item ->
            when (item) {
                is Item.ScenarioItem.Dumb -> item.copy(
                    expanded = overrides[item.key] ?: (totalCount == 1),
                    highlighted = item.key in importedKeys,
                )
                is Item.ScenarioItem.Smart -> item.copy(
                    expanded = overrides[item.key] ?: (totalCount == 1),
                    highlighted = item.key in importedKeys,
                )
                else -> item
            }
        }
}

private fun ScenarioKey.toItemKey(): String =
    when (type) {
        ScenarioKey.Type.SMART -> "smart/$id"
        ScenarioKey.Type.DUMB -> "dumb/$id"
    }

private data class ListContent(
    val type: ScenarioListUiState.Type,
    val isSearchAvailable: Boolean,
    val displayedItems: List<Item>,
)
