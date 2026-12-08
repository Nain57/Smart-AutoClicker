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
package com.buzbuz.smartautoclicker.core.common.backup.internal.writer

import android.content.ContentResolver
import android.graphics.Point
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioBackupSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.backupFolderName
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.scenarioBackupFileName
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.toWriteError
import com.buzbuz.smartautoclicker.core.common.backup.internal.dumb.DumbScenarioBackup
import com.buzbuz.smartautoclicker.core.common.backup.internal.ext.writeEntryFile
import com.buzbuz.smartautoclicker.core.common.backup.internal.file.BackupFileInfoReader
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.model.ExportStep
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.dumb.data.database.DUMB_DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes a backup file.
 *
 * All scenario jsons are written first, then all condition images. The zip layout is unchanged (one folder per
 * scenario), only the order of the entries differs, which is supported by every version of the import.
 */
internal class BackupWriter(
    private val appDataDir: File,
    private val contentResolver: ContentResolver,
    private val fileInfoReader: BackupFileInfoReader,
    private val smartSerializer: ScenarioBackupSerializer<SmartScenarioBackup>,
    private val smartBackupVersion: Int,
    private val dumbSerializer: ScenarioBackupSerializer<DumbScenarioBackup>,
) {

    fun write(
        zipFileUri: Uri,
        dumbScenarios: List<DumbScenarioWithActions>,
        smartScenarios: List<SmartBackupScenario>,
        screenSize: Point,
    ): Flow<ExportProgress> = flow {
        Log.i(TAG, "Export ${dumbScenarios.size} dumb and ${smartScenarios.size} smart scenarios to $zipFileUri")

        val images: List<Pair<String, String>> = smartScenarios.flatMap { scenario ->
            val folder = scenario.backupFolderName()
            scenario.imageConditionPaths.map { path -> "$folder/$path" to path }
        }
        val progress = ProgressCounter(scenarioTotal = dumbScenarios.size + smartScenarios.size, imageTotal = images.size)

        try {
            emit(progress.running())

            val outputStream = contentResolver.openOutputStream(zipFileUri, "wt")
                ?: throw IllegalStateException("Can't open output stream for $zipFileUri")

            ZipOutputStream(outputStream).use { zipStream ->
                dumbScenarios.forEach { scenario ->
                    zipStream.putScenarioJson(
                        folder = scenario.backupFolderName(),
                        fileName = scenario.scenarioBackupFileName(),
                    ) { output ->
                        dumbSerializer.serialize(
                            DumbScenarioBackup(DUMB_DATABASE_VERSION, screenSize.x, screenSize.y, scenario),
                            output,
                        )
                    }
                    progress.scenarioDone++
                    emit(progress.running())
                }

                smartScenarios.forEach { scenario ->
                    zipStream.putScenarioJson(
                        folder = scenario.backupFolderName(),
                        fileName = scenario.scenarioBackupFileName(),
                    ) { output ->
                        smartSerializer.serialize(
                            SmartScenarioBackup(smartBackupVersion, screenSize.x, screenSize.y, scenario),
                            output,
                        )
                    }
                    progress.scenarioDone++
                    emit(progress.running())
                }

                images.forEach { (entryName, path) ->
                    zipStream.putNextEntry(ZipEntry(entryName))
                    zipStream.writeEntryFile(File(appDataDir, path))
                    progress.imageDone++
                    emit(progress.running())
                }
            }

            Log.i(TAG, "Export done: $zipFileUri")
            emit(ExportProgress.Done(fileInfoReader.read(zipFileUri), progress.scenarioTotal))
        } catch (ex: CancellationException) {
            withContext(NonCancellable) { deletePartialFile(zipFileUri) }
            throw ex
        } catch (ex: IOException) {
            Log.e(TAG, "Error while creating backup archive.", ex)
            onError(zipFileUri, ex.toWriteError())
        } catch (ex: SecurityException) {
            Log.e(TAG, "Error while creating backup archive, permission is denied.", ex)
            onError(zipFileUri, ex.toWriteError())
        } catch (ex: IllegalStateException) {
            Log.e(TAG, "Error while creating backup archive, target can't be written.", ex)
            onError(zipFileUri, ex.toWriteError())
        } catch (ex: IllegalArgumentException) {
            Log.e(TAG, "Error while creating backup archive, invalid scenario.", ex)
            onError(zipFileUri, ex.toWriteError())
        }
    }.flowOn(Dispatchers.IO)

    private fun ZipOutputStream.putScenarioJson(folder: String, fileName: String, serialize: (ByteArrayOutputStream) -> Unit) {
        // The json is serialized in memory first: the serializers may close the stream they are writing into.
        val json = ByteArrayOutputStream().use { output ->
            serialize(output)
            output.toByteArray()
        }

        putNextEntry(ZipEntry("$folder/"))
        putNextEntry(ZipEntry("$folder/$fileName"))
        write(json)
    }

    private suspend fun FlowCollector<ExportProgress>.onError(zipFileUri: Uri, error: BackupError) {
        deletePartialFile(zipFileUri)
        emit(ExportProgress.Error(error))
    }

    private fun deletePartialFile(zipFileUri: Uri) {
        try {
            if (!DocumentsContract.deleteDocument(contentResolver, zipFileUri)) {
                Log.w(TAG, "Partial backup file can't be deleted: $zipFileUri")
            }
        } catch (ex: Exception) {
            Log.w(TAG, "Partial backup file can't be deleted: $zipFileUri", ex)
        }
    }

    private class ProgressCounter(val scenarioTotal: Int, val imageTotal: Int) {
        var scenarioDone: Int = 0
        var imageDone: Int = 0

        fun running(): ExportProgress.Running {
            val writingScenarios = scenarioDone < scenarioTotal || imageTotal == 0
            return ExportProgress.Running(
                step = if (writingScenarios) ExportStep.WRITING_SCENARIOS else ExportStep.PACKING_IMAGES,
                done = if (writingScenarios) scenarioDone else imageDone,
                total = if (writingScenarios) scenarioTotal else imageTotal,
                overallDone = scenarioDone + imageDone,
                overallTotal = scenarioTotal + imageTotal,
            )
        }
    }
}

private const val TAG = "BackupWriter"
