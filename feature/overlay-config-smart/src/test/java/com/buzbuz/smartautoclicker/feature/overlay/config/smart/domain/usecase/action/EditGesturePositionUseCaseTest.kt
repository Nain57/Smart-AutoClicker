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
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        every { mockEditionState.getEditedEvent() } returns screenEvent(AND)

        assertTrue(useCase.isConditionSelectionRequired())
    }

    @Test
    fun `condition selection is not required with the OR operator`() {
        every { mockEditionState.getEditedEvent() } returns screenEvent(OR)

        assertFalse(useCase.isConditionSelectionRequired())
    }

    @Test
    fun `condition selection is not required without edited event`() {
        every { mockEditionState.getEditedEvent() } returns null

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
        val position = Position.Condition(conditionId = Identifier(id = 1L))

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
        assertEquals(zero, useCase.getOffsetCoordinates(Position.Condition(conditionId = null)))
    }

    @Test
    fun `screen center is the middle of the display`() {
        assertEquals(
            Position.Coordinates(x = CoordinatesValue.Literal(540), y = CoordinatesValue.Literal(1200)),
            useCase.getScreenCenter(),
        )
    }

    private fun screenEvent(operator: Int) = testEvent(
        id = Identifier(id = 2L),
        name = "Event",
        conditionOperator = operator,
        priority = 0,
        keepDetecting = false,
        cooldownMs = 0,
    )
}
