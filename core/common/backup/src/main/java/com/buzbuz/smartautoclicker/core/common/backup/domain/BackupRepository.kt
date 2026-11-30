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
package com.buzbuz.smartautoclicker.core.common.backup.domain

import android.content.Context
import android.graphics.Point
import android.net.Uri

import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbDatabase
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.common.backup.data.BackupEngine
import com.buzbuz.smartautoclicker.core.common.backup.data.BackupProgress
import com.buzbuz.smartautoclicker.core.common.backup.data.dumb.DumbScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.data.file.BackupFileInfoReader
import com.buzbuz.smartautoclicker.core.common.backup.data.importer.BackupImporter
import com.buzbuz.smartautoclicker.core.common.backup.data.reader.BackupReader
import com.buzbuz.smartautoclicker.core.common.backup.data.smart.ScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.data.writer.BackupWriter
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportSelection

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val dumbDatabase: DumbDatabase,
    private val dumbRepository: IDumbRepository,
    private val smartBackupCodec: SmartScenarioBackupCodec,
    private val smartRepository: SmartRepository,
    importedScenariosHolder: ImportedScenariosHolder,
) {

    private val appDataDir: File = context.filesDir

    private val backupEngine: BackupEngine = BackupEngine(
        appDataDir = appDataDir,
        contentResolver = context.contentResolver,
        smartBackupCodec = smartBackupCodec,
    )

    private val fileInfoReader = BackupFileInfoReader(context.contentResolver)
    private val smartSerializer = ScenarioSerializer(smartBackupCodec)
    private val dumbSerializer = DumbScenarioSerializer()

    private val backupReader = BackupReader(
        contentResolver = context.contentResolver,
        fileInfoReader = fileInfoReader,
        smartSerializer = smartSerializer,
        dumbSerializer = dumbSerializer,
    )
    private val backupImporter = BackupImporter(
        appDataDir = appDataDir,
        contentResolver = context.contentResolver,
        dumbRepository = dumbRepository,
        smartRepository = smartRepository,
        importedScenariosHolder = importedScenariosHolder,
    )
    private val backupWriter = BackupWriter(
        appDataDir = appDataDir,
        contentResolver = context.contentResolver,
        fileInfoReader = fileInfoReader,
        smartSerializer = smartSerializer,
        smartBackupVersion = smartBackupCodec.version,
        dumbSerializer = dumbSerializer,
    )

    /**
     * First pass of an import: read the scenarios of a backup file. Nothing is written.
     *
     * @param zipFileUri the uri of the backup file. Must be retrieved using the DocumentProvider.
     * @param screenSize the size of this device screen.
     *
     * @return the content of the backup, to be provided to [importScenarios], or the error.
     */
    suspend fun readBackup(zipFileUri: Uri, screenSize: Point): BackupReadResult =
        backupReader.read(zipFileUri, screenSize)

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
    fun importScenarios(zipFileUri: Uri, content: BackupContent, selection: ImportSelection): Flow<ImportProgress> =
        backupImporter.import(zipFileUri, content, selection)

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
    ): Flow<ExportProgress> = flow {
        val dumbScenarios = dumbScenarioIds.mapNotNull { dumbDatabase.dumbScenarioDao().getDumbScenariosWithAction(it) }
        val smartScenarios = smartScenarioIds.mapNotNull { smartBackupCodec.getBackupScenario(it) }

        emitAll(backupWriter.write(zipFileUri, dumbScenarios, smartScenarios, screenSize))
    }

    /**
     * Estimate the size of a backup file: the size of the condition images, plus an allowance for each scenario json.
     *
     * @param dumbScenarioIds the database identifiers of the dumb scenarios to export.
     * @param smartScenarioIds the database identifiers of the smart scenarios to export.
     *
     * @return the estimated size, in bytes.
     */
    suspend fun estimateExportSize(dumbScenarioIds: Collection<Long>, smartScenarioIds: Collection<Long>): Long =
        withContext(Dispatchers.IO) {
            val imagesSize = smartScenarioIds
                .mapNotNull { smartBackupCodec.getBackupScenario(it) }
                .sumOf { scenario -> scenario.imageConditionPaths.sumOf { File(appDataDir, it).length() } }

            imagesSize + (dumbScenarioIds.size + smartScenarioIds.size) * SCENARIO_JSON_SIZE_ALLOWANCE_BYTES
        }

    /**
     * Get the information of a backup file (name, size, location), best effort.
     * @param zipFileUri the uri of the backup file.
     */
    suspend fun getBackupFileInfo(zipFileUri: Uri): BackupFileInfo =
        withContext(Dispatchers.IO) { fileInfoReader.read(zipFileUri) }

    /**
     * Legacy export, replaced by [exportScenarios]. To be removed with the old backup UI.
     * Create a backup of the provided scenario into the provided file.
     *
     * @param zipFileUri the uri of the file to write the backup into. Must be retrieved using the DocumentProvider.
     * @param dumbScenarios the dumb scenarios to backup.
     * @param smartScenarios the smart scenarios to backup.
     * @param screenSize the size of this device screen.
     *
     * @return a flow on the backup creation progress.
     */
    fun createScenarioBackup(
        zipFileUri: Uri,
        dumbScenarios: List<Long>,
        smartScenarios: List<Long>,
        screenSize: Point,
    ) = channelFlow {
        launch {
            backupEngine.createBackup(
                zipFileUri = zipFileUri,
                dumbScenarios = dumbScenarios.mapNotNull {
                    dumbDatabase.dumbScenarioDao().getDumbScenariosWithAction(it)
                },
                smartScenarios = smartScenarios.mapNotNull {
                    smartBackupCodec.getBackupScenario(it)
                },
                screenSize = screenSize,
                progress = BackupProgress(
                    onError = { send(Backup.Error) },
                    onProgressChanged = { current, max -> send(Backup.Loading(current, max)) },
                    onCompleted = { dumbs, smarts, failureCount, compatWarning ->
                        send(Backup.Completed(
                            successCount = dumbs.size + smarts.size,
                            failureCount = failureCount,
                            compatWarning = compatWarning,
                        ))
                    }
                )
            )
        }
    }

    /**
     * Legacy import, replaced by [readBackup] and [importScenarios]. To be removed with the old backup UI.
     * Restore a backup of scenarios from the provided file.
     *
     * @param zipFileUri the uri of the file to read the backup from. Must be retrieved using the DocumentProvider.
     * @param screenSize the size of this device screen.
     *
     * @return a flow on the backup import progress.
     */
    fun restoreScenarioBackup(zipFileUri: Uri, screenSize: Point) = channelFlow {
        launch {
            backupEngine.loadBackup(
                zipFileUri,
                screenSize,
                BackupProgress(
                    onError = { send(Backup.Error) },
                    onProgressChanged = { current, max -> send(Backup.Loading(current, max)) },
                    onVerification = { send(Backup.Verification) },
                    onCompleted = { dumbs, smarts, failureCount, compatWarning ->
                        var totalFailures = failureCount

                        val dumbsSnapshot = dumbs.toList()
                        val dumbsSuccess = dumbsSnapshot.toMutableList()
                        dumbsSnapshot.forEach { completeScenario ->
                            if (dumbRepository.addDumbScenarioCopy(completeScenario, completeScenario.scenario.name) == null) {
                                dumbsSuccess.remove(completeScenario)
                                totalFailures++
                            }
                        }

                        val smartsSnapshot = smarts.toList()
                        val smartsSuccess = smartsSnapshot.toMutableList()
                        smartsSnapshot.forEach { smartScenario ->
                            if (smartRepository.addScenarioCopy(smartScenario.content) == null) {
                                smartsSuccess.remove(smartScenario)
                                totalFailures++
                            }
                        }

                        send(Backup.Completed(
                            successCount = dumbsSuccess.size + smartsSuccess.size,
                            failureCount = totalFailures,
                            compatWarning = compatWarning,
                        ))
                    }
                )
            )
        }
    }
}

/** Allowance for the size of a scenario json in a backup, used by the export size estimation. */
private const val SCENARIO_JSON_SIZE_ALLOWANCE_BYTES = 4 * 1024L
