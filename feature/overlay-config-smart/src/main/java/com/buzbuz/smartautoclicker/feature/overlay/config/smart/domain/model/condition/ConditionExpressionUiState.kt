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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition

import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionExpressionValidity

/**
 * The conditions expression of an event, such as `((A OR B) AND C) OR D`.
 *
 * @param tokens the elements of the expression text. Contains the implicit parentheses showing how AND binds tighter
 * than OR when the expression is valid.
 * @param connectors the start of the expression, the connectors between each pair of consecutive conditions, then the
 * end of the expression. Empty when there is no conditions.
 * @param error the first problem found in the expression, null if it is valid.
 */
data class ConditionExpressionUiState(
    val tokens: List<ConditionExpressionUiToken>,
    val connectors: List<ConditionConnectorUiState>,
    val error: ConditionExpressionError?,
) {
    val isValid: Boolean
        get() = error == null
}

/** An element of the text of a conditions expression. */
sealed interface ConditionExpressionUiToken {

    /** @param isImplicit true if the parenthesis isn't stored, only showing the AND precedence. */
    data class OpeningParenthesis(val isImplicit: Boolean) : ConditionExpressionUiToken

    /** @param isImplicit true if the parenthesis isn't stored, only showing the AND precedence. */
    data class ClosingParenthesis(val isImplicit: Boolean) : ConditionExpressionUiToken

    data class Operator(@param:ConditionOperator val operator: Int) : ConditionExpressionUiToken

    data class Operand(val conditionIndex: Int, val name: String) : ConditionExpressionUiToken
}

/** A connector of the conditions expression, displayed as a pill between the conditions. */
sealed interface ConditionConnectorUiState {

    val isInError: Boolean

    /** The parentheses opened before the first condition. */
    data class Start(
        val openingParentheses: Int,
        override val isInError: Boolean,
    ) : ConditionConnectorUiState

    /**
     * The connector between the conditions at [index] and [index] + 1.
     *
     * @param closingParentheses the parentheses closed after the condition at [index].
     * @param operator the operator joining both conditions.
     * @param openingParentheses the parentheses opened before the condition at [index] + 1.
     */
    data class Between(
        val index: Int,
        val closingParentheses: Int,
        @param:ConditionOperator val operator: Int,
        val openingParentheses: Int,
        override val isInError: Boolean,
    ) : ConditionConnectorUiState

    /** The parentheses closed after the last condition. */
    data class End(
        val closingParentheses: Int,
        override val isInError: Boolean,
    ) : ConditionConnectorUiState
}

/** The problem making a conditions expression invalid, with the index and name of the condition where it is. */
sealed interface ConditionExpressionError {

    val conditionIndex: Int
    val conditionName: String

    /** More parentheses than allowed on a [side] of the condition. */
    data class TooManyParentheses(
        override val conditionIndex: Int,
        override val conditionName: String,
        val side: ConditionExpressionValidity.ParenthesesSide,
    ) : ConditionExpressionError

    /** A parenthesis closed after the condition while none is open. */
    data class UnopenedClosingParenthesis(
        override val conditionIndex: Int,
        override val conditionName: String,
    ) : ConditionExpressionError

    /** [count] parentheses, the first one opened before the condition, are never closed. */
    data class UnclosedOpeningParentheses(
        override val conditionIndex: Int,
        override val conditionName: String,
        val count: Int,
    ) : ConditionExpressionError
}
