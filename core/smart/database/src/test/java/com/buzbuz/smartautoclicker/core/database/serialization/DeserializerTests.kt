/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.database.serialization

import android.content.Context
import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleType
import com.buzbuz.smartautoclicker.core.database.entity.IntentExtraEntity
import com.buzbuz.smartautoclicker.core.database.entity.IntentExtraType
import com.buzbuz.smartautoclicker.core.database.entity.IntentTargetType
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatDeserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV26Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV27Deserializer
import com.buzbuz.smartautoclicker.core.database.serialization.compat.CompatV28Deserializer
import com.buzbuz.smartautoclicker.core.database.utils.allEvents
import com.buzbuz.smartautoclicker.core.database.utils.encodeToJsonObject

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Test the [Deserializer] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DeserializerTests {

    private companion object {

        private val DEFAULT_COMPLETE_SCENARIO = CompleteScenario(
            scenario = ScenarioEntity(1, "Scenario", 600, 0.0, false),
            eventGroups = listOf(
                CompleteEventGroupEntity(
                    group = EventGroupEntity(id = 1, scenarioId = 1, name = "Group", enabledOnStart = false, priority = 3),
                    events = listOf(
                        CompleteEventEntity(
                            event = EventEntity(1, 1, "Event", 0, true, EventExecutionFlowType.BREAK_GROUP, detectionCooldownMs = 0),
                            conditions = listOf(
                                ConditionEntity(1, 1, "Condition", ConditionType.ON_IMAGE_DETECTED, 0, true, "/toto/tutu", 1, 2, 3, 4, 5, 1,
                                    openingParentheses = 1),
                                ConditionEntity(2, 1, "Trigger", ConditionType.ON_BROADCAST_RECEIVED, 0,
                                    broadcastSource = BroadcastSourceType.TASKER, broadcastAction = "org.action",
                                    broadcastAppMessage = "event", broadcastClearWhenVerified = false,
                                    operator = 2, closingParentheses = 1),
                            ),
                            actions = listOf(
                                CompleteActionEntity(
                                    action = ActionEntity(1, 1, 0, "Intent", ActionType.INTENT,
                                        intentTarget = IntentTargetType.MACRODROID, intentAppMessage = "macro",
                                        isBroadcast = false, intentAction = "org.action", flags = 0,
                                        componentName = "org.action/org.action.TOTO",
                                    ),
                                    gestureFingers = emptyList(),
                                    intentExtras = listOf(
                                        IntentExtraEntity(1, 1, IntentExtraType.BOOLEAN, "ExtraKey", "true")
                                    ),
                                    eventsToggle = listOf(
                                        EventToggleEntity(1, 1, EventToggleType.DISABLE, toggleEventId = 1, toggleEventGroupId = null),
                                        EventToggleEntity(2, 1, EventToggleType.ENABLE, toggleEventId = null, toggleEventGroupId = 1),
                                    ),
                                )
                            )
                        )
                    ),
                ),
            ),
            counters = emptyList()
        )
    }

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun deserialization_invalidVersion_lower() {
        assertNull(DeserializerFactory.create(context, 7))
    }

    @Test
    fun deserialization_invalidVersion_higher() {
        assertNull(DeserializerFactory.create(context, DATABASE_VERSION + 1))
    }

    @Test
    fun deserialization_beforeEventGroups_compatDeserializer() {
        val deserializer = DeserializerFactory.create(context, 25)

        assertTrue(deserializer is CompatDeserializer)
    }

    @Test
    fun deserialization_beforeConditionExpressions_compatV26Deserializer() {
        val deserializer = DeserializerFactory.create(context, 26)

        assertTrue(deserializer is CompatV26Deserializer)
    }

    @Test
    fun deserialization_beforeIntentTargets_compatV27Deserializer() {
        val deserializer = DeserializerFactory.create(context, 27)

        assertTrue(deserializer is CompatV27Deserializer)
        assertFalse(deserializer is CompatV26Deserializer)
    }

    @Test
    fun deserialization_beforeExecutionFlow_compatV28Deserializer() {
        val deserializer = DeserializerFactory.create(context, 28)

        assertTrue(deserializer is CompatV28Deserializer)
        assertFalse(deserializer is CompatV27Deserializer)
    }

    @Test
    fun deserialization_sameVersion_kotlinDeserializer() {
        val deserializer = DeserializerFactory.create(context, DATABASE_VERSION)

        assertTrue(deserializer is KotlinDeserializer)
    }

    @Test
    fun deserialization_sameVersion() {
        // Given
        val jsonScenario = DEFAULT_COMPLETE_SCENARIO.encodeToJsonObject()

        // When
        val deserializedScenario = DeserializerFactory.create(context, DATABASE_VERSION)
            ?.deserializeCompleteScenario(jsonScenario)

        // Then
        assertEquals(DEFAULT_COMPLETE_SCENARIO, deserializedScenario)
    }

    @Test
    fun deserialization_sameVersion_unknownTargetAndSource_raw() {
        // Given
        val jsonScenario = Json.parseToJsonElement(
            Json.encodeToString(DEFAULT_COMPLETE_SCENARIO)
                .replace("\"MACRODROID\"", "\"FUTURE_TARGET\"")
                .replace("\"TASKER\"", "\"FUTURE_SOURCE\"")
        ).jsonObject

        // When
        val event = DeserializerFactory.create(context, DATABASE_VERSION)
            ?.deserializeCompleteScenario(jsonScenario)
            ?.allEvents()?.single()

        // Then
        assertEquals(IntentTargetType.RAW, event?.actions?.single()?.action?.intentTarget)
        assertEquals(BroadcastSourceType.RAW, event?.conditions?.find { it.id == 2L }?.broadcastSource)
    }
}
