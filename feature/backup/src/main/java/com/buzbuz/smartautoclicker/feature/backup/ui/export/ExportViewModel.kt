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
package com.buzbuz.smartautoclicker.feature.backup.ui.export

import android.net.Uri

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.backup.domain.BackupRepository
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportStep
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.backup.domain.ExportableScenarios
import com.buzbuz.smartautoclicker.feature.backup.domain.GetExportableScenariosUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExportViewModel @Inject constructor(
    getExportableScenarios: GetExportableScenariosUseCase,
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val displayConfigManager: DisplayConfigManager,
) : ViewModel() {

    private val exportableScenarios: StateFlow<ExportableScenarios?> = getExportableScenarios()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** All scenarios selected by the user, including the ones hidden by the filters. */
    private val selection = MutableStateFlow<Set<ScenarioKey>>(emptySet())

    /** The state of the export once started, null while the user is selecting the scenarios. */
    private val exportState = MutableStateFlow<ExportUiState.Working?>(null)
    private var exportJob: Job? = null

    /** The selected scenarios that are visible, in the list order: the ones to be exported. */
    private val exportSelection = combine(exportableScenarios.filterNotNull(), selection) { exportable, selected ->
        exportable.scenarios.map { it.key }.filter { it in selected }
    }.distinctUntilChanged()

    /** Debounced, as the estimation reads the database and the condition files. Keeps the previous value meanwhile. */
    private val sizeEstimate: StateFlow<Long?> = exportSelection
        .mapLatest { keys ->
            if (keys.isEmpty()) return@mapLatest null
            delay(SIZE_ESTIMATE_DEBOUNCE_MS)
            backupRepository.estimateExportSize(
                dumbScenarioIds = keys.idsOf(ScenarioKey.Type.DUMB),
                smartScenarioIds = keys.idsOf(ScenarioKey.Type.SMART),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The state of the ui. Null while loading. */
    val uiState: StateFlow<ExportUiState?> = combine(
        exportableScenarios,
        selection,
        sizeEstimate,
        exportState,
    ) { exportable, selected, estimate, export ->
        export ?: exportable?.toSelectingState(selected, estimate)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleSelection(item: ExportItem) {
        if (exportState.value != null) return
        selection.update { selected ->
            if (item.scenario.key in selected) selected - item.scenario.key else selected + item.scenario.key
        }
    }

    /** Select all visible scenarios, or unselect them all if they are already selected. */
    fun toggleSelectAll() {
        val state = uiState.value as? ExportUiState.Selecting ?: return
        val visibleKeys = state.items.map { it.scenario.key }.toSet()

        selection.update { selected ->
            if (state.isAllSelected) selected - visibleKeys else selected + visibleKeys
        }
    }

    fun updateSortType(type: ScenarioSortType) {
        settingsRepository.setScenarioSortType(type)
    }

    fun updateSortOrder(isReversed: Boolean) {
        settingsRepository.setScenarioSortOrder(isReversed)
    }

    fun updateSmartVisible(show: Boolean) {
        settingsRepository.setScenarioSortShowSmart(show)
    }

    fun updateDumbVisible(show: Boolean) {
        settingsRepository.setScenarioSortShowDumb(show)
    }

    /** The default name of the backup file, with the current date: "klickr_backup_2026-11-30.zip". */
    fun getDefaultFileName(nowMs: Long = System.currentTimeMillis()): String =
        "$BACKUP_FILE_NAME_PREFIX${SimpleDateFormat(BACKUP_FILE_DATE_PATTERN, Locale.US).format(Date(nowMs))}.zip"

    /**
     * Export the selected scenarios.
     * @param fileUri the backup file created by the user, provided by the DocumentProvider.
     */
    fun startExport(fileUri: Uri) {
        val state = uiState.value as? ExportUiState.Selecting ?: return
        if (!state.canExport || exportJob?.isActive == true) return

        val keys = state.items.filter { it.isSelected }.map { it.scenario.key }
        val sizeEstimate = state.sizeEstimateBytes

        exportState.value = ExportUiState.Exporting(
            scenarioCount = keys.size,
            sizeBytes = sizeEstimate,
            step = ExportStep.WRITING_SCENARIOS,
            done = 0,
            total = keys.size,
            progress = 0f,
        )

        exportJob = viewModelScope.launch {
            var imageCount = 0

            backupRepository.exportScenarios(
                zipFileUri = fileUri,
                dumbScenarioIds = keys.idsOf(ScenarioKey.Type.DUMB),
                smartScenarioIds = keys.idsOf(ScenarioKey.Type.SMART),
                screenSize = displayConfigManager.displayConfig.sizePx,
            ).collect { progress ->
                exportState.value = when (progress) {
                    is ExportProgress.Running -> {
                        if (progress.step == ExportStep.PACKING_IMAGES) imageCount = progress.total
                        ExportUiState.Exporting(
                            scenarioCount = keys.size,
                            sizeBytes = sizeEstimate,
                            step = progress.step,
                            done = progress.done,
                            total = progress.total,
                            progress =
                                if (progress.overallTotal == 0) 0f
                                else progress.overallDone.toFloat() / progress.overallTotal,
                        )
                    }

                    is ExportProgress.Done -> ExportUiState.Exported(
                        scenarioCount = progress.scenarioCount,
                        sizeBytes = progress.file.sizeBytes ?: sizeEstimate,
                        imageCount = imageCount,
                        file = progress.file,
                    )

                    is ExportProgress.Error -> ExportUiState.Failed(
                        scenarioCount = keys.size,
                        sizeBytes = sizeEstimate,
                        cause = progress.cause,
                    )
                }
            }
        }
    }

    /** Back to the selection after a failed export, with the same scenarios selected. */
    fun retry() {
        if (exportState.value !is ExportUiState.Failed) return
        exportState.value = null
    }

    private fun ExportableScenarios.toSelectingState(
        selected: Set<ScenarioKey>,
        sizeEstimate: Long?,
    ): ExportUiState.Selecting {
        val items = scenarios.map { scenario -> ExportItem(scenario, isSelected = scenario.key in selected) }
        val selectedCount = items.count { it.isSelected }

        return ExportUiState.Selecting(
            sortSettings = sortSettings,
            items = items,
            hasExportableScenarios = exportableCount > 0,
            selectedCount = selectedCount,
            sizeEstimateBytes = sizeEstimate.takeIf { selectedCount > 0 },
        )
    }
}

private fun Collection<ScenarioKey>.idsOf(type: ScenarioKey.Type): List<Long> =
    filter { it.type == type }.map { it.id }

private const val SIZE_ESTIMATE_DEBOUNCE_MS = 300L
private const val BACKUP_FILE_NAME_PREFIX = "klickr_backup_"
private const val BACKUP_FILE_DATE_PATTERN = "yyyy-MM-dd"
