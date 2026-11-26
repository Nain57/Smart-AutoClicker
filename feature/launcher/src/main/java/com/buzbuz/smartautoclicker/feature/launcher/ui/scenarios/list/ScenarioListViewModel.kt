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
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.BackupRequest
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioBackupSelection
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.isEmpty
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.isSelected
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.toggleAllScenarioSelectionForBackup
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.toggleScenarioSelectionForBackup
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
) : ViewModel() {

    /** Current state type of the ui. */
    private val uiStateType = MutableStateFlow(ScenarioListUiState.Type.SELECTION)

    /** The expanded state chosen by the user for each item key, overriding the default one. */
    private val expandedOverrides = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    /** Set of scenario identifier selected for a backup. */
    private val selectedForBackup = MutableStateFlow(ScenarioBackupSelection())

    /** The currently searched action name. Null if no is. */
    private val searchQuery = MutableStateFlow<String?>(null)

    /** The dialog currently displayed. Null if there is none. */
    private val dialog = MutableStateFlow<ScenarioListUiState.Dialog?>(null)

    /** The binding removed by the user, kept until the removal message is closed so it can be restored. */
    private val unboundTile = MutableStateFlow<TileBinding?>(null)

    private val listContent = combine(
        uiStateType,
        filteredScenarioListUseCase(searchQuery),
        selectedForBackup,
        expandedOverrides,
    ) { stateType, scenarioList, backupSelection, expanded ->
        ListContent(
            type = stateType,
            isSearchAvailable = scenarioList.items.isNotEmpty(),
            displayedItems =
                if (stateType != ScenarioListUiState.Type.EXPORT) scenarioList.toExpandableItems(expanded)
                else scenarioList.toBackupSelectionItems(backupSelection),
            canExport = !backupSelection.isEmpty(),
        )
    }

    /** The state of the ui. Null while loading. */
    val uiState: StateFlow<ScenarioListUiState?> = combine(
        listContent,
        dialog,
        smartRepository.legacyConditionsCount.map { it != 0 },
        unboundTile,
    ) { content, currentDialog, needsMigration, removedTile ->
        ScenarioListUiState(
            type = content.type,
            isSearchAvailable = content.isSearchAvailable,
            canExport = content.canExport,
            listContent = content.displayedItems,
            dialog = currentDialog,
            needsConditionMigration = needsMigration,
            unboundTile = removedTile,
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

    fun cancelExport() {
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

    /**
     * Called when the user clicks on the import/export button.
     *
     * When selecting the scenarios to export, the selection is exported. If there is no scenario to export, the import
     * is the only possibility. Otherwise, the user is asked to choose between them.
     *
     * @return the backup to be started, null if there is none.
     */
    fun onImportExportClicked(): BackupRequest? {
        val request = when {
            uiStateType.value == ScenarioListUiState.Type.EXPORT -> {
                val selection = selectedForBackup.value
                if (selection.isEmpty()) return null

                BackupRequest.Export(
                    smartScenarioIds = selection.smartSelection.toList(),
                    dumbScenarioIds = selection.dumbSelection.toList(),
                )
            }

            getScenarioValidForBackupCount() == 0 -> BackupRequest.Import

            else -> {
                dialog.value = ScenarioListUiState.Dialog.ImportExport
                return null
            }
        }

        setUiStateType(ScenarioListUiState.Type.SELECTION)
        return request
    }

    /** Called when the user chooses to import scenarios. */
    fun onImportSelected(): BackupRequest {
        dismissDialog()
        setUiStateType(ScenarioListUiState.Type.SELECTION)
        return BackupRequest.Import
    }

    /** Called when the user chooses to export scenarios. The user can then select the scenarios to export. */
    fun onExportSelected() {
        dismissDialog()
        setUiStateType(ScenarioListUiState.Type.EXPORT)
    }

    /**
     * Toggle the selected for backup state of a scenario.
     * @param scenario the scenario to be toggled.
     */
    fun toggleScenarioSelectionForBackup(scenario: Item.ScenarioItem) {
        selectedForBackup.value.toggleScenarioSelectionForBackup(scenario)?.let {
            selectedForBackup.value = it
        }
    }

    /** Toggle the selected for backup state value for all scenario. */
    fun toggleAllScenarioSelectionForBackup() {
        selectedForBackup.value = selectedForBackup.value.toggleAllScenarioSelectionForBackup(
            uiState.value?.listContent ?: emptyList()
        )
    }

    /** Expand or collapse the details of a scenario. */
    fun expandCollapseItem(item: Item.ScenarioItem) {
        expandedOverrides.update { overrides -> overrides + (item.key to !item.expanded) }
    }

    /** Remove the Quick Settings tile binding of a scenario. It can be restored with [undoTileUnbind]. */
    fun unbindTile(item: Item.ScenarioItem) {
        val slot = item.tileSlot ?: return

        viewModelScope.launch(ioDispatcher) {
            val binding = qsTileRepository.getTileBinding(slot) ?: return@launch
            if (!binding.isBindingOf(item)) return@launch

            qsTileRepository.unbindTile(slot)
            unboundTile.value = binding
        }
    }

    /** Restore the tile binding removed by [unbindTile], with its options. */
    fun undoTileUnbind(binding: TileBinding) {
        if (!unboundTile.compareAndSet(binding, null)) return
        viewModelScope.launch(ioDispatcher) {
            qsTileRepository.bindTile(binding)
        }
    }

    /** The removal message of [binding] is closed, it can no longer be restored. */
    fun dismissTileUnbind(binding: TileBinding) {
        unboundTile.compareAndSet(binding, null)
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
        unboundTile.value?.let { binding -> if (binding.isBindingOf(item)) unboundTile.value = null }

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

    /**
     * Change the ui state type.
     * @param state the new state.
     */
    private fun setUiStateType(state: ScenarioListUiState.Type) {
        uiStateType.value = state
        selectedForBackup.value = selectedForBackup.value.copy(
            dumbSelection = emptySet(),
            smartSelection = emptySet(),
        )
    }

    private fun getScenarioValidForBackupCount(): Int =
        uiState.value?.listContent?.count { item -> item is Item.ScenarioItem && !item.isEmpty } ?: 0

    /** A scenario alone is expanded by default, to show that the rows can be. */
    private fun FilteredScenarioList.toExpandableItems(overrides: Map<String, Boolean>): List<Item> =
        items.map { item ->
            when (item) {
                is Item.ScenarioItem.Dumb -> item.copy(expanded = overrides[item.key] ?: (totalCount == 1))
                is Item.ScenarioItem.Smart -> item.copy(expanded = overrides[item.key] ?: (totalCount == 1))
                else -> item
            }
        }

    private fun FilteredScenarioList.toBackupSelectionItems(selection: ScenarioBackupSelection): List<Item> {
        val (scenarios, headers) = items.partition { item -> item is Item.ScenarioItem }

        return headers + Item.BackupHint + scenarios.mapNotNull { item ->
            when {
                item is Item.ScenarioItem.Dumb && !item.isEmpty ->
                    item.copy(backupSelection = selection.isSelected(item))
                item is Item.ScenarioItem.Smart && !item.isEmpty ->
                    item.copy(backupSelection = selection.isSelected(item))
                else -> null
            }
        }
    }
}

private fun TileBinding.isBindingOf(item: Item.ScenarioItem): Boolean =
    scenarioId == item.scenario.id.databaseId && isSmart == (item is Item.ScenarioItem.Smart)

private data class ListContent(
    val type: ScenarioListUiState.Type,
    val isSearchAvailable: Boolean,
    val displayedItems: List<Item>,
    val canExport: Boolean,
)
