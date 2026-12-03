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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import android.content.Context
import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.database.serialization.DeserializerFactory
import com.buzbuz.smartautoclicker.core.database.utils.allEvents
import com.buzbuz.smartautoclicker.core.database.utils.encodeToJsonObject

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.long

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tests the conversion of the legacy event `keepDetecting` into the execution flow, for the backups made before it. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CompatKeepDetectingDeserializerTests {

    private companion object {
        private const val VERSION_INTENT_TARGETS = 28
        private const val VERSION_CONDITION_EXPRESSIONS = 27
        private const val VERSION_EVENT_GROUPS = 26

        private val EVENT_GROUPS_VERSIONS =
            listOf(VERSION_INTENT_TARGETS, VERSION_CONDITION_EXPRESSIONS, VERSION_EVENT_GROUPS)

        private const val EVENT_KEEP_DETECTING_ID = 1L
        private const val EVENT_NOT_KEEP_DETECTING_ID = 2L
        private const val EVENT_WITHOUT_KEEP_DETECTING_ID = 3L
    }

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun v28_deserializer() {
        assertEquals(
            CompatV28Deserializer::class,
            DeserializerFactory.create(context, VERSION_INTENT_TARGETS)?.let { it::class },
        )
    }

    @Test
    fun keepDetectingTrue_continue() = EVENT_GROUPS_VERSIONS.forEach { version ->
        assertEquals("Version $version", EventExecutionFlowType.CONTINUE, deserialize(version)[EVENT_KEEP_DETECTING_ID])
    }

    @Test
    fun keepDetectingFalse_breakFrame() = EVENT_GROUPS_VERSIONS.forEach { version ->
        assertEquals(
            "Version $version",
            EventExecutionFlowType.BREAK_FRAME,
            deserialize(version)[EVENT_NOT_KEEP_DETECTING_ID],
        )
    }

    @Test
    fun keepDetectingMissing_breakFrame() = EVENT_GROUPS_VERSIONS.forEach { version ->
        assertEquals(
            "Version $version",
            EventExecutionFlowType.BREAK_FRAME,
            deserialize(version)[EVENT_WITHOUT_KEEP_DETECTING_ID],
        )
    }

    @Test
    fun otherValuesKept() {
        val event = checkNotNull(DeserializerFactory.create(context, VERSION_INTENT_TARGETS))
            .deserializeCompleteScenario(createLegacyJsonScenario())
            .allEvents()
            .first { it.event.id == EVENT_KEEP_DETECTING_ID }

        val expectedEvent = createEvent(EVENT_KEEP_DETECTING_ID)
        assertEquals(
            expectedEvent.copy(event = expectedEvent.event.copy(executionFlow = EventExecutionFlowType.CONTINUE)),
            event,
        )
    }

    /** @return the execution flow of each event, by event id. */
    private fun deserialize(version: Int): Map<Long, EventExecutionFlowType> =
        checkNotNull(DeserializerFactory.create(context, version))
            .deserializeCompleteScenario(createLegacyJsonScenario())
            .allEvents()
            .associate { completeEvent -> completeEvent.event.id to completeEvent.event.executionFlow }

    /** The current scenario structure, with `keepDetecting` instead of the execution flow in each event. */
    private fun createLegacyJsonScenario(): JsonObject {
        val legacyKeepDetecting = mapOf(
            EVENT_KEEP_DETECTING_ID to JsonPrimitive(true),
            EVENT_NOT_KEEP_DETECTING_ID to JsonPrimitive(false),
        )

        val jsonScenario = CompleteScenario(
            scenario = ScenarioEntity(1, "Scenario", 600, 0.0, false),
            eventGroups = listOf(
                CompleteEventGroupEntity(
                    group = EventGroupEntity(id = 1, scenarioId = 1, name = "Group", enabledOnStart = true, priority = 0),
                    events = listOf(
                        createEvent(EVENT_KEEP_DETECTING_ID),
                        createEvent(EVENT_NOT_KEEP_DETECTING_ID),
                        createEvent(EVENT_WITHOUT_KEEP_DETECTING_ID),
                    ),
                ),
            ),
            counters = emptyList(),
        ).encodeToJsonObject()

        return jsonScenario.mapEvents { jsonEvent ->
            val eventId = jsonEvent.getValue("id").let { (it as JsonPrimitive).long }
            JsonObject(
                buildMap {
                    putAll(jsonEvent - "executionFlow")
                    legacyKeepDetecting[eventId]?.let { put("keepDetecting", it) }
                }
            )
        }
    }

    private fun createEvent(id: Long): CompleteEventEntity =
        CompleteEventEntity(
            event = EventEntity(id, 1, "Event $id", priority = id.toInt(), enabledOnStart = true, detectionCooldownMs = 0),
            conditions = listOf(
                ConditionEntity(id, id, "Timer", ConditionType.ON_TIMER_REACHED, 0, timerValueMs = 10L,
                    restartWhenReached = false),
            ),
            actions = emptyList(),
        )

    private fun JsonObject.mapEvents(transform: (JsonObject) -> JsonObject): JsonObject =
        replace("eventGroups") { jsonGroups ->
            JsonArray(jsonGroups.jsonArray.map { jsonGroup ->
                jsonGroup.jsonObject.replace("events") { jsonEvents ->
                    JsonArray(jsonEvents.jsonArray.map { jsonCompleteEvent ->
                        jsonCompleteEvent.jsonObject.replace("event") { jsonEvent -> transform(jsonEvent.jsonObject) }
                    })
                }
            })
        }

    private fun JsonObject.replace(key: String, transform: (JsonElement) -> JsonElement): JsonObject =
        JsonObject(toMutableMap().apply { put(key, transform(getValue(key))) })
}
