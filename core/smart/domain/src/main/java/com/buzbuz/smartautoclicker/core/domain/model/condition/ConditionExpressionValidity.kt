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
package com.buzbuz.smartautoclicker.core.domain.model.condition

/** The result of the validation of a conditions expression, with the first problem found when reading it. */
sealed interface ConditionExpressionValidity {

    data object Valid : ConditionExpressionValidity

    /** There is no conditions. */
    data object Empty : ConditionExpressionValidity

    /**
     * A parentheses count is negative or above [MAX_CONDITION_PARENTHESES].
     *
     * @param conditionIndex the index of the condition holding the count.
     * @param side which count of the condition is out of range.
     */
    data class ParenthesesCountOutOfRange(
        val conditionIndex: Int,
        val side: ParenthesesSide,
    ) : ConditionExpressionValidity

    /**
     * A parenthesis is closed while none is open.
     *
     * @param conditionIndex the index of the condition closing the parenthesis.
     */
    data class UnopenedClosingParenthesis(
        val conditionIndex: Int,
    ) : ConditionExpressionValidity

    /**
     * Parentheses are still open at the end of the expression.
     *
     * @param conditionIndex the index of the condition opening the first parenthesis never closed.
     * @param count the number of parentheses never closed.
     */
    data class UnclosedOpeningParentheses(
        val conditionIndex: Int,
        val count: Int,
    ) : ConditionExpressionValidity

    enum class ParenthesesSide {
        OPENING,
        CLOSING,
    }
}

fun List<Condition>.isConditionExpressionValid(): Boolean =
    validateConditionExpression() == ConditionExpressionValidity.Valid

fun List<Condition>.validateConditionExpression(): ConditionExpressionValidity {
    if (isEmpty()) return ConditionExpressionValidity.Empty

    // Index of the condition opening each parenthesis currently open, innermost last.
    val openedBy = ArrayDeque<Int>()
    forEachIndexed { index, condition ->
        val link = condition.link

        if (link.openingParentheses !in 0..MAX_CONDITION_PARENTHESES) return ConditionExpressionValidity
            .ParenthesesCountOutOfRange(index, ConditionExpressionValidity.ParenthesesSide.OPENING)
        repeat(link.openingParentheses) { openedBy.addLast(index) }

        if (link.closingParentheses !in 0..MAX_CONDITION_PARENTHESES) return ConditionExpressionValidity
            .ParenthesesCountOutOfRange(index, ConditionExpressionValidity.ParenthesesSide.CLOSING)
        repeat(link.closingParentheses) {
            if (openedBy.removeLastOrNull() == null)
                return ConditionExpressionValidity.UnopenedClosingParenthesis(index)
        }
    }

    return if (openedBy.isEmpty()) ConditionExpressionValidity.Valid
    else ConditionExpressionValidity.UnclosedOpeningParentheses(openedBy.first(), openedBy.size)
}
