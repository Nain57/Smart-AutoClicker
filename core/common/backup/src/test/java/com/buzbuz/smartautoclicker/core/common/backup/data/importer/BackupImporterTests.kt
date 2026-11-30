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
package com.buzbuz.smartautoclicker.core.common.backup.data.importer

import android.content.ContentResolver
import android.graphics.Point
import android.net.Uri
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.domain.ImportedScenariosHolder
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupContent
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportProgress
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportSelection
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ImportStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.backup.utils.FakeSmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.common.backup.utils.TEST_CONDITION_CONTENT
import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionEntry
import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionFileName
import com.buzbuz.smartautoclicker.core.common.backup.utils.createBackupReader
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbJsonEntry
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbKey
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.event
import com.buzbuz.smartautoclicker.core.common.backup.utils.imageCondition
import com.buzbuz.smartautoclicker.core.common.backup.utils.jsonOf
import com.buzbuz.smartautoclicker.core.common.backup.utils.mockNoFileInfo
import com.buzbuz.smartautoclicker.core.common.backup.utils.readContent
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartJsonEntry
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartKey
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.toJson
import com.buzbuz.smartautoclicker.core.common.backup.utils.writeZip
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.File
import java.io.FileNotFoundException

/** Test the [BackupImporter] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BackupImporterTests {

    private companion object {
        private val SMART_2 = smartScenario(id = 2L, events = listOf(event(conditions = listOf(imageCondition(id = 1L)))))
        private val SMART_3 = smartScenario(id = 3L, events = listOf(event(conditions = listOf(imageCondition(id = 3L)))))
        private val DUMB_2 = dumbScenario(id = 2L)
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val zipUri: Uri = Uri.parse("content://backup/backup.zip")
    private val contentResolver: ContentResolver = mockk()
    private val codec = FakeSmartScenarioBackupCodec()
    private val dumbRepository: IDumbRepository = mockk()
    private val smartRepository: SmartRepository = mockk()
    private val importedScenariosHolder = ImportedScenariosHolder()

    private lateinit var zipFile: File
    private lateinit var appDataDir: File
    private lateinit var importer: BackupImporter

    /** Records the condition files existing when each scenario is inserted, by scenario name. */
    private val filesOnInsert = mutableMapOf<String, Set<String>>()

    @Before
    fun setUp() {
        zipFile = File(tempFolder.root, "backup.zip")
        appDataDir = tempFolder.newFolder("appData")
        every { contentResolver.openInputStream(zipUri) } answers { zipFile.inputStream() }
        contentResolver.mockNoFileInfo()

        var nextId = 100L
        coEvery { smartRepository.addScenarioCopy(any<ScenarioContent>()) } answers {
            filesOnInsert[firstArg<ScenarioContent>().scenario.name] = appDataDir.list()!!.toSet()
            nextId++
        }
        coEvery { dumbRepository.addDumbScenarioCopy(any<DumbScenarioWithActions>(), any()) } answers {
            filesOnInsert[secondArg<String>()] = appDataDir.list()!!.toSet()
            nextId++
        }

        importer = createImporter(appDataDir)
    }

    @Test
    fun import_onlySelectedScenarios() = runTest {
        val content = readBackup(defaultEntries())

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), dumbKey(2L)))).toList()

        assertEquals(
            ImportProgress.Done(
                importedIds = mapOf(dumbKey(2L) to 100L, smartKey(2L) to 101L),
                failedKeys = emptySet(),
                screenSizeMismatchKeys = emptySet(),
            ),
            states.last(),
        )
        assertEquals(setOf(conditionFileName(1L)), appDataDir.list()!!.toSet())
        assertArrayEquals(TEST_CONDITION_CONTENT, File(appDataDir, conditionFileName(1L)).readBytes())
        coVerify(exactly = 1) { smartRepository.addScenarioCopy(SMART_2.content) }
        coVerify(exactly = 1) { dumbRepository.addDumbScenarioCopy(DUMB_2, DUMB_2.scenario.name) }
        coVerify(exactly = 0) { smartRepository.addScenarioCopy(SMART_3.content) }
    }

    @Test
    fun import_publishesImportedScenarios() = runTest {
        val content = readBackup(defaultEntries())

        importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), dumbKey(2L)))).toList()

        assertEquals(
            setOf(ScenarioKey(ScenarioKey.Type.DUMB, 100L), ScenarioKey(ScenarioKey.Type.SMART, 101L)),
            importedScenariosHolder.importedScenarios.value,
        )
    }

    @Test
    fun import_rename() = runTest {
        val content = readBackup(defaultEntries())

        importer.import(
            zipUri,
            content,
            ImportSelection(
                keys = setOf(smartKey(2L), dumbKey(2L), smartKey(3L)),
                renames = mapOf(smartKey(2L) to "New smart", dumbKey(2L) to "New dumb", smartKey(3L) to " "),
            ),
        ).toList()

        coVerify(exactly = 1) {
            smartRepository.addScenarioCopy(SMART_2.content.copy(scenario = SMART_2.content.scenario.copy(name = "New smart")))
        }
        coVerify(exactly = 1) { dumbRepository.addDumbScenarioCopy(DUMB_2, "New dumb") }
        coVerify(exactly = 1) { smartRepository.addScenarioCopy(SMART_3.content) }
    }

    @Test
    fun import_progress() = runTest {
        val content = readBackup(defaultEntries())

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), smartKey(3L)))).toList()

        val running = states.filterIsInstance<ImportProgress.Running>()
        assertEquals(
            ImportProgress.Running(
                currentKey = null,
                scenariosDone = 0,
                scenarioCount = 2,
                imagesDone = 0,
                imagesTotal = 2,
                statuses = mapOf(smartKey(2L) to ImportStatus.WAITING, smartKey(3L) to ImportStatus.WAITING),
            ),
            running.first(),
        )
        assertEquals(
            ImportProgress.Running(
                currentKey = smartKey(3L),
                scenariosDone = 2,
                scenarioCount = 2,
                imagesDone = 2,
                imagesTotal = 2,
                statuses = mapOf(smartKey(2L) to ImportStatus.IMPORTED, smartKey(3L) to ImportStatus.IMPORTED),
            ),
            running.last(),
        )
        assertTrue(states.last() is ImportProgress.Done)
    }

    @Test
    fun import_scenarioIsInsertedAsSoonAsItsImagesAreExtracted() = runTest {
        // Images of the scenario 3 come first, the ones of the scenario 2 are the last entries.
        val content = readBackup(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(SMART_2),
                smartJsonEntry(3L) to codec.jsonOf(SMART_3),
                conditionEntry(3L, 3L) to TEST_CONDITION_CONTENT,
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), smartKey(3L)))).toList()

        val firstImported = states.filterIsInstance<ImportProgress.Running>()
            .first { state -> state.statuses.values.any { it == ImportStatus.IMPORTED } }
        assertEquals(ImportStatus.IMPORTED, firstImported.statuses[smartKey(3L)])
        assertEquals(ImportStatus.WAITING, firstImported.statuses[smartKey(2L)])
        assertEquals(setOf(conditionFileName(3L)), filesOnInsert["Smart scenario 3"])
    }

    @Test
    fun import_statusIsImportingFromTheFirstImage() = runTest {
        val scenario = smartScenario(
            id = 2L,
            events = listOf(event(conditions = listOf(imageCondition(id = 1L), imageCondition(id = 2L)))),
        )
        val content = readBackup(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(scenario),
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
                conditionEntry(2L, 2L) to TEST_CONDITION_CONTENT,
            )
        )

        val running = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L)))).toList()
            .filterIsInstance<ImportProgress.Running>()

        assertEquals(
            listOf(
                ImportStatus.WAITING to 0,
                ImportStatus.IMPORTING to 1,
                ImportStatus.IMPORTING to 2,
                ImportStatus.IMPORTED to 2,
            ),
            running.map { it.statuses.getValue(smartKey(2L)) to it.imagesDone },
        )
    }

    @Test
    fun import_failedInsert_deletesItsImages() = runTest {
        coEvery { smartRepository.addScenarioCopy(SMART_3.content) } returns null
        val content = readBackup(defaultEntries())

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), smartKey(3L)))).toList()

        assertEquals(
            ImportProgress.Done(
                importedIds = mapOf(smartKey(2L) to 100L),
                failedKeys = setOf(smartKey(3L)),
                screenSizeMismatchKeys = emptySet(),
            ),
            states.last(),
        )
        assertEquals(setOf(conditionFileName(1L)), appDataDir.list()!!.toSet())
        assertEquals(setOf(ScenarioKey(ScenarioKey.Type.SMART, 100L)), importedScenariosHolder.importedScenarios.value)
    }

    @Test
    fun import_insertException_isFailure() = runTest {
        coEvery { dumbRepository.addDumbScenarioCopy(any<DumbScenarioWithActions>(), any()) } throws IllegalStateException()
        val content = readBackup(defaultEntries())

        val states = importer.import(zipUri, content, ImportSelection(setOf(dumbKey(2L)))).toList()

        assertEquals(ImportProgress.Done(emptyMap(), setOf(dumbKey(2L)), emptySet()), states.last())
    }

    @Test
    fun import_failedInsert_keepsImagesUsedByAnotherScenario() = runTest {
        // Both scenarios use the same condition file name, the first one to be inserted fails.
        val otherScenario = smartScenario(id = 3L, events = listOf(event(conditions = listOf(imageCondition(id = 1L)))))
        coEvery { smartRepository.addScenarioCopy(SMART_2.content) } returns null
        val content = readBackup(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(SMART_2),
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
                smartJsonEntry(3L) to codec.jsonOf(otherScenario),
                conditionEntry(3L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), smartKey(3L)))).toList()

        assertEquals(setOf(smartKey(2L)), (states.last() as ImportProgress.Done).failedKeys)
        assertEquals(setOf(conditionFileName(1L)), filesOnInsert["Smart scenario 3"])
        assertTrue(File(appDataDir, conditionFileName(1L)).exists())
    }

    @Test
    fun import_existingImage_isNotOverwrittenNorDeleted() = runTest {
        val existingContent = byteArrayOf(9, 9)
        File(appDataDir, conditionFileName(1L)).writeBytes(existingContent)
        coEvery { smartRepository.addScenarioCopy(SMART_2.content) } returns null
        val content = readBackup(defaultEntries())

        importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L)))).toList()

        assertArrayEquals(existingContent, File(appDataDir, conditionFileName(1L)).readBytes())
    }

    @Test
    fun import_nonImportableScenarios_areIgnored() = runTest {
        val content = readBackup(
            mapOf(
                smartJsonEntry(2L) to codec.newerVersionBytes("Newer"),
                smartJsonEntry(3L) to codec.jsonOf(SMART_3),
                dumbJsonEntry(2L) to DUMB_2.toJson(),
            )
        )

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), smartKey(3L), dumbKey(2L)))).toList()

        assertEquals(ImportProgress.Done(mapOf(dumbKey(2L) to 100L), emptySet(), emptySet()), states.last())
        coVerify(exactly = 0) { smartRepository.addScenarioCopy(any<ScenarioContent>()) }
    }

    @Test
    fun import_emptySelection() = runTest {
        val content = readBackup(defaultEntries())

        val states = importer.import(zipUri, content, ImportSelection(emptySet())).toList()

        assertEquals(ImportProgress.Done(emptyMap(), emptySet(), emptySet()), states.last())
    }

    @Test
    fun import_screenSizeMismatch() = runTest {
        val content = readBackup(
            mapOf(
                dumbJsonEntry(2L) to DUMB_2.toJson(Point(1440, 3200)),
                smartJsonEntry(2L) to codec.jsonOf(SMART_2),
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), dumbKey(2L)))).toList()

        assertEquals(setOf(dumbKey(2L)), (states.last() as ImportProgress.Done).screenSizeMismatchKeys)
    }

    @Test
    fun import_imagesMissingInSecondPass_isFailure() = runTest {
        val content = readBackup(defaultEntries())
        zipFile.writeZip(mapOf(smartJsonEntry(2L) to codec.jsonOf(SMART_2), dumbJsonEntry(2L) to DUMB_2.toJson()))

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), dumbKey(2L)))).toList()

        assertEquals(ImportProgress.Done(mapOf(dumbKey(2L) to 100L), setOf(smartKey(2L)), emptySet()), states.last())
    }

    @Test
    fun import_cantOpenFile() = runTest {
        val content = readBackup(defaultEntries())
        every { contentResolver.openInputStream(zipUri) } throws FileNotFoundException()

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L)))).toList()

        assertEquals(
            ImportProgress.Error(BackupError.UNREADABLE, emptyMap(), mapOf(smartKey(2L) to ImportStatus.WAITING)),
            states.last(),
        )
    }

    @Test
    fun import_permissionLost() = runTest {
        val content = readBackup(defaultEntries())
        every { contentResolver.openInputStream(zipUri) } throws SecurityException()

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L)))).toList()

        assertEquals(BackupError.PERMISSION_LOST, (states.last() as ImportProgress.Error).cause)
    }

    @Test
    fun import_imageCantBeWritten_keepsImportedScenarios() = runTest {
        // The dumb scenario is imported, then the images can't be written as the data dir is a file.
        val notADirectory = File(tempFolder.root, "notADirectory").apply { writeText("file") }
        importer = createImporter(notADirectory)
        val content = readBackup(
            mapOf(
                dumbJsonEntry(2L) to DUMB_2.toJson(),
                smartJsonEntry(2L) to codec.jsonOf(SMART_2),
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        val states = importer.import(zipUri, content, ImportSelection(setOf(smartKey(2L), dumbKey(2L)))).toList()

        assertEquals(
            ImportProgress.Error(
                cause = BackupError.WRITE_FAILED,
                importedIds = mapOf(dumbKey(2L) to 100L),
                statuses = mapOf(dumbKey(2L) to ImportStatus.IMPORTED, smartKey(2L) to ImportStatus.IMPORTING),
            ),
            states.last(),
        )
        assertEquals(setOf(ScenarioKey(ScenarioKey.Type.DUMB, 100L)), importedScenariosHolder.importedScenarios.value)
        assertFalse(File(appDataDir, conditionFileName(1L)).exists())
    }

    private fun defaultEntries(): Map<String, ByteArray?> = mapOf(
        "dumb-2/" to null,
        dumbJsonEntry(2L) to DUMB_2.toJson(),
        "2/" to null,
        smartJsonEntry(2L) to codec.jsonOf(SMART_2),
        conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
        "3/" to null,
        smartJsonEntry(3L) to codec.jsonOf(SMART_3),
        conditionEntry(3L, 3L) to TEST_CONDITION_CONTENT,
    )

    private suspend fun readBackup(entries: Map<String, ByteArray?>): BackupContent {
        zipFile.writeZip(entries)
        return createBackupReader(contentResolver, codec).readContent(zipUri)
    }

    private fun createImporter(dataDir: File): BackupImporter =
        BackupImporter(dataDir, contentResolver, dumbRepository, smartRepository, importedScenariosHolder)
}
