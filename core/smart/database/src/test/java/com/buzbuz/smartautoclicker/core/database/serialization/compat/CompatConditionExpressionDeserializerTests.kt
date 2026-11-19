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

import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionTargetType
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.CoordinatesType
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionType
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerWithMotions
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.database.serialization.DeserializerFactory
import com.buzbuz.smartautoclicker.core.database.utils.allEvents
import com.buzbuz.smartautoclicker.core.database.utils.encodeToJsonObject
import com.buzbuz.smartautoclicker.core.database.utils.toJsonArray

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tests the conversion of the event condition operator into condition expressions and explicit condition targets,
 * for the backups serialized before the condition expressions.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CompatConditionExpressionDeserializerTests {

    private companion object {
        private const val VERSION_EVENT_GROUPS = 26
        private const val VERSION_BEFORE_EVENT_GROUPS = 25

        private const val OPERATOR_AND = 1
        private const val OPERATOR_OR = 2

        private const val SCENARIO_ID = 1L
        private const val GROUP_ID = 2L
        private const val CONDITION_ID_1 = 1000L
    }

    private val context: Context = ApplicationProvider.getApplicationContext()

    // ======================= Version 26

    @Test
    fun v26_andEvent_conditionsOperatorAndWithoutParentheses() {
        val scenario = deserializeV26(v26Event(eventId = 1L, operator = OPERATOR_AND))

        scenario.allEvents().single().conditions.forEach { condition ->
            assertConditionLink(OPERATOR_AND, condition)
        }
    }

    @Test
    fun v26_orEvent_conditionsOperatorOrWithoutParentheses() {
        val scenario = deserializeV26(v26Event(eventId = 1L, operator = OPERATOR_OR))

        scenario.allEvents().single().conditions.forEach { condition ->
            assertConditionLink(OPERATOR_OR, condition)
        }
    }

    @Test
    fun v26_eventWithoutOperator_conditionsOperatorAnd() {
        val scenario = deserializeV26(v26Event(eventId = 1L, operator = null))

        scenario.allEvents().single().conditions.forEach { condition ->
            assertConditionLink(OPERATOR_AND, condition)
        }
    }

    @Test
    fun v26_andEvent_clickAndGestureOnCondition_specificTargets() {
        val scenario = deserializeV26(
            v26Event(
                eventId = 1L,
                operator = OPERATOR_AND,
                actions = listOf(
                    actionWithPress(actionId = 10L, eventId = 1L, ActionType.CLICK, pressOnCondition(100L, 10L)),
                    actionWithPress(actionId = 11L, eventId = 1L, ActionType.GESTURE, pressOnCondition(110L, 11L)),
                ),
            )
        )

        scenario.allPressMotions().forEach { motion ->
            assertMotionTarget(ConditionTargetType.SPECIFIC, expectedConditionId = CONDITION_ID_1, motion)
        }
    }

    @Test
    fun v26_andEvent_clickOnConditionWithoutId_firstDetectedTarget() {
        val scenario = deserializeV26(
            v26Event(
                eventId = 1L,
                operator = OPERATOR_AND,
                actions = listOf(
                    actionWithPress(10L, 1L, ActionType.CLICK, pressOnCondition(100L, 10L, conditionId = null)),
                ),
            )
        )

        assertMotionTarget(ConditionTargetType.FIRST_DETECTED, null, scenario.allPressMotions().single())
    }

    @Test
    fun v26_orEvent_clickAndGestureOnCondition_firstDetectedTargets() {
        val scenario = deserializeV26(
            v26Event(
                eventId = 1L,
                operator = OPERATOR_OR,
                actions = listOf(
                    actionWithPress(10L, 1L, ActionType.CLICK, pressOnCondition(100L, 10L)),
                    actionWithPress(11L, 1L, ActionType.CLICK, pressOnCondition(110L, 11L, conditionId = null)),
                    actionWithPress(12L, 1L, ActionType.GESTURE, pressOnCondition(120L, 12L)),
                ),
            )
        )

        val motions = scenario.allPressMotions()
        assertEquals(3, motions.size)
        motions.forEach { motion -> assertMotionTarget(ConditionTargetType.FIRST_DETECTED, null, motion) }
    }

    @Test
    fun v26_andAndOrEvents_eachEventConvertedWithItsOperator() {
        val scenario = deserializeV26(
            v26Event(
                eventId = 1L,
                operator = OPERATOR_AND,
                actions = listOf(actionWithPress(10L, 1L, ActionType.CLICK, pressOnCondition(100L, 10L))),
            ),
            v26Event(
                eventId = 2L,
                operator = OPERATOR_OR,
                actions = listOf(actionWithPress(20L, 2L, ActionType.CLICK, pressOnCondition(200L, 20L))),
            ),
        )

        val (andEvent, orEvent) = scenario.allEvents().sortedBy { it.event.id }
        andEvent.conditions.forEach { assertConditionLink(OPERATOR_AND, it) }
        orEvent.conditions.forEach { assertConditionLink(OPERATOR_OR, it) }
        assertMotionTarget(ConditionTargetType.SPECIFIC, CONDITION_ID_1, andEvent.pressMotions().single())
        assertMotionTarget(ConditionTargetType.FIRST_DETECTED, null, orEvent.pressMotions().single())
    }

    @Test
    fun v26_clickOnCoordinates_noTarget() {
        val literalPress = GestureFingerMotionEntity(
            id = 100L, fingerId = 10L, index = 0, motionType = GestureFingerMotionType.PRESS,
            xCoordinateType = CoordinatesType.LITERAL, yCoordinateType = CoordinatesType.LITERAL,
            xLiteral = 12, yLiteral = 34,
        )
        val scenario = deserializeV26(
            v26Event(
                eventId = 1L,
                operator = OPERATOR_OR,
                actions = listOf(actionWithPress(10L, 1L, ActionType.CLICK, literalPress)),
            )
        )

        assertEquals(literalPress, scenario.allPressMotions().single())
    }

    // ======================= Before event groups

    @Test
    fun beforeEventGroups_andEvent_specificTargetAndOperatorAnd() {
        val scenario = deserializeLegacy(legacyJsonEvent(eventId = 1L, operator = OPERATOR_AND, clickConditionId = 1000L))

        val event = scenario.allEvents().single()
        event.conditions.forEach { assertConditionLink(OPERATOR_AND, it) }
        assertMotionTarget(ConditionTargetType.SPECIFIC, 1000L, event.pressMotions().single())
    }

    @Test
    fun beforeEventGroups_orEvent_firstDetectedTargetAndOperatorOr() {
        val scenario = deserializeLegacy(legacyJsonEvent(eventId = 1L, operator = OPERATOR_OR, clickConditionId = 1000L))

        val event = scenario.allEvents().single()
        event.conditions.forEach { assertConditionLink(OPERATOR_OR, it) }
        assertMotionTarget(ConditionTargetType.FIRST_DETECTED, null, event.pressMotions().single())
    }

    // ======================= Version 26 helpers

    private fun deserializeV26(vararg events: Pair<CompleteEventEntity, Int?>): CompleteScenario {
        val currentScenario = CompleteScenario(
            scenario = ScenarioEntity(SCENARIO_ID, "Scenario", 1200, 0.0, false),
            eventGroups = listOf(
                CompleteEventGroupEntity(
                    group = EventGroupEntity(GROUP_ID, SCENARIO_ID, "Group", enabledOnStart = true, priority = 0),
                    events = events.map { it.first },
                ),
            ),
            counters = emptyList(),
        )
        val operators = events.associate { (completeEvent, operator) -> completeEvent.event.id to operator }

        return checkNotNull(DeserializerFactory.create(context, VERSION_EVENT_GROUPS))
            .deserializeCompleteScenario(currentScenario.encodeToJsonObject().toV26Json(operators))
    }

    /** @return the event, and the operator to write in its v26 JSON (null to omit it). */
    private fun v26Event(
        eventId: Long,
        operator: Int?,
        actions: List<CompleteActionEntity> = emptyList(),
    ): Pair<CompleteEventEntity, Int?> =
        CompleteEventEntity(
            event = EventEntity(eventId, GROUP_ID, "Event $eventId", priority = eventId.toInt()),
            conditions = listOf(
                imageCondition(id = if (eventId == 1L) CONDITION_ID_1 else eventId * 1000, eventId = eventId),
                imageCondition(id = eventId * 1000 + 1, eventId = eventId),
            ),
            actions = actions,
        ) to operator

    private fun imageCondition(id: Long, eventId: Long) = ConditionEntity(
        id = id, eventId = eventId, name = "Condition $id", type = ConditionType.ON_IMAGE_DETECTED, priority = 0,
        shouldBeDetected = true, path = "$id.png", areaLeft = 0, areaTop = 0, areaRight = 10, areaBottom = 10,
        threshold = 4, detectionType = 1,
    )

    private fun actionWithPress(
        actionId: Long,
        eventId: Long,
        type: ActionType,
        press: GestureFingerMotionEntity,
    ) = CompleteActionEntity(
        action = ActionEntity(actionId, eventId, priority = 0, name = "Action $actionId", type = type),
        gestureFingers = listOf(
            GestureFingerWithMotions(
                finger = GestureFingerEntity(press.fingerId, actionId, index = 0, startTimeMs = 0L),
                motions = listOf(
                    press,
                    GestureFingerMotionEntity(
                        id = press.id + 1, fingerId = press.fingerId, index = 1,
                        motionType = GestureFingerMotionType.RELEASE,
                    ),
                ),
            ),
        ),
        intentExtras = emptyList(),
        eventsToggle = emptyList(),
    )

    private fun pressOnCondition(id: Long, fingerId: Long, conditionId: Long? = CONDITION_ID_1) =
        GestureFingerMotionEntity(
            id = id, fingerId = fingerId, index = 0, motionType = GestureFingerMotionType.PRESS,
            xCoordinateType = CoordinatesType.CONDITION, yCoordinateType = CoordinatesType.CONDITION,
            conditionId = conditionId,
        )

    /** Converts a current scenario JSON into the v26 format. */
    private fun JsonObject.toV26Json(operators: Map<Long, Int?>): JsonObject =
        copyWith("eventGroups") { jsonGroups ->
            jsonGroups.mapObjects { jsonGroup ->
                jsonGroup.copyWith("events") { jsonEvents ->
                    jsonEvents.mapObjects { jsonCompleteEvent ->
                        jsonCompleteEvent
                            .copyWith("event") { jsonEvent ->
                                val eventId = jsonEvent.jsonObject.getValue("id").toString().toLong()
                                JsonObject(
                                    buildMap {
                                        putAll(jsonEvent.jsonObject)
                                        operators[eventId]?.let { put("conditionOperator", JsonPrimitive(it)) }
                                    }
                                )
                            }
                            .copyWith("conditions") { jsonConditions ->
                                jsonConditions.mapObjects { jsonCondition ->
                                    jsonCondition.without("operator", "openingParentheses", "closingParentheses")
                                }
                            }
                            .copyWith("actions") { jsonActions ->
                                jsonActions.mapObjects { jsonAction ->
                                    jsonAction.copyWith("gestureFingers") { jsonFingers ->
                                        jsonFingers.mapObjects { jsonFinger ->
                                            jsonFinger.copyWith("motions") { jsonMotions ->
                                                jsonMotions.mapObjects { it.without("conditionTargetType") }
                                            }
                                        }
                                    }
                                }
                            }
                    }
                }
            }
        }

    private fun JsonObject.copyWith(key: String, transform: (JsonElement) -> JsonElement): JsonObject =
        JsonObject(toMutableMap().apply { get(key)?.let { put(key, transform(it)) } })

    private fun JsonObject.without(vararg keys: String): JsonObject =
        JsonObject(filterKeys { it !in keys })

    private fun JsonElement.mapObjects(transform: (JsonObject) -> JsonObject): JsonArray =
        jsonArray.map { transform(it.jsonObject) }.toJsonArray()

    // ======================= Before event groups helpers

    private fun deserializeLegacy(vararg jsonEvents: JsonObject): CompleteScenario =
        checkNotNull(DeserializerFactory.create(context, VERSION_BEFORE_EVENT_GROUPS)).deserializeCompleteScenario(
            JsonObject(
                mapOf(
                    "scenario" to JsonObject(
                        mapOf(
                            "id" to JsonPrimitive(SCENARIO_ID),
                            "name" to JsonPrimitive("scenario"),
                            "detectionQuality" to JsonPrimitive(1200),
                        )
                    ),
                    "events" to jsonEvents.toList().toJsonArray(),
                )
            )
        )

    private fun legacyJsonEvent(eventId: Long, operator: Int, clickConditionId: Long?): JsonObject {
        val actionId = eventId * 10
        val fingerId = actionId * 10

        return JsonObject(
            mapOf(
                "event" to JsonObject(
                    mapOf(
                        "id" to JsonPrimitive(eventId),
                        "scenarioId" to JsonPrimitive(SCENARIO_ID),
                        "name" to JsonPrimitive("event $eventId"),
                        "type" to JsonPrimitive("IMAGE_EVENT"),
                        "conditionOperator" to JsonPrimitive(operator),
                        "priority" to JsonPrimitive(0),
                        "enabledOnStart" to JsonPrimitive(true),
                    )
                ),
                "conditions" to listOf(
                    legacyJsonImageCondition(id = 1000L, eventId = eventId),
                    legacyJsonImageCondition(id = 1001L, eventId = eventId),
                ).toJsonArray(),
                "actions" to listOf(
                    JsonObject(
                        mapOf(
                            "action" to JsonObject(
                                mapOf(
                                    "id" to JsonPrimitive(actionId),
                                    "eventId" to JsonPrimitive(eventId),
                                    "name" to JsonPrimitive("click"),
                                    "priority" to JsonPrimitive(0),
                                    "type" to JsonPrimitive(ActionType.CLICK.name),
                                )
                            ),
                            "gestureFingers" to listOf(
                                JsonObject(
                                    mapOf(
                                        "finger" to JsonObject(
                                            mapOf(
                                                "id" to JsonPrimitive(fingerId),
                                                "actionId" to JsonPrimitive(actionId),
                                                "index" to JsonPrimitive(0),
                                            )
                                        ),
                                        "motions" to listOf(
                                            JsonObject(
                                                mapOf(
                                                    "id" to JsonPrimitive(fingerId * 10),
                                                    "fingerId" to JsonPrimitive(fingerId),
                                                    "index" to JsonPrimitive(0),
                                                    "motionType" to JsonPrimitive("PRESS"),
                                                    "xCoordinateType" to JsonPrimitive("CONDITION"),
                                                    "yCoordinateType" to JsonPrimitive("CONDITION"),
                                                    "conditionId" to JsonPrimitive(clickConditionId),
                                                )
                                            ),
                                            JsonObject(
                                                mapOf(
                                                    "id" to JsonPrimitive(fingerId * 10 + 1),
                                                    "fingerId" to JsonPrimitive(fingerId),
                                                    "index" to JsonPrimitive(1),
                                                    "motionType" to JsonPrimitive("RELEASE"),
                                                )
                                            ),
                                        ).toJsonArray(),
                                    )
                                ),
                            ).toJsonArray(),
                        )
                    ),
                ).toJsonArray(),
            )
        )
    }

    private fun legacyJsonImageCondition(id: Long, eventId: Long): JsonObject = JsonObject(
        mapOf(
            "id" to JsonPrimitive(id),
            "eventId" to JsonPrimitive(eventId),
            "name" to JsonPrimitive("condition $id"),
            "type" to JsonPrimitive(ConditionType.ON_IMAGE_DETECTED.name),
            "path" to JsonPrimitive("$id.png"),
            "areaLeft" to JsonPrimitive(0),
            "areaTop" to JsonPrimitive(0),
            "areaRight" to JsonPrimitive(10),
            "areaBottom" to JsonPrimitive(10),
        )
    )

    // ======================= Assertions

    private fun CompleteScenario.allPressMotions(): List<GestureFingerMotionEntity> =
        allEvents().flatMap { it.pressMotions() }

    private fun CompleteEventEntity.pressMotions(): List<GestureFingerMotionEntity> =
        actions
            .flatMap { it.gestureFingers }
            .flatMap { it.motions }
            .filter { it.motionType == GestureFingerMotionType.PRESS }

    private fun assertConditionLink(expectedOperator: Int, condition: ConditionEntity) {
        assertEquals(expectedOperator, condition.operator)
        assertEquals(0, condition.openingParentheses)
        assertEquals(0, condition.closingParentheses)
    }

    private fun assertMotionTarget(
        expectedType: ConditionTargetType,
        expectedConditionId: Long?,
        motion: GestureFingerMotionEntity,
    ) {
        assertEquals(expectedType, motion.conditionTargetType)
        if (expectedConditionId == null) assertNull(motion.conditionId)
        else assertEquals(expectedConditionId, motion.conditionId)
    }
}
