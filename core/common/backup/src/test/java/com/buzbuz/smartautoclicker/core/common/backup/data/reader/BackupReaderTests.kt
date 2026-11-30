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
package com.buzbuz.smartautoclicker.core.common.backup.data.reader

import android.content.ContentResolver
import android.graphics.Point
import android.net.Uri
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.data.model.DecodedScenario
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupError
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItem
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemStatus
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupItemSummary
import com.buzbuz.smartautoclicker.core.common.backup.domain.model.BackupReadResult
import com.buzbuz.smartautoclicker.core.common.backup.utils.FakeSmartScenarioBackupCodec
import com.buzbuz.smartautoclicker.core.common.backup.utils.TEST_CONDITION_CONTENT
import com.buzbuz.smartautoclicker.core.common.backup.utils.TEST_SCREEN_SIZE
import com.buzbuz.smartautoclicker.core.common.backup.utils.conditionEntry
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
import com.buzbuz.smartautoclicker.core.common.backup.utils.timerCondition
import com.buzbuz.smartautoclicker.core.common.backup.utils.toJson
import com.buzbuz.smartautoclicker.core.common.backup.utils.writeZip

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.test.runTest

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

/** Test the [BackupReader] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class BackupReaderTests {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val zipUri: Uri = Uri.parse("content://backup/klickr_backup.zip")
    private val contentResolver: ContentResolver = mockk()
    private val codec = FakeSmartScenarioBackupCodec()

    private lateinit var zipFile: File
    private lateinit var reader: BackupReader

    @Before
    fun setUp() {
        zipFile = File(tempFolder.root, "backup.zip")
        every { contentResolver.openInputStream(zipUri) } answers { zipFile.inputStream() }
        contentResolver.mockNoFileInfo()

        reader = createBackupReader(contentResolver, codec)
    }

    @Test
    fun read_smartAndDumbScenarios() = runTest {
        val smart = smartScenario(id = 2L)
        val dumb = dumbScenario(id = 2L)
        zipFile.writeZip(
            mapOf(
                "dumb-2/" to null,
                dumbJsonEntry(2L) to dumb.toJson(),
                "2/" to null,
                smartJsonEntry(2L) to codec.jsonOf(smart),
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        val content = reader.readContent(zipUri)

        assertEquals(
            listOf(
                BackupItem(
                    key = dumbKey(2L),
                    name = "Dumb scenario 2",
                    summary = BackupItemSummary.Dumb(actionCount = 1, repeatCount = 3, isRepeatInfinite = false),
                    status = BackupItemStatus.IMPORTABLE,
                    screenSizeMismatch = false,
                    imageCount = 0,
                ),
                BackupItem(
                    key = smartKey(2L),
                    name = "Smart scenario 2",
                    summary = BackupItemSummary.Smart(eventCount = 1, groupCount = 1),
                    status = BackupItemStatus.IMPORTABLE,
                    screenSizeMismatch = false,
                    imageCount = 1,
                ),
            ),
            content.items,
        )
        assertEquals(setOf(dumbKey(2L), smartKey(2L)), content.decodedScenarios.keys)
        assertEquals(
            mapOf(conditionEntry(2L, 1L) to "Condition_1.png"),
            (content.decodedScenarios.getValue(smartKey(2L)) as DecodedScenario.Smart).imageEntries,
        )
        assertEquals(dumb, (content.decodedScenarios.getValue(dumbKey(2L)) as DecodedScenario.Dumb).backup.dumbScenario)
    }

    @Test
    fun read_nothingIsWritten() = runTest {
        val appDataDir = tempFolder.newFolder("appData")
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(smartScenario(id = 2L)),
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        reader.readContent(zipUri)

        assertTrue(appDataDir.listFiles()!!.isEmpty())
        assertEquals(setOf("backup.zip", "appData"), tempFolder.root.list()!!.toSet())
    }

    @Test
    fun read_imagesBeforeJson() = runTest {
        zipFile.writeZip(
            mapOf(
                conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT,
                smartJsonEntry(2L) to codec.jsonOf(smartScenario(id = 2L)),
            )
        )

        assertEquals(BackupItemStatus.IMPORTABLE, reader.readContent(zipUri).items.single().status)
    }

    @Test
    fun read_legacyRawCondition() = runTest {
        val scenario = smartScenario(
            id = 2L,
            events = listOf(event(conditions = listOf(imageCondition(id = 7L, path = "Condition_7")))),
        )
        zipFile.writeZip(
            mapOf(smartJsonEntry(2L) to codec.jsonOf(scenario), "2/Condition_7" to TEST_CONDITION_CONTENT)
        )

        assertEquals(BackupItemStatus.IMPORTABLE, reader.readContent(zipUri).items.single().status)
    }

    @Test
    fun read_newerVersion() = runTest {
        val newerDumbJson = """{ "version": 999, "dumbScenario": { "scenario": { "name": "Newer dumb" } } }"""
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to codec.newerVersionBytes("Newer smart"),
                dumbJsonEntry(3L) to newerDumbJson.toByteArray(),
            )
        )

        val items = reader.readContent(zipUri).items

        assertEquals(
            listOf(
                BackupItem(smartKey(2L), "Newer smart", null, BackupItemStatus.NEWER_VERSION, false, 0),
                BackupItem(dumbKey(3L), "Newer dumb", null, BackupItemStatus.NEWER_VERSION, false, 0),
            ),
            items,
        )
    }

    @Test
    fun read_undecodableJson_isDamaged() = runTest {
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to "not a json".toByteArray(),
                dumbJsonEntry(3L) to "not a json".toByteArray(),
            )
        )

        assertEquals(
            listOf(
                BackupItem(smartKey(2L), null, null, BackupItemStatus.DAMAGED, false, 0),
                BackupItem(dumbKey(3L), null, null, BackupItemStatus.DAMAGED, false, 0),
            ),
            reader.readContent(zipUri).items,
        )
    }

    @Test
    fun read_missingImage_isDamaged() = runTest {
        zipFile.writeZip(mapOf(smartJsonEntry(2L) to codec.jsonOf(smartScenario(id = 2L))))

        val content = reader.readContent(zipUri)

        assertEquals(
            BackupItem(smartKey(2L), "Smart scenario 2", null, BackupItemStatus.DAMAGED, false, 0),
            content.items.single(),
        )
        assertTrue(content.decodedScenarios.isEmpty())
    }

    @Test
    fun read_imageInAnotherScenarioFolder_isDamaged() = runTest {
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(smartScenario(id = 2L)),
                conditionEntry(3L, 1L) to TEST_CONDITION_CONTENT,
            )
        )

        assertEquals(BackupItemStatus.DAMAGED, reader.readContent(zipUri).items.single().status)
    }

    @Test
    fun read_conditionPathNotAFileName_isDamaged() = runTest {
        val scenario = smartScenario(
            id = 2L,
            events = listOf(event(conditions = listOf(imageCondition(id = 1L, path = "../Condition_1.png")))),
        )
        zipFile.writeZip(
            mapOf(smartJsonEntry(2L) to codec.jsonOf(scenario), "2/../Condition_1.png" to TEST_CONDITION_CONTENT)
        )

        assertEquals(BackupItemStatus.DAMAGED, reader.readContent(zipUri).items.single().status)
    }

    @Test
    fun read_invalidScenarios_areDamaged() = runTest {
        val noActions = smartScenario(id = 2L, events = listOf(event(conditions = listOf(timerCondition()), actions = emptyList())))
        val noConditions = smartScenario(id = 3L, events = listOf(event(conditions = emptyList())))
        val dumbNoActions = dumbScenario(id = 4L, actions = emptyList())
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(noActions),
                smartJsonEntry(3L) to codec.jsonOf(noConditions),
                dumbJsonEntry(4L) to dumbNoActions.toJson(),
            )
        )

        val items = reader.readContent(zipUri).items

        assertEquals(List(3) { BackupItemStatus.DAMAGED }, items.map { it.status })
        assertEquals(listOf("Smart scenario 2", "Smart scenario 3", "Dumb scenario 4"), items.map { it.name })
    }

    @Test
    fun read_smartScenarioWithoutImages() = runTest {
        val scenario = smartScenario(id = 2L, events = listOf(event(conditions = listOf(timerCondition()))))
        zipFile.writeZip(mapOf(smartJsonEntry(2L) to codec.jsonOf(scenario)))

        val item = reader.readContent(zipUri).items.single()

        assertEquals(BackupItemStatus.IMPORTABLE, item.status)
        assertEquals(0, item.imageCount)
    }

    @Test
    fun read_screenSizeMismatch_perScenario() = runTest {
        val timerEvent = listOf(event(conditions = listOf(timerCondition())))
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(smartScenario(id = 2L, events = timerEvent), TEST_SCREEN_SIZE),
                smartJsonEntry(3L) to codec.jsonOf(smartScenario(id = 3L, events = timerEvent), Point(1440, 3200)),
                smartJsonEntry(4L) to codec.jsonOf(smartScenario(id = 4L, events = timerEvent), Point(2400, 1080)),
                smartJsonEntry(5L) to codec.jsonOf(smartScenario(id = 5L, events = timerEvent), Point(0, 0)),
                dumbJsonEntry(2L) to dumbScenario(id = 2L).toJson(TEST_SCREEN_SIZE),
                dumbJsonEntry(3L) to dumbScenario(id = 3L).toJson(Point(1440, 3200)),
            )
        )

        val mismatches = reader.readContent(zipUri).items.associate { it.key to it.screenSizeMismatch }

        assertEquals(
            mapOf(
                smartKey(2L) to false,
                smartKey(3L) to true,
                smartKey(4L) to false,
                smartKey(5L) to false,
                dumbKey(2L) to false,
                dumbKey(3L) to true,
            ),
            mismatches,
        )
    }

    @Test
    fun read_sameIdForSmartAndDumb() = runTest {
        zipFile.writeZip(
            mapOf(
                smartJsonEntry(2L) to codec.jsonOf(smartScenario(id = 2L, events = listOf(event(conditions = listOf(timerCondition()))))),
                dumbJsonEntry(2L) to dumbScenario(id = 2L).toJson(),
            )
        )

        assertEquals(listOf(smartKey(2L), dumbKey(2L)), reader.readContent(zipUri).items.map { it.key })
    }

    @Test
    fun read_legacyDumbScenario() = runTest {
        val legacyJson = """
            {
                "version": 1, "screenWidth": 1080, "screenHeight": 2400,
                "dumbScenario": {
                    "scenario": { "id": 4, "name": "Legacy" },
                    "dumbActions": [
                        { "id": 1, "dumb_scenario_id": 4, "name": "Click", "type": "CLICK", "x": 1, "y": 2 },
                        { "id": 2, "dumb_scenario_id": 4, "name": "Swipe", "type": "SWIPE", "fromX": 1, "fromY": 2, "toX": 3, "toY": 4 }
                    ]
                }
            }
        """.trimIndent()
        zipFile.writeZip(mapOf(dumbJsonEntry(4L) to legacyJson.toByteArray()))

        val item = reader.readContent(zipUri).items.single()

        assertEquals(BackupItemStatus.IMPORTABLE, item.status)
        assertEquals("Legacy", item.name)
        assertEquals(2, (item.summary as BackupItemSummary.Dumb).actionCount)
    }

    @Test
    fun read_createdAt_isFirstScenarioEntryTime() = runTest {
        val entryTime = 1_700_000_000_000L
        zipFile.writeZip(mapOf(dumbJsonEntry(2L) to dumbScenario(id = 2L).toJson()), entryTimeMs = entryTime)

        val file = reader.readContent(zipUri).file

        assertEquals(entryTime, file.createdAtMs)
        assertEquals("klickr_backup.zip", file.name)
        assertEquals(zipUri, file.uri)
    }

    @Test
    fun read_noScenarioJson_butBackupImages() = runTest {
        zipFile.writeZip(mapOf(conditionEntry(2L, 1L) to TEST_CONDITION_CONTENT))

        assertTrue(reader.readContent(zipUri).items.isEmpty())
    }

    @Test
    fun read_zipWithoutBackupEntries() = runTest {
        zipFile.writeZip(mapOf("photos/" to null, "photos/cat.png" to TEST_CONDITION_CONTENT))

        assertEquals(BackupReadResult.Error(BackupError.NOT_A_BACKUP), reader.read(zipUri, TEST_SCREEN_SIZE))
    }

    @Test
    fun read_notAZip() = runTest {
        zipFile.writeText("This is not a zip file")

        assertEquals(BackupReadResult.Error(BackupError.NOT_A_BACKUP), reader.read(zipUri, TEST_SCREEN_SIZE))
    }

    @Test
    fun read_cantOpenFile() = runTest {
        every { contentResolver.openInputStream(zipUri) } throws FileNotFoundException()

        assertEquals(BackupReadResult.Error(BackupError.UNREADABLE), reader.read(zipUri, TEST_SCREEN_SIZE))
    }

    @Test
    fun read_permissionDenied() = runTest {
        every { contentResolver.openInputStream(zipUri) } throws SecurityException()

        assertEquals(BackupReadResult.Error(BackupError.PERMISSION_LOST), reader.read(zipUri, TEST_SCREEN_SIZE))
    }

    @Test
    fun read_duplicatedJson_firstOneIsKept() = runTest {
        zipFile.writeZip(
            mapOf(
                dumbJsonEntry(2L) to dumbScenario(id = 2L).toJson(),
                "dumb-2/3.json" to "not a json".toByteArray(),
            )
        )

        val item = reader.readContent(zipUri).items.single()

        assertEquals(BackupItemStatus.IMPORTABLE, item.status)
        assertFalse(item.screenSizeMismatch)
    }
}
