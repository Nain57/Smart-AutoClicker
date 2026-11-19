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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testLinkedCondition

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class EditConditionExpressionUseCaseTest {

    private var conditions: List<Condition>? = null

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var useCase: EditConditionExpressionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getEditedEventConditions<Condition>() } answers { conditions }
        every { mockEditionRepository.updateEditedEventConditions(any()) } answers { conditions = firstArg() }
        useCase = EditConditionExpressionUseCase(mockEditionRepository)
    }

    @Test
    fun `start parentheses are opened before the first condition`() {
        conditions = listOf(testLinkedCondition(1L), testLinkedCondition(2L))

        useCase.setStartParentheses(2)

        assertEquals(ConditionLink(AND, openingParentheses = 2, closingParentheses = 0), links()[0])
        assertEquals(ConditionLink(), links()[1])
    }

    @Test
    fun `end parentheses are closed after the last condition`() {
        conditions = listOf(testLinkedCondition(1L), testLinkedCondition(2L))

        useCase.setEndParentheses(3)

        assertEquals(ConditionLink(), links()[0])
        assertEquals(ConditionLink(AND, openingParentheses = 0, closingParentheses = 3), links()[1])
    }

    @Test
    fun `connector is split between the conditions around it`() {
        conditions = listOf(testLinkedCondition(1L), testLinkedCondition(2L), testLinkedCondition(3L))

        useCase.setConnector(index = 1, closing = 1, operator = OR, opening = 2)

        assertEquals(
            listOf(
                ConditionLink(),
                ConditionLink(AND, openingParentheses = 0, closingParentheses = 1),
                ConditionLink(OR, openingParentheses = 2, closingParentheses = 0),
            ),
            links(),
        )
    }

    @Test
    fun `connector after the last condition is ignored`() {
        conditions = listOf(testLinkedCondition(1L), testLinkedCondition(2L))

        useCase.setConnector(index = 1, closing = 1, operator = OR, opening = 1)

        verify(exactly = 0) { mockEditionRepository.updateEditedEventConditions(any()) }
    }

    @Test
    fun `unchanged links are not updated`() {
        conditions = listOf(testLinkedCondition(1L, opening = 1), testLinkedCondition(2L, closing = 1))

        useCase.setStartParentheses(1)
        useCase.setAllOperators(AND)

        verify(exactly = 0) { mockEditionRepository.updateEditedEventConditions(any()) }
    }

    @Test
    fun `all operators are set, keeping the parentheses`() {
        conditions = listOf(
            testLinkedCondition(1L, opening = 1),
            testLinkedCondition(2L, closing = 1),
            testLinkedCondition(3L, operator = AND),
        )

        useCase.setAllOperators(OR)

        assertEquals(
            listOf(
                ConditionLink(OR, openingParentheses = 1, closingParentheses = 0),
                ConditionLink(OR, openingParentheses = 0, closingParentheses = 1),
                ConditionLink(OR, openingParentheses = 0, closingParentheses = 0),
            ),
            links(),
        )
    }

    @Test
    fun `nothing is updated without conditions`() {
        conditions = null
        useCase.setStartParentheses(1)

        conditions = emptyList()
        useCase.setEndParentheses(1)

        verify(exactly = 0) { mockEditionRepository.updateEditedEventConditions(any()) }
    }

    @Test
    fun `common operator ignores the first condition`() {
        assertEquals(OR, listOf(testLinkedCondition(1L, AND), testLinkedCondition(2L, OR)).getCommonOperator())
        assertNull(
            listOf(testLinkedCondition(1L), testLinkedCondition(2L, OR), testLinkedCondition(3L, AND))
                .getCommonOperator()
        )
    }

    @Test
    fun `common operator of a single condition is the one stored on it`() {
        assertEquals(OR, listOf(testLinkedCondition(1L, OR)).getCommonOperator())
        assertEquals(AND, emptyList<Condition>().getCommonOperator())
    }

    private fun links(): List<ConditionLink> =
        conditions!!.map { it.link }
}
