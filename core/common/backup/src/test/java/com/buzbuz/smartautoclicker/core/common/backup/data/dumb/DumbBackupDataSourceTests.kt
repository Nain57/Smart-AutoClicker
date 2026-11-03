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
package com.buzbuz.smartautoclicker.core.common.backup.data.dumb

import android.graphics.Point
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.readZipEntries
import com.buzbuz.smartautoclicker.core.common.backup.utils.zipInMemory
import com.buzbuz.smartautoclicker.core.common.backup.utils.zipStreamOnEntry
import com.buzbuz.smartautoclicker.core.dumb.data.database.DUMB_DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbScenarioWithActions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.ByteArrayOutputStream

/** Test the [DumbBackupDataSource] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbBackupDataSourceTests {

    private companion object {
        private val SCREEN_SIZE = Point(1080, 2400)
    }

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var dataSource: DumbBackupDataSource

    @Before
    fun setUp() {
        dataSource = DumbBackupDataSource(tempFolder.root)
    }

    @Test
    fun isScenarioBackupFileZipEntry() {
        assertTrue(dataSource.isScenarioBackupFileZipEntry("dumb-1/1.json"))
        assertFalse(dataSource.isScenarioBackupFileZipEntry("1/1.json"))
    }

    @Test
    fun isScenarioBackupAdditionalFileZipEntry_alwaysFalse() {
        assertFalse(dataSource.isScenarioBackupAdditionalFileZipEntry("dumb-1/Condition_1.png"))
        assertFalse(dataSource.isScenarioBackupAdditionalFileZipEntry("1/Condition_1.png"))
    }

    @Test
    fun addScenarioToZipFile() {
        val scenario = dumbScenario(id = 7L)

        val entries = zipInMemory { zipStream ->
            dataSource.addScenarioToZipFile(zipStream, scenario, SCREEN_SIZE)
        }.readZipEntries()

        assertEquals(setOf("dumb-7/", "dumb-7/7.json"), entries.keys)

        val backup = DumbScenarioSerializer().deserialize(entries.getValue("dumb-7/7.json").inputStream())
        assertEquals(DumbScenarioBackup(DUMB_DATABASE_VERSION, SCREEN_SIZE.x, SCREEN_SIZE.y, scenario), backup)
    }

    @Test
    fun addScenarioToZipFile_deletesTemporaryJsonFile() {
        zipInMemory { zipStream ->
            dataSource.addScenarioToZipFile(zipStream, dumbScenario(id = 7L), SCREEN_SIZE)
        }

        assertTrue(tempFolder.root.listFiles().isNullOrEmpty())
    }

    @Test
    fun extractAndVerify_validScenario() {
        val scenario = dumbScenario(id = 7L)

        assertTrue(dataSource.extractFromZip(zipStreamOnEntry("dumb-7/7.json", scenario.toJson()), "dumb-7/7.json"))
        dataSource.verifyExtractedScenarios(SCREEN_SIZE)

        assertEquals(listOf(scenario), dataSource.validBackups)
        assertEquals(0, dataSource.failureCount)
    }

    @Test
    fun extractAndVerify_scenarioWithoutActions_isInvalid() {
        val scenario = dumbScenario(id = 7L, actions = emptyList())

        assertTrue(dataSource.extractFromZip(zipStreamOnEntry("dumb-7/7.json", scenario.toJson()), "dumb-7/7.json"))
        dataSource.verifyExtractedScenarios(SCREEN_SIZE)

        assertTrue(dataSource.validBackups.isEmpty())
        assertEquals(1, dataSource.failureCount)
    }

    @Test
    fun extract_undeserializableScenario_isFailure() {
        val invalidJson = """{ "version": 0 }""".toByteArray()

        assertFalse(dataSource.extractFromZip(zipStreamOnEntry("dumb-7/7.json", invalidJson), "dumb-7/7.json"))
        assertEquals(1, dataSource.failureCount)
    }

    @Test
    fun extract_unknownFile_isIgnored() {
        assertFalse(dataSource.extractFromZip(zipStreamOnEntry("readme.txt", ByteArray(1)), "readme.txt"))
        assertEquals(0, dataSource.failureCount)
    }

    @Test
    fun reset() {
        dataSource.extractFromZip(zipStreamOnEntry("dumb-7/7.json", dumbScenario(id = 7L).toJson()), "dumb-7/7.json")
        dataSource.extractFromZip(zipStreamOnEntry("dumb-8/8.json", """{ "version": 0 }""".toByteArray()), "dumb-8/8.json")
        dataSource.verifyExtractedScenarios(SCREEN_SIZE)

        dataSource.reset()
        dataSource.verifyExtractedScenarios(SCREEN_SIZE)

        assertTrue(dataSource.validBackups.isEmpty())
        assertEquals(0, dataSource.failureCount)
    }

    private fun DumbScenarioWithActions.toJson(): ByteArray =
        ByteArrayOutputStream().use { outputStream ->
            DumbScenarioSerializer().serialize(
                DumbScenarioBackup(DUMB_DATABASE_VERSION, SCREEN_SIZE.x, SCREEN_SIZE.y, this),
                outputStream,
            )
            outputStream.toByteArray()
        }
}
