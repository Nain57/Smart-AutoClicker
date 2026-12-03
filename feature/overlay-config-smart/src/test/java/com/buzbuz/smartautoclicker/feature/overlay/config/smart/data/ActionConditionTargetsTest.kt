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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.data

import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ActionConditionTargetsTest {

    @Test
    fun `click targets come from its position and its offset`() {
        val click = click(position = specific(CONDITION_ID), offset = specific(OTHER_CONDITION_ID))

        assertEquals(setOf(CONDITION_ID, OTHER_CONDITION_ID), click.getTargetedConditionIds())
    }

    @Test
    fun `gesture targets come from the positions and offsets of all motions`() {
        val gesture = gesture(
            GestureFingerMotion.Press(MOTION_ID, position = specific(CONDITION_ID), offset = coordinates()),
            GestureFingerMotion.Move(MOTION_ID, position = coordinates(), offset = specific(OTHER_CONDITION_ID),
                durationMs = 10L),
            GestureFingerMotion.Release(MOTION_ID),
        )

        assertEquals(setOf(CONDITION_ID, OTHER_CONDITION_ID), gesture.getTargetedConditionIds())
    }

    @Test
    fun `first detected and coordinates are not specific targets`() {
        val click = click(position = Position.Condition(ConditionTarget.FirstDetected), offset = coordinates())

        assertTrue(click.getTargetedConditionIds().isEmpty())
        assertEquals(listOf(ConditionTarget.FirstDetected), click.getConditionTargets())
    }

    @Test
    fun `actions without condition targets are always valid`() {
        assertTrue(pause().areConditionTargetsValidIn(emptyList()))
        assertTrue(click(position = coordinates(), offset = coordinates()).areConditionTargetsValidIn(emptyList()))
    }

    @Test
    fun `first detected target requires a condition that can be targeted`() {
        val click = click(position = Position.Condition(ConditionTarget.FirstDetected))

        assertTrue(click.areConditionTargetsValidIn(listOf(condition(CONDITION_ID))))
        assertFalse(click.areConditionTargetsValidIn(listOf(condition(CONDITION_ID, detected = false))))
        assertFalse(click.areConditionTargetsValidIn(emptyList()))
    }

    @Test
    fun `offset on an absent or missing condition is invalid`() {
        val conditions = listOf(condition(CONDITION_ID), condition(OTHER_CONDITION_ID, detected = false))

        assertTrue(click(coordinates(), offset = specific(CONDITION_ID)).areConditionTargetsValidIn(conditions))
        assertFalse(click(coordinates(), offset = specific(OTHER_CONDITION_ID)).areConditionTargetsValidIn(conditions))
        assertFalse(click(coordinates(), offset = specific(MISSING_CONDITION_ID)).areConditionTargetsValidIn(conditions))
    }

    @Test
    fun `gesture motion on an absent condition is invalid`() {
        val gesture = gesture(
            GestureFingerMotion.Press(MOTION_ID, position = specific(OTHER_CONDITION_ID), offset = coordinates()),
            GestureFingerMotion.Release(MOTION_ID),
        )

        assertFalse(gesture.areConditionTargetsValidIn(listOf(condition(OTHER_CONDITION_ID, detected = false))))
        assertTrue(gesture.areConditionTargetsValidIn(listOf(condition(OTHER_CONDITION_ID))))
    }

    @Test
    fun `change counter targets come from its condition operand`() {
        assertEquals(setOf(CONDITION_ID), changeCounter(ConditionTarget.Specific(CONDITION_ID)).getTargetedConditionIds())
        assertEquals(
            listOf(ConditionTarget.FirstDetected),
            changeCounter(ConditionTarget.FirstDetected).getConditionTargets(),
        )
        assertTrue(changeCounter(ConditionTarget.FirstDetected).getTargetedConditionIds().isEmpty())
        assertTrue(changeCounter(target = null).getConditionTargets().isEmpty())
        assertTrue(changeCounter(CounterOperationValue.Number(1.0)).getConditionTargets().isEmpty())
    }

    @Test
    fun `change counter on first detected requires a condition that can be targeted`() {
        val changeCounter = changeCounter(ConditionTarget.FirstDetected)

        assertTrue(changeCounter.areConditionTargetsValidIn(listOf(condition(CONDITION_ID))))
        assertFalse(changeCounter.areConditionTargetsValidIn(listOf(condition(CONDITION_ID, detected = false))))
        assertFalse(changeCounter.areConditionTargetsValidIn(emptyList()))
    }

    @Test
    fun `change counter on a specific condition requires it to be targetable`() {
        val conditions = listOf(condition(CONDITION_ID), condition(OTHER_CONDITION_ID, detected = false))

        assertTrue(changeCounter(ConditionTarget.Specific(CONDITION_ID)).areConditionTargetsValidIn(conditions))
        assertFalse(changeCounter(ConditionTarget.Specific(OTHER_CONDITION_ID)).areConditionTargetsValidIn(conditions))
        assertFalse(changeCounter(ConditionTarget.Specific(MISSING_CONDITION_ID)).areConditionTargetsValidIn(conditions))
    }

    private fun specific(conditionId: Identifier) = Position.Condition(ConditionTarget.Specific(conditionId))

    private fun coordinates() = Position.Coordinates(CoordinatesValue.Literal(10), CoordinatesValue.Literal(20))

    private fun click(position: Position?, offset: Position? = null) = Click(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "click",
        priority = 0,
        pressDuration = 100L,
        position = position,
        offset = offset,
    )

    private fun gesture(vararg motions: GestureFingerMotion) = Gesture(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "gesture",
        priority = 0,
        fingers = listOf(GestureFinger(id = FINGER_ID, startTimeMs = 0L, motions = motions.toList())),
    )

    private fun changeCounter(target: ConditionTarget?) =
        changeCounter(CounterOperationValue.Condition(target, CounterOperationValue.Condition.PositionType.CONDITION_LEFT))

    private fun changeCounter(operationValue: CounterOperationValue) = ChangeCounter(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "change counter",
        priority = 0,
        counterName = "counter",
        operation = ChangeCounter.OperationType.SET,
        operationValue = operationValue,
    )

    private fun pause() = Pause(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = "pause",
        priority = 0,
        pauseDuration = 100L,
    )

    private fun condition(id: Identifier, detected: Boolean = true) = ScreenCondition.Color(
        id = id,
        eventId = EVENT_ID,
        name = "condition",
        threshold = 10,
        shouldBeDetected = detected,
        priority = 0,
        color = 0xFF0000,
        detectionArea = Rect(0, 0, 10, 10),
    )

    private companion object {
        val EVENT_ID = Identifier(databaseId = 10L)
        val ACTION_ID = Identifier(databaseId = 1L)
        val FINGER_ID = Identifier(databaseId = 2L)
        val MOTION_ID = Identifier(databaseId = 3L)
        val CONDITION_ID = Identifier(databaseId = 50L)
        val OTHER_CONDITION_ID = Identifier(databaseId = 51L)
        val MISSING_CONDITION_ID = Identifier(databaseId = 52L)
    }
}
