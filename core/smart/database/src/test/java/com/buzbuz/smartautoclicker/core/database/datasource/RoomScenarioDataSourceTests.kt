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
package com.buzbuz.smartautoclicker.core.database.datasource

import android.content.Context
import android.graphics.Rect
import android.os.Build

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class RoomScenarioDataSourceTests {

    private lateinit var database: ClickDatabase
    private lateinit var dataSource: RoomScenarioDataSource

    private lateinit var scenario: Scenario

    @Before
    fun setUp() = runTest {
        database = Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), ClickDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dataSource = RoomScenarioDataSource(database)

        val scenarioDbId = dataSource.addScenario(
            Scenario(id = Identifier(tempId = 1L), name = "Scenario", detectionQuality = 1200)
        )
        scenario = dataSource.getScenario(scenarioDbId)!!
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun updateScenario_newGroupsAndEvents() = runTest {
        insertTwoGroups()

        val groups = dataSource.getEventGroups(scenario.id.databaseId)
        assertEquals(listOf("Group 1", "Group 2"), groups.map { it.name })
        assertEquals(listOf(listOf("Event 10"), listOf("Event 11", "Event 12")), groups.map { group -> group.events.map { it.name } })
        groups.forEach { group ->
            assertEquals(scenario.id, group.scenarioId)
            group.events.forEach { event -> assertEquals(group.id, event.groupId) }
        }
    }

    @Test
    fun getEvents_orderedByGroupThenEventPriority() = runTest {
        insertTwoGroups()

        assertEquals(
            listOf("Event 10", "Event 11", "Event 12"),
            dataSource.getEvents(scenario.id.databaseId).map { it.name },
        )
    }

    @Test
    fun getEventGroupsFlow_sameAsGetEventGroups() = runTest {
        insertTwoGroups()

        assertEquals(
            dataSource.getEventGroups(scenario.id.databaseId),
            dataSource.getEventGroupsFlow(scenario.id.databaseId).first(),
        )
    }

    @Test
    fun getScenario_eventCountFromAllGroups() = runTest {
        insertTwoGroups()

        assertEquals(3, dataSource.getScenario(scenario.id.databaseId)!!.eventCount)
    }

    @Test
    fun scenarios_eventGroupsOrderedByPriority() = runTest {
        insertTwoGroups()
        val (group1, group2) = dataSource.getEventGroups(scenario.id.databaseId)

        dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(group1.copy(priority = 1), group2.copy(priority = 0)),
            counters = emptyList(),
            onImageConditionsRemoved = {},
        )

        assertEquals(
            listOf(
                EventGroupSummary(id = group2.id, name = "Group 2", eventCount = 2),
                EventGroupSummary(id = group1.id, name = "Group 1", eventCount = 1),
            ),
            dataSource.scenarios().first().single().eventGroups,
        )
    }

    @Test
    fun renameScenario_onlyNameChanged() = runTest {
        insertTwoGroups()
        dataSource.markAsUsed(scenario.id.databaseId)
        val otherId = dataSource.addScenario(
            Scenario(id = Identifier(tempId = 2L), name = "Other", detectionQuality = 1200)
        )
        val initialScenario = dataSource.getScenario(scenario.id.databaseId)!!
        val initialGroups = dataSource.getEventGroups(scenario.id.databaseId)

        dataSource.renameScenario(scenario.id.databaseId, "Renamed")

        assertEquals(initialScenario.copy(name = "Renamed"), dataSource.getScenario(scenario.id.databaseId))
        assertEquals(initialGroups, dataSource.getEventGroups(scenario.id.databaseId))
        assertEquals("Other", dataSource.getScenario(otherId)!!.name)
    }

    @Test
    fun getEventGroupName() = runTest {
        insertTwoGroups()
        val group = dataSource.getEventGroups(scenario.id.databaseId).first()

        assertEquals("Group 1", dataSource.getEventGroupName(group.id.databaseId))
    }

    @Test
    fun updateScenario_updateGroup() = runTest {
        insertTwoGroups()
        val (group1, group2) = dataSource.getEventGroups(scenario.id.databaseId)

        dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(
                group1.copy(name = "Renamed", enabledOnStart = false, priority = 1),
                group2.copy(priority = 0),
            ),
            counters = emptyList(),
            onImageConditionsRemoved = {},
        )

        val groups = dataSource.getEventGroups(scenario.id.databaseId)
        assertEquals(listOf(group2.id, group1.id), groups.map { it.id })
        assertEquals("Renamed", groups[1].name)
        assertEquals(false, groups[1].enabledOnStart)
    }

    @Test
    fun updateScenario_moveEventToOtherGroup() = runTest {
        insertTwoGroups()
        val (group1, group2) = dataSource.getEventGroups(scenario.id.databaseId)
        val movedEvent = group2.events.first()

        dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(
                group1.copy(events = group1.events + movedEvent.copy(priority = 1)),
                group2.copy(events = group2.events - movedEvent),
            ),
            counters = emptyList(),
            onImageConditionsRemoved = {},
        )

        val groups = dataSource.getEventGroups(scenario.id.databaseId)
        assertEquals(listOf(listOf("Event 10", "Event 11"), listOf("Event 12")), groups.map { group -> group.events.map { it.name } })
        assertEquals(movedEvent.id, groups[0].events[1].id)
        assertEquals(group1.id, groups[0].events[1].groupId)
    }

    @Test
    fun updateScenario_moveEventFromRemovedGroup_eventKept() = runTest {
        insertTwoGroups()
        val (group1, group2) = dataSource.getEventGroups(scenario.id.databaseId)
        val movedEvent = group1.events.single()
        val removedPaths = mutableListOf<String>()

        dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(group2.copy(events = group2.events + movedEvent.copy(priority = 2))),
            counters = emptyList(),
            onImageConditionsRemoved = { removedPaths.addAll(it) },
        )

        val groups = dataSource.getEventGroups(scenario.id.databaseId)
        assertEquals(listOf(group2.id), groups.map { it.id })
        val keptEvent = groups.single().events.last()
        assertEquals(movedEvent.id, keptEvent.id)
        assertEquals(movedEvent.conditions.map { it.id }, keptEvent.conditions.map { it.id })
        assertEquals(movedEvent.actions.map { it.id }, keptEvent.actions.map { it.id })
        assertEquals(emptyList<String>(), removedPaths)
    }

    @Test
    fun updateScenario_removeGroup_eventsRemovedAndPathsReported() = runTest {
        insertTwoGroups()
        val (_, group2) = dataSource.getEventGroups(scenario.id.databaseId)
        val removedPaths = mutableListOf<String>()

        dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(group2),
            counters = emptyList(),
            onImageConditionsRemoved = { removedPaths.addAll(it) },
        )

        assertEquals(listOf("Event 11", "Event 12"), dataSource.getEvents(scenario.id.databaseId).map { it.name })
        assertEquals(listOf("event10.png"), removedPaths)
        assertEquals(0, dataSource.getImageConditionPathUsageCount("event10.png"))
    }

    @Test
    fun updateScenario_removeEvent_pathsReported() = runTest {
        insertTwoGroups()
        val (group1, group2) = dataSource.getEventGroups(scenario.id.databaseId)
        val removedPaths = mutableListOf<String>()

        dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(group1, group2.copy(events = group2.events.drop(1))),
            counters = emptyList(),
            onImageConditionsRemoved = { removedPaths.addAll(it) },
        )

        assertEquals(listOf("Event 10", "Event 12"), dataSource.getEvents(scenario.id.databaseId).map { it.name })
        assertEquals(listOf("event11.png"), removedPaths)
    }

    @Test
    fun addCompleteScenario_fromCopy_groupsDuplicated() = runTest {
        insertTwoGroups()
        val copy = dataSource.getScenarioContentCopy(scenario.id.databaseId)!!

        val copyDbId = dataSource.addCompleteScenario(
            content = copy.copy(scenario = copy.scenario.copy(name = "Copy")),
            onImageConditionsRemoved = {},
        )

        assertNotNull(copyDbId)
        assertNotEquals(scenario.id.databaseId, copyDbId)
        val sourceGroups = dataSource.getEventGroups(scenario.id.databaseId)
        val copiedGroups = dataSource.getEventGroups(copyDbId!!)
        assertEquals(
            sourceGroups.map { group -> group.name to group.events.map { it.name } },
            copiedGroups.map { group -> group.name to group.events.map { it.name } },
        )
        assertTrue(copiedGroups.none { copied -> sourceGroups.any { it.id == copied.id } })
        copiedGroups.forEach { group -> group.events.forEach { event -> assertEquals(group.id, event.groupId) } }
        assertEquals(2, dataSource.getImageConditionPathUsageCount("event10.png"))
    }

    @Test
    fun deleteScenario_groupsEventsDeletedAndPathsReported() = runTest {
        insertTwoGroups()
        val removedPaths = mutableListOf<String>()

        dataSource.deleteScenario(scenario.id) { removedPaths.addAll(it) }

        assertEquals(emptyList<EventGroup>(), dataSource.getEventGroups(scenario.id.databaseId))
        assertEquals(0, dataSource.eventsCount().first())
        assertEquals(setOf("event10.png", "event11.png", "event12.png"), removedPaths.toSet())
    }

    private suspend fun insertTwoGroups() {
        val success = dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(
                newGroup(tempId = 1L, priority = 0, events = listOf(newEvent(tempId = 10L, groupTempId = 1L, priority = 0))),
                newGroup(
                    tempId = 2L,
                    priority = 1,
                    events = listOf(
                        newEvent(tempId = 11L, groupTempId = 2L, priority = 0),
                        newEvent(tempId = 12L, groupTempId = 2L, priority = 1),
                    ),
                ),
            ),
            counters = emptyList(),
            onImageConditionsRemoved = {},
        )
        assertTrue(success)
    }

    private fun newGroup(tempId: Long, priority: Int, events: List<Event>): EventGroup =
        EventGroup(
            id = Identifier(tempId = tempId),
            scenarioId = scenario.id,
            name = "Group $tempId",
            enabledOnStart = true,
            priority = priority,
            events = events,
        )

    private fun newEvent(tempId: Long, groupTempId: Long, priority: Int): Event {
        val eventId = Identifier(tempId = tempId)
        return Event(
            id = eventId,
            groupId = Identifier(tempId = groupTempId),
            name = "Event $tempId",
            enabledOnStart = true,
            actions = listOf(
                Pause(
                    id = Identifier(tempId = tempId),
                    eventId = eventId,
                    name = "Pause $tempId",
                    priority = 0,
                    pauseDuration = 50,
                )
            ),
            conditions = listOf(
                ScreenCondition.Image(
                    id = Identifier(tempId = tempId),
                    eventId = eventId,
                    name = "Condition $tempId",
                    threshold = 5,
                    shouldBeDetected = true,
                    priority = 0,
                    path = "event$tempId.png",
                    area = Rect(1, 2, 3, 4),
                    detectionType = 1,
                )
            ),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0L,
            priority = priority,
        )
    }
}
