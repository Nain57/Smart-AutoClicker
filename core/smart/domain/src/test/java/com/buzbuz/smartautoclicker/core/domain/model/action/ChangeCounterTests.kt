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
package com.buzbuz.smartautoclicker.core.domain.model.action

import android.graphics.Rect
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ChangeCounterTests {

    private val eventId = Identifier(databaseId = 1L)

    private fun color(id: Long, shouldBeDetected: Boolean = true, link: ConditionLink = ConditionLink()) =
        ScreenCondition.Color(
            id = Identifier(databaseId = id),
            eventId = eventId,
            name = "Color $id",
            threshold = 0,
            shouldBeDetected = shouldBeDetected,
            priority = 0,
            color = 0,
            detectionArea = Rect(0, 0, 1, 1),
            link = link,
        )

    private val visible = color(1L)
    private val absent = color(2L, shouldBeDetected = false)
    private val trigger = TriggerCondition.OnBroadcastReceived(
        id = Identifier(databaseId = 3L),
        eventId = eventId,
        name = "Broadcast",
        priority = 0,
        source = BroadcastSource.RAW,
        intentAction = "action",
        link = ConditionLink(operator = OR),
    )
    private val conditions = listOf(visible, absent.copy(link = ConditionLink(operator = OR)), trigger)
    private val noTargetableConditions = listOf(absent, trigger)

    private fun changeCounter(operationValue: CounterOperationValue) = ChangeCounter(
        id = Identifier(databaseId = 10L),
        eventId = eventId,
        name = "Change counter",
        priority = 0,
        counterName = "Counter",
        operation = ChangeCounter.OperationType.SET,
        operationValue = operationValue,
    )

    private fun conditionOperand(target: ConditionTarget?) = changeCounter(
        CounterOperationValue.Condition(target, CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X)
    )

    private fun specific(condition: Condition) = ConditionTarget.Specific(condition.id)

    private fun event(action: Action, conditions: List<Condition> = this.conditions) = Event(
        id = eventId,
        groupId = Identifier(databaseId = 100L),
        name = "Event",
        enabledOnStart = true,
        actions = listOf(action),
        conditions = conditions,
        executionFlow = EventExecutionFlow.BREAK_FRAME,
        cooldownMs = 0L,
        priority = 0,
    )

    @Test
    fun `operand not on a condition is always valid`() {
        assertTrue(changeCounter(CounterOperationValue.Number(1.0)).isConditionOperandValidIn(emptyList()))
        assertTrue(changeCounter(CounterOperationValue.Counter("Other")).isConditionOperandValidIn(emptyList()))
    }

    @Test
    fun `operand without target is valid but incomplete`() {
        assertTrue(conditionOperand(null).isConditionOperandValidIn(conditions))
        assertFalse(conditionOperand(null).isComplete())
    }

    @Test
    fun `specific operand validity`() {
        assertTrue(conditionOperand(specific(visible)).isConditionOperandValidIn(conditions))
        assertFalse(conditionOperand(specific(absent)).isConditionOperandValidIn(conditions))
        assertFalse(conditionOperand(specific(trigger)).isConditionOperandValidIn(conditions))
        assertFalse(
            conditionOperand(ConditionTarget.Specific(Identifier(databaseId = 42L))).isConditionOperandValidIn(conditions)
        )
    }

    @Test
    fun `first detected operand needs a targetable condition`() {
        assertTrue(conditionOperand(ConditionTarget.FirstDetected).isConditionOperandValidIn(conditions))
        assertFalse(conditionOperand(ConditionTarget.FirstDetected).isConditionOperandValidIn(noTargetableConditions))
        assertFalse(conditionOperand(ConditionTarget.FirstDetected).isConditionOperandValidIn(emptyList()))
    }

    @Test
    fun `event completeness with a specific operand`() {
        assertTrue(event(conditionOperand(specific(visible))).isComplete())
        assertFalse(event(conditionOperand(specific(absent))).isComplete())
        assertFalse(event(conditionOperand(specific(trigger))).isComplete())
    }

    @Test
    fun `event completeness with a first detected operand`() {
        assertTrue(event(conditionOperand(ConditionTarget.FirstDetected)).isComplete())
        assertFalse(event(conditionOperand(ConditionTarget.FirstDetected), noTargetableConditions).isComplete())
    }

    @Test
    fun `event completeness with an operand not on a condition`() {
        assertTrue(event(changeCounter(CounterOperationValue.Number(1.0))).isComplete())
        assertTrue(event(changeCounter(CounterOperationValue.Number(1.0)), noTargetableConditions).isComplete())
    }
}
