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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references

import android.os.Build

import androidx.test.ext.junit.runners.AndroidJUnit4

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference

import android.util.Log

import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ReplaceMissingScreenConditionReferenceUseCaseTest {

    private lateinit var useCase: ReplaceMissingScreenConditionReferenceUseCase

    private val missingRef = MissingCopyReference.ScreenConditionReference("Old Condition", conditionId = OLD_CONDITION_ID)
    private val replacement = mockk<ScreenCondition.Image>(relaxed = true) {
        every { id } returns REPLACEMENT_CONDITION_ID
    }

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.e(any(), any()) } returns 0
        useCase = ReplaceMissingScreenConditionReferenceUseCase()
    }

    // region Click action replacement

    @Test
    fun `replace click condition id with replacement condition id`() {
        val click = click(clickOnConditionId = OLD_CONDITION_ID)

        val result = useCase(click, missingRef, replacement) as Click
        assertEquals(REPLACEMENT_CONDITION_ID, result.getClickOnConditionId())
    }

    @Test
    fun `click with non-matching condition id returns null`() {
        val click = click(clickOnConditionId = Identifier(databaseId = 999L))

        assertNull(useCase(click, missingRef, replacement))
    }

    @Test
    fun `click on user selected position returns null`() {
        val click = Click(
            id = ACTION_ID,
            eventId = EVENT_ID,
            priority = 0,
            position = literalPosition(),
            pressDuration = 100L,
        )

        assertNull(useCase(click, missingRef, replacement))
    }

    // endregion

    // region Gesture action replacement

    @Test
    fun `replace condition id in gesture press position`() {
        val action = gesture(finger(pressMotion(Position.Condition(ConditionTarget.Specific(OLD_CONDITION_ID)))))

        val result = useCase(action, missingRef, replacement) as Gesture
        val updatedPosition = (result.fingers[0].motions[0] as GestureFingerMotion.Press).position as Position.Condition
        assertEquals(ConditionTarget.Specific(REPLACEMENT_CONDITION_ID), updatedPosition.target)
    }

    @Test
    fun `replace condition id in gesture move position`() {
        val action = gesture(finger(
            pressMotion(literalPosition()),
            moveMotion(Position.Condition(ConditionTarget.Specific(OLD_CONDITION_ID))),
        ))

        val result = useCase(action, missingRef, replacement) as Gesture
        val updatedPosition = (result.fingers[0].motions[1] as GestureFingerMotion.Move).position as Position.Condition
        assertEquals(ConditionTarget.Specific(REPLACEMENT_CONDITION_ID), updatedPosition.target)
    }

    @Test
    fun `replace condition id in gesture press offset`() {
        val action = gesture(finger(pressMotion(
            position = literalPosition(),
            offset = Position.Condition(ConditionTarget.Specific(OLD_CONDITION_ID)),
        )))

        val result = useCase(action, missingRef, replacement) as Gesture
        val updatedOffset = (result.fingers[0].motions[0] as GestureFingerMotion.Press).offset as Position.Condition
        assertEquals(ConditionTarget.Specific(REPLACEMENT_CONDITION_ID), updatedOffset.target)
    }

    @Test
    fun `replace condition id in gesture move offset`() {
        val action = gesture(finger(
            pressMotion(literalPosition()),
            moveMotion(position = literalPosition(), offset = Position.Condition(ConditionTarget.Specific(OLD_CONDITION_ID))),
            releaseMotion(),
        ))

        val result = useCase(action, missingRef, replacement) as Gesture
        val updatedOffset = (result.fingers[0].motions[1] as GestureFingerMotion.Move).offset as Position.Condition
        assertEquals(ConditionTarget.Specific(REPLACEMENT_CONDITION_ID), updatedOffset.target)
    }

    @Test
    fun `replace condition id in every finger of the gesture`() {
        val action = gesture(
            finger(pressMotion(Position.Condition(ConditionTarget.Specific(OLD_CONDITION_ID)))),
            finger(pressMotion(Position.Condition(ConditionTarget.Specific(OLD_CONDITION_ID)))),
        )

        val result = useCase(action, missingRef, replacement) as Gesture
        result.fingers.forEach { finger ->
            val updatedPosition = (finger.motions[0] as GestureFingerMotion.Press).position as Position.Condition
            assertEquals(ConditionTarget.Specific(REPLACEMENT_CONDITION_ID), updatedPosition.target)
        }
    }

    @Test
    fun `gesture with non-matching condition id and coordinates is unchanged`() {
        val action = gesture(finger(
            pressMotion(Position.Condition(ConditionTarget.Specific(Identifier(databaseId = 999L)))),
            moveMotion(Position.Coordinates(CoordinatesValue.Counter("counter"), CoordinatesValue.Literal(0))),
            waitMotion(),
            releaseMotion(),
        ))

        assertEquals(action, useCase(action, missingRef, replacement))
    }

    // endregion

    // region ChangeCounter action replacement

    @Test
    fun `replace condition id in change counter condition value`() {
        val action = changeCounter(
            CounterOperationValue.Condition(
                ConditionTarget.Specific(OLD_CONDITION_ID),
                CounterOperationValue.Condition.PositionType.CONDITION_TOP,
            )
        )

        val result = useCase(action, missingRef, replacement) as ChangeCounter
        assertEquals(
            CounterOperationValue.Condition(
                ConditionTarget.Specific(REPLACEMENT_CONDITION_ID),
                CounterOperationValue.Condition.PositionType.CONDITION_TOP,
            ),
            result.operationValue,
        )
    }

    @Test
    fun `change counter with non-matching condition value returns null`() {
        val action = changeCounter(
            CounterOperationValue.Condition(
                ConditionTarget.Specific(Identifier(databaseId = 999L)),
                CounterOperationValue.Condition.PositionType.CONDITION_TOP,
            )
        )

        assertNull(useCase(action, missingRef, replacement))
    }

    @Test
    fun `change counter on first detected condition returns null`() {
        val action = changeCounter(
            CounterOperationValue.Condition(
                ConditionTarget.FirstDetected,
                CounterOperationValue.Condition.PositionType.CONDITION_TOP,
            )
        )

        assertNull(useCase(action, missingRef, replacement))
    }

    @Test
    fun `change counter with number value returns null`() {
        val action = changeCounter(CounterOperationValue.Number(3.0))

        assertNull(useCase(action, missingRef, replacement))
    }

    // endregion

    @Test
    fun `unsupported action type returns null`() {
        val pause = mockk<Pause>(relaxed = true)

        assertNull(useCase(pause, missingRef, replacement))
    }

    private fun changeCounter(operationValue: CounterOperationValue) = ChangeCounter(
        id = ACTION_ID,
        eventId = EVENT_ID,
        priority = 0,
        counterName = "counter",
        operation = ChangeCounter.OperationType.SET,
        operationValue = operationValue,
    )

    private fun gesture(vararg fingers: GestureFinger) = Gesture(
        id = ACTION_ID,
        eventId = EVENT_ID,
        priority = 0,
        fingers = fingers.toList(),
    )

    private fun finger(vararg motions: GestureFingerMotion) = GestureFinger(
        id = Identifier(databaseId = 50L),
        startTimeMs = 0L,
        motions = motions.toList(),
    )

    private fun literalPosition() = Position.Coordinates(
        CoordinatesValue.Literal(100), CoordinatesValue.Literal(200),
    )

    private fun pressMotion(position: Position, offset: Position = NO_OFFSET) = GestureFingerMotion.Press(
        id = Identifier(databaseId = 51L),
        position = position,
        offset = offset,
    )

    private fun moveMotion(position: Position, offset: Position = NO_OFFSET) = GestureFingerMotion.Move(
        id = Identifier(databaseId = 52L),
        position = position,
        offset = offset,
        durationMs = 100L,
    )

    private fun waitMotion() = GestureFingerMotion.Wait(
        id = Identifier(databaseId = 53L),
        durationMs = 100L,
    )

    private fun releaseMotion() = GestureFingerMotion.Release(
        id = Identifier(databaseId = 54L),
    )

    private fun click(clickOnConditionId: Identifier) = Click(
        id = ACTION_ID,
        eventId = EVENT_ID,
        priority = 0,
        position = Position.Condition(ConditionTarget.Specific(clickOnConditionId)),
        pressDuration = 100L,
    )

    private companion object {
        val ACTION_ID = Identifier(databaseId = 1L)
        val EVENT_ID = Identifier(databaseId = 10L)
        val OLD_CONDITION_ID = Identifier(databaseId = 100L)
        val REPLACEMENT_CONDITION_ID = Identifier(databaseId = 200L)
        val NO_OFFSET = Position.Coordinates(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0))
    }
}
