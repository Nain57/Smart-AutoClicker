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

import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleType
import com.buzbuz.smartautoclicker.core.database.serialization.DeserializerFactory
import com.buzbuz.smartautoclicker.core.database.utils.TEST_LEGACY_EVENT_GROUP_NAMES
import com.buzbuz.smartautoclicker.core.database.utils.TEST_SCREEN_GROUP_NAME
import com.buzbuz.smartautoclicker.core.database.utils.TEST_TRIGGER_GROUP_NAME
import com.buzbuz.smartautoclicker.core.database.utils.allEvents
import com.buzbuz.smartautoclicker.core.database.utils.toJsonArray

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Test the conversion of the screen and trigger events into event groups by the [CompatDeserializer]. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CompatEventGroupsDeserializerTests {

    private companion object {
        private const val VERSION_MINIMUM = 24
        private const val VERSION_MAXIMUM = 25
        private const val SCENARIO_ID = 42L

        private const val TYPE_SCREEN = "IMAGE_EVENT"
        private const val TYPE_TRIGGER = "TRIGGER_EVENT"
    }

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val deserializer = CompatDeserializer(TEST_LEGACY_EVENT_GROUP_NAMES)

    // ======================= JSON builder helpers =======================

    private fun createJsonCompleteScenario(completeEventsJson: List<JsonObject>): JsonObject = JsonObject(
        mapOf(
            "scenario" to JsonObject(
                mapOf(
                    "id" to JsonPrimitive(SCENARIO_ID),
                    "name" to JsonPrimitive("scenario"),
                    "detectionQuality" to JsonPrimitive(1000),
                )
            ),
            "events" to completeEventsJson.toJsonArray(),
        )
    )

    private fun createJsonCompleteEvent(
        id: Long,
        type: String,
        name: String = "event $id",
        priority: Int = 0,
        enabledOnStart: Boolean = true,
        keepDetecting: Boolean? = null,
        cooldownMs: Long? = null,
        actionsJson: List<JsonObject> = listOf(createJsonPauseAction(id = id * 100, eventId = id)),
    ): JsonObject = JsonObject(
        mapOf(
            "event" to JsonObject(
                buildMap {
                    put("id", JsonPrimitive(id))
                    put("scenarioId", JsonPrimitive(SCENARIO_ID))
                    put("name", JsonPrimitive(name))
                    put("type", JsonPrimitive(type))
                    put("conditionOperator", JsonPrimitive(1))
                    put("priority", JsonPrimitive(priority))
                    put("enabledOnStart", JsonPrimitive(enabledOnStart))
                    if (keepDetecting != null) put("keepDetecting", JsonPrimitive(keepDetecting))
                    if (cooldownMs != null) put("detectionCooldownMs", JsonPrimitive(cooldownMs))
                }
            ),
            "conditions" to listOf(createJsonBroadcastCondition(id = id * 100, eventId = id)).toJsonArray(),
            "actions" to actionsJson.toJsonArray(),
        )
    )

    private fun createJsonBroadcastCondition(id: Long, eventId: Long): JsonObject = JsonObject(
        mapOf(
            "id" to JsonPrimitive(id),
            "eventId" to JsonPrimitive(eventId),
            "name" to JsonPrimitive("condition"),
            "type" to JsonPrimitive("ON_BROADCAST_RECEIVED"),
            "priority" to JsonPrimitive(0),
            "broadcastAction" to JsonPrimitive("org.action"),
        )
    )

    private fun createJsonPauseAction(id: Long, eventId: Long): JsonObject = JsonObject(
        mapOf(
            "action" to JsonObject(
                mapOf(
                    "id" to JsonPrimitive(id),
                    "eventId" to JsonPrimitive(eventId),
                    "name" to JsonPrimitive("pause"),
                    "priority" to JsonPrimitive(0),
                    "type" to JsonPrimitive(ActionType.PAUSE.name),
                    "pauseDuration" to JsonPrimitive(50L),
                )
            ),
        )
    )

    private fun createJsonToggleEventAction(id: Long, eventId: Long, toggleEventId: Long): JsonObject = JsonObject(
        mapOf(
            "action" to JsonObject(
                mapOf(
                    "id" to JsonPrimitive(id),
                    "eventId" to JsonPrimitive(eventId),
                    "name" to JsonPrimitive("toggle"),
                    "priority" to JsonPrimitive(0),
                    "type" to JsonPrimitive(ActionType.TOGGLE_EVENT.name),
                    "toggleAll" to JsonPrimitive(false),
                )
            ),
            "eventsToggle" to listOf(
                JsonObject(
                    mapOf(
                        "id" to JsonPrimitive(id),
                        "actionId" to JsonPrimitive(id),
                        "type" to JsonPrimitive(EventToggleType.ENABLE.name),
                        "toggleEventId" to JsonPrimitive(toggleEventId),
                    )
                )
            ).toJsonArray(),
        )
    )

    private fun CompleteScenario.triggerGroup(): CompleteEventGroupEntity =
        eventGroups.first { it.group.name == TEST_TRIGGER_GROUP_NAME }

    private fun CompleteScenario.screenGroup(): CompleteEventGroupEntity =
        eventGroups.first { it.group.name == TEST_SCREEN_GROUP_NAME }

    // ======================= Factory =======================

    @Test
    fun deserialization_factory_availability() {
        for (i in VERSION_MINIMUM..VERSION_MAXIMUM) {
            val deserializer = DeserializerFactory.create(context, i)
            assertTrue(deserializer is CompatDeserializer)
        }
    }

    @Test
    fun deserialization_factory_groupNames() {
        val result = DeserializerFactory.create(context, VERSION_MAXIMUM)!!.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN),
                    createJsonCompleteEvent(id = 2L, type = TYPE_TRIGGER),
                )
            )
        )

        assertEquals(listOf("Triggers", "Screen"), result.eventGroups.map { it.group.name })
    }

    @Test
    @Config(qualifiers = "fr")
    fun deserialization_factory_frenchLocale_localizedGroupNames() {
        val result = DeserializerFactory.create(context, VERSION_MAXIMUM)!!.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN),
                    createJsonCompleteEvent(id = 2L, type = TYPE_TRIGGER),
                )
            )
        )

        assertEquals(listOf("Déclencheurs", "Écran"), result.eventGroups.map { it.group.name })
    }

    // ======================= Groups creation =======================

    @Test
    fun noEvents_noGroups() {
        val result = deserializer.deserializeCompleteScenario(createJsonCompleteScenario(emptyList()))

        assertTrue(result.eventGroups.isEmpty())
    }

    @Test
    fun screenAndTriggerEvents_twoGroupsCreated() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN),
                    createJsonCompleteEvent(id = 2L, type = TYPE_TRIGGER),
                )
            )
        )

        assertEquals(2, result.eventGroups.size)
        result.eventGroups[0].group.let { triggerGroup ->
            assertEquals(SCENARIO_ID, triggerGroup.scenarioId)
            assertEquals(TEST_TRIGGER_GROUP_NAME, triggerGroup.name)
            assertEquals(0, triggerGroup.priority)
            assertTrue(triggerGroup.enabledOnStart)
        }
        result.eventGroups[1].group.let { screenGroup ->
            assertEquals(SCENARIO_ID, screenGroup.scenarioId)
            assertEquals(TEST_SCREEN_GROUP_NAME, screenGroup.name)
            assertEquals(1, screenGroup.priority)
            assertTrue(screenGroup.enabledOnStart)
        }
        assertTrue(result.eventGroups[0].group.id != result.eventGroups[1].group.id)
    }

    @Test
    fun onlyScreenEvents_onlyScreenGroupCreatedWithFirstPriority() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(listOf(createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN)))
        )

        assertEquals(listOf(TEST_SCREEN_GROUP_NAME), result.eventGroups.map { it.group.name })
        assertEquals(0, result.eventGroups.single().group.priority)
    }

    @Test
    fun onlyTriggerEvents_onlyTriggerGroupCreatedWithFirstPriority() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(listOf(createJsonCompleteEvent(id = 1L, type = TYPE_TRIGGER)))
        )

        assertEquals(listOf(TEST_TRIGGER_GROUP_NAME), result.eventGroups.map { it.group.name })
        assertEquals(0, result.eventGroups.single().group.priority)
    }

    @Test
    fun events_movedToTheirTypeGroup() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN),
                    createJsonCompleteEvent(id = 2L, type = TYPE_TRIGGER),
                    createJsonCompleteEvent(id = 3L, type = TYPE_SCREEN),
                )
            )
        )

        val triggerGroup = result.triggerGroup()
        val screenGroup = result.screenGroup()
        assertEquals(listOf(2L), triggerGroup.events.map { it.event.id })
        assertEquals(listOf(1L, 3L), screenGroup.events.map { it.event.id })
        assertTrue(triggerGroup.events.all { it.event.groupId == triggerGroup.group.id })
        assertTrue(screenGroup.events.all { it.event.groupId == screenGroup.group.id })
    }

    @Test
    fun unknownEventType_eventNotDeserialized() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = "UNKNOWN"),
                    createJsonCompleteEvent(id = 2L, type = TYPE_SCREEN),
                )
            )
        )

        assertEquals(listOf(2L), result.allEvents().map { it.event.id })
    }

    // ======================= Events values =======================

    @Test
    fun screenEvent_valuesKept() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN, name = "screen", priority = 3,
                        enabledOnStart = false, keepDetecting = false, cooldownMs = 1500L),
                )
            )
        )

        result.screenGroup().events.single().event.let { event ->
            assertEquals("screen", event.name)
            assertEquals(3, event.priority)
            assertEquals(false, event.enabledOnStart)
            assertEquals(EventExecutionFlowType.BREAK_FRAME, event.executionFlow)
            assertEquals(1500L, event.detectionCooldownMs)
        }
    }

    @Test
    fun screenEvent_missingValues_defaults() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(listOf(createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN)))
        )

        result.screenGroup().events.single().event.let { event ->
            assertEquals(EventExecutionFlowType.BREAK_FRAME, event.executionFlow)
            assertEquals(0L, event.detectionCooldownMs)
        }
    }

    @Test
    fun screenEvent_keepDetecting_continue() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN, keepDetecting = true)),
            )
        )

        assertEquals(EventExecutionFlowType.CONTINUE, result.screenGroup().events.single().event.executionFlow)
    }

    @Test
    fun triggerEvent_keepDetectingWithoutCooldown() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_TRIGGER, keepDetecting = false, cooldownMs = 1500L),
                )
            )
        )

        result.triggerGroup().events.single().event.let { event ->
            assertEquals(EventExecutionFlowType.CONTINUE, event.executionFlow)
            assertEquals(0L, event.detectionCooldownMs)
        }
    }

    @Test
    fun triggerEvent_enabledOnStartKept() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_TRIGGER, name = "a", enabledOnStart = true),
                    createJsonCompleteEvent(id = 2L, type = TYPE_TRIGGER, name = "b", enabledOnStart = false),
                )
            )
        )

        assertEquals(listOf(true, false), result.triggerGroup().events.map { it.event.enabledOnStart })
    }

    @Test
    fun triggerEvents_priorityFollowsNameOrder() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_TRIGGER, name = "c", priority = -1),
                    createJsonCompleteEvent(id = 2L, type = TYPE_TRIGGER, name = "a", priority = -1),
                    createJsonCompleteEvent(id = 4L, type = TYPE_TRIGGER, name = "b", priority = -1),
                    createJsonCompleteEvent(id = 3L, type = TYPE_TRIGGER, name = "b", priority = -1),
                )
            )
        )

        val triggerEvents = result.triggerGroup().events.map { it.event }
        assertEquals(listOf(2L, 3L, 4L, 1L), triggerEvents.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), triggerEvents.map { it.priority })
    }

    // ======================= Cross groups references =======================

    @Test
    fun eventToggle_referencingEventFromOtherGroup_kept() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN),
                    createJsonCompleteEvent(
                        id = 2L,
                        type = TYPE_TRIGGER,
                        actionsJson = listOf(createJsonToggleEventAction(id = 20L, eventId = 2L, toggleEventId = 1L)),
                    ),
                )
            )
        )

        val toggles = result.triggerGroup().events.single().actions.single().eventsToggle
        assertEquals(listOf(1L to null), toggles.map { it.toggleEventId to it.toggleEventGroupId })
    }

    @Test
    fun eventToggle_referencingUnknownEvent_removed() {
        val result = deserializer.deserializeCompleteScenario(
            createJsonCompleteScenario(
                listOf(
                    createJsonCompleteEvent(
                        id = 2L,
                        type = TYPE_TRIGGER,
                        actionsJson = listOf(createJsonToggleEventAction(id = 20L, eventId = 2L, toggleEventId = 99L)),
                    ),
                )
            )
        )

        val action = result.triggerGroup().events.single().actions.single()
        assertTrue(action.eventsToggle.isEmpty())
        assertNull(action.action.toggleAllType)
    }

    @Test
    fun counters_keptAlongsideGroups() {
        val json = JsonObject(
            createJsonCompleteScenario(listOf(createJsonCompleteEvent(id = 1L, type = TYPE_SCREEN))) + mapOf(
                "counters" to listOf(
                    JsonObject(
                        mapOf(
                            "name" to JsonPrimitive("counter"),
                            "scenarioId" to JsonPrimitive(SCENARIO_ID),
                            "startingValue" to JsonPrimitive(3.0),
                        )
                    )
                ).toJsonArray()
            )
        )

        val result = deserializer.deserializeCompleteScenario(json)

        assertEquals(listOf("counter"), result.counters.map { it.name })
    }
}
