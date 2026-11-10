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
package com.buzbuz.smartautoclicker.core.database.serialization.unsupported

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventGroupEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionType
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerWithMotions
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Tests the filtering of the unsupported features on deserialization, on a scenario with several event groups. */
@RunWith(AndroidJUnit4::class)
class UnsupportedFeaturesDeserializationFilterTests {

    private companion object {
        private val PRESS_WAIT_RELEASE = listOf(
            GestureFingerMotionType.PRESS,
            GestureFingerMotionType.WAIT,
            GestureFingerMotionType.RELEASE,
        )
        private val PRESS_RELEASE = listOf(
            GestureFingerMotionType.PRESS,
            GestureFingerMotionType.RELEASE,
        )
    }

    private val scenario = CompleteScenario(
        scenario = ScenarioEntity(id = 1L, name = "scenario", detectionQuality = 1200),
        eventGroups = listOf(
            group(id = 1L, priority = 0, eventId = 1L),
            group(id = 2L, priority = 1, eventId = 2L),
        ),
        counters = emptyList(),
    )

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun beforeAndroidO_gestureWaitMotionsRemovedInAllGroups() {
        val result = scenario.filterUnsupportedFeatures()

        assertEquals(listOf(PRESS_RELEASE, PRESS_RELEASE), result.motionTypesOf(ActionType.GESTURE))
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun beforeAndroidO_clickWaitMotionsKept() {
        val result = scenario.filterUnsupportedFeatures()

        assertEquals(listOf(PRESS_WAIT_RELEASE, PRESS_WAIT_RELEASE), result.motionTypesOf(ActionType.CLICK))
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun beforeAndroidO_groupsKept() {
        val result = scenario.filterUnsupportedFeatures()

        assertEquals(scenario.eventGroups.map { it.group }, result.eventGroups.map { it.group })
        assertEquals(
            scenario.eventGroups.map { group -> group.events.map { it.event } },
            result.eventGroups.map { group -> group.events.map { it.event } },
        )
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.O])
    fun fromAndroidO_scenarioUnchanged() {
        assertEquals(scenario, scenario.filterUnsupportedFeatures())
    }

    private fun CompleteScenario.motionTypesOf(actionType: ActionType): List<List<GestureFingerMotionType>> =
        eventGroups
            .flatMap { group -> group.events }
            .flatMap { event -> event.actions }
            .filter { action -> action.action.type == actionType }
            .map { action -> action.gestureFingers.single().motions.map { it.motionType } }

    private fun group(id: Long, priority: Int, eventId: Long) = CompleteEventGroupEntity(
        group = EventGroupEntity(id = id, scenarioId = 1L, name = "group $id", enabledOnStart = true, priority = priority),
        events = listOf(
            CompleteEventEntity(
                event = EventEntity(id = eventId, groupId = id, name = "event", conditionOperator = 1, priority = 0),
                conditions = emptyList(),
                actions = listOf(
                    action(id = eventId * 10, eventId = eventId, type = ActionType.CLICK),
                    action(id = eventId * 10 + 1, eventId = eventId, type = ActionType.GESTURE),
                ),
            ),
        ),
    )

    private fun action(id: Long, eventId: Long, type: ActionType) = CompleteActionEntity(
        action = ActionEntity(id = id, eventId = eventId, name = "action", type = type),
        gestureFingers = listOf(
            GestureFingerWithMotions(
                finger = GestureFingerEntity(id = id, actionId = id, index = 0, startTimeMs = 0L),
                motions = PRESS_WAIT_RELEASE.mapIndexed { index, motionType ->
                    GestureFingerMotionEntity(id = id * 10 + index, fingerId = id, index = index, motionType = motionType)
                },
            ),
        ),
        intentExtras = emptyList(),
        eventsToggle = emptyList(),
    )
}
