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
import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.IntentTargetType
import com.buzbuz.smartautoclicker.core.database.migrations.LEGACY_SYSTEM_BROADCASTS
import com.buzbuz.smartautoclicker.core.database.serialization.DeserializerFactory
import com.buzbuz.smartautoclicker.core.database.utils.allEvents

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Tests the conversion of the legacy intent actions and broadcast received conditions into intent targets and broadcast
 * sources, for the backups serialized before them.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CompatIntentsDeserializerTests {

    private companion object {
        private const val VERSION_CONDITION_EXPRESSIONS = 27
        private const val VERSION_EVENT_GROUPS = 26
        private const val VERSION_BEFORE_EVENT_GROUPS = 25
        private const val VERSION_BEFORE_ADVANCED_AUTOMATION = 12

        private val ALL_VERSIONS =
            listOf(VERSION_CONDITION_EXPRESSIONS, VERSION_EVENT_GROUPS, VERSION_BEFORE_EVENT_GROUPS)
        private val EVENT_GROUPS_VERSIONS = listOf(VERSION_CONDITION_EXPRESSIONS, VERSION_EVENT_GROUPS)

        private const val COMPONENT = "com.toto/com.toto.Activity"
        private const val SYSTEM_BROADCAST = "android.intent.action.SCREEN_ON"
        private const val RAW_BROADCAST = "com.toto.ACTION"
    }

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun simpleIntent_startActivityWithComponent_startApp() =
        assertIntentTarget(IntentTargetType.START_APP, LegacyIntent(isAdvanced = false, isBroadcast = false, COMPONENT))

    @Test
    fun withoutAdvancedIntent_startActivityWithComponent_startApp() =
        assertIntentTarget(IntentTargetType.START_APP, LegacyIntent(isAdvanced = null, isBroadcast = false, COMPONENT))

    @Test
    fun withoutAdvancedIntent_withoutBroadcastWithComponent_startApp() =
        assertIntentTarget(IntentTargetType.START_APP, LegacyIntent(isAdvanced = null, isBroadcast = null, COMPONENT))

    @Test
    fun withoutAdvancedIntent_withoutComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, LegacyIntent(isAdvanced = null, isBroadcast = null, component = null))

    @Test
    fun simpleIntent_withoutComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, LegacyIntent(isAdvanced = false, isBroadcast = false, component = null))

    @Test
    fun simpleIntent_broadcast_raw() =
        assertIntentTarget(IntentTargetType.RAW, LegacyIntent(isAdvanced = false, isBroadcast = true, COMPONENT))

    @Test
    fun advancedIntent_startActivityWithComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, LegacyIntent(isAdvanced = true, isBroadcast = false, COMPONENT))

    @Test
    fun advancedIntent_broadcastWithoutComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, LegacyIntent(isAdvanced = true, isBroadcast = true, component = null))

    @Test
    fun intent_otherValuesKept() = ALL_VERSIONS.forEach { version ->
        val completeAction = deserialize(version, intents = listOf(LegacyIntent(true, isBroadcast = true, COMPONENT)))
            .allEvents().single().actions.single()

        completeAction.action.apply {
            assertEquals("Version $version", true, isBroadcast)
            assertEquals("Version $version", "org.action", intentAction)
            assertEquals("Version $version", COMPONENT, componentName)
            assertEquals("Version $version", 42, flags)
            assertNull("Version $version", intentAppMessage)
        }
        assertEquals("Version $version", "value", completeAction.intentExtras.single().value)
    }

    @Test
    fun severalIntents_eachConvertedWithItsValues() = ALL_VERSIONS.forEach { version ->
        val actions = deserialize(
            version,
            intents = listOf(
                LegacyIntent(isAdvanced = true, isBroadcast = false, COMPONENT),
                LegacyIntent(isAdvanced = false, isBroadcast = false, COMPONENT),
            ),
        ).allEvents().single().actions.sortedBy { it.action.id }

        assertEquals(
            "Version $version",
            listOf(IntentTargetType.RAW, IntentTargetType.START_APP),
            actions.map { it.action.intentTarget },
        )
    }

    @Test
    fun otherActions_nullTarget() = ALL_VERSIONS.forEach { version ->
        val action = deserialize(version, broadcasts = listOf(SYSTEM_BROADCAST), withPause = true)
            .allEvents().single().actions.single().action

        assertEquals("Version $version", ActionType.PAUSE, action.type)
        assertNull("Version $version", action.intentTarget)
        assertNull("Version $version", action.intentAppMessage)
    }

    @Test
    fun curatedBroadcasts_system() = ALL_VERSIONS.forEach { version ->
        val conditions = deserialize(version, broadcasts = LEGACY_SYSTEM_BROADCASTS.toList())
            .allEvents().single().conditions

        assertEquals("Version $version", LEGACY_SYSTEM_BROADCASTS, conditions.map { it.broadcastAction }.toSet())
        conditions.forEach { condition ->
            assertEquals("Version $version", BroadcastSourceType.SYSTEM, condition.broadcastSource)
            assertNull("Version $version", condition.broadcastAppMessage)
            assertTrue("Version $version", condition.broadcastClearWhenVerified)
        }
    }

    @Test
    fun notCuratedBroadcast_raw() = ALL_VERSIONS.forEach { version ->
        val condition = deserialize(version, broadcasts = listOf(RAW_BROADCAST)).allEvents().single().conditions.single()

        assertEquals("Version $version", BroadcastSourceType.RAW, condition.broadcastSource)
        assertEquals("Version $version", RAW_BROADCAST, condition.broadcastAction)
        assertNull("Version $version", condition.broadcastAppMessage)
        assertTrue("Version $version", condition.broadcastClearWhenVerified)
    }

    @Test
    fun otherConditions_nullSource() = EVENT_GROUPS_VERSIONS.forEach { version ->
        val condition = deserialize(version, withTimer = true).allEvents().single().conditions.single()

        assertEquals("Version $version", ConditionType.ON_TIMER_REACHED, condition.type)
        assertNull("Version $version", condition.broadcastSource)
        assertTrue("Version $version", condition.broadcastClearWhenVerified)
    }

    @Test
    fun v27_conditionLinkKept() {
        val condition = deserialize(VERSION_CONDITION_EXPRESSIONS, broadcasts = listOf(SYSTEM_BROADCAST))
            .allEvents().single().conditions.single()

        assertEquals(2, condition.operator)
        assertEquals(1, condition.openingParentheses)
        assertEquals(1, condition.closingParentheses)
    }

    @Test
    fun beforeAdvancedAutomation_intentConverted() {
        val actions = deserialize(
            VERSION_BEFORE_ADVANCED_AUTOMATION,
            intents = listOf(
                LegacyIntent(isAdvanced = false, isBroadcast = false, COMPONENT),
                LegacyIntent(isAdvanced = true, isBroadcast = true, component = null),
            ),
            withImage = true,
        ).allEvents().single().actions.sortedBy { it.action.id }

        assertEquals(
            listOf(IntentTargetType.START_APP, IntentTargetType.RAW),
            actions.map { it.action.intentTarget },
        )
    }

    private class LegacyIntent(val isAdvanced: Boolean?, val isBroadcast: Boolean?, val component: String?)

    private fun assertIntentTarget(expectedTarget: IntentTargetType, intent: LegacyIntent) =
        ALL_VERSIONS.forEach { version ->
            val action = deserialize(version, intents = listOf(intent)).allEvents().single().actions.single().action
            assertEquals("Version $version", expectedTarget, action.intentTarget)
        }

    private fun deserialize(
        version: Int,
        intents: List<LegacyIntent> = emptyList(),
        broadcasts: List<String> = if (intents.isEmpty()) emptyList() else listOf(SYSTEM_BROADCAST),
        withPause: Boolean = intents.isEmpty(),
        withTimer: Boolean = false,
        withImage: Boolean = false,
    ): CompleteScenario {
        val jsonEvent = createJsonEvent(version, intents, broadcasts, withPause, withTimer, withImage)
        val jsonScenario = buildJsonObject {
            putJsonObject("scenario") {
                put("id", 1L)
                put("name", "scenario")
                put("detectionQuality", 1200)
                put("randomize", false)
                if (version >= VERSION_EVENT_GROUPS) put("keepScreenOn", false)
                else put("endConditionOperator", 1)
            }
            if (version >= VERSION_EVENT_GROUPS) {
                putJsonArray("eventGroups") {
                    addJsonObject {
                        putJsonObject("group") {
                            put("id", 1L)
                            put("scenarioId", 1L)
                            put("name", "group")
                            put("enabledOnStart", true)
                            put("priority", 0)
                        }
                        putJsonArray("events") { add(jsonEvent) }
                    }
                }
                put("counters", buildJsonArray {})
            } else {
                putJsonArray("events") { add(jsonEvent) }
                putJsonArray("endConditions") {}
            }
        }

        return checkNotNull(DeserializerFactory.create(context, version))
            .deserializeCompleteScenario(Json.parseToJsonElement(jsonScenario.toString()) as JsonObject)
    }

    private fun createJsonEvent(
        version: Int,
        intents: List<LegacyIntent>,
        broadcasts: List<String>,
        withPause: Boolean,
        withTimer: Boolean,
        withImage: Boolean,
    ): JsonObject = buildJsonObject {
        putJsonObject("event") {
            put("id", 1L)
            put(if (version >= VERSION_EVENT_GROUPS) "groupId" else "scenarioId", 1L)
            put("name", "event")
            put("priority", 0)
            put("enabledOnStart", true)
            if (version < VERSION_CONDITION_EXPRESSIONS) put("conditionOperator", 1)
            if (version < VERSION_EVENT_GROUPS) put("type", if (withImage) "IMAGE_EVENT" else "TRIGGER_EVENT")
        }
        putJsonArray("conditions") {
            broadcasts.forEachIndexed { index, broadcast ->
                addJsonObject {
                    putConditionBase(index + 1L, "ON_BROADCAST_RECEIVED")
                    put("broadcastAction", broadcast)
                    if (version == VERSION_CONDITION_EXPRESSIONS) {
                        put("operator", 2)
                        put("openingParentheses", 1)
                        put("closingParentheses", 1)
                    }
                }
            }
            if (withTimer) addJsonObject {
                putConditionBase(1L, "ON_TIMER_REACHED")
                put("timerValueMs", 10L)
                put("restartWhenReached", false)
            }
            if (withImage) addJsonObject {
                putConditionBase(100L, "ON_IMAGE_DETECTED")
                put("path", "/path")
                put("areaLeft", 1)
                put("areaTop", 2)
                put("areaRight", 10)
                put("areaBottom", 20)
                put("shouldBeDetected", true)
                put("detectionType", 1)
                put("threshold", 10)
            }
        }
        putJsonArray("actions") {
            intents.forEachIndexed { index, intent ->
                addJsonObject {
                    putJsonObject("action") {
                        putActionBase(index + 1L, ActionType.INTENT)
                        intent.isAdvanced?.let { put("isAdvanced", it) }
                        intent.isBroadcast?.let { put("isBroadcast", it) }
                        intent.component?.let { put("componentName", it) }
                        put("intentAction", "org.action")
                        put("flags", 42)
                    }
                    putJsonArray("gestureFingers") {}
                    putJsonArray("intentExtras") {
                        addJsonObject {
                            put("id", index + 1L)
                            put("actionId", index + 1L)
                            put("type", "STRING")
                            put("key", "key")
                            put("value", "value")
                        }
                    }
                    putJsonArray("eventsToggle") {}
                }
            }
            if (withPause) addJsonObject {
                putJsonObject("action") {
                    putActionBase(1L, ActionType.PAUSE)
                    put("pauseDuration", 50L)
                }
                putJsonArray("gestureFingers") {}
                putJsonArray("intentExtras") {}
                putJsonArray("eventsToggle") {}
            }
        }
    }

    private fun JsonObjectBuilder.putConditionBase(id: Long, type: String) {
        put("id", id)
        put("eventId", 1L)
        put("name", "condition")
        put("type", type)
        put("priority", 0)
    }

    private fun JsonObjectBuilder.putActionBase(id: Long, type: ActionType) {
        put("id", id)
        put("eventId", 1L)
        put("name", "action")
        put("priority", 0)
        put("type", type.name)
    }
}
