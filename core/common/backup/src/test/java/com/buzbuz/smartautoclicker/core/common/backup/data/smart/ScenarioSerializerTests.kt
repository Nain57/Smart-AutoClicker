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

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.common.backup.utils.imageEvent
import com.buzbuz.smartautoclicker.core.common.backup.utils.smartScenario
import com.buzbuz.smartautoclicker.core.common.backup.utils.triggerEvent
import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION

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

/** Test the [ScenarioSerializer] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ScenarioSerializerTests {

    private companion object {
        private val SCENARIO = smartScenario(
            id = 3L,
            events = listOf(
                imageEvent(id = 1L, scenarioId = 3L),
                triggerEvent(id = 2L, scenarioId = 3L),
            ),
        )
        private val BACKUP = ScenarioBackup(
            version = DATABASE_VERSION,
            screenWidth = 1080,
            screenHeight = 2400,
            scenario = SCENARIO,
        )
    }

    private lateinit var serializer: ScenarioSerializer

    @Before
    fun setUp() {
        serializer = ScenarioSerializer()
    }

    @Test
    fun serialize_thenDeserialize() {
        val outputStream = ByteArrayOutputStream()
        serializer.serialize(BACKUP, outputStream)

        assertEquals(BACKUP, serializer.deserialize(outputStream.toByteArray().inputStream()))
    }

    @Test
    fun deserialize_unknownKeys_areIgnored() {
        val json = JsonObject(BACKUP.toJsonObject() + ("unknownKey" to Json.encodeToJsonElement("value")))

        assertEquals(BACKUP, serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserialize_missingScenario() {
        val json = JsonObject(BACKUP.toJsonObject().filterKeys { it != "scenario" })

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserialize_missingVersion() {
        val json = JsonObject(BACKUP.toJsonObject().filterKeys { it != "version" })

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserialize_unsupportedVersion() {
        val json = BACKUP.copy(version = DATABASE_VERSION + 1).toJsonObject()

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserialize_missingScreenSize_defaultsToZero() {
        val json = JsonObject(BACKUP.toJsonObject().filterKeys { it != "screenWidth" && it != "screenHeight" })

        val result = serializer.deserialize(json.toString().byteInputStream())

        assertNotNull(result)
        assertEquals(0, result!!.screenWidth)
        assertEquals(0, result.screenHeight)
        assertEquals(SCENARIO, result.scenario)
    }

    private fun ScenarioBackup.toJsonObject(): JsonObject =
        Json.encodeToJsonElement(this).jsonObject
}
