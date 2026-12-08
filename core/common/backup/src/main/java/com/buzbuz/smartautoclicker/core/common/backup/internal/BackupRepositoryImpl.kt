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
package com.buzbuz.smartautoclicker.core.common.backup.internal

import android.content.Context
import android.graphics.Point
import android.net.Uri

import com.buzbuz.smartautoclicker.core.common.backup.BackupRepository
import com.buzbuz.smartautoclicker.core.common.backup.internal.dumb.DumbScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.file.BackupFileInfoReader
import com.buzbuz.smartautoclicker.core.common.backup.internal.importer.BackupImporter
import com.buzbuz.smartautoclicker.core.common.backup.internal.model.BackupContentImpl
import com.buzbuz.smartautoclicker.core.common.backup.internal.reader.BackupReader
import com.buzbuz.smartautoclicker.core.common.backup.internal.smart.ScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.writer.BackupWriter
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportSelection
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.SmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbDatabase
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class BackupRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val dumbDatabase: DumbDatabase,
    dumbRepository: IDumbRepository,
    private val smartBackupCodec: SmartScenarioBackupCodec,
    smartRepository: SmartRepository,
    importedScenariosHolder: ImportedScenariosHolderImpl,
) : BackupRepository {

    private val appDataDir: File = context.filesDir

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

    override suspend fun readBackup(zipFileUri: Uri, screenSize: Point): BackupReadResult =
        backupReader.read(zipFileUri, screenSize)

    override fun importScenarios(zipFileUri: Uri, content: BackupContent, selection: ImportSelection): Flow<ImportProgress> {
        require(content is BackupContentImpl) { "Content must be the one returned by readBackup" }
        return backupImporter.import(zipFileUri, content, selection)
    }

    override fun exportScenarios(
        zipFileUri: Uri,
        dumbScenarioIds: Collection<Long>,
        smartScenarioIds: Collection<Long>,
        screenSize: Point,
    ): Flow<ExportProgress> = flow {
        val dumbScenarios = dumbScenarioIds.mapNotNull { dumbDatabase.dumbScenarioDao().getDumbScenariosWithAction(it) }
        val smartScenarios = smartScenarioIds.mapNotNull { smartBackupCodec.getBackupScenario(it) }

        emitAll(backupWriter.write(zipFileUri, dumbScenarios, smartScenarios, screenSize))
    }

    override suspend fun estimateExportSize(dumbScenarioIds: Collection<Long>, smartScenarioIds: Collection<Long>): Long =
        withContext(Dispatchers.IO) {
            val imagesSize = smartScenarioIds
                .mapNotNull { smartBackupCodec.getBackupScenario(it) }
                .sumOf { scenario -> scenario.imageConditionPaths.sumOf { File(appDataDir, it).length() } }

            imagesSize + (dumbScenarioIds.size + smartScenarioIds.size) * SCENARIO_JSON_SIZE_ALLOWANCE_BYTES
        }

    override suspend fun getBackupFileInfo(zipFileUri: Uri): BackupFileInfo =
        withContext(Dispatchers.IO) { fileInfoReader.read(zipFileUri) }
}

/** Allowance for the size of a scenario json in a backup, used by the export size estimation. */
private const val SCENARIO_JSON_SIZE_ALLOWANCE_BYTES = 4 * 1024L
