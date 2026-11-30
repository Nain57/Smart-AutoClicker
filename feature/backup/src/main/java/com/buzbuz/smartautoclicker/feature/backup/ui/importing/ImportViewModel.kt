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
package com.buzbuz.smartautoclicker.feature.backup.ui.importing

import android.net.Uri

import androidx.core.net.toUri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.backup.domain.BackupRepository
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportSelection
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.feature.backup.navigation.ImportRoute

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject

@HiltViewModel
class ImportViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val backupRepository: BackupRepository,
    private val displayConfigManager: DisplayConfigManager,
) : ViewModel() {

    /** The first pass of the import, reading the backup content. */
    private val readState = MutableStateFlow<ReadState>(ReadState.Reading(null))
    private var readJob: Job? = null

    /** The importable scenarios selected by the user. */
    private val selection = MutableStateFlow<Set<ScenarioKey>>(emptySet())
    /** The names changed by the user, trimmed. A scenario renamed with its original name isn't in there. */
    private val renames = MutableStateFlow<Map<ScenarioKey, String>>(emptyMap())

    /** The state of the import once started, null while the user is choosing the scenarios. */
    private val importState = MutableStateFlow<ImportUiState.Working?>(null)
    private var importJob: Job? = null

    private val _renameDialogState = MutableStateFlow<RenameDialogState?>(null)
    /** The rename dialog, null when closed. */
    val renameDialogState: StateFlow<RenameDialogState?> = _renameDialogState.asStateFlow()

    /** Only made of local states: started eagerly, the import must not depend on the ui being displayed. */
    val uiState: StateFlow<ImportUiState> = combine(readState, selection, renames, importState) {
            read, selected, renamed, import ->
        import ?: read.toUiState(selected, renamed)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ImportUiState.Reading(null))

    init {
        savedStateHandle.get<String>(FILE_URI_KEY)?.let { readBackup(it.toUri()) }
    }

    /** Read another backup file, chosen with the "Change" button. The selection and the renames are reset. */
    fun changeFile(fileUri: Uri) {
        if (importState.value != null) return

        savedStateHandle[FILE_URI_KEY] = fileUri.toString()
        readBackup(fileUri)
    }

    fun toggleSelection(item: ImportPreviewItem) {
        if (!item.isImportable || importState.value != null) return

        selection.update { selected ->
            if (item.key in selected) selected - item.key else selected + item.key
        }
    }

    /** Select all importable scenarios, or unselect them all if they are already selected. */
    fun toggleSelectAll() {
        val state = uiState.value as? ImportUiState.Preview ?: return

        selection.value =
            if (state.isAllSelected) emptySet()
            else state.items.filter { it.isImportable }.map { it.key }.toSet()
    }

    fun showRenameDialog(item: ImportPreviewItem) {
        val originalName = item.backupItemName() ?: return
        if (!item.isImportable || importState.value != null) return

        _renameDialogState.value = RenameDialogState(
            key = item.key,
            originalName = originalName,
            name = item.name ?: originalName,
        )
    }

    fun updateRenameDialogName(name: String) {
        _renameDialogState.update { it?.copy(name = name) }
    }

    fun confirmRename() {
        val dialog = _renameDialogState.value ?: return
        if (!dialog.isNameValid) return

        val newName = dialog.name.trim()
        renames.update { renamed ->
            if (newName == dialog.originalName) renamed - dialog.key else renamed + (dialog.key to newName)
        }
        _renameDialogState.value = null
    }

    fun dismissRenameDialog() {
        _renameDialogState.value = null
    }

    /** Import the selected scenarios, with their new names. */
    fun startImport() {
        val state = uiState.value as? ImportUiState.Preview ?: return
        val content = (readState.value as? ReadState.Read)?.content ?: return
        if (!state.canImport || importJob?.isActive == true) return

        val renamed = renames.value
        val items = content.items.filter { it.key in selection.value && it.status == BackupItemStatus.IMPORTABLE }
        val keys = items.map { it.key }.toSet()
        val names = items.associate { it.key to (renamed[it.key] ?: it.name.orEmpty()) }
        val mismatchKeys = items.filter { it.screenSizeMismatch }.map { it.key }.toSet()
        val imagesTotal = items.sumOf { it.imageCount }

        _renameDialogState.value = null
        importState.value = ImportUiState.Importing(
            file = state.file,
            rows = items.map { ImportStatusRow(it.key, names.getValue(it.key), ImportStatus.WAITING, false) },
            currentName = null,
            scenarioIndex = 1,
            scenarioCount = keys.size,
            imagesDone = 0,
            imagesTotal = imagesTotal,
            progress = 0f,
        )

        importJob = viewModelScope.launch {
            backupRepository.importScenarios(
                zipFileUri = state.file.uri,
                content = content,
                selection = ImportSelection(keys, renamed.filterKeys { it in keys }),
            ).collect { progress ->
                importState.value = when (progress) {
                    is ImportProgress.Running -> ImportUiState.Importing(
                        file = state.file,
                        rows = progress.statuses.toRows(names, emptySet()),
                        currentName = progress.currentKey?.let(names::get),
                        scenarioIndex = (progress.scenariosDone + 1).coerceAtMost(progress.scenarioCount),
                        scenarioCount = progress.scenarioCount,
                        imagesDone = progress.imagesDone,
                        imagesTotal = progress.imagesTotal,
                        progress = progress.overallProgress(),
                    )

                    is ImportProgress.Done -> ImportUiState.Imported(
                        file = state.file,
                        rows = keys.associateWith { key ->
                            if (key in progress.importedIds) ImportStatus.IMPORTED else ImportStatus.FAILED
                        }.toRows(names, progress.screenSizeMismatchKeys),
                        importedCount = progress.importedIds.size,
                        imagesTotal = imagesTotal,
                        hasScreenSizeMismatch = progress.screenSizeMismatchKeys.any { it in progress.importedIds },
                    )

                    is ImportProgress.Error -> ImportUiState.ImportFailed(
                        file = state.file,
                        rows = progress.statuses.toRows(names, mismatchKeys.filter { it in progress.importedIds }),
                        cause = progress.cause,
                    )
                }
            }
        }
    }

    private fun readBackup(fileUri: Uri) {
        readJob?.cancel()
        selection.value = emptySet()
        renames.value = emptyMap()
        _renameDialogState.value = null
        readState.value = ReadState.Reading(null)

        readJob = viewModelScope.launch {
            val fileInfo = backupRepository.getBackupFileInfo(fileUri)
            readState.value = ReadState.Reading(fileInfo)

            val result = backupRepository.readBackup(fileUri, displayConfigManager.displayConfig.sizePx)
            readState.value = when (result) {
                is BackupReadResult.Success -> {
                    selection.value = result.content.items
                        .filter { it.status == BackupItemStatus.IMPORTABLE }
                        .map { it.key }
                        .toSet()
                    ReadState.Read(result.content)
                }

                is BackupReadResult.Error -> ReadState.Failed(fileInfo, result.cause)
            }
        }
    }

    private fun ImportPreviewItem.backupItemName(): String? =
        (readState.value as? ReadState.Read)?.content?.items?.find { it.key == key }?.name

    private fun ReadState.toUiState(selected: Set<ScenarioKey>, renamed: Map<ScenarioKey, String>): ImportUiState =
        when (this) {
            is ReadState.Reading -> ImportUiState.Reading(fileInfo)
            is ReadState.Failed -> ImportUiState.ReadFailed(fileInfo, cause)
            is ReadState.Read -> {
                val items = content.items.map { item ->
                    val isImportable = item.status == BackupItemStatus.IMPORTABLE
                    ImportPreviewItem(
                        key = item.key,
                        name = renamed[item.key] ?: item.name,
                        summary = item.summary,
                        status = item.status,
                        screenSizeMismatch = isImportable && item.screenSizeMismatch,
                        isSelected = isImportable && item.key in selected,
                        isRenamed = item.key in renamed,
                    )
                }

                ImportUiState.Preview(
                    file = content.file,
                    items = items,
                    selectedCount = items.count { it.isSelected },
                    importableCount = items.count { it.isImportable },
                )
            }
        }

    private sealed interface ReadState {
        data class Reading(val fileInfo: BackupFileInfo?) : ReadState
        data class Failed(val fileInfo: BackupFileInfo?, val cause: BackupError) : ReadState
        data class Read(val content: BackupContent) : ReadState
    }
}

private fun Map<ScenarioKey, ImportStatus>.toRows(
    names: Map<ScenarioKey, String>,
    screenSizeMismatchKeys: Collection<ScenarioKey>,
): List<ImportStatusRow> =
    map { (key, status) ->
        ImportStatusRow(
            key = key,
            name = names[key].orEmpty(),
            status = status,
            screenSizeMismatch = key in screenSizeMismatchKeys,
        )
    }

/** The progress of the scenarios and of their images. */
private fun ImportProgress.Running.overallProgress(): Float {
    val total = scenarioCount + imagesTotal
    return if (total == 0) 0f else (scenariosDone + imagesDone).toFloat() / total
}

/** The key of the backup file uri in the saved state: the name of the [ImportRoute] property. */
private const val FILE_URI_KEY = "fileUri"
