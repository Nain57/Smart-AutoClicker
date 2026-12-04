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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testLinkedCondition

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class EditGesturePositionUseCaseTest {

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()

    private lateinit var useCase: EditGesturePositionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockDisplayConfigManager.displayConfig } returns DisplayConfig(
            sizePx = Point(1080, 2400),
            orientation = 0,
            safeInsetTopPx = 0,
            roundedCorners = emptyMap(),
        )

        useCase = EditGesturePositionUseCase(mockEditionRepository, mockDisplayConfigManager)
    }

    @Test
    fun `condition selection is required with the AND operator`() {
        setConditions(testLinkedCondition(1L, AND), testLinkedCondition(2L, AND))

        assertTrue(useCase.isConditionSelectionRequired())
    }

    @Test
    fun `condition selection is required with mixed operators`() {
        setConditions(testLinkedCondition(1L, OR), testLinkedCondition(2L, OR), testLinkedCondition(3L, AND))

        assertTrue(useCase.isConditionSelectionRequired())
    }

    @Test
    fun `condition selection is required with a single condition`() {
        setConditions(testLinkedCondition(1L, OR))

        assertTrue(useCase.isConditionSelectionRequired())
    }

    @Test
    fun `condition selection is not required when all operators are OR`() {
        setConditions(testLinkedCondition(1L, AND), testLinkedCondition(2L, OR), testLinkedCondition(3L, OR))

        assertFalse(useCase.isConditionSelectionRequired())
    }

    @Test
    fun `x is replaced, keeping y`() {
        val position = Position.Coordinates(x = CoordinatesValue.Literal(1), y = CoordinatesValue.Counter("y"))

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Counter("x"), y = CoordinatesValue.Counter("y")),
            useCase.setX(position, CoordinatesValue.Counter("x")),
        )
    }

    @Test
    fun `y is replaced, keeping x`() {
        val position = Position.Coordinates(x = CoordinatesValue.Counter("x"), y = CoordinatesValue.Literal(1))

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Counter("x"), y = CoordinatesValue.Literal(42)),
            useCase.setY(position, CoordinatesValue.Literal(42)),
        )
    }

    @Test
    fun `setting a coordinate on a condition position switches to coordinates`() {
        val position = Position.Condition(ConditionTarget.Specific(Identifier(id = 1L)))

        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(10), y = CoordinatesValue.Literal(0)),
            useCase.setX(position, CoordinatesValue.Literal(10)),
        )
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(10)),
            useCase.setY(position, CoordinatesValue.Literal(10)),
        )
    }

    @Test
    fun `setting a coordinate without position defaults the other one to 0`() {
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(10), y = CoordinatesValue.Literal(0)),
            useCase.setX(null, CoordinatesValue.Literal(10)),
        )
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(10)),
            useCase.setY(null, CoordinatesValue.Literal(10)),
        )
    }

    @Test
    fun `offset coordinates are kept`() {
        val offset = Position.Coordinates(x = CoordinatesValue.Literal(-5), y = CoordinatesValue.Counter("dy"))

        assertEquals(offset, useCase.getOffsetCoordinates(offset))
    }

    @Test
    fun `missing offset or offset on a condition is at 0`() {
        val zero = Position.Coordinates(x = CoordinatesValue.Literal(0), y = CoordinatesValue.Literal(0))

        assertEquals(zero, useCase.getOffsetCoordinates(null))
        assertEquals(zero, useCase.getOffsetCoordinates(Position.Condition(ConditionTarget.FirstDetected)))
    }

    @Test
    fun `screen center is the middle of the display`() {
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(540), y = CoordinatesValue.Literal(1200)),
            useCase.getScreenCenter(),
        )
    }

    @Test
    fun `targeted condition is the specific one`() {
        val target = colorCondition(2L)
        setScreenConditions(colorCondition(1L), target)

        assertEquals(target, useCase.getTargetedCondition(onCondition(ConditionTarget.Specific(target.id))))
    }

    @Test
    fun `targeted condition is unknown if it can't be detected`() {
        val target = colorCondition(1L, detected = false)
        setScreenConditions(target)

        assertNull(useCase.getTargetedCondition(onCondition(ConditionTarget.Specific(target.id))))
    }

    @Test
    fun `first detected condition is unknown, even when only one can be detected`() {
        setScreenConditions(colorCondition(1L, detected = false), colorCondition(2L))

        assertNull(useCase.getTargetedCondition(onCondition(ConditionTarget.FirstDetected)))
    }

    @Test
    fun `no condition is targeted by coordinates`() {
        setScreenConditions(colorCondition(1L))

        assertNull(useCase.getTargetedCondition(useCase.getScreenCenter()))
        assertNull(useCase.getTargetedCondition(null))
    }

    private fun setConditions(vararg conditions: Condition) {
        every { mockEditionState.getEditedEventConditions<Condition>() } returns conditions.toList()
    }

    private fun setScreenConditions(vararg conditions: ScreenCondition) {
        every { mockEditionState.getEditedEventScreenConditions() } returns conditions.toList()
    }

    private fun onCondition(target: ConditionTarget) =
        Position.Condition(target)

    private fun colorCondition(id: Long, detected: Boolean = true) = ScreenCondition.Color(
        id = Identifier(databaseId = id),
        eventId = Identifier(databaseId = 10L),
        name = "C$id",
        threshold = 10,
        shouldBeDetected = detected,
        priority = 0,
        color = 0xFF0000,
        detectionArea = Rect(0, 0, 10, 10),
    )
}
