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
package com.buzbuz.smartautoclicker.core.database.backup

import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.database.dao.ScenarioDao
import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackupDecodeResult
import com.buzbuz.smartautoclicker.core.domain.model.backup.backupOrNull
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.ByteArrayOutputStream

/** Test the [RoomSmartScenarioBackupCodec] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class RoomSmartScenarioBackupCodecTests {

    private companion object {
        private const val SCENARIO_ID = 3L
        private const val SCREEN_WIDTH = 1080
        private const val SCREEN_HEIGHT = 2400

        private val SCENARIO = completeScenario(
            imageCondition(id = 1L, path = "Condition_1.png"),
            timerCondition(id = 2L),
            imageCondition(id = 3L, path = "Condition_3.png"),
        )
        private val BACKUP_JSON = ScenarioBackupJson(
            version = DATABASE_VERSION,
            screenWidth = SCREEN_WIDTH,
            screenHeight = SCREEN_HEIGHT,
            scenario = SCENARIO,
        )
    }

    private val scenarioDao: ScenarioDao = mockk()
    private val database: ClickDatabase = mockk()

    private lateinit var codec: RoomSmartScenarioBackupCodec

    @Before
    fun setUp() {
        every { database.scenarioDao() } returns scenarioDao
        coEvery { scenarioDao.getCompleteScenario(any()) } returns null
        coEvery { scenarioDao.getCompleteScenario(SCENARIO_ID) } returns SCENARIO

        codec = RoomSmartScenarioBackupCodec(ApplicationProvider.getApplicationContext(), database)
    }

    @Test
    fun version() {
        assertEquals(DATABASE_VERSION, codec.version)
    }

    @Test
    fun getBackupScenario() = runTest {
        val scenario = codec.getBackupScenario(SCENARIO_ID)

        assertNotNull(scenario)
        assertEquals(SCENARIO_ID, scenario!!.scenarioId)
        assertEquals(SCENARIO, (scenario as EntitySmartBackupScenario).entity)
    }

    @Test
    fun getBackupScenario_unknownScenario() = runTest {
        assertNull(codec.getBackupScenario(SCENARIO_ID + 1))
    }

    @Test
    fun imageConditionPaths_onlyImageConditionsWithPath() {
        val scenario = EntitySmartBackupScenario(
            completeScenario(
                imageCondition(id = 1L, path = "Condition_1.png"),
                imageCondition(id = 2L, path = null),
                timerCondition(id = 3L),
            )
        )

        assertEquals(setOf("Condition_1.png"), scenario.imageConditionPaths)
    }

    @Test
    fun encode_isTheStoredScenarioJson() {
        val outputStream = ByteArrayOutputStream()

        codec.encode(backupOf(SCENARIO), outputStream)

        assertEquals(BACKUP_JSON.toJsonObject(), Json.parseToJsonElement(outputStream.toString()).jsonObject)
    }

    @Test(expected = IllegalArgumentException::class)
    fun encode_scenarioFromAnotherSource() {
        val foreignScenario = object : SmartBackupScenario {
            override val scenarioId: Long = SCENARIO_ID
            override val imageConditionPaths: Set<String> = emptySet()
            override val content: ScenarioContent get() = throw UnsupportedOperationException()
        }

        codec.encode(SmartScenarioBackup(DATABASE_VERSION, SCREEN_WIDTH, SCREEN_HEIGHT, foreignScenario), ByteArrayOutputStream())
    }

    @Test
    fun encode_thenDecode() {
        val outputStream = ByteArrayOutputStream()
        codec.encode(backupOf(SCENARIO), outputStream)

        assertDecodedBackup(codec.decode(outputStream.toByteArray().inputStream()).backupOrNull())
    }

    @Test
    fun decode_unknownKeys_areIgnored() {
        val json = JsonObject(BACKUP_JSON.toJsonObject() + ("unknownKey" to Json.encodeToJsonElement("value")))

        assertDecodedBackup(codec.decode(json.toString().byteInputStream()).backupOrNull())
    }

    @Test
    fun decode_missingScenario() {
        val json = JsonObject(BACKUP_JSON.toJsonObject().filterKeys { it != "scenario" })

        assertEquals(
            SmartScenarioBackupDecodeResult.Unreadable(scenarioName = null),
            codec.decode(json.toString().byteInputStream()),
        )
    }

    @Test
    fun decode_missingVersion() {
        val json = JsonObject(BACKUP_JSON.toJsonObject().filterKeys { it != "version" })

        assertEquals(
            SmartScenarioBackupDecodeResult.Unreadable(scenarioName = SCENARIO.scenario.name),
            codec.decode(json.toString().byteInputStream()),
        )
    }

    @Test
    fun decode_newerVersion() {
        val json = BACKUP_JSON.copy(version = DATABASE_VERSION + 1).toJsonObject()

        assertEquals(
            SmartScenarioBackupDecodeResult.NewerVersion(DATABASE_VERSION + 1, SCENARIO.scenario.name),
            codec.decode(json.toString().byteInputStream()),
        )
    }

    @Test
    fun decode_newerVersion_unknownContent() {
        val json = """{ "version": ${DATABASE_VERSION + 1}, "scenario": { "newField": [1, 2] } }"""

        assertEquals(
            SmartScenarioBackupDecodeResult.NewerVersion(DATABASE_VERSION + 1, scenarioName = null),
            codec.decode(json.byteInputStream()),
        )
    }

    @Test
    fun decode_notAJson() {
        assertEquals(
            SmartScenarioBackupDecodeResult.Unreadable(scenarioName = null),
            codec.decode("not a json".byteInputStream()),
        )
    }

    @Test
    fun decode_notAJsonObject() {
        assertEquals(
            SmartScenarioBackupDecodeResult.Unreadable(scenarioName = null),
            codec.decode("[1, 2]".byteInputStream()),
        )
    }

    @Test
    fun decode_invalidScenarioContent() {
        val scenario = BACKUP_JSON.toJsonObject().getValue("scenario").jsonObject
        val json = JsonObject(
            BACKUP_JSON.toJsonObject() + ("scenario" to JsonObject(scenario.filterKeys { it != "eventGroups" }))
        )

        assertEquals(
            SmartScenarioBackupDecodeResult.Unreadable(scenarioName = SCENARIO.scenario.name),
            codec.decode(json.toString().byteInputStream()),
        )
    }

    @Test
    fun decode_missingScreenSize_defaultsToZero() {
        val json = JsonObject(BACKUP_JSON.toJsonObject().filterKeys { it != "screenWidth" && it != "screenHeight" })

        val result = codec.decode(json.toString().byteInputStream()).backupOrNull()

        assertNotNull(result)
        assertEquals(0, result!!.screenWidth)
        assertEquals(0, result.screenHeight)
        assertEquals(SCENARIO, (result.scenario as EntitySmartBackupScenario).entity)
    }

    private fun assertDecodedBackup(backup: SmartScenarioBackup?) {
        assertNotNull(backup)
        assertEquals(DATABASE_VERSION, backup!!.version)
        assertEquals(SCREEN_WIDTH, backup.screenWidth)
        assertEquals(SCREEN_HEIGHT, backup.screenHeight)
        assertEquals(SCENARIO, (backup.scenario as EntitySmartBackupScenario).entity)
        assertEquals(setOf("Condition_1.png", "Condition_3.png"), backup.scenario.imageConditionPaths)
    }

    private fun backupOf(scenario: CompleteScenario): SmartScenarioBackup =
        SmartScenarioBackup(DATABASE_VERSION, SCREEN_WIDTH, SCREEN_HEIGHT, EntitySmartBackupScenario(scenario))

    private fun ScenarioBackupJson.toJsonObject(): JsonObject =
        Json.encodeToJsonElement(this).jsonObject
}

private fun completeScenario(vararg conditions: ConditionEntity): CompleteScenario =
    CompleteScenario(
        scenario = ScenarioEntity(id = 3L, name = "Smart scenario", detectionQuality = 600),
        eventGroups = listOf(
            CompleteEventGroupEntity(
                group = EventGroupEntity(id = 4L, scenarioId = 3L, name = "Group", enabledOnStart = true, priority = 0),
                events = listOf(
                    CompleteEventEntity(
                        event = EventEntity(id = 5L, groupId = 4L, name = "Event", priority = 0),
                        actions = listOf(pauseAction(eventId = 5L)),
                        conditions = conditions.map { it.copy(eventId = 5L) },
                    )
                ),
            )
        ),
        counters = emptyList(),
    )

private fun imageCondition(id: Long, path: String?): ConditionEntity =
    ConditionEntity(
        id = id,
        eventId = 0L,
        name = "Image condition $id",
        type = ConditionType.ON_IMAGE_DETECTED,
        priority = 0,
        shouldBeDetected = true,
        path = path,
        areaLeft = 1,
        areaTop = 2,
        areaRight = 3,
        areaBottom = 4,
        threshold = 5,
        detectionType = 1,
    )

private fun timerCondition(id: Long): ConditionEntity =
    ConditionEntity(
        id = id,
        eventId = 0L,
        name = "Timer condition $id",
        type = ConditionType.ON_TIMER_REACHED,
        priority = 1,
        timerValueMs = 1_000,
        restartWhenReached = false,
    )

private fun pauseAction(eventId: Long): CompleteActionEntity =
    CompleteActionEntity(
        action = ActionEntity(
            id = 6L,
            eventId = eventId,
            name = "Pause",
            type = ActionType.PAUSE,
            pauseDuration = 50,
        ),
        gestureFingers = emptyList(),
        intentExtras = emptyList(),
        eventsToggle = emptyList(),
    )
