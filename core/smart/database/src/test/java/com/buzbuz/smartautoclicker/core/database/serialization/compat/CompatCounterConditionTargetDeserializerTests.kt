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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.ChangeCounterOperationType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationConditionPositionType
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationValueType
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.database.mapper.toDomain
import com.buzbuz.smartautoclicker.core.database.serialization.DeserializerFactory
import com.buzbuz.smartautoclicker.core.database.utils.allEvents
import com.buzbuz.smartautoclicker.core.database.utils.encodeToJsonObject
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tests the backups made before the change counter condition target type: a condition operand with a condition id is
 * read as a specific condition target.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CompatCounterConditionTargetDeserializerTests {

    private companion object {
        private val VERSIONS = listOf(26, 27, 28, DATABASE_VERSION)

        private const val EVENT_ID = 1L
        private const val CONDITION_ID = 7L
        private const val ACTION_ID = 3L
        private const val TARGET_TYPE_KEY = "counterOperationConditionTargetType"
    }

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun conditionOperandWithoutTargetType_entityTargetTypeNull() = VERSIONS.forEach { version ->
        val action = deserializeAction(version).action

        assertNull("Version $version", action.counterOperationConditionTargetType)
        assertEquals("Version $version", CONDITION_ID, action.counterOperationConditionId)
        assertEquals("Version $version", CounterOperationValueType.CONDITION, action.counterOperationValueType)
    }

    @Test
    fun conditionOperandWithoutTargetType_specificTarget() = VERSIONS.forEach { version ->
        assertEquals(
            "Version $version",
            CounterOperationValue.Condition(
                target = ConditionTarget.Specific(Identifier(id = CONDITION_ID, asTemporary = true)),
                positionType = CounterOperationValue.Condition.PositionType.CONDITION_LEFT,
            ),
            (deserializeAction(version).toDomain(cleanIds = true) as ChangeCounter).operationValue,
        )
    }

    private fun deserializeAction(version: Int): CompleteActionEntity =
        checkNotNull(DeserializerFactory.create(context, version))
            .deserializeCompleteScenario(createJsonScenarioWithoutTargetType())
            .allEvents()
            .single()
            .actions
            .single()

    private fun createJsonScenarioWithoutTargetType(): JsonObject =
        CompleteScenario(
            scenario = ScenarioEntity(1, "Scenario", 600, 0.0, false),
            eventGroups = listOf(
                CompleteEventGroupEntity(
                    group = EventGroupEntity(id = 1, scenarioId = 1, name = "Group", enabledOnStart = true, priority = 0),
                    events = listOf(createEvent()),
                ),
            ),
            counters = emptyList(),
        ).encodeToJsonObject().mapActions { jsonAction -> JsonObject(jsonAction - TARGET_TYPE_KEY) }

    private fun createEvent(): CompleteEventEntity =
        CompleteEventEntity(
            event = EventEntity(EVENT_ID, 1, "Event", priority = 0, enabledOnStart = true, detectionCooldownMs = 0),
            conditions = listOf(
                ConditionEntity(CONDITION_ID, EVENT_ID, "Condition", ConditionType.ON_IMAGE_DETECTED, 0, true,
                    "/toto/tutu", 1, 2, 3, 4, 5, 1),
            ),
            actions = listOf(
                CompleteActionEntity(
                    action = ActionEntity(
                        ACTION_ID, EVENT_ID, 0, "Change counter", ActionType.CHANGE_COUNTER,
                        counterName = "Counter",
                        counterOperation = ChangeCounterOperationType.SET,
                        counterOperationValueType = CounterOperationValueType.CONDITION,
                        counterOperationConditionId = CONDITION_ID,
                        counterOperationConditionPositionType = CounterOperationConditionPositionType.CONDITION_LEFT,
                    ),
                    gestureFingers = emptyList(),
                    intentExtras = emptyList(),
                    eventsToggle = emptyList(),
                ),
            ),
        )

    private fun JsonObject.mapActions(transform: (JsonObject) -> JsonObject): JsonObject =
        replace("eventGroups") { jsonGroups ->
            JsonArray(jsonGroups.jsonArray.map { jsonGroup ->
                jsonGroup.jsonObject.replace("events") { jsonEvents ->
                    JsonArray(jsonEvents.jsonArray.map { jsonCompleteEvent ->
                        jsonCompleteEvent.jsonObject.replace("actions") { jsonActions ->
                            JsonArray(jsonActions.jsonArray.map { jsonCompleteAction ->
                                jsonCompleteAction.jsonObject.replace("action") { jsonAction ->
                                    transform(jsonAction.jsonObject)
                                }
                            })
                        }
                    })
                }
            })
        }

    private fun JsonObject.replace(key: String, transform: (JsonElement) -> JsonElement): JsonObject =
        JsonObject(toMutableMap().apply { put(key, transform(getValue(key))) })
}
