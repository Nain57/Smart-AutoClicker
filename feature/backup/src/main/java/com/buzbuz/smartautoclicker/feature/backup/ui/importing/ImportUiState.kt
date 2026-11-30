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

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemSummary
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey

/** Ui state of the [ImportScreen]: reading the backup, choosing the scenarios, then the import itself. */
sealed interface ImportUiState {

    /** The backup file, null until its information is read. */
    val file: BackupFileInfo?

    /** The scenarios of the backup are being read. */
    data class Reading(override val file: BackupFileInfo?) : ImportUiState

    /** The backup can't be read, the user must choose another file. */
    data class ReadFailed(override val file: BackupFileInfo?, val cause: BackupError) : ImportUiState

    /**
     * The user is choosing the scenarios to import.
     *
     * @param items all scenarios of the backup, in the backup order, importable or not.
     * @param selectedCount the number of selected scenarios.
     * @param importableCount the number of scenarios that can be imported.
     */
    data class Preview(
        override val file: BackupFileInfo,
        val items: List<ImportPreviewItem>,
        val selectedCount: Int,
        val importableCount: Int,
    ) : ImportUiState {
        val notImportableCount: Int = items.size - importableCount
        val isAllSelected: Boolean = importableCount > 0 && selectedCount == importableCount
        val canImport: Boolean = selectedCount > 0
    }

    /** The import has started: the selected scenarios with their status. */
    sealed interface Working : ImportUiState {
        override val file: BackupFileInfo
        val rows: List<ImportStatusRow>
    }

    /**
     * The import is running, the user can't leave the screen.
     *
     * @param currentName the name of the scenario being imported, null before the first one.
     * @param scenarioIndex the position of the scenario being imported, starting at 1.
     * @param progress the overall progress, between 0 and 1.
     */
    data class Importing(
        override val file: BackupFileInfo,
        override val rows: List<ImportStatusRow>,
        val currentName: String?,
        val scenarioIndex: Int,
        val scenarioCount: Int,
        val imagesDone: Int,
        val imagesTotal: Int,
        val progress: Float,
    ) : Working

    /**
     * The import is over.
     *
     * @param importedCount the number of scenarios inserted in the database.
     * @param hasScreenSizeMismatch true if an imported scenario was created on a device with another screen size.
     */
    data class Imported(
        override val file: BackupFileInfo,
        override val rows: List<ImportStatusRow>,
        val importedCount: Int,
        val imagesTotal: Int,
        val hasScreenSizeMismatch: Boolean,
    ) : Working

    /** The import has stopped on an error. The rows keep their status, the scenarios already imported are kept. */
    data class ImportFailed(
        override val file: BackupFileInfo,
        override val rows: List<ImportStatusRow>,
        val cause: BackupError,
    ) : Working
}

/**
 * A scenario found in the backup.
 *
 * @param name the name to import the scenario with (renamed by the user or the original one), null if it can't be read.
 * @param summary the summary of the scenario content, null if it isn't importable.
 * @param isRenamed true if the user has changed the name of the scenario.
 */
data class ImportPreviewItem(
    val key: ScenarioKey,
    val name: String?,
    val summary: BackupItemSummary?,
    val status: BackupItemStatus,
    val screenSizeMismatch: Boolean,
    val isSelected: Boolean,
    val isRenamed: Boolean,
) {
    val isSmart: Boolean = key.type == ScenarioKey.Type.SMART
    val isImportable: Boolean = status == BackupItemStatus.IMPORTABLE
}

/**
 * A selected scenario, during and after the import.
 *
 * @param screenSizeMismatch true if the scenario has been imported and was created on a device with another screen
 *   size.
 */
data class ImportStatusRow(
    val key: ScenarioKey,
    val name: String,
    val status: ImportStatus,
    val screenSizeMismatch: Boolean,
) {
    val isSmart: Boolean = key.type == ScenarioKey.Type.SMART
}

/**
 * The rename dialog of a scenario, opened by the pencil of its row.
 *
 * @param originalName the name of the scenario in the backup.
 * @param name the name being edited.
 */
data class RenameDialogState(
    val key: ScenarioKey,
    val originalName: String,
    val name: String,
) {
    val isNameValid: Boolean = name.isNotBlank()
}
