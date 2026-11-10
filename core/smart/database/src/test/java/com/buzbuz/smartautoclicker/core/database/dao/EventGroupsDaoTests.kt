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
package com.buzbuz.smartautoclicker.core.database.dao

import android.content.Context
import android.os.Build

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Tests the event queries of the DAOs, now that the events are linked to their scenario through their group. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EventGroupsDaoTests {

    private companion object {
        private const val SCENARIO_ID = 1L
        private const val OTHER_SCENARIO_ID = 2L

        private const val FIRST_GROUP_ID = 10L
        private const val SECOND_GROUP_ID = 11L
        private const val OTHER_SCENARIO_GROUP_ID = 20L
    }

    private lateinit var database: ClickDatabase

    @Before
    fun setUp() = runTest {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), ClickDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        database.scenarioDao().add(ScenarioEntity(id = SCENARIO_ID, name = "scenario", detectionQuality = 1200))
        database.scenarioDao().add(ScenarioEntity(id = OTHER_SCENARIO_ID, name = "other", detectionQuality = 1200))

        // Groups are inserted with a priority order different from their id order to verify the sorting.
        insertGroup(id = SECOND_GROUP_ID, scenarioId = SCENARIO_ID, priority = 1)
        insertGroup(id = FIRST_GROUP_ID, scenarioId = SCENARIO_ID, priority = 0)
        insertGroup(id = OTHER_SCENARIO_GROUP_ID, scenarioId = OTHER_SCENARIO_ID, priority = 0)

        database.eventDao().addEvents(
            listOf(
                event(id = 1L, groupId = SECOND_GROUP_ID, priority = 1),
                event(id = 2L, groupId = SECOND_GROUP_ID, priority = 0),
                event(id = 3L, groupId = FIRST_GROUP_ID, priority = 5),
                event(id = 4L, groupId = FIRST_GROUP_ID, priority = 2),
                event(id = 5L, groupId = OTHER_SCENARIO_GROUP_ID, priority = 0),
            )
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun getEvents_orderedByGroupThenEventPriority() = runTest {
        assertEquals(
            listOf(4L, 3L, 2L, 1L),
            database.eventDao().getEvents(SCENARIO_ID).map { it.id },
        )
    }

    @Test
    fun getEventsIds_onlyScenarioEvents() = runTest {
        assertEquals(
            setOf(1L, 2L, 3L, 4L),
            database.eventDao().getEventsIds(SCENARIO_ID).toSet(),
        )
    }

    @Test
    fun getCompleteEvents_orderedByGroupThenEventPriority() = runTest {
        assertEquals(
            listOf(4L, 3L, 2L, 1L),
            database.eventDao().getCompleteEvents(SCENARIO_ID).map { it.event.id },
        )
    }

    @Test
    fun getCompleteEventsFlow_orderedByGroupThenEventPriority() = runTest {
        assertEquals(
            listOf(4L, 3L, 2L, 1L),
            database.eventDao().getCompleteEventsFlow(SCENARIO_ID).first().map { it.event.id },
        )
    }

    @Test
    fun getEventsCount_allScenarios() = runTest {
        assertEquals(5, database.eventDao().getEventsCount().first())
    }

    @Test
    fun getCompleteScenario_eventsInTheirGroup() = runTest {
        val completeScenario = database.scenarioDao().getCompleteScenario(SCENARIO_ID)!!

        assertEquals(
            mapOf(
                FIRST_GROUP_ID to setOf(3L, 4L),
                SECOND_GROUP_ID to setOf(1L, 2L),
            ),
            completeScenario.eventGroups.associate { completeGroup ->
                completeGroup.group.id to completeGroup.events.map { it.event.id }.toSet()
            },
        )
    }

    @Test
    fun getScenario_eventsInTheirGroup() = runTest {
        val scenarioWithEvents = database.scenarioDao().getScenario(SCENARIO_ID)!!

        assertEquals(
            mapOf(
                FIRST_GROUP_ID to setOf(3L, 4L),
                SECOND_GROUP_ID to setOf(1L, 2L),
            ),
            scenarioWithEvents.eventGroups.associate { groupWithEvents ->
                groupWithEvents.group.id to groupWithEvents.events.map { it.id }.toSet()
            },
        )
    }

    @Test
    fun deleteScenario_groupsAndEventsDeleted() = runTest {
        database.scenarioDao().delete(SCENARIO_ID)

        assertEquals(listOf(5L), database.eventDao().getAllEventsFlow().first().map { it.event.id })
        assertEquals(emptyList<Long>(), database.eventDao().getEventsIds(SCENARIO_ID))
        assertEquals(
            listOf(OTHER_SCENARIO_GROUP_ID),
            database.scenarioDao().getCompleteScenario(OTHER_SCENARIO_ID)!!.eventGroups.map { it.group.id },
        )
    }

    @Test
    fun deleteGroup_groupEventsDeleted() = runTest {
        database.openHelper.writableDatabase.execSQL("DELETE FROM event_group_table WHERE id = $SECOND_GROUP_ID")

        assertEquals(listOf(4L, 3L), database.eventDao().getEvents(SCENARIO_ID).map { it.id })
    }

    private fun insertGroup(id: Long, scenarioId: Long, priority: Int) =
        database.openHelper.writableDatabase.execSQL(
            """
                INSERT INTO event_group_table (id, scenario_id, name, enabled_on_start, priority)
                VALUES ($id, $scenarioId, "group $id", 1, $priority)
            """.trimIndent()
        )

    private fun event(id: Long, groupId: Long, priority: Int) =
        EventEntity(
            id = id,
            groupId = groupId,
            name = "event $id",
            conditionOperator = 1,
            priority = priority,
        )
}
