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
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario

import kotlinx.coroutines.test.runTest

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

import java.io.ByteArrayOutputStream

/**
 * Saves a scenario with a condition expression and actions on condition targets, exports it with the
 * [RoomSmartScenarioBackupCodec], then restores it as a new scenario.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ConditionExpressionBackupRoundTripTests {

    private companion object {
        const val SCREEN_WIDTH = 1080
        const val SCREEN_HEIGHT = 2400

        const val CONDITION_A = "A"
        const val CONDITION_B = "B"
        const val CONDITION_C = "C"
        const val CLICK_FIRST_DETECTED = "Click first detected"
        const val CLICK_SPECIFIC = "Click specific"
        const val GESTURE_SPECIFIC = "Gesture specific"

        /** (A OR B) AND C */
        val LINK_A = ConditionLink(operator = AND, openingParentheses = 1, closingParentheses = 0)
        val LINK_B = ConditionLink(operator = OR, openingParentheses = 0, closingParentheses = 1)
        val LINK_C = ConditionLink(operator = AND, openingParentheses = 0, closingParentheses = 0)
    }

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
        insertScenarioWithExpression()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savedScenario_linksAndTargetsKept() = runTest {
        assertEventExpressionAndTargets(dataSource.getEventGroups(scenario.id.databaseId).single().events.single())
    }

    @Test
    fun backup_encodedThenDecoded_sameEntities() = runTest {
        val exported = checkNotNull(codec.getBackupScenario(scenario.id.databaseId)) as EntitySmartBackupScenario

        val decoded = encodeThenDecode(exported).scenario as EntitySmartBackupScenario

        assertEquals(exported.entity, decoded.entity)
    }

    @Test
    fun backup_restored_linksAndTargetsKept() = runTest {
        val backup = encodeThenDecode(checkNotNull(codec.getBackupScenario(scenario.id.databaseId)))

        val restoredScenarioId = dataSource.addCompleteScenario(backup.scenario.content, onImageConditionsRemoved = {})

        assertNotNull(restoredScenarioId)
        val restoredEvent = dataSource.getEventGroups(restoredScenarioId!!).single().events.single()
        assertEventExpressionAndTargets(restoredEvent)
        assertTrue(restoredEvent.isComplete())
    }

    private fun assertEventExpressionAndTargets(event: Event) {
        val conditions = event.conditions.associateBy(Condition::name)
        assertEquals(LINK_A, conditions.getValue(CONDITION_A).link)
        assertEquals(LINK_B, conditions.getValue(CONDITION_B).link)
        assertEquals(LINK_C, conditions.getValue(CONDITION_C).link)

        val actions = event.actions.associateBy { it.name }
        assertEquals(
            Position.Condition(ConditionTarget.FirstDetected),
            (actions.getValue(CLICK_FIRST_DETECTED) as Click).position,
        )
        assertEquals(
            Position.Condition(ConditionTarget.Specific(conditions.getValue(CONDITION_B).id)),
            (actions.getValue(CLICK_SPECIFIC) as Click).position,
        )
        assertEquals(
            Position.Condition(ConditionTarget.Specific(conditions.getValue(CONDITION_C).id)),
            ((actions.getValue(GESTURE_SPECIFIC) as Gesture).fingers.single().motions.first()
                    as GestureFingerMotion.Press).position,
        )
    }

    private suspend fun insertScenarioWithExpression() {
        val groupId = Identifier(tempId = 1L)
        val eventId = Identifier(tempId = 10L)
        val conditionA = newCondition(Identifier(tempId = 100L), eventId, CONDITION_A, priority = 0, LINK_A)
        val conditionB = newCondition(Identifier(tempId = 101L), eventId, CONDITION_B, priority = 1, LINK_B)
        val conditionC = newCondition(Identifier(tempId = 102L), eventId, CONDITION_C, priority = 2, LINK_C)

        val event = Event(
            id = eventId,
            groupId = groupId,
            name = "Event",
            enabledOnStart = true,
            actions = listOf(
                newClick(Identifier(tempId = 200L), eventId, CLICK_FIRST_DETECTED, 0, ConditionTarget.FirstDetected),
                newClick(Identifier(tempId = 201L), eventId, CLICK_SPECIFIC, 1, ConditionTarget.Specific(conditionB.id)),
                Gesture(
                    id = Identifier(tempId = 202L),
                    eventId = eventId,
                    name = GESTURE_SPECIFIC,
                    priority = 2,
                    fingers = listOf(
                        GestureFinger(
                            id = Identifier(tempId = 300L),
                            startTimeMs = 0L,
                            motions = listOf(
                                GestureFingerMotion.Press(
                                    id = Identifier(tempId = 400L),
                                    position = Position.Condition(ConditionTarget.Specific(conditionC.id)),
                                    offset = Position.Coordinates(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)),
                                ),
                                GestureFingerMotion.Release(id = Identifier(tempId = 401L)),
                            ),
                        ),
                    ),
                ),
            ),
            conditions = listOf(conditionA, conditionB, conditionC),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0L,
            priority = 0,
        )

        val success = dataSource.updateScenario(
            scenario = scenario,
            eventGroups = listOf(
                EventGroup(
                    id = groupId,
                    scenarioId = scenario.id,
                    name = "Group",
                    enabledOnStart = true,
                    priority = 0,
                    events = listOf(event),
                ),
            ),
            counters = emptyList(),
            onImageConditionsRemoved = {},
        )
        assertTrue(success)
    }

    private fun newCondition(id: Identifier, eventId: Identifier, name: String, priority: Int, link: ConditionLink) =
        ScreenCondition.Image(
            id = id,
            eventId = eventId,
            name = name,
            threshold = 5,
            shouldBeDetected = true,
            priority = priority,
            path = "$name.png",
            area = Rect(1, 2, 3, 4),
            detectionType = 1,
            link = link,
        )

    private fun newClick(id: Identifier, eventId: Identifier, name: String, priority: Int, target: ConditionTarget) =
        Click(
            id = id,
            eventId = eventId,
            name = name,
            priority = priority,
            pressDuration = 1L,
            position = Position.Condition(target),
            offset = null,
        )

    private fun encodeThenDecode(backupScenario: SmartBackupScenario): SmartScenarioBackup {
        val outputStream = ByteArrayOutputStream()
        codec.encode(SmartScenarioBackup(DATABASE_VERSION, SCREEN_WIDTH, SCREEN_HEIGHT, backupScenario), outputStream)

        return checkNotNull(codec.decode(outputStream.toByteArray().inputStream()).backupOrNull())
    }
}
