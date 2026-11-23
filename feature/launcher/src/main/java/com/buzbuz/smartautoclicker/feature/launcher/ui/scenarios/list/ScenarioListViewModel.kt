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

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.di.Dispatcher
import com.buzbuz.smartautoclicker.core.base.di.HiltCoroutineDispatchers.IO
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.BackupRequest
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioBackupSelection
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.isEmpty
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.toggleAllScenarioSelectionForBackup
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.toggleScenarioSelectionForBackup
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase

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
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    private val settingsRepository: SettingsRepository,
    private val smartRepository: SmartRepository,
    private val dumbRepository: IDumbRepository,
) : ViewModel() {

    /** Current state type of the ui. */
    private val uiStateType = MutableStateFlow(ScenarioListUiState.Type.SELECTION)

    /** Set of scenario with their items expanded. */
    private val expandedItems = MutableStateFlow(ScenarioExpandedSelection())
    /** Set of scenario identifier selected for a backup. */
    private val selectedForBackup = MutableStateFlow(ScenarioBackupSelection())

    /** The currently searched action name. Null if no is. */
    private val searchQuery = MutableStateFlow<String?>(null)

    /** The dialog currently displayed. Null if there is none. */
    private val dialog = MutableStateFlow<ScenarioListUiState.Dialog?>(null)

    private val listContent = combine(
        uiStateType,
        filteredScenarioListUseCase(searchQuery),
        selectedForBackup,
        expandedItems,
    ) { stateType, items, backupSelection, expanded ->
        ListContent(
            type = stateType,
            items = items,
            displayedItems =
                if (stateType != ScenarioListUiState.Type.EXPORT) items.updateExpanded(expanded)
                else items.filterForBackupSelection(backupSelection),
            canExport = !backupSelection.isEmpty(),
        )
    }

    /** The state of the ui. Null while loading. */
    val uiState: StateFlow<ScenarioListUiState?> = combine(
        listContent,
        dialog,
        smartRepository.legacyConditionsCount.map { it != 0 },
    ) { content, currentDialog, needsMigration ->
        ScenarioListUiState(
            type = content.type,
            isSearchAvailable = content.items.isNotEmpty(),
            canExport = content.canExport,
            listContent = content.displayedItems,
            dialog = currentDialog,
            needsConditionMigration = needsMigration,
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
    fun toggleScenarioSelectionForBackup(scenario: ScenarioListUiState.Item) {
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

    fun expandCollapseItem(item: ScenarioListUiState.Item) {
        if (item !is ScenarioListUiState.Item.ScenarioItem.Valid) return

        expandedItems.value = expandedItems.value.let { oldSelection ->
            when (item) {
                is ScenarioListUiState.Item.ScenarioItem.Valid.Smart -> {
                    oldSelection.copy(
                        smartSelection = oldSelection.smartSelection
                            .toMutableSet()
                            .toggleExpandedSelection(item.getScenarioId())
                    )
                }

                is ScenarioListUiState.Item.ScenarioItem.Valid.Dumb -> {
                    oldSelection.copy(
                        dumbSelection = oldSelection.dumbSelection
                            .toMutableSet()
                            .toggleExpandedSelection(item.getScenarioId())
                    )
                }
            }
        }
    }

    /** Ask the user to confirm the deletion of a scenario. */
    fun requestScenarioDeletion(item: ScenarioListUiState.Item.ScenarioItem) {
        dialog.value = ScenarioListUiState.Dialog.DeleteScenario(item)
    }

    /**
     * Delete the scenario of the deletion dialog.
     * This will also delete all child entities associated with the scenario.
     */
    fun confirmScenarioDeletion() {
        val deleteDialog = dialog.value as? ScenarioListUiState.Dialog.DeleteScenario ?: return
        dismissDialog()

        viewModelScope.launch(ioDispatcher) {
            when (val scenario = deleteDialog.item.scenario) {
                is DumbScenario -> dumbRepository.deleteDumbScenario(scenario)
                is Scenario -> smartRepository.deleteScenario(scenario.id)
            }
        }
    }

    fun dismissDialog() {
        dialog.value = null
    }

    /** @return the bitmap of the condition, or null if it can't be loaded. */
    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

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
        uiState.value?.listContent?.count { item -> item is ScenarioListUiState.Item.ScenarioItem.Valid } ?: 0

    private fun List<ScenarioListUiState.Item>.filterForBackupSelection(
        backupSelection: ScenarioBackupSelection,
    ) : List<ScenarioListUiState.Item> = mapNotNull { item ->
        when (item) {
            is ScenarioListUiState.Item.SortItem -> item
            is ScenarioListUiState.Item.ScenarioItem.Valid.Dumb -> item.copy(
                showExportCheckbox = true,
                checkedForExport = backupSelection.dumbSelection.contains(item.scenario.id.databaseId)
            )
            is ScenarioListUiState.Item.ScenarioItem.Valid.Smart -> item.copy(
                showExportCheckbox = true,
                checkedForExport = backupSelection.smartSelection.contains(item.scenario.id.databaseId)
            )
            else -> null
        }
    }

    private fun List<ScenarioListUiState.Item>.updateExpanded(
        expanded: ScenarioExpandedSelection,
    ) : List<ScenarioListUiState.Item> = map { item ->
        when (item) {
            is ScenarioListUiState.Item.ScenarioItem.Valid.Dumb ->
                item.copy(expanded = expanded.dumbSelection.contains(item.getScenarioId()))
            is ScenarioListUiState.Item.ScenarioItem.Valid.Smart ->
                item.copy(expanded = expanded.smartSelection.contains(item.getScenarioId()))
            else -> item
        }
    }

    private fun MutableSet<Long>.toggleExpandedSelection(id: Long): MutableSet<Long> {
        if (!contains(id)) add(id)
        else remove(id)

        return this
    }
}

data class ScenarioExpandedSelection(
    val dumbSelection: Set<Long> = mutableSetOf(),
    val smartSelection: Set<Long> = mutableSetOf(),
)

/**
 * @param items all items of the list.
 * @param displayedItems the items displayed for the current type.
 */
private data class ListContent(
    val type: ScenarioListUiState.Type,
    val items: List<ScenarioListUiState.Item>,
    val displayedItems: List<ScenarioListUiState.Item>,
    val canExport: Boolean,
)
