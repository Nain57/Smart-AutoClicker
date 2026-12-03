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
package com.buzbuz.smartautoclicker.core.database.backup

import android.content.Context
import android.graphics.Rect
import android.os.Build

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.DATABASE_VERSION
import com.buzbuz.smartautoclicker.core.database.datasource.RoomScenarioDataSource
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartBackupScenario
import com.buzbuz.smartautoclicker.core.domain.model.backup.SmartScenarioBackup
import com.buzbuz.smartautoclicker.core.domain.model.backup.backupOrNull
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario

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

import java.io.ByteArrayOutputStream

/**
 * Saves a scenario in the database, exports it with the [RoomSmartScenarioBackupCodec], then restores it as a new
 * scenario, the same way the backup import does.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class SmartScenarioBackupRoundTripTests {

    private lateinit var database: ClickDatabase
    private lateinit var dataSource: RoomScenarioDataSource
    private lateinit var codec: RoomSmartScenarioBackupCodec

    private lateinit var scenario: Scenario

    @Before
    fun setUp() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room
            .inMemoryDatabaseBuilder(context, ClickDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dataSource = RoomScenarioDataSource(database)
        codec = RoomSmartScenarioBackupCodec(context, database)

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
    fun groupToggle_isKeptInTheBackup() = runTest {
        insertScenarioWithToggles()
        val exported = checkNotNull(codec.getBackupScenario(scenario.id.databaseId)) as EntitySmartBackupScenario

        val decoded = encodeThenDecode(exported).scenario as EntitySmartBackupScenario

        assertEquals(exported.entity, decoded.entity)
        val toggles = decoded.entity.eventGroups
            .flatMap { it.events }
            .flatMap { it.actions }
            .flatMap { it.eventsToggle }
        assertTrue(toggles.any { it.toggleEventGroupId != null && it.toggleEventId == null })
        assertTrue(toggles.any { it.toggleEventId != null && it.toggleEventGroupId == null })
    }

    @Test
    fun groupToggle_restored_targetsTheRestoredGroup() = runTest {
        insertScenarioWithToggles()
        val backup = encodeThenDecode(checkNotNull(codec.getBackupScenario(scenario.id.databaseId)))

        val restoredScenarioId = dataSource.addCompleteScenario(backup.scenario.content, onImageConditionsRemoved = {})

        assertNotNull(restoredScenarioId)
        assertNotEquals(scenario.id.databaseId, restoredScenarioId)
        val sourceGroups = dataSource.getEventGroups(scenario.id.databaseId)
        val restoredGroups = dataSource.getEventGroups(restoredScenarioId!!)

        val restoredToggles = restoredGroups.toggleEventOf(TOGGLING_EVENT_NAME).eventToggles
        assertEquals(2, restoredToggles.size)

        val groupToggle = restoredToggles.single { it.toggleTarget == ToggleTarget.EVENT_GROUP }
        val restoredTargetGroup = restoredGroups.single { it.name == TARGET_GROUP_NAME }
        val sourceTargetGroup = sourceGroups.single { it.name == TARGET_GROUP_NAME }
        assertEquals(restoredTargetGroup.id.databaseId, groupToggle.toggleTargetId?.databaseId)
        assertNotEquals(sourceTargetGroup.id.databaseId, groupToggle.toggleTargetId?.databaseId)
        assertEquals(ToggleEvent.ToggleType.DISABLE, groupToggle.toggleType)

        val eventToggle = restoredToggles.single { it.toggleTarget == ToggleTarget.EVENT }
        val restoredTargetEvent = restoredGroups.flatMap { it.events }.single { it.name == TARGET_EVENT_NAME }
        assertEquals(restoredTargetEvent.id.databaseId, eventToggle.toggleTargetId?.databaseId)
        assertEquals(ToggleEvent.ToggleType.ENABLE, eventToggle.toggleType)
    }

    @Test
    fun groupToggle_restored_sourceScenarioUnchanged() = runTest {
        insertScenarioWithToggles()
        val sourceGroupsBefore = dataSource.getEventGroups(scenario.id.databaseId)
        val backup = encodeThenDecode(checkNotNull(codec.getBackupScenario(scenario.id.databaseId)))

        dataSource.addCompleteScenario(backup.scenario.content, onImageConditionsRemoved = {})

        assertEquals(sourceGroupsBefore, dataSource.getEventGroups(scenario.id.databaseId))
    }

    @Test
    fun executionFlow_restored_allValuesKept() = runTest {
        val groupId = Identifier(tempId = 1L)
        val events = EventExecutionFlow.entries.mapIndexed { index, executionFlow ->
            val eventId = Identifier(tempId = 10L + index)
            newEvent(
                id = eventId,
                groupId = groupId,
                name = executionFlow.name,
                action = Pause(
                    id = Identifier(tempId = 100L + index),
                    eventId = eventId,
                    name = "Pause",
                    priority = 0,
                    pauseDuration = 50,
                ),
                executionFlow = executionFlow,
            ).copy(priority = index)
        }
        assertTrue(
            dataSource.updateScenario(
                scenario = scenario,
                eventGroups = listOf(newGroup(groupId, "Group", priority = 0, events = events)),
                counters = emptyList(),
                onImageConditionsRemoved = {},
            )
        )
        val backup = encodeThenDecode(checkNotNull(codec.getBackupScenario(scenario.id.databaseId)))

        val restoredScenarioId = checkNotNull(
            dataSource.addCompleteScenario(backup.scenario.content, onImageConditionsRemoved = {})
        )

        assertEquals(
            EventExecutionFlow.entries.associateBy { it.name },
            dataSource.getEventGroups(restoredScenarioId).single().events.associate { it.name to it.executionFlow },
        )
    }

    @Test
    fun changeCounterConditionOperand_restored_targetsKept() = runTest {
        val groupId = Identifier(tempId = 1L)
        val events = listOf(ConditionTarget.FirstDetected, null).mapIndexed { index, target ->
            val eventId = Identifier(tempId = 10L + index)
            newEvent(
                id = eventId,
                groupId = groupId,
                name = "Event $index",
                action = ChangeCounter(
                    id = Identifier(tempId = 100L + index),
                    eventId = eventId,
                    name = "Change counter",
                    priority = 0,
                    counterName = COUNTER_NAME,
                    operation = ChangeCounter.OperationType.SET,
                    operationValue = CounterOperationValue.Condition(
                        target = target ?: ConditionTarget.Specific(eventId.conditionId()),
                        positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                    ),
                ),
            ).copy(priority = index)
        }
        assertTrue(
            dataSource.updateScenario(
                scenario = scenario,
                eventGroups = listOf(newGroup(groupId, "Group", priority = 0, events = events)),
                counters = listOf(Counter(scenarioId = scenario.id, counterName = COUNTER_NAME, defaultValue = 0.0)),
                onImageConditionsRemoved = {},
            )
        )
        val backup = encodeThenDecode(checkNotNull(codec.getBackupScenario(scenario.id.databaseId)))

        val restoredScenarioId = checkNotNull(
            dataSource.addCompleteScenario(backup.scenario.content, onImageConditionsRemoved = {})
        )

        val restoredEvents = dataSource.getEventGroups(restoredScenarioId).single().events.sortedBy { it.priority }
        assertEquals(ConditionTarget.FirstDetected, restoredEvents[0].changeCounterOperandTarget())
        assertEquals(
            ConditionTarget.Specific(restoredEvents[1].conditions.single().id),
            restoredEvents[1].changeCounterOperandTarget(),
        )
    }

    private fun Identifier.conditionId(): Identifier =
        Identifier(tempId = tempId!! + 5_000L)

    private fun Event.changeCounterOperandTarget(): ConditionTarget? =
        (actions.filterIsInstance<ChangeCounter>().single().operationValue as CounterOperationValue.Condition).target

    /**
     * Group "Togglers" holds an event whose action disables the group "Targets" and enables the event "Target event",
     * which is in the "Targets" group.
     */
    private suspend fun insertScenarioWithToggles() {
        val togglingEventId = Identifier(tempId = 10L)
        val toggleActionId = Identifier(tempId = 100L)
        val targetGroupId = Identifier(tempId = 2L)
        val targetEventId = Identifier(tempId = 20L)

        val toggleEvent = ToggleEvent(
            id = toggleActionId,
            eventId = togglingEventId,
            name = "Toggle",
            priority = 0,
            toggleAll = false,
            eventToggles = listOf(
                EventToggle(
                    id = Identifier(tempId = 1000L),
                    actionId = toggleActionId,
                    toggleTarget = ToggleTarget.EVENT_GROUP,
                    toggleTargetId = targetGroupId,
                    toggleType = ToggleEvent.ToggleType.DISABLE,
                ),
                EventToggle(
                    id = Identifier(tempId = 1001L),
                    actionId = toggleActionId,
                    toggleTarget = ToggleTarget.EVENT,
                    toggleTargetId = targetEventId,
                    toggleType = ToggleEvent.ToggleType.ENABLE,
                ),
            ),
        )

        val success = dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(
                newGroup(
                    id = Identifier(tempId = 1L),
                    name = "Togglers",
                    priority = 0,
                    events = listOf(
                        newEvent(togglingEventId, Identifier(tempId = 1L), TOGGLING_EVENT_NAME, toggleEvent),
                    ),
                ),
                newGroup(
                    id = targetGroupId,
                    name = TARGET_GROUP_NAME,
                    priority = 1,
                    events = listOf(
                        newEvent(
                            id = targetEventId,
                            groupId = targetGroupId,
                            name = TARGET_EVENT_NAME,
                            action = Pause(
                                id = Identifier(tempId = 200L),
                                eventId = targetEventId,
                                name = "Pause",
                                priority = 0,
                                pauseDuration = 50,
                            ),
                        ),
                    ),
                ),
            ),
            counters = emptyList(),
            onImageConditionsRemoved = {},
        )
        assertTrue(success)
    }

    private fun encodeThenDecode(backupScenario: SmartBackupScenario): SmartScenarioBackup {
        val outputStream = ByteArrayOutputStream()
        codec.encode(SmartScenarioBackup(DATABASE_VERSION, SCREEN_WIDTH, SCREEN_HEIGHT, backupScenario), outputStream)

        return checkNotNull(codec.decode(outputStream.toByteArray().inputStream()).backupOrNull())
    }

    private fun List<EventGroup>.toggleEventOf(eventName: String): ToggleEvent =
        flatMap { it.events }.single { it.name == eventName }.actions.filterIsInstance<ToggleEvent>().single()

    private fun newGroup(id: Identifier, name: String, priority: Int, events: List<Event>): EventGroup =
        EventGroup(
            id = id,
            scenarioId = scenario.id,
            name = name,
            enabledOnStart = true,
            priority = priority,
            events = events,
        )

    private fun newEvent(
        id: Identifier,
        groupId: Identifier,
        name: String,
        action: Action,
        executionFlow: EventExecutionFlow = EventExecutionFlow.BREAK_FRAME,
    ): Event =
        Event(
            id = id,
            groupId = groupId,
            name = name,
            enabledOnStart = true,
            actions = listOf(action),
            conditions = listOf(
                ScreenCondition.Image(
                    id = id.conditionId(),
                    eventId = id,
                    name = "Condition of $name",
                    threshold = 5,
                    shouldBeDetected = true,
                    priority = 0,
                    path = "${name.replace(' ', '_')}.png",
                    area = Rect(1, 2, 3, 4),
                    detectionType = 1,
                )
            ),
            executionFlow = executionFlow,
            cooldownMs = 0L,
            priority = 0,
        )

    private companion object {
        const val SCREEN_WIDTH = 1080
        const val SCREEN_HEIGHT = 2400

        const val TOGGLING_EVENT_NAME = "Toggling event"
        const val TARGET_GROUP_NAME = "Targets"
        const val TARGET_EVENT_NAME = "Target event"
        const val COUNTER_NAME = "Counter"
    }
}
