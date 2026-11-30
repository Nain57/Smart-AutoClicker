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
package com.buzbuz.smartautoclicker.core.common.backup.data

import android.content.ContentResolver
import android.graphics.Point
import android.net.Uri
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.utils.FakeSmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.common.backup.utils.ProgressRecorder
import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionFileName
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.readZipEntries
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.writeZip
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.File
import java.io.FileNotFoundException

/** Test the [BackupEngine] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BackupEngineTests {

    private companion object {
        private val SCREEN_SIZE = Point(1080, 2400)
        private val CONDITION_FILE_CONTENT = byteArrayOf(1, 2, 3, 4)
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val zipUri: Uri = Uri.parse("content://backup/backup.zip")
    private val contentResolver: ContentResolver = mockk()
    /** Shared by both engines, as it holds the encoded smart backups. */
    private val smartBackupCodec = FakeSmartScenarioBackupCodec()

    private lateinit var zipFile: File
    private lateinit var exportDir: File
    private lateinit var importDir: File

    /** Engine of the device creating the backup. */
    private lateinit var exportEngine: BackupEngine
    /** Engine of the device loading the backup. */
    private lateinit var importEngine: BackupEngine

    @Before
    fun setUp() {
        zipFile = File(tempFolder.root, "backup.zip")
        exportDir = tempFolder.newFolder("export")
        importDir = tempFolder.newFolder("import")

        every { contentResolver.openOutputStream(zipUri, "wt") } answers { zipFile.outputStream() }
        every { contentResolver.openInputStream(zipUri) } answers { zipFile.inputStream() }

        exportEngine = BackupEngine(exportDir, contentResolver, smartBackupCodec)
        importEngine = BackupEngine(importDir, contentResolver, smartBackupCodec)

        File(exportDir, conditionFileName(1L)).writeBytes(CONDITION_FILE_CONTENT)
    }

    @Test
    fun createBackup_zipContent() = runTest {
        exportEngine.createBackup(
            zipFileUri = zipUri,
            smartScenarios = listOf(smartScenario(id = 2L)),
            dumbScenarios = listOf(dumbScenario(id = 1L)),
            screenSize = SCREEN_SIZE,
            progress = ProgressRecorder().backupProgress,
        )

        val entries = zipFile.readZipEntries()
        assertEquals(
            setOf("dumb-1/", "dumb-1/1.json", "2/", "2/2.json", "2/${conditionFileName(1L)}"),
            entries.keys,
        )
        assertArrayEquals(CONDITION_FILE_CONTENT, entries.getValue("2/${conditionFileName(1L)}"))
    }

    @Test
    fun createBackup_progress() = runTest {
        val dumbs = listOf(dumbScenario(id = 1L))
        val smarts = listOf(smartScenario(id = 2L), smartScenario(id = 3L))
        val recorder = ProgressRecorder()

        exportEngine.createBackup(zipUri, smarts, dumbs, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(listOf(0 to 3, 1 to 3, 2 to 3, 3 to 3), recorder.progressValues)
        assertEquals(ProgressRecorder.Completed(dumbs, smarts, 0, false), recorder.completed)
        assertEquals(0, recorder.errorCount)
    }

    @Test
    fun createBackup_cantOpenFile() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } throws FileNotFoundException()
        val recorder = ProgressRecorder()

        exportEngine.createBackup(zipUri, listOf(smartScenario()), emptyList(), SCREEN_SIZE, recorder.backupProgress)

        assertEquals(1, recorder.errorCount)
        assertNull(recorder.completed)
    }

    @Test
    fun createBackup_permissionDenied() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } throws SecurityException()
        val recorder = ProgressRecorder()

        exportEngine.createBackup(zipUri, listOf(smartScenario()), emptyList(), SCREEN_SIZE, recorder.backupProgress)

        assertEquals(1, recorder.errorCount)
        assertNull(recorder.completed)
    }

    @Test
    fun createBackup_missingConditionFile() = runTest {
        File(exportDir, conditionFileName(1L)).delete()
        val recorder = ProgressRecorder()

        exportEngine.createBackup(zipUri, listOf(smartScenario()), emptyList(), SCREEN_SIZE, recorder.backupProgress)

        assertEquals(1, recorder.errorCount)
        assertNull(recorder.completed)
    }

    @Test
    fun loadBackup_restoresScenarios() = runTest {
        val dumbs = listOf(dumbScenario(id = 1L))
        val smarts = listOf(smartScenario(id = 2L))
        exportEngine.createBackup(zipUri, smarts, dumbs, SCREEN_SIZE, ProgressRecorder().backupProgress)
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(ProgressRecorder.Completed(dumbs, smarts, 0, false), recorder.completed)
        assertEquals(0, recorder.errorCount)
        assertEquals(1, recorder.verificationCount)
        assertArrayEquals(CONDITION_FILE_CONTENT, File(importDir, conditionFileName(1L)).readBytes())
    }

    @Test
    fun loadBackup_progress_countsScenariosOnly() = runTest {
        exportEngine.createBackup(
            zipUri, listOf(smartScenario(id = 2L)), listOf(dumbScenario(id = 1L)), SCREEN_SIZE,
            ProgressRecorder().backupProgress,
        )
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(listOf(0 to null, 1 to null, 2 to null), recorder.progressValues)
    }

    @Test
    fun loadBackup_rotatedScreen_noCompatWarning() = runTest {
        exportEngine.createBackup(zipUri, listOf(smartScenario()), emptyList(), SCREEN_SIZE, ProgressRecorder().backupProgress)
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, Point(SCREEN_SIZE.y, SCREEN_SIZE.x), recorder.backupProgress)

        assertFalse(recorder.completed!!.compatWarning)
    }

    @Test
    fun loadBackup_differentScreenSize_compatWarning() = runTest {
        exportEngine.createBackup(zipUri, listOf(smartScenario()), emptyList(), SCREEN_SIZE, ProgressRecorder().backupProgress)
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, Point(1440, 3200), recorder.backupProgress)

        assertNotNull(recorder.completed)
        assertEquals(1, recorder.completed!!.smartScenarios.size)
        assertTrue(recorder.completed!!.compatWarning)
    }

    @Test
    fun loadBackup_invalidScenarios_areCountedAsFailures() = runTest {
        val validDumb = dumbScenario(id = 1L)
        val invalidDumb = dumbScenario(id = 2L, actions = emptyList())
        exportEngine.createBackup(
            zipUri, emptyList(), listOf(validDumb, invalidDumb), SCREEN_SIZE, ProgressRecorder().backupProgress,
        )
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(ProgressRecorder.Completed(listOf(validDumb), emptyList(), 1, false), recorder.completed)
    }

    @Test
    fun loadBackup_missingConditionFile_isFailure() = runTest {
        val scenario = smartScenario(id = 2L)
        zipFile.writeZip(mapOf("2/" to null, "2/2.json" to scenario.toJson()))
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(ProgressRecorder.Completed(emptyList(), emptyList(), 1, false), recorder.completed)
    }

    @Test
    fun loadBackup_unknownFiles_areIgnored() = runTest {
        val scenario = smartScenario(id = 2L)
        zipFile.writeZip(
            mapOf(
                "readme.txt" to byteArrayOf(1),
                "2/" to null,
                "2/2.json" to scenario.toJson(),
                "2/${conditionFileName(1L)}" to CONDITION_FILE_CONTENT,
                "2/unknown.bin" to byteArrayOf(2),
            )
        )
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(ProgressRecorder.Completed(emptyList(), listOf(scenario), 0, false), recorder.completed)
        assertFalse(File(importDir, "readme.txt").exists())
        assertFalse(File(importDir, "unknown.bin").exists())
    }

    @Test
    fun loadBackup_cantOpenFile() = runTest {
        every { contentResolver.openInputStream(zipUri) } throws FileNotFoundException()
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(1, recorder.errorCount)
        assertNull(recorder.completed)
    }

    @Test
    fun loadBackup_permissionDenied() = runTest {
        every { contentResolver.openInputStream(zipUri) } throws SecurityException()
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(1, recorder.errorCount)
        assertNull(recorder.completed)
    }

    @Test
    fun loadBackup_invalidJson_isFailure() = runTest {
        zipFile.writeZip(mapOf("2/2.json" to "not a json".toByteArray()))
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(0, recorder.errorCount)
        assertEquals(ProgressRecorder.Completed(emptyList(), emptyList(), 1, false), recorder.completed)
    }

    @Test
    fun loadBackup_resetsPreviousLoad() = runTest {
        exportEngine.createBackup(
            zipUri, listOf(smartScenario(id = 2L)), listOf(dumbScenario(id = 1L, actions = emptyList())), SCREEN_SIZE,
            ProgressRecorder().backupProgress,
        )
        importEngine.loadBackup(zipUri, Point(1440, 3200), ProgressRecorder().backupProgress)
        val recorder = ProgressRecorder()

        importEngine.loadBackup(zipUri, SCREEN_SIZE, recorder.backupProgress)

        assertEquals(1, recorder.completed!!.smartScenarios.size)
        assertEquals(1, recorder.completed!!.failureCount)
        assertFalse(recorder.completed!!.compatWarning)
    }

    private fun SmartBackupScenario.toJson(): ByteArray =
        smartBackupCodec.encodeToBytes(
            SmartScenarioBackup(smartBackupCodec.version, SCREEN_SIZE.x, SCREEN_SIZE.y, this)
        )
}
