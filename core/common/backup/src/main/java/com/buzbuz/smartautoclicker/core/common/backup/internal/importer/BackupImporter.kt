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
package com.buzbuz.smartautoclicker.core.common.backup.internal.importer

import android.content.ContentResolver
import android.net.Uri
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.backup.internal.ImportedScenariosHolderImpl
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.AppDataWriteException
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.backupFolderName
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.toWriteError
import com.buzbuz.smartautoclicker.core.common.backup.internal.model.BackupContentImpl
import com.buzbuz.smartautoclicker.core.common.backup.internal.model.DecodedScenario
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportSelection
import com.buzbuz.smartautoclicker.core.common.backup.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

import java.io.File
import java.io.IOException
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/**
 * Second pass of an import: extracts the condition images of the selected scenarios and inserts them.
 *
 * The scenarios have been decoded by the first pass, so only the images are read from the zip. A scenario is inserted
 * as soon as all of its images are on disk, whatever the order of the zip entries. If its insertion fails, the images
 * extracted for it are deleted.
 */
internal class BackupImporter(
    private val appDataDir: File,
    private val contentResolver: ContentResolver,
    private val dumbRepository: IDumbRepository,
    private val smartRepository: SmartRepository,
    private val importedScenariosHolder: ImportedScenariosHolderImpl,
) {

    fun import(zipFileUri: Uri, content: BackupContentImpl, selection: ImportSelection): Flow<ImportProgress> = flow {
        Log.i(TAG, "Import backup $zipFileUri, selection: $selection")
        ImportSession(content, selection).run(zipFileUri, this)
    }.flowOn(Dispatchers.IO)

    private inner class ImportSession(content: BackupContentImpl, private val selection: ImportSelection) {

        private val scenarios: Map<ScenarioKey, DecodedScenario> =
            LinkedHashMap<ScenarioKey, DecodedScenario>().apply {
                content.items.forEach { item ->
                    if (item.key in selection.keys) content.decodedScenarios[item.key]?.let { put(item.key, it) }
                }
            }

        private val keysByFolder: Map<String, ScenarioKey> = scenarios.keys.associateBy { it.backupFolderName() }

        /** The image entries not extracted yet, by scenario. */
        private val pendingImages: Map<ScenarioKey, MutableMap<String, String>> = scenarios.mapValues { (_, scenario) ->
            when (scenario) {
                is DecodedScenario.Smart -> scenario.imageEntries.toMutableMap()
                is DecodedScenario.Dumb -> mutableMapOf()
            }
        }
        private val extractedFiles: MutableMap<ScenarioKey, MutableList<File>> = mutableMapOf()

        private val statuses: LinkedHashMap<ScenarioKey, ImportStatus> =
            LinkedHashMap(scenarios.mapValues { ImportStatus.WAITING })
        private val importedIds: LinkedHashMap<ScenarioKey, Long> = LinkedHashMap()

        private val imagesTotal: Int = pendingImages.values.sumOf { it.size }
        private var imagesDone: Int = 0
        private var currentKey: ScenarioKey? = null

        suspend fun run(zipFileUri: Uri, collector: FlowCollector<ImportProgress>) {
            try {
                collector.emitRunning()
                if (scenarios.isEmpty()) return collector.emitDone()

                val inputStream = contentResolver.openInputStream(zipFileUri)
                    ?: return collector.emitError(BackupError.UNREADABLE)

                ZipInputStream(inputStream).use { zipStream ->
                    generateSequence { zipStream.nextEntry }.forEach { entry ->
                        if (entry.isDirectory) return@forEach
                        val key = keysByFolder[entry.name.substringBefore('/')] ?: return@forEach
                        if (statuses[key].isTerminal()) return@forEach

                        pendingImages.getValue(key).remove(entry.name)?.let { fileName ->
                            extractImage(key, zipStream, fileName)
                            collector.emitRunning()
                        }

                        if (pendingImages.getValue(key).isEmpty()) {
                            insert(key)
                            collector.emitRunning()
                        }
                    }
                }

                scenarios.keys.forEach { key ->
                    if (statuses[key].isTerminal()) return@forEach
                    if (pendingImages.getValue(key).isEmpty()) {
                        insert(key)
                    } else {
                        Log.w(TAG, "Images of $key are missing from the backup.")
                        fail(key)
                    }
                    collector.emitRunning()
                }

                collector.emitDone()
            } catch (ex: AppDataWriteException) {
                Log.e(TAG, "Can't write condition image", ex)
                collector.emitError(ex.error)
            } catch (ex: ZipException) {
                Log.e(TAG, "Invalid zip file", ex)
                collector.emitError(BackupError.UNREADABLE)
            } catch (ex: IOException) {
                Log.e(TAG, "Can't read backup", ex)
                collector.emitError(BackupError.UNREADABLE)
            } catch (ex: SecurityException) {
                Log.e(TAG, "Can't read backup, permission denied", ex)
                collector.emitError(BackupError.PERMISSION_LOST)
            } catch (ex: IllegalArgumentException) {
                Log.e(TAG, "Invalid zip entry", ex)
                collector.emitError(BackupError.UNREADABLE)
            } catch (ex: CancellationException) {
                withContext(NonCancellable) { onStopped() }
                throw ex
            }
        }

        private fun extractImage(key: ScenarioKey, zipStream: ZipInputStream, fileName: String) {
            currentKey = key
            statuses[key] = ImportStatus.IMPORTING

            val file = File(appDataDir, fileName)
            if (file.exists()) {
                Log.d(TAG, "Condition image $fileName already exists, skip it.")
            } else {
                try {
                    zipStream.copyEntryTo(file)
                } catch (ex: IOException) {
                    file.delete()
                    throw ex
                }
                extractedFiles.getOrPut(key) { mutableListOf() }.add(file)
            }

            imagesDone++
        }

        private suspend fun insert(key: ScenarioKey) {
            currentKey = key
            statuses[key] = ImportStatus.IMPORTING

            val newName = selection.renames[key]?.takeIf { it.isNotBlank() }
            val newId = try {
                when (val scenario = scenarios.getValue(key)) {
                    is DecodedScenario.Smart -> {
                        val content = scenario.backup.scenario.content
                        smartRepository.addScenarioCopy(
                            if (newName == null) content
                            else content.copy(scenario = content.scenario.copy(name = newName))
                        )
                    }

                    is DecodedScenario.Dumb -> {
                        val dumbScenario = scenario.backup.dumbScenario
                        dumbRepository.addDumbScenarioCopy(dumbScenario, newName ?: dumbScenario.scenario.name)
                    }
                }
            } catch (ex: CancellationException) {
                throw ex
            } catch (ex: Exception) {
                Log.e(TAG, "Can't insert scenario $key", ex)
                null
            }

            if (newId == null) {
                Log.w(TAG, "Insertion of scenario $key has failed.")
                fail(key)
                return
            }

            Log.d(TAG, "Scenario $key imported with id $newId")
            statuses[key] = ImportStatus.IMPORTED
            importedIds[key] = newId
            extractedFiles.remove(key)
        }

        private fun fail(key: ScenarioKey) {
            statuses[key] = ImportStatus.FAILED
            deleteExtractedFiles(key)
        }

        /** Delete the images extracted for this scenario, unless another scenario still needs them. */
        private fun deleteExtractedFiles(key: ScenarioKey) {
            val files = extractedFiles.remove(key) ?: return
            val stillNeeded = scenarios
                .filter { (otherKey, scenario) ->
                    otherKey != key && statuses[otherKey] != ImportStatus.FAILED && scenario is DecodedScenario.Smart
                }
                .flatMap { (_, scenario) -> (scenario as DecodedScenario.Smart).imageEntries.values }
                .toSet()

            files.forEach { file ->
                if (file.name !in stillNeeded) file.delete()
            }
        }

        /** Remove the images of the scenarios not imported, and publish the imported ones. */
        private fun onStopped() {
            extractedFiles.keys.toList().forEach { key ->
                if (statuses[key] != ImportStatus.IMPORTED) deleteExtractedFiles(key)
            }
            importedScenariosHolder.setImported(
                importedIds.map { (key, id) -> ScenarioKey(key.type, id) }.toSet()
            )
        }

        private suspend fun FlowCollector<ImportProgress>.emitRunning() = emit(
            ImportProgress.Running(
                currentKey = currentKey,
                scenariosDone = statuses.values.count { it.isTerminal() },
                scenarioCount = statuses.size,
                imagesDone = imagesDone,
                imagesTotal = imagesTotal,
                statuses = LinkedHashMap(statuses),
            )
        )

        private suspend fun FlowCollector<ImportProgress>.emitDone() {
            onStopped()
            Log.i(TAG, "Import done: ${importedIds.size} imported, ${statuses.size - importedIds.size} failed")
            emit(
                ImportProgress.Done(
                    importedIds = LinkedHashMap(importedIds),
                    failedKeys = statuses.filterValues { it == ImportStatus.FAILED }.keys,
                    screenSizeMismatchKeys = importedIds.keys.filter { scenarios.getValue(it).screenSizeMismatch }.toSet(),
                )
            )
        }

        private suspend fun FlowCollector<ImportProgress>.emitError(error: BackupError) {
            onStopped()
            emit(
                ImportProgress.Error(
                    cause = error,
                    importedIds = LinkedHashMap(importedIds),
                    statuses = LinkedHashMap(statuses),
                )
            )
        }
    }
}

private fun ImportStatus?.isTerminal(): Boolean =
    this == ImportStatus.IMPORTED || this == ImportStatus.FAILED

/**
 * Copy the current entry into the file.
 * Errors while writing the file are thrown as [AppDataWriteException], to tell them apart from the zip read errors.
 */
private fun ZipInputStream.copyEntryTo(file: File) {
    val outputStream = try {
        file.outputStream()
    } catch (ex: IOException) {
        throw AppDataWriteException(ex.toWriteError(), ex)
    }

    outputStream.use { output ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val readCount = read(buffer)
            if (readCount < 0) break

            try {
                output.write(buffer, 0, readCount)
            } catch (ex: IOException) {
                throw AppDataWriteException(ex.toWriteError(), ex)
            }
        }
    }
}

private const val TAG = "BackupImporter"
