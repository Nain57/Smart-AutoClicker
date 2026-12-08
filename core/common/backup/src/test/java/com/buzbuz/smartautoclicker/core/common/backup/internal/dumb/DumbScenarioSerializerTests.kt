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
package com.buzbuz.smartautoclicker.core.common.backup.internal.dumb

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.DATABASE_ID_INSERTION
import com.buzbuz.smartautoclicker.core.common.backup.internal.base.ScenarioDecodeResult
import com.buzbuz.smartautoclicker.core.common.backup.utils.deserialize
import com.buzbuz.smartautoclicker.core.common.backup.utils.dumbScenario
import com.buzbuz.smartautoclicker.core.dumb.data.database.DUMB_DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbActionType
import com.buzbuz.smartautoclicker.core.dumb.data.database.DumbGestureFingerMotionType
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DUMB_SCENARIO_MAX_DURATION_MINUTES
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MIN_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.ByteArrayOutputStream

/** Test the [DumbScenarioSerializer] class. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbScenarioSerializerTests {

    private companion object {
        private const val COMPAT_VERSION = 1
        private const val SCENARIO_ID = 12L
    }

    private lateinit var serializer: DumbScenarioSerializer

    @Before
    fun setUp() {
        serializer = DumbScenarioSerializer()
    }

    @Test
    fun serialize_thenDeserialize_currentVersion() {
        val backup = DumbScenarioBackup(
            version = DUMB_DATABASE_VERSION,
            screenWidth = 1080,
            screenHeight = 2400,
            dumbScenario = dumbScenario(id = SCENARIO_ID),
        )

        val outputStream = ByteArrayOutputStream()
        serializer.serialize(backup, outputStream)

        assertEquals(backup, serializer.deserialize(outputStream.toByteArray().inputStream()))
    }

    @Test
    fun deserialize_missingVersion() {
        val json = JsonObject(compatBackup { }.filterKeys { it != "version" })

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserialize_invalidVersion() {
        assertNull(serializer.deserialize(compatBackup(version = 0) { }.toString().byteInputStream()))
    }

    @Test
    fun decode_newerVersion_isNotDecoded() {
        val json = compatBackup(version = DUMB_DATABASE_VERSION + 1) { }

        assertEquals(
            ScenarioDecodeResult.NewerVersion(DUMB_DATABASE_VERSION + 1, "Scenario"),
            serializer.decode(json.toString().byteInputStream()),
        )
    }

    @Test
    fun decode_newerVersion_unknownContent() {
        val json = """{ "version": ${DUMB_DATABASE_VERSION + 1}, "dumbScenario": [] }"""

        assertEquals(
            ScenarioDecodeResult.NewerVersion(DUMB_DATABASE_VERSION + 1, scenarioName = null),
            serializer.decode(json.byteInputStream()),
        )
    }

    @Test
    fun decode_notAJson_isDamaged() {
        assertEquals(
            ScenarioDecodeResult.Damaged(scenarioName = null),
            serializer.decode("not a json".byteInputStream()),
        )
    }

    @Test
    fun decode_invalidCurrentVersionContent_isDamaged() {
        val json = compatBackup(version = DUMB_DATABASE_VERSION) { }

        assertEquals(
            ScenarioDecodeResult.Damaged(scenarioName = "Scenario"),
            serializer.decode(json.toString().byteInputStream()),
        )
    }

    @Test
    fun decode_invalidVersion_isDamaged() {
        assertEquals(
            ScenarioDecodeResult.Damaged(scenarioName = "Scenario"),
            serializer.decode(compatBackup(version = 0) { }.toString().byteInputStream()),
        )
    }

    @Test
    fun deserialize_missingScreenSize_defaultsToZero() {
        val json = buildJsonObject {
            put("version", COMPAT_VERSION)
            put("dumbScenario", compatDumbScenario { })
        }

        val result = serializer.deserialize(json.toString().byteInputStream())

        assertNotNull(result)
        assertEquals(0, result!!.screenWidth)
        assertEquals(0, result.screenHeight)
    }

    @Test
    fun deserializeCompat_scenario() {
        val result = deserializeCompat()

        assertEquals(COMPAT_VERSION, result.version)
        assertEquals(1080, result.screenWidth)
        assertEquals(2400, result.screenHeight)

        val scenario = result.dumbScenario.scenario
        assertEquals(SCENARIO_ID, scenario.id)
        assertEquals("Scenario", scenario.name)
        assertEquals(5, scenario.repeatCount)
        assertEquals(true, scenario.isRepeatInfinite)
        assertEquals(30, scenario.maxDurationMin)
        assertEquals(false, scenario.isDurationInfinite)
        assertEquals(false, scenario.randomize)

        val stats = result.dumbScenario.stats
        assertNotNull(stats)
        assertEquals(DATABASE_ID_INSERTION, stats!!.id)
        assertEquals(SCENARIO_ID, stats.scenarioId)
        assertEquals(0L, stats.startCount)
    }

    @Test
    fun deserializeCompat_scenario_missingOptionalValues_useDefaults() {
        val json = compatBackup {
            put("dumbScenario", buildJsonObject {
                put("scenario", buildJsonObject {
                    put("id", SCENARIO_ID)
                    put("name", "Scenario")
                })
                put("dumbActions", buildJsonArray { add(compatClick()) })
            })
        }

        val scenario = serializer.deserialize(json.toString().byteInputStream())!!.dumbScenario.scenario

        assertEquals(1, scenario.repeatCount)
        assertEquals(false, scenario.isRepeatInfinite)
        assertEquals(1, scenario.maxDurationMin)
        assertEquals(true, scenario.isDurationInfinite)
        assertEquals(true, scenario.randomize)
    }

    @Test
    fun deserializeCompat_scenario_outOfBoundsValues_areCoerced() {
        val json = compatBackup {
            put("dumbScenario", buildJsonObject {
                put("scenario", compatScenarioJson {
                    put("repeatCount", REPEAT_COUNT_MAX_VALUE + 1)
                    put("maxDurationMin", DUMB_SCENARIO_MAX_DURATION_MINUTES + 1)
                })
                put("dumbActions", buildJsonArray { add(compatClick()) })
            })
        }

        val scenario = serializer.deserialize(json.toString().byteInputStream())!!.dumbScenario.scenario

        assertEquals(REPEAT_COUNT_MAX_VALUE, scenario.repeatCount)
        assertEquals(DUMB_SCENARIO_MAX_DURATION_MINUTES, scenario.maxDurationMin)
    }

    @Test
    fun deserializeCompat_scenario_missingId() {
        val json = compatBackup {
            put("dumbScenario", buildJsonObject {
                put("scenario", buildJsonObject { put("name", "Scenario") })
                put("dumbActions", buildJsonArray { add(compatClick()) })
            })
        }

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserializeCompat_scenario_emptyName() {
        val json = compatBackup {
            put("dumbScenario", buildJsonObject {
                put("scenario", compatScenarioJson { put("name", "") })
                put("dumbActions", buildJsonArray { add(compatClick()) })
            })
        }

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserializeCompat_missingActions() {
        val json = compatBackup {
            put("dumbScenario", buildJsonObject { put("scenario", compatScenarioJson { }) })
        }

        assertNull(serializer.deserialize(json.toString().byteInputStream()))
    }

    @Test
    fun deserializeCompat_click() {
        val actions = deserializeCompat(compatClick()).dumbScenario.dumbActions

        assertEquals(1, actions.size)
        assertTrue(actions[0].gestureFingers.isEmpty())
        with(actions[0].action) {
            assertEquals(3L, id)
            assertEquals(SCENARIO_ID, dumbScenarioId)
            assertEquals("Click", name)
            assertEquals(2, priority)
            assertEquals(DumbActionType.CLICK, type)
            assertEquals(100, x)
            assertEquals(200, y)
            assertEquals(150L, pressDuration)
            assertEquals(4, repeatCount)
            assertEquals(false, isRepeatInfinite)
            assertEquals(500L, repeatDelay)
        }
    }

    @Test
    fun deserializeCompat_click_outOfBoundsValues_areCoerced() {
        val click = compatClick {
            put("priority", -5)
            put("pressDuration", 0L)
            put("repeatCount", REPEAT_COUNT_MIN_VALUE - 1)
            put("repeatDelay", REPEAT_DELAY_MAX_MS + 1)
        }

        val action = deserializeCompat(click).dumbScenario.dumbActions[0].action

        assertEquals(0, action.priority)
        assertEquals(1L, action.pressDuration)
        assertEquals(REPEAT_COUNT_MIN_VALUE, action.repeatCount)
        assertEquals(REPEAT_DELAY_MAX_MS, action.repeatDelay)
    }

    @Test
    fun deserializeCompat_click_missingPosition_isDropped() {
        val click = JsonObject(compatClick().filterKeys { it != "x" })

        assertTrue(deserializeCompat(click).dumbScenario.dumbActions.isEmpty())
    }

    @Test
    fun deserializeCompat_pause() {
        val pause = buildJsonObject {
            put("id", 4L)
            put("dumb_scenario_id", SCENARIO_ID)
            put("name", "Pause")
            put("type", DumbActionType.PAUSE.name)
            put("pauseDuration", 1_000L)
        }

        val actions = deserializeCompat(pause).dumbScenario.dumbActions

        assertEquals(1, actions.size)
        assertTrue(actions[0].gestureFingers.isEmpty())
        with(actions[0].action) {
            assertEquals(4L, id)
            assertEquals(DumbActionType.PAUSE, type)
            assertEquals(1_000L, pauseDuration)
        }
    }

    @Test
    fun deserializeCompat_pause_missingDuration_usesDefault() {
        val pause = buildJsonObject {
            put("id", 4L)
            put("dumb_scenario_id", SCENARIO_ID)
            put("name", "Pause")
            put("type", DumbActionType.PAUSE.name)
        }

        assertEquals(50L, deserializeCompat(pause).dumbScenario.dumbActions[0].action.pauseDuration)
    }

    @Test
    fun deserializeCompat_legacySwipe_isConvertedToGesture() {
        val swipe = buildJsonObject {
            put("id", 5L)
            put("dumb_scenario_id", SCENARIO_ID)
            put("name", "Swipe")
            put("type", "SWIPE")
            put("fromX", 10)
            put("fromY", 20)
            put("toX", 30)
            put("toY", 40)
            put("swipeDuration", 300L)
        }

        val actions = deserializeCompat(swipe).dumbScenario.dumbActions

        assertEquals(1, actions.size)
        assertEquals(DumbActionType.GESTURE, actions[0].action.type)
        assertEquals(1, actions[0].gestureFingers.size)

        val finger = actions[0].gestureFingers[0]
        assertEquals(5L, finger.finger.dumbActionId)
        assertEquals(0, finger.finger.index)
        assertEquals(
            listOf(DumbGestureFingerMotionType.PRESS, DumbGestureFingerMotionType.MOVE, DumbGestureFingerMotionType.RELEASE),
            finger.motions.map { it.motionType },
        )
        assertEquals(listOf(0, 1, 2), finger.motions.map { it.index })
        assertEquals(10, finger.motions[0].x)
        assertEquals(20, finger.motions[0].y)
        assertEquals(30, finger.motions[1].x)
        assertEquals(40, finger.motions[1].y)
        assertEquals(300L, finger.motions[1].durationMs)
    }

    @Test
    fun deserializeCompat_unknownActionType_isDropped() {
        val unknown = compatClick { put("type", "UNKNOWN") }

        assertEquals(1, deserializeCompat(unknown, compatClick()).dumbScenario.dumbActions.size)
    }

    private fun deserializeCompat(vararg actions: JsonObject): DumbScenarioBackup {
        val json = compatBackup {
            put("dumbScenario", compatDumbScenario {
                put("dumbActions", JsonArray(actions.toList().ifEmpty { listOf(compatClick()) }))
            })
        }

        return serializer.deserialize(json.toString().byteInputStream())!!
    }

    private fun compatBackup(version: Int = COMPAT_VERSION, builder: JsonObjectBuilder.() -> Unit): JsonObject =
        buildJsonObject {
            put("version", version)
            put("screenWidth", 1080)
            put("screenHeight", 2400)
            put("dumbScenario", compatDumbScenario { })
            builder()
        }

    private fun compatDumbScenario(builder: JsonObjectBuilder.() -> Unit): JsonObject =
        buildJsonObject {
            put("scenario", compatScenarioJson { })
            put("dumbActions", buildJsonArray { add(compatClick()) })
            builder()
        }

    private fun compatScenarioJson(builder: JsonObjectBuilder.() -> Unit): JsonObject =
        buildJsonObject {
            put("id", SCENARIO_ID)
            put("name", "Scenario")
            put("repeatCount", 5)
            put("isRepeatInfinite", true)
            put("maxDurationMin", 30)
            put("isDurationInfinite", false)
            put("randomize", false)
            builder()
        }

    private fun compatClick(builder: JsonObjectBuilder.() -> Unit = {}): JsonObject =
        buildJsonObject {
            put("id", 3L)
            put("dumb_scenario_id", SCENARIO_ID)
            put("name", "Click")
            put("priority", 2)
            put("type", DumbActionType.CLICK.name)
            put("x", 100)
            put("y", 200)
            put("pressDuration", 150L)
            put("repeatCount", 4)
            put("isRepeatInfinite", false)
            put("repeatDelay", 500L)
            builder()
        }
}
