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

import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetGesturePositionUiStateUseCaseTest {

    private lateinit var getScreenConditionUiItem: GetScreenConditionUiItemUseCase
    private lateinit var useCase: GetGesturePositionUiStateUseCase

    @Before
    fun setUp() {
        getScreenConditionUiItem = GetScreenConditionUiItemUseCase(RuntimeEnvironment.getApplication())
        useCase = GetGesturePositionUiStateUseCase(getScreenConditionUiItem)
    }

    @Test
    fun `missing position is displayed as empty coordinates`() {
        assertEquals(
            GesturePositionUiState.Coordinates(x = "", y = ""),
            useCase(position = null, conditionOperator = AND, eventConditions = emptyList()),
        )
    }

    @Test
    fun `coordinates display literals and counter references`() {
        val position = Position.Coordinates(x = CoordinatesValue.Literal(540), y = CoordinatesValue.Counter("offset"))

        assertEquals(
            GesturePositionUiState.Coordinates(x = "540", y = "{offset}"),
            useCase(position, conditionOperator = AND, eventConditions = emptyList()),
        )
    }

    @Test
    fun `selected condition is displayed with the AND operator`() {
        val condition = imageCondition()

        assertEquals(
            GesturePositionUiState.OnCondition(
                condition = getScreenConditionUiItem(condition),
                isConditionSelectable = true,
                inError = false,
            ),
            useCase(Position.Condition(condition.id), conditionOperator = AND, eventConditions = listOf(condition)),
        )
    }

    @Test
    fun `missing selected condition is in error with the AND operator`() {
        val state = useCase(
            Position.Condition(Identifier(id = 99L)),
            conditionOperator = AND,
            eventConditions = listOf(imageCondition()),
        ) as GesturePositionUiState.OnCondition

        assertNull(state.condition)
        assertTrue(state.isConditionSelectable)
        assertTrue(state.inError)
    }

    @Test
    fun `no selected condition is in error with the AND operator`() {
        val state = useCase(
            Position.Condition(conditionId = null),
            conditionOperator = AND,
            eventConditions = listOf(imageCondition()),
        ) as GesturePositionUiState.OnCondition

        assertTrue(state.inError)
    }

    @Test
    fun `first detected condition is clicked with the OR operator`() {
        val condition = imageCondition()

        assertEquals(
            GesturePositionUiState.OnCondition(condition = null, isConditionSelectable = false, inError = false),
            useCase(Position.Condition(condition.id), conditionOperator = OR, eventConditions = listOf(condition)),
        )
    }

    @Test
    fun `condition position is in error without event conditions`() {
        val state = useCase(
            Position.Condition(conditionId = null),
            conditionOperator = OR,
            eventConditions = emptyList(),
        ) as GesturePositionUiState.OnCondition

        assertFalse(state.isConditionSelectable)
        assertTrue(state.inError)
    }

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 7L),
        eventId = Identifier(id = 2L),
        name = "Condition",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        path = "/path",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )
}
