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
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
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
            useCase(position = null, eventConditions = emptyList()),
        )
    }

    @Test
    fun `coordinates display literals and counter references`() {
        val position = Position.Coordinates(x = CoordinatesValue.Literal(540), y = CoordinatesValue.Counter("offset"))

        assertEquals(
            GesturePositionUiState.Coordinates(x = "540", y = "{offset}"),
            useCase(position, eventConditions = emptyList()),
        )
    }

    @Test
    fun `specific condition is displayed`() {
        val condition = imageCondition()

        assertEquals(
            GesturePositionUiState.OnCondition(
                condition = getScreenConditionUiItem(condition),
                isFirstDetected = false,
                inError = false,
            ),
            useCase(specific(condition.id), eventConditions = listOf(condition)),
        )
    }

    @Test
    fun `missing specific condition is in error`() {
        val state = useCase(
            specific(Identifier(id = 99L)),
            eventConditions = listOf(imageCondition()),
        ) as GesturePositionUiState.OnCondition

        assertNull(state.condition)
        assertFalse(state.isFirstDetected)
        assertTrue(state.inError)
    }

    @Test
    fun `absent specific condition is in error`() {
        val condition = imageCondition(shouldBeDetected = false)
        val state = useCase(
            specific(condition.id),
            eventConditions = listOf(condition),
        ) as GesturePositionUiState.OnCondition

        assertNull(state.condition)
        assertTrue(state.inError)
    }

    @Test
    fun `first detected condition is displayed`() {
        val condition = imageCondition()

        assertEquals(
            GesturePositionUiState.OnCondition(condition = null, isFirstDetected = true, inError = false),
            useCase(Position.Condition(ConditionTarget.FirstDetected), eventConditions = listOf(condition)),
        )
    }

    @Test
    fun `first detected condition is in error without detected event conditions`() {
        val state = useCase(
            Position.Condition(ConditionTarget.FirstDetected),
            eventConditions = listOf(imageCondition(shouldBeDetected = false)),
        ) as GesturePositionUiState.OnCondition

        assertTrue(state.isFirstDetected)
        assertTrue(state.inError)
    }

    private fun specific(id: Identifier) = Position.Condition(ConditionTarget.Specific(id))

    private fun imageCondition(shouldBeDetected: Boolean = true) = ScreenCondition.Image(
        id = Identifier(id = 7L),
        eventId = Identifier(id = 2L),
        name = "Condition",
        threshold = 4,
        shouldBeDetected = shouldBeDetected,
        priority = 0,
        path = "/path",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )
}
