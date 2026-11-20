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

import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionExpressionToken
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionExpressionValidity
import com.buzbuz.smartautoclicker.core.domain.model.condition.toConditionExpressionTokens
import com.buzbuz.smartautoclicker.core.domain.model.condition.validateConditionExpression
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionConnectorUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionError
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ConditionExpressionUiToken

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import javax.inject.Inject

/** Creates the [ConditionExpressionUiState] of a list of conditions. */
class GetConditionExpressionUseCase @Inject constructor(
    editionRepository: EditionRepository,
) {

    /** The expression of the conditions of the edited event. Null while there is no edited event. */
    val editedEventExpression: Flow<ConditionExpressionUiState?> =
        editionRepository.editionState.editedEventConditionsState
            .map { state -> state.value?.let(::invoke) }

    operator fun invoke(conditions: List<Condition>): ConditionExpressionUiState {
        val validity = conditions.validateConditionExpression()
        val errorConnectorIndex = validity.getErrorConnectorIndex()

        return ConditionExpressionUiState(
            tokens = conditions
                .toConditionExpressionTokens(showImplicitParentheses = true)
                .map { token -> token.toUiToken() },
            connectors = conditions.toConnectors(errorConnectorIndex),
            error = validity.toError(conditions),
        )
    }

    private fun ConditionExpressionToken.toUiToken(): ConditionExpressionUiToken =
        when (this) {
            is ConditionExpressionToken.OpeningParenthesis -> ConditionExpressionUiToken.OpeningParenthesis(isImplicit)
            is ConditionExpressionToken.ClosingParenthesis -> ConditionExpressionUiToken.ClosingParenthesis(isImplicit)
            is ConditionExpressionToken.Operator -> ConditionExpressionUiToken.Operator(operator)
            is ConditionExpressionToken.Operand -> ConditionExpressionUiToken.Operand(conditionIndex, condition.name)
        }

    /** The connectors are the start, one between each pair of conditions, then the end. */
    private fun List<Condition>.toConnectors(errorConnectorIndex: Int?): List<ConditionConnectorUiState> {
        if (isEmpty()) return emptyList()

        return buildList {
            add(
                ConditionConnectorUiState.Start(
                    openingParentheses = this@toConnectors.first().link.openingParentheses,
                    isInError = errorConnectorIndex == 0,
                )
            )

            for (index in 0 until this@toConnectors.lastIndex) {
                val next = this@toConnectors[index + 1].link
                add(
                    ConditionConnectorUiState.Between(
                        index = index,
                        closingParentheses = this@toConnectors[index].link.closingParentheses,
                        operator = next.operator,
                        openingParentheses = next.openingParentheses,
                        isInError = errorConnectorIndex == index + 1,
                    )
                )
            }

            add(
                ConditionConnectorUiState.End(
                    closingParentheses = this@toConnectors.last().link.closingParentheses,
                    isInError = errorConnectorIndex == this@toConnectors.size,
                )
            )
        }
    }

    /** The connector before the condition at index i is at index i, the one after it at index i + 1. */
    private fun ConditionExpressionValidity.getErrorConnectorIndex(): Int? =
        when (this) {
            ConditionExpressionValidity.Valid,
            ConditionExpressionValidity.Empty -> null

            is ConditionExpressionValidity.ParenthesesCountOutOfRange -> when (side) {
                ConditionExpressionValidity.ParenthesesSide.OPENING -> conditionIndex
                ConditionExpressionValidity.ParenthesesSide.CLOSING -> conditionIndex + 1
            }

            is ConditionExpressionValidity.UnopenedClosingParenthesis -> conditionIndex + 1
            is ConditionExpressionValidity.UnclosedOpeningParentheses -> conditionIndex
        }

    private fun ConditionExpressionValidity.toError(conditions: List<Condition>): ConditionExpressionError? =
        when (this) {
            ConditionExpressionValidity.Valid,
            ConditionExpressionValidity.Empty -> null

            is ConditionExpressionValidity.ParenthesesCountOutOfRange ->
                ConditionExpressionError.TooManyParentheses(conditionIndex, conditions[conditionIndex].name, side)

            is ConditionExpressionValidity.UnopenedClosingParenthesis ->
                ConditionExpressionError.UnopenedClosingParenthesis(conditionIndex, conditions[conditionIndex].name)

            is ConditionExpressionValidity.UnclosedOpeningParentheses ->
                ConditionExpressionError.UnclosedOpeningParentheses(conditionIndex, conditions[conditionIndex].name, count)
        }
}
