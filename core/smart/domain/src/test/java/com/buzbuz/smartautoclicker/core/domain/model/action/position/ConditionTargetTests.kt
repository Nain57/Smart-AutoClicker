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
package com.buzbuz.smartautoclicker.core.domain.model.action.position

import android.graphics.Rect
import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue.Literal
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ConditionTargetTests {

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
    private val absent = color(2L, shouldBeDetected = false, link = ConditionLink(operator = AND))
    private val trigger = TriggerCondition.OnBroadcastReceived(
        id = Identifier(databaseId = 3L),
        eventId = eventId,
        name = "Broadcast",
        priority = 0,
        intentAction = "action",
        link = ConditionLink(operator = OR),
    )
    private val conditions = listOf(visible, absent, trigger)

    private fun specific(condition: Condition) = ConditionTarget.Specific(condition.id)
    private fun specific(databaseId: Long) = ConditionTarget.Specific(Identifier(databaseId = databaseId))

    private fun click(position: Position?, offset: Position? = null) = Click(
        id = Identifier(databaseId = 10L),
        eventId = eventId,
        name = "Click",
        priority = 0,
        pressDuration = 1L,
        position = position,
        offset = offset,
    )

    private fun gesture(position: Position, offset: Position = coordinates) = Gesture(
        id = Identifier(databaseId = 11L),
        eventId = eventId,
        name = "Gesture",
        priority = 0,
        fingers = listOf(
            GestureFinger(
                id = Identifier(databaseId = 12L),
                startTimeMs = 0L,
                motions = listOf(
                    GestureFingerMotion.Press(Identifier(databaseId = 13L), position, offset),
                    GestureFingerMotion.Release(Identifier(databaseId = 14L)),
                ),
            )
        ),
    )

    @Suppress("DEPRECATION")
    private fun event(actions: List<Action>, conditions: List<Condition> = this.conditions) = Event(
        id = eventId,
        groupId = Identifier(databaseId = 100L),
        name = "Event",
        conditionOperator = AND,
        enabledOnStart = true,
        actions = actions,
        conditions = conditions,
        keepDetecting = false,
        cooldownMs = 0L,
        priority = 0,
    )

    private val coordinates = Position.Coordinates(Literal(1), Literal(1))

    @Test
    fun `target validity`() {
        assertTrue(ConditionTarget.FirstDetected.isValidIn(conditions))
        assertTrue(ConditionTarget.FirstDetected.isValidIn(emptyList()))
        assertTrue(specific(visible).isValidIn(conditions))
        assertFalse(specific(absent).isValidIn(conditions))
        assertFalse(specific(trigger).isValidIn(conditions))
        assertFalse(specific(42L).isValidIn(conditions))
    }

    @Test
    fun `only visible screen conditions can be targeted`() {
        assertTrue(visible.canBeTargeted())
        assertFalse(absent.canBeTargeted())
        assertFalse(trigger.canBeTargeted())
    }

    @Test
    fun `positions not on a condition are always valid`() {
        assertTrue(coordinates.isConditionTargetValidIn(emptyList()))
        assertTrue((null as Position?).isConditionTargetValidIn(emptyList()))
    }

    @Test
    fun `click target validity checks the position and the offset`() {
        assertTrue(click(Position.Condition(ConditionTarget.FirstDetected)).isClickOnConditionValid(conditions))
        assertTrue(click(Position.Condition(specific(visible))).isClickOnConditionValid(conditions))
        assertFalse(click(Position.Condition(specific(absent))).isClickOnConditionValid(conditions))
        assertFalse(click(coordinates, Position.Condition(specific(42L))).isClickOnConditionValid(conditions))
    }

    @Test
    fun `gesture target validity checks the motions positions and offsets`() {
        assertTrue(gesture(Position.Condition(specific(visible))).areConditionTargetsValid(conditions))
        assertFalse(gesture(Position.Condition(specific(trigger))).areConditionTargetsValid(conditions))
        assertFalse(gesture(coordinates, Position.Condition(specific(absent))).areConditionTargetsValid(conditions))
    }

    @Test
    fun `click on a condition is no longer restricted to AND events`() {
        assertTrue(event(listOf(click(Position.Condition(ConditionTarget.FirstDetected)))).isComplete())
        assertTrue(event(listOf(click(Position.Condition(specific(visible))))).isComplete())
    }

    @Test
    fun `event with an invalid target is incomplete`() {
        assertFalse(event(listOf(click(Position.Condition(specific(absent))))).isComplete())
        assertFalse(event(listOf(gesture(Position.Condition(specific(42L))))).isComplete())
    }

    @Test
    fun `event with an invalid expression is incomplete`() {
        val unbalanced = listOf(visible.copy(link = ConditionLink(openingParentheses = 1)), trigger)
        assertFalse(event(listOf(click(coordinates)), unbalanced).isComplete())
    }

    @Test
    @Suppress("DEPRECATION")
    fun `deprecated nullable id bridge round trips`() {
        assertEquals(ConditionTarget.FirstDetected, Position.Condition(conditionId = null).target)
        assertNull(Position.Condition(ConditionTarget.FirstDetected).conditionId)
        assertEquals(specific(visible), Position.Condition(visible.id).target)
        assertEquals(visible.id, Position.Condition(specific(visible)).conditionId)
    }
}
