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
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionExpressionValidity.ParenthesesSide
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionError
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiToken
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testLinkedCondition

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GetConditionExpressionUseCaseTest {

    private val conditionsStateFlow = MutableStateFlow(EditedListState<Condition>(null, emptyList(), false, false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var useCase: GetConditionExpressionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedEventConditionsState } returns conditionsStateFlow
        useCase = GetConditionExpressionUseCase(mockEditionRepository)
    }

    @Test
    fun `no conditions have no connectors nor error`() {
        val expression = useCase(emptyList())

        assertEquals(emptyList<ConditionConnectorUiState>(), expression.connectors)
        assertNull(expression.error)
    }

    @Test
    fun `connectors are the start, between each pair of conditions, and the end`() {
        // (C1 OR C2) AND C3
        val expression = useCase(
            listOf(
                testLinkedCondition(1L, opening = 1),
                testLinkedCondition(2L, operator = OR, closing = 1),
                testLinkedCondition(3L, operator = AND),
            )
        )

        assertEquals(
            listOf(
                ConditionConnectorUiState.Start(openingParentheses = 1, isInError = false),
                ConditionConnectorUiState.Between(0, closingParentheses = 0, operator = OR, openingParentheses = 0, isInError = false),
                ConditionConnectorUiState.Between(1, closingParentheses = 1, operator = AND, openingParentheses = 0, isInError = false),
                ConditionConnectorUiState.End(closingParentheses = 0, isInError = false),
            ),
            expression.connectors,
        )
        assertTrue(expression.isValid)
    }

    @Test
    fun `tokens show the implicit parentheses of a valid expression`() {
        val expression = useCase(
            listOf(testLinkedCondition(1L), testLinkedCondition(2L, OR), testLinkedCondition(3L, AND))
        )

        assertEquals(
            listOf(
                ConditionExpressionUiToken.Operand(0, "C1"),
                ConditionExpressionUiToken.Operator(OR),
                ConditionExpressionUiToken.OpeningParenthesis(isImplicit = true),
                ConditionExpressionUiToken.Operand(1, "C2"),
                ConditionExpressionUiToken.Operator(AND),
                ConditionExpressionUiToken.Operand(2, "C3"),
                ConditionExpressionUiToken.ClosingParenthesis(isImplicit = true),
            ),
            expression.tokens,
        )
    }

    @Test
    fun `unclosed parenthesis is reported on the connector opening it`() {
        val expression = useCase(listOf(testLinkedCondition(1L), testLinkedCondition(2L, opening = 1)))

        assertEquals(ConditionExpressionError.UnclosedOpeningParentheses(1, "C2", count = 1), expression.error)
        assertEquals(listOf(false, true, false), expression.connectors.map { it.isInError })
    }

    @Test
    fun `unopened closing parenthesis is reported on the connector closing it`() {
        val expression = useCase(listOf(testLinkedCondition(1L, closing = 1), testLinkedCondition(2L)))

        assertEquals(ConditionExpressionError.UnopenedClosingParenthesis(0, "C1"), expression.error)
        assertEquals(listOf(false, true, false), expression.connectors.map { it.isInError })
    }

    @Test
    fun `too many parentheses are reported on their side of the condition`() {
        val opening = useCase(listOf(testLinkedCondition(1L, opening = 4, closing = 4)))
        assertEquals(ConditionExpressionError.TooManyParentheses(0, "C1", ParenthesesSide.OPENING), opening.error)
        assertEquals(listOf(true, false), opening.connectors.map { it.isInError })

        val closing = useCase(listOf(testLinkedCondition(1L, opening = 1), testLinkedCondition(2L, closing = 4)))
        assertEquals(ConditionExpressionError.TooManyParentheses(1, "C2", ParenthesesSide.CLOSING), closing.error)
        assertEquals(listOf(false, false, true), closing.connectors.map { it.isInError })
    }

    @Test
    fun `edited event expression follows the edited conditions`() = runTest {
        assertNull(useCase.editedEventExpression.first())

        conditionsStateFlow.value = EditedListState(
            value = listOf(testLinkedCondition(1L), testLinkedCondition(2L, OR)),
            itemValidity = listOf(true, true),
            hasChanged = true,
            canBeSaved = true,
        )

        val expression = useCase.editedEventExpression.first()!!
        assertEquals(3, expression.tokens.size)
        assertEquals(3, expression.connectors.size)
    }
}
