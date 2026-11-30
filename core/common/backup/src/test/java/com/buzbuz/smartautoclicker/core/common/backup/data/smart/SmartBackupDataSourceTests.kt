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
package com.buzbuz.smartautoclicker.core.common.backup.data.smart

import android.graphics.Point
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.utils.FakeSmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionFileName
import com.buzbuz.smartautoclicker.core.common.backup.utils.event
import com.buzbuz.smartautoclicker.core.common.backup.utils.imageCondition
import com.buzbuz.smartautoclicker.core.common.backup.utils.readZipEntries
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.timerCondition
import com.buzbuz.smartautoclicker.core.common.backup.utils.zipInMemory
import com.buzbuz.smartautoclicker.core.common.backup.utils.zipStreamOnEntry
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.backupOrNull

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

/** Test the [SmartBackupDataSource] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class SmartBackupDataSourceTests {

    private companion object {
        private val SCREEN_SIZE = Point(1080, 2400)
        private val CONDITION_FILE_CONTENT = byteArrayOf(1, 2, 3, 4)
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var codec: FakeSmartScenarioBackupCodec
    private lateinit var dataSource: SmartBackupDataSource

    @Before
    fun setUp() {
        codec = FakeSmartScenarioBackupCodec()
        dataSource = SmartBackupDataSource(tempFolder.root, codec)
    }

    @Test
    fun sameScreenSize_sameOrientation_noWarning() {
        assertFalse(hasDifferentScreenSize(1080, 2400, 1080, 2400))
    }

    @Test
    fun sameScreenSize_differentOrientation_noWarning() {
        assertFalse(hasDifferentScreenSize(1080, 2400, 2400, 1080))
    }

    @Test
    fun differentScreenSize_warning() {
        assertTrue(hasDifferentScreenSize(1080, 2400, 1440, 3200))
    }

    @Test
    fun isScenarioBackupFileZipEntry() {
        assertTrue(dataSource.isScenarioBackupFileZipEntry("1/1.json"))
        assertFalse(dataSource.isScenarioBackupFileZipEntry("dumb-1/1.json"))
        assertFalse(dataSource.isScenarioBackupFileZipEntry("1/Condition_1.png"))
    }

    @Test
    fun isScenarioBackupAdditionalFileZipEntry() {
        assertTrue(dataSource.isScenarioBackupAdditionalFileZipEntry("1/Condition_1.png"))
        assertTrue(dataSource.isScenarioBackupAdditionalFileZipEntry("1/Condition_1"))
        assertFalse(dataSource.isScenarioBackupAdditionalFileZipEntry("1/1.json"))
        assertFalse(dataSource.isScenarioBackupAdditionalFileZipEntry("1/other.png"))
    }

    @Test
    fun addScenarioToZipFile_includesImageConditionFiles() {
        val scenario = smartScenario(
            id = 5L,
            events = listOf(
                event(
                    id = 1L,
                    groupId = 5L,
                    conditions = listOf(imageCondition(id = 1L), timerCondition(id = 2L), imageCondition(id = 3L)),
                ),
                event(id = 2L, groupId = 5L, conditions = listOf(timerCondition(id = 4L, eventId = 2L))),
            ),
        )
        createConditionFile(conditionFileName(1L))
        createConditionFile(conditionFileName(3L))

        val entries = zipInMemory { zipStream ->
            dataSource.addScenarioToZipFile(zipStream, scenario, SCREEN_SIZE)
        }.readZipEntries()

        assertEquals(
            setOf("5/", "5/5.json", "5/${conditionFileName(1L)}", "5/${conditionFileName(3L)}"),
            entries.keys,
        )
        assertArrayEquals(CONDITION_FILE_CONTENT, entries.getValue("5/${conditionFileName(1L)}"))
        assertEquals(
            SmartScenarioBackup(codec.version, SCREEN_SIZE.x, SCREEN_SIZE.y, scenario),
            codec.decode(entries.getValue("5/5.json").inputStream()).backupOrNull(),
        )
    }

    @Test
    fun addScenarioToZipFile_deletesTemporaryJsonFile() {
        createConditionFile(conditionFileName(1L))

        zipInMemory { zipStream ->
            dataSource.addScenarioToZipFile(zipStream, smartScenario(id = 5L), SCREEN_SIZE)
        }

        assertFalse(File(tempFolder.root, "5.json").exists())
    }

    @Test
    fun extract_conditionFile_isCopiedToAppData() {
        val fileName = conditionFileName(1L)

        assertTrue(dataSource.extractFromZip(zipStreamOnEntry("5/$fileName", CONDITION_FILE_CONTENT), "5/$fileName"))

        assertArrayEquals(CONDITION_FILE_CONTENT, File(tempFolder.root, fileName).readBytes())
    }

    @Test
    fun extract_existingConditionFile_isNotOverwritten() {
        val fileName = conditionFileName(1L)
        val existingContent = byteArrayOf(9, 9)
        File(tempFolder.root, fileName).writeBytes(existingContent)

        assertTrue(dataSource.extractFromZip(zipStreamOnEntry("5/$fileName", CONDITION_FILE_CONTENT), "5/$fileName"))

        assertArrayEquals(existingContent, File(tempFolder.root, fileName).readBytes())
    }

    @Test
    fun extract_unknownFile_isIgnored() {
        assertFalse(dataSource.extractFromZip(zipStreamOnEntry("5/readme.txt", ByteArray(1)), "5/readme.txt"))
        assertEquals(0, dataSource.failureCount)
    }

    @Test
    fun verify_validScenario() {
        createConditionFile(conditionFileName(1L))
        val scenario = smartScenario(
            id = 5L,
            events = listOf(
                event(id = 1L, groupId = 5L),
                event(id = 2L, groupId = 5L, conditions = listOf(timerCondition(id = 2L, eventId = 2L))),
            ),
        )

        extractAndVerify(scenario)

        assertEquals(listOf(scenario), dataSource.validBackups)
        assertEquals(0, dataSource.failureCount)
        assertFalse(dataSource.screenCompatWarning)
    }

    @Test
    fun verify_eventWithoutActions_isInvalid() {
        createConditionFile(conditionFileName(1L))

        extractAndVerify(smartScenario(events = listOf(event(actions = emptyList()))))

        assertInvalid()
    }

    @Test
    fun verify_eventWithoutConditions_isInvalid() {
        extractAndVerify(smartScenario(events = listOf(event(conditions = emptyList()))))

        assertInvalid()
    }

    @Test
    fun verify_imageConditionFileMissing_isInvalid() {
        extractAndVerify(smartScenario(events = listOf(event())))

        assertInvalid()
    }

    @Test
    fun verify_differentScreenSize_compatWarning() {
        createConditionFile(conditionFileName(1L))

        extractAndVerify(smartScenario(), backupScreenSize = Point(1440, 3200))

        assertEquals(1, dataSource.validBackups.size)
        assertTrue(dataSource.screenCompatWarning)
    }

    @Test
    fun verify_compatWarning_isKeptForFollowingScenarios() {
        createConditionFile(conditionFileName(1L))

        extractAndVerify(
            smartScenario(id = 1L) to Point(1440, 3200),
            smartScenario(id = 2L) to SCREEN_SIZE,
        )

        assertEquals(2, dataSource.validBackups.size)
        assertTrue(dataSource.screenCompatWarning)
    }

    @Test
    fun reset() {
        createConditionFile(conditionFileName(1L))
        extractAndVerify(
            smartScenario(id = 1L) to Point(1440, 3200),
            smartScenario(id = 2L, events = listOf(event(actions = emptyList()))) to SCREEN_SIZE,
        )

        dataSource.reset()
        dataSource.verifyExtractedScenarios(SCREEN_SIZE)

        assertTrue(dataSource.validBackups.isEmpty())
        assertEquals(0, dataSource.failureCount)
        assertFalse(dataSource.screenCompatWarning)
    }

    private fun createConditionFile(fileName: String) {
        File(tempFolder.root, fileName).writeBytes(CONDITION_FILE_CONTENT)
    }

    private fun extractAndVerify(scenario: SmartBackupScenario, backupScreenSize: Point = SCREEN_SIZE) {
        extractAndVerify(scenario to backupScreenSize)
    }

    private fun extractAndVerify(vararg scenarios: Pair<SmartBackupScenario, Point>) {
        scenarios.forEach { (scenario, backupScreenSize) ->
            val entryName = "${scenario.scenarioId}/${scenario.scenarioId}.json"
            val json = codec.encodeToBytes(
                SmartScenarioBackup(codec.version, backupScreenSize.x, backupScreenSize.y, scenario)
            )

            assertTrue(dataSource.extractFromZip(zipStreamOnEntry(entryName, json), entryName))
        }

        dataSource.verifyExtractedScenarios(SCREEN_SIZE)
    }

    private fun assertInvalid() {
        assertTrue(dataSource.validBackups.isEmpty())
        assertEquals(1, dataSource.failureCount)
    }
}
