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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter

import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue.Condition.PositionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterOperandUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.counter.ConditionPositionTypeDropdownItem

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class CounterOperandUseCaseTest {

    private val mockEditionState: IEditionState = mockk()
    private val mockEditionRepository: EditionRepository = mockk()

    private lateinit var getScreenConditionUiItem: GetScreenConditionUiItemUseCase
    private lateinit var useCase: CounterOperandUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getCounter(any()) } returns null
        every { mockEditionState.getCounter(COUNTER.counterName) } returns COUNTER

        getScreenConditionUiItem = GetScreenConditionUiItemUseCase(RuntimeEnvironment.getApplication())
        useCase = CounterOperandUseCase(mockEditionRepository, getScreenConditionUiItem)
    }

    @Test
    fun `operand type change uses the default value of the new type`() {
        assertEquals(
            CounterOperationValue.Number(0.0),
            useCase.changeOperandType(CounterOperationValue.Counter("Score"), CounterOperandType.STATIC),
        )
        assertEquals(
            CounterOperationValue.Counter(""),
            useCase.changeOperandType(CounterOperationValue.Number(12.0), CounterOperandType.COUNTER),
        )
        assertEquals(
            CounterOperationValue.Condition(
                target = null,
                positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
            ),
            useCase.changeOperandType(CounterOperationValue.Number(12.0), CounterOperandType.CONDITION),
        )
    }

    @Test
    fun `same operand type keeps the current value`() {
        assertNull(useCase.changeOperandType(CounterOperationValue.Number(12.0), CounterOperandType.STATIC))
        assertNull(useCase.changeOperandType(CounterOperationValue.Counter("Score"), CounterOperandType.COUNTER))
        assertNull(
            useCase.changeOperandType(
                CounterOperationValue.Condition(
                    target = ConditionTarget.Specific(Identifier(id = 1L)),
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_TOP,
                ),
                CounterOperandType.CONDITION,
            )
        )
    }

    @Test
    fun `static operand is displayed with its value`() {
        assertEquals(
            CounterOperandUiItem.StaticValue(12.5),
            useCase.toUiOperand(CounterOperationValue.Number(12.5)),
        )
    }

    @Test
    fun `counter operand is displayed with the counter of the scenario`() {
        assertEquals(
            CounterOperandUiItem.CounterValue(COUNTER),
            useCase.toUiOperand(CounterOperationValue.Counter(COUNTER.counterName)),
        )
    }

    @Test
    fun `unknown counter operand is displayed without counter`() {
        assertEquals(
            CounterOperandUiItem.CounterValue(null),
            useCase.toUiOperand(CounterOperationValue.Counter("Unknown")),
        )
    }

    @Test
    fun `condition operand is displayed with its available condition`() {
        val condition = colorCondition()

        assertEquals(
            CounterOperandUiItem.ConditionValue(
                condition = getScreenConditionUiItem(condition),
                isFirstDetected = false,
                positionType = ConditionPositionTypeDropdownItem(PositionType.CONDITION_TOP),
                hasAvailableConditions = true,
            ),
            useCase.toUiOperand(
                CounterOperationValue.Condition(
                    target = ConditionTarget.Specific(condition.id),
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_TOP,
                ),
                availableConditions = listOf(condition),
            ),
        )
    }

    @Test
    fun `condition operand without available conditions is displayed without condition`() {
        assertEquals(
            CounterOperandUiItem.ConditionValue(
                condition = null,
                isFirstDetected = false,
                positionType = ConditionPositionTypeDropdownItem(PositionType.CONDITION_CENTER_X),
                hasAvailableConditions = false,
            ),
            useCase.toUiOperand(
                CounterOperationValue.Condition(
                    target = ConditionTarget.Specific(Identifier(id = 1L)),
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_CENTER_X,
                ),
            ),
        )
    }

    @Test
    fun `first detected condition operand is displayed as first detected`() {
        assertEquals(
            CounterOperandUiItem.ConditionValue(
                condition = null,
                isFirstDetected = true,
                positionType = ConditionPositionTypeDropdownItem(PositionType.CONDITION_LEFT),
                hasAvailableConditions = true,
            ),
            useCase.toUiOperand(
                CounterOperationValue.Condition(
                    target = ConditionTarget.FirstDetected,
                    positionType = CounterOperationValue.Condition.PositionType.CONDITION_LEFT,
                ),
                availableConditions = listOf(colorCondition()),
            ),
        )
    }

    private fun colorCondition() = ScreenCondition.Color(
        id = Identifier(id = 1L),
        eventId = Identifier(id = 2L),
        name = "Color",
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        color = 0xFFFF0000.toInt(),
        detectionArea = Rect(0, 0, 1, 1),
    )
}

private val COUNTER = Counter(counterName = "Score", defaultValue = 3.0, scenarioId = Identifier(id = 5L))
