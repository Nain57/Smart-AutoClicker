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
package com.buzbuz.smartautoclicker.core.common.backup

import android.graphics.Point
import android.net.Uri

import com.buzbuz.smartautoclicker.core.common.backup.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportSelection

import kotlinx.coroutines.flow.Flow

/**
 * Reads, imports and exports the scenario backup files.
 *
 * A backup is a zip file containing one folder per scenario, with the scenario json and, for smart scenarios, the
 * condition images. Files are accessed through their DocumentProvider uri.
 *
 * An import is done in two passes: [readBackup] decodes the scenarios without writing anything, so the user can select
 * the ones to import, then [importScenarios] extracts the condition images of the selected scenarios and inserts them.
 */
interface BackupRepository {

    /**
     * First pass of an import: read the scenarios of a backup file. Nothing is written.
     *
     * @param zipFileUri the uri of the backup file. Must be retrieved using the DocumentProvider.
     * @param screenSize the size of this device screen.
     *
     * @return the content of the backup, to be provided to [importScenarios], or the error.
     */
    suspend fun readBackup(zipFileUri: Uri, screenSize: Point): BackupReadResult

    /**
     * Second pass of an import: extract the condition images of the selected scenarios and insert them.
     * The imported scenarios are published in [ImportedScenariosHolder] once the import is over, even on error.
     *
     * @param zipFileUri the uri of the backup file, the same one as for [readBackup].
     * @param content the content returned by [readBackup].
     * @param selection the scenarios to import.
     *
     * @return a flow on the import progress. It ends with [ImportProgress.Done] or [ImportProgress.Error].
     */
    fun importScenarios(zipFileUri: Uri, content: BackupContent, selection: ImportSelection): Flow<ImportProgress>

    /**
     * Export scenarios into a backup file. On error, the partial file is deleted (best effort).
     *
     * @param zipFileUri the uri of the file to write the backup into. Must be retrieved using the DocumentProvider.
     * @param dumbScenarioIds the database identifiers of the dumb scenarios to export. Unknown ones are skipped.
     * @param smartScenarioIds the database identifiers of the smart scenarios to export. Unknown ones are skipped.
     * @param screenSize the size of this device screen.
     *
     * @return a flow on the export progress. It ends with [ExportProgress.Done] or [ExportProgress.Error].
     */
    fun exportScenarios(
        zipFileUri: Uri,
        dumbScenarioIds: Collection<Long>,
        smartScenarioIds: Collection<Long>,
        screenSize: Point,
    ): Flow<ExportProgress>

    /**
     * Estimate the size of a backup file: the size of the condition images, plus an allowance for each scenario json.
     *
     * @param dumbScenarioIds the database identifiers of the dumb scenarios to export.
     * @param smartScenarioIds the database identifiers of the smart scenarios to export.
     *
     * @return the estimated size, in bytes.
     */
    suspend fun estimateExportSize(dumbScenarioIds: Collection<Long>, smartScenarioIds: Collection<Long>): Long

    /**
     * Get the information of a backup file (name, size, location), best effort.
     *
     * @param zipFileUri the uri of the backup file.
     *
     * @return the information of the file. Values that can't be read are null.
     */
    suspend fun getBackupFileInfo(zipFileUri: Uri): BackupFileInfo
}
