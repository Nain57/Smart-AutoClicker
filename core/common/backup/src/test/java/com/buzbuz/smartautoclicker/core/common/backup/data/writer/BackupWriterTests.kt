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
package com.buzbuz.smartautoclicker.core.common.backup.data.writer

import android.content.ContentResolver
import android.net.Uri
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.data.BackupEngine
import com.buzbuz.smartautoclicker.core.common.backup.data.dumb.DumbScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.data.file.BackupFileInfoReader
import com.buzbuz.smartautoclicker.core.common.backup.data.smart.ScenarioSerializer
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ExportStep
import com.buzbuz.smartautoclicker.core.common.backup.utils.FakeSmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.common.backup.utils.ProgressRecorder
import com.buzbuz.smartautoclicker.core.common.backup.utils.TEST_CONDITION_CONTENT
import com.buzbuz.smartautoclicker.core.common.backup.utils.TEST_SCREEN_SIZE
import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionFileName
import com.buzbuz.smartautoclicker.core.common.backup.utils.createBackupReader
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.event
import com.buzbuz.smartautoclicker.core.common.backup.utils.imageCondition
import com.buzbuz.smartautoclicker.core.common.backup.utils.mockNoFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.utils.readContent
import com.buzbuz.smartautoclicker.core.common.backup.utils.readZipEntries
import com.buzbuz.smartautoclicker.core.common.backup.utils.readZipEntryNames
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario
import com.buzbuz.smartautoclicker.core.dumb.data.database.DUMB_DATABASE_VERSION

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream

/** Test the [BackupWriter] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BackupWriterTests {

    private companion object {
        private val SMART_2 = smartScenario(
            id = 2L,
            events = listOf(event(conditions = listOf(imageCondition(id = 1L), imageCondition(id = 2L)))),
        )
        private val SMART_3 = smartScenario(id = 3L, events = listOf(event(conditions = listOf(imageCondition(id = 3L)))))
        private val DUMB_2 = dumbScenario(id = 2L)
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val zipUri: Uri = Uri.parse("content://backup/backup.zip")
    private val contentResolver: ContentResolver = mockk()
    private val codec = FakeSmartScenarioBackupCodec()

    private lateinit var zipFile: File
    private lateinit var appDataDir: File
    private lateinit var writer: BackupWriter

    @Before
    fun setUp() {
        zipFile = File(tempFolder.root, "backup.zip")
        appDataDir = tempFolder.newFolder("appData")
        listOf(1L, 2L, 3L).forEach { File(appDataDir, conditionFileName(it)).writeBytes(TEST_CONDITION_CONTENT) }

        every { contentResolver.openOutputStream(zipUri, "wt") } answers { zipFile.outputStream() }
        every { contentResolver.openInputStream(zipUri) } answers { zipFile.inputStream() }
        every { contentResolver.call(any<String>(), any(), any(), any()) } returns null
        every { contentResolver.call(any<Uri>(), any(), any(), any()) } returns null
        contentResolver.mockNoFileInfo()

        writer = BackupWriter(
            appDataDir = appDataDir,
            contentResolver = contentResolver,
            fileInfoReader = BackupFileInfoReader(contentResolver),
            smartSerializer = ScenarioSerializer(codec),
            smartBackupVersion = codec.version,
            dumbSerializer = DumbScenarioSerializer(),
        )
    }

    @Test
    fun write_zipContent_scenariosThenImages() = runTest {
        writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2, SMART_3), TEST_SCREEN_SIZE).toList()

        assertEquals(
            listOf(
                "dumb-2/", "dumb-2/2.json",
                "2/", "2/2.json",
                "3/", "3/3.json",
                "2/${conditionFileName(1L)}", "2/${conditionFileName(2L)}",
                "3/${conditionFileName(3L)}",
            ),
            zipFile.readZipEntryNames(),
        )
        assertArrayEquals(TEST_CONDITION_CONTENT, zipFile.readZipEntries().getValue("3/${conditionFileName(3L)}"))
    }

    @Test
    fun write_jsonContent() = runTest {
        writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2), TEST_SCREEN_SIZE).toList()

        val entries = zipFile.readZipEntries()
        val dumbBackup = DumbScenarioSerializer().deserialize(entries.getValue("dumb-2/2.json").inputStream())!!
        assertEquals(DUMB_2, dumbBackup.dumbScenario)
        assertEquals(DUMB_DATABASE_VERSION, dumbBackup.version)
        assertEquals(TEST_SCREEN_SIZE.x, dumbBackup.screenWidth)
        assertEquals(TEST_SCREEN_SIZE.y, dumbBackup.screenHeight)
        val smartBackup = ScenarioSerializer(codec).deserialize(entries.getValue("2/2.json").inputStream())!!
        assertEquals(SMART_2, smartBackup.scenario)
        assertEquals(codec.version, smartBackup.version)
    }

    @Test
    fun write_progress() = runTest {
        val states = writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2, SMART_3), TEST_SCREEN_SIZE).toList()

        assertEquals(
            listOf(
                ExportProgress.Running(ExportStep.WRITING_SCENARIOS, 0, 3, 0, 6),
                ExportProgress.Running(ExportStep.WRITING_SCENARIOS, 1, 3, 1, 6),
                ExportProgress.Running(ExportStep.WRITING_SCENARIOS, 2, 3, 2, 6),
                ExportProgress.Running(ExportStep.PACKING_IMAGES, 0, 3, 3, 6),
                ExportProgress.Running(ExportStep.PACKING_IMAGES, 1, 3, 4, 6),
                ExportProgress.Running(ExportStep.PACKING_IMAGES, 2, 3, 5, 6),
                ExportProgress.Running(ExportStep.PACKING_IMAGES, 3, 3, 6, 6),
                ExportProgress.Done(BackupFileInfo(zipUri, "backup.zip", null, null, null), 3),
            ),
            states,
        )
    }

    @Test
    fun write_progress_noImages() = runTest {
        val states = writer.write(zipUri, listOf(DUMB_2), emptyList(), TEST_SCREEN_SIZE).toList()

        assertEquals(
            listOf(
                ExportProgress.Running(ExportStep.WRITING_SCENARIOS, 0, 1, 0, 1),
                ExportProgress.Running(ExportStep.WRITING_SCENARIOS, 1, 1, 1, 1),
            ),
            states.dropLast(1),
        )
        assertTrue(states.last() is ExportProgress.Done)
    }

    @Test
    fun write_thenRead_withTheNewReader() = runTest {
        writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2, SMART_3), TEST_SCREEN_SIZE).toList()

        val items = createBackupReader(contentResolver, codec).readContent(zipUri).items

        assertEquals(List(3) { BackupItemStatus.IMPORTABLE }, items.map { it.status })
    }

    @Test
    fun write_thenRead_withTheLegacyEngine() = runTest {
        writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2, SMART_3), TEST_SCREEN_SIZE).toList()
        val importDir = tempFolder.newFolder("import")
        val recorder = ProgressRecorder()

        BackupEngine(importDir, contentResolver, codec).loadBackup(zipUri, TEST_SCREEN_SIZE, recorder.backupProgress)

        assertEquals(ProgressRecorder.Completed(listOf(DUMB_2), listOf(SMART_2, SMART_3), 0, false), recorder.completed)
    }

    @Test
    fun write_missingConditionFile_deletesPartialFile() = runTest {
        File(appDataDir, conditionFileName(3L)).delete()

        val states = writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2, SMART_3), TEST_SCREEN_SIZE).toList()

        assertEquals(ExportProgress.Error(BackupError.WRITE_FAILED), states.last())
        verifyDocumentDeleted()
    }

    @Test
    fun write_cantOpenFile() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } throws FileNotFoundException()

        val states = writer.write(zipUri, listOf(DUMB_2), emptyList(), TEST_SCREEN_SIZE).toList()

        assertEquals(ExportProgress.Error(BackupError.WRITE_FAILED), states.last())
        verifyDocumentDeleted()
    }

    @Test
    fun write_nullOutputStream() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } returns null

        val states = writer.write(zipUri, listOf(DUMB_2), emptyList(), TEST_SCREEN_SIZE).toList()

        assertEquals(ExportProgress.Error(BackupError.WRITE_FAILED), states.last())
    }

    @Test
    fun write_permissionDenied() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } throws SecurityException()

        val states = writer.write(zipUri, listOf(DUMB_2), emptyList(), TEST_SCREEN_SIZE).toList()

        assertEquals(ExportProgress.Error(BackupError.PERMISSION_LOST), states.last())
    }

    @Test
    fun write_noSpaceLeft() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } returns object : OutputStream() {
            override fun write(b: Int) = throw IOException("write failed: ENOSPC (No space left on device)")
        }

        val states = writer.write(zipUri, listOf(DUMB_2), listOf(SMART_2), TEST_SCREEN_SIZE).toList()

        assertEquals(ExportProgress.Error(BackupError.NO_SPACE), states.last())
        verifyDocumentDeleted()
    }

    @Test
    fun write_deleteFailure_isIgnored() = runTest {
        every { contentResolver.openOutputStream(zipUri, "wt") } throws FileNotFoundException()
        every { contentResolver.call(any<String>(), any(), any(), any()) } throws IllegalStateException()
        every { contentResolver.call(any<Uri>(), any(), any(), any()) } throws IllegalStateException()

        val states = writer.write(zipUri, listOf(DUMB_2), emptyList(), TEST_SCREEN_SIZE).toList()

        assertEquals(ExportProgress.Error(BackupError.WRITE_FAILED), states.last())
    }

    private fun verifyDocumentDeleted() {
        verify(atLeast = 1) {
            contentResolver.call(any<String>(), METHOD_DELETE_DOCUMENT, any(), any())
        }
    }
}

/** DocumentsContract.METHOD_DELETE_DOCUMENT, hidden in the SDK. */
private const val METHOD_DELETE_DOCUMENT = "android:deleteDocument"
