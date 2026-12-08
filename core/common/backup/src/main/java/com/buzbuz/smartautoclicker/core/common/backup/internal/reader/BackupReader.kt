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
package com.buzbuz.smartautoclicker.core.common.backup.internal.reader

import android.content.ContentResolver
import android.graphics.Point
import android.net.Uri
import android.util.Log

import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioBackupSerializer
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioDecodeResult
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.backupFolderName
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.isConditionImageEntry
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.scenarioJsonEntryKey
import com.buzbuz.smartautoclicker.core.common.backup.internal.dumb.DumbScenarioBackup
import com.buzbuz.smartautoclicker.core.common.backup.internal.file.BackupFileInfoReader
import com.buzbuz.smartautoclicker.core.common.backup.internal.model.BackupContentImpl
import com.buzbuz.smartautoclicker.core.common.backup.internal.model.DecodedScenario
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupItem
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupItemSummary
import com.buzbuz.smartautoclicker.core.common.backup.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

import java.io.IOException
import java.util.zip.ZipException
import java.util.zip.ZipInputStream

/**
 * First pass of an import: reads the scenarios of a backup without writing anything.
 * The zip is streamed once: every scenario json is decoded, and the names of the other entries are kept to verify that
 * the condition images referenced by the scenarios are in the backup.
 */
internal class BackupReader(
    private val contentResolver: ContentResolver,
    private val fileInfoReader: BackupFileInfoReader,
    private val smartSerializer: ScenarioBackupSerializer<SmartScenarioBackup>,
    private val dumbSerializer: ScenarioBackupSerializer<DumbScenarioBackup>,
) {

    suspend fun read(zipFileUri: Uri, screenSize: Point): BackupReadResult = withContext(Dispatchers.IO) {
        Log.i(TAG, "Read backup $zipFileUri")

        val decodeResults = LinkedHashMap<ScenarioKey, ScenarioDecodeResult<*>>()
        val entryNames = mutableSetOf<String>()
        var firstScenarioTimeMs: Long? = null

        try {
            val inputStream = contentResolver.openInputStream(zipFileUri)
                ?: return@withContext BackupReadResult.Error(BackupError.UNREADABLE)

            ZipInputStream(inputStream).use { zipStream ->
                generateSequence { zipStream.nextEntry }.forEach { entry ->
                    ensureActive()
                    if (entry.isDirectory) return@forEach

                    entryNames.add(entry.name)
                    val key = scenarioJsonEntryKey(entry.name) ?: return@forEach
                    if (decodeResults.containsKey(key)) {
                        Log.w(TAG, "Duplicated scenario json ${entry.name}, ignore it.")
                        return@forEach
                    }

                    if (firstScenarioTimeMs == null && entry.time > 0) firstScenarioTimeMs = entry.time
                    decodeResults[key] = decodeScenario(key, zipStream)
                }
            }
        } catch (ex: ZipException) {
            Log.e(TAG, "Invalid zip file", ex)
            return@withContext BackupReadResult.Error(BackupError.NOT_A_BACKUP)
        } catch (ex: IllegalArgumentException) {
            Log.e(TAG, "Invalid zip entry name", ex)
            return@withContext BackupReadResult.Error(BackupError.NOT_A_BACKUP)
        } catch (ex: IOException) {
            Log.e(TAG, "Can't read backup", ex)
            return@withContext BackupReadResult.Error(BackupError.UNREADABLE)
        } catch (ex: SecurityException) {
            Log.e(TAG, "Can't read backup, permission denied", ex)
            return@withContext BackupReadResult.Error(BackupError.PERMISSION_LOST)
        }

        if (decodeResults.isEmpty() && entryNames.none(::isConditionImageEntry)) {
            Log.w(TAG, "No backup entry found in $zipFileUri")
            return@withContext BackupReadResult.Error(BackupError.NOT_A_BACKUP)
        }

        val items = mutableListOf<BackupItem>()
        val decodedScenarios = mutableMapOf<ScenarioKey, DecodedScenario>()
        decodeResults.forEach { (key, result) ->
            val decoded = when (result) {
                is ScenarioDecodeResult.Decoded -> verify(key, result.backup, entryNames, screenSize)
                else -> null
            }
            if (decoded != null) decodedScenarios[key] = decoded

            items.add(result.toBackupItem(key, decoded))
        }

        Log.i(TAG, "Backup read: ${items.size} scenarios, ${decodedScenarios.size} importable")
        BackupReadResult.Success(
            BackupContentImpl(
                file = fileInfoReader.read(zipFileUri, firstScenarioTimeMs),
                items = items,
                decodedScenarios = decodedScenarios,
            )
        )
    }

    private fun decodeScenario(key: ScenarioKey, zipStream: ZipInputStream): ScenarioDecodeResult<*> {
        val serializer = when (key.type) {
            ScenarioKey.Type.SMART -> smartSerializer
            ScenarioKey.Type.DUMB -> dumbSerializer
        }

        return try {
            serializer.decode(zipStream)
        } catch (ex: RuntimeException) {
            Log.w(TAG, "Can't decode scenario $key", ex)
            ScenarioDecodeResult.Damaged(scenarioName = null)
        }
    }

    private fun verify(key: ScenarioKey, backup: Any?, entryNames: Set<String>, screenSize: Point): DecodedScenario? =
        when (backup) {
            is SmartScenarioBackup -> verifySmart(key, backup, entryNames, screenSize)
            is DumbScenarioBackup -> verifyDumb(key, backup, screenSize)
            else -> null
        }

    private fun verifySmart(
        key: ScenarioKey,
        backup: SmartScenarioBackup,
        entryNames: Set<String>,
        screenSize: Point,
    ): DecodedScenario.Smart? {
        val events = backup.scenario.content.events
        if (events.any { it.actions.isEmpty() || it.conditions.isEmpty() }) {
            Log.w(TAG, "Invalid scenario $key, an event has no actions or no conditions.")
            return null
        }

        val folder = key.backupFolderName()
        val imageEntries = mutableMapOf<String, String>()
        backup.scenario.imageConditionPaths.forEach { path ->
            if (!path.isPlainFileName()) {
                Log.w(TAG, "Invalid scenario $key, condition path $path is not a file name.")
                return null
            }

            val entryName = "$folder/$path"
            if (entryName !in entryNames) {
                Log.w(TAG, "Invalid scenario $key, condition image $entryName is missing.")
                return null
            }
            imageEntries[entryName] = path
        }

        return DecodedScenario.Smart(
            backup = backup,
            imageEntries = imageEntries,
            screenSizeMismatch = isScreenSizeMismatch(backup.screenWidth, backup.screenHeight, screenSize),
        )
    }

    private fun verifyDumb(key: ScenarioKey, backup: DumbScenarioBackup, screenSize: Point): DecodedScenario.Dumb? {
        if (backup.dumbScenario.dumbActions.isEmpty()) {
            Log.w(TAG, "Invalid dumb scenario $key, action list is empty.")
            return null
        }

        return DecodedScenario.Dumb(
            backup = backup,
            screenSizeMismatch = isScreenSizeMismatch(backup.screenWidth, backup.screenHeight, screenSize),
        )
    }

    private fun ScenarioDecodeResult<*>.toBackupItem(key: ScenarioKey, decoded: DecodedScenario?): BackupItem =
        when (decoded) {
            is DecodedScenario.Smart -> BackupItem(
                key = key,
                name = decoded.backup.scenario.content.scenario.name,
                summary = BackupItemSummary.Smart(
                    eventCount = decoded.backup.scenario.content.events.size,
                    groupCount = decoded.backup.scenario.content.eventGroups.size,
                ),
                status = BackupItemStatus.IMPORTABLE,
                screenSizeMismatch = decoded.screenSizeMismatch,
                imageCount = decoded.imageEntries.size,
            )

            is DecodedScenario.Dumb -> BackupItem(
                key = key,
                name = decoded.backup.dumbScenario.scenario.name,
                summary = BackupItemSummary.Dumb(
                    actionCount = decoded.backup.dumbScenario.dumbActions.size,
                    repeatCount = decoded.backup.dumbScenario.scenario.repeatCount,
                    isRepeatInfinite = decoded.backup.dumbScenario.scenario.isRepeatInfinite,
                ),
                status = BackupItemStatus.IMPORTABLE,
                screenSizeMismatch = decoded.screenSizeMismatch,
                imageCount = 0,
            )

            null -> BackupItem(
                key = key,
                name = when (this) {
                    is ScenarioDecodeResult.NewerVersion -> scenarioName
                    is ScenarioDecodeResult.Damaged -> scenarioName
                    is ScenarioDecodeResult.Decoded -> backupName()
                },
                summary = null,
                status =
                    if (this is ScenarioDecodeResult.NewerVersion) BackupItemStatus.NEWER_VERSION
                    else BackupItemStatus.DAMAGED,
                screenSizeMismatch = false,
                imageCount = 0,
            )
        }

    private fun ScenarioDecodeResult.Decoded<*>.backupName(): String? =
        when (val decodedBackup = backup) {
            is SmartScenarioBackup -> decodedBackup.scenario.content.scenario.name
            is DumbScenarioBackup -> decodedBackup.dumbScenario.scenario.name
            else -> null
        }
}

/** Backups from old versions may not contain the screen size: it is unknown, not different. */
private fun isScreenSizeMismatch(backupWidth: Int, backupHeight: Int, screenSize: Point): Boolean {
    if (backupWidth <= 0 || backupHeight <= 0) return false

    val sameOrientation = screenSize.x == backupWidth && screenSize.y == backupHeight
    val rotatedOrientation = screenSize.x == backupHeight && screenSize.y == backupWidth
    return !sameOrientation && !rotatedOrientation
}

private fun String.isPlainFileName(): Boolean =
    isNotEmpty() && this != "." && this != ".." && !contains('/') && !contains('\\')

private const val TAG = "BackupReader"
