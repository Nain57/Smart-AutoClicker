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

import com.buzbuz.smartautoclicker.core.domain.internal.condition.ConditionSyntax
import com.buzbuz.smartautoclicker.core.domain.internal.condition.parseConditionSyntax
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.OR

/** An element of a displayed conditions expression. */
sealed interface ConditionExpressionToken {

    /**
     * @param conditionIndex the index of the condition this parenthesis is stored on, or null if it is implicit.
     */
    data class OpeningParenthesis(val conditionIndex: Int?) : ConditionExpressionToken {
        val isImplicit: Boolean get() = conditionIndex == null
    }

    /**
     * @param conditionIndex the index of the condition this parenthesis is stored on, or null if it is implicit.
     */
    data class ClosingParenthesis(val conditionIndex: Int?) : ConditionExpressionToken {
        val isImplicit: Boolean get() = conditionIndex == null
    }

    /** @param conditionIndex the index of the condition this operator is stored on. */
    data class Operator(
        @param:ConditionOperator val operator: Int,
        val conditionIndex: Int,
    ) : ConditionExpressionToken

    data class Operand(val condition: Condition, val conditionIndex: Int) : ConditionExpressionToken
}

/**
 * Get the elements to display for this conditions expression.
 *
 * @param showImplicitParentheses true to add the parentheses showing how AND binds tighter than OR, false to keep
 * only the ones stored on the conditions. Ignored if the expression is not valid.
 */
fun List<Condition>.toConditionExpressionTokens(showImplicitParentheses: Boolean = false): List<ConditionExpressionToken> {
    if (showImplicitParentheses && isConditionExpressionValid()) {
        parseConditionSyntax()?.let { syntax ->
            return buildList { addSyntaxTokens(syntax, this@toConditionExpressionTokens) }
        }
    }

    return buildList {
        this@toConditionExpressionTokens.forEachIndexed { index, condition ->
            if (index > 0) add(ConditionExpressionToken.Operator(condition.link.normalizedOperator(), index))
            repeat(condition.link.openingParentheses) { add(ConditionExpressionToken.OpeningParenthesis(index)) }
            add(ConditionExpressionToken.Operand(condition, index))
            repeat(condition.link.closingParentheses) { add(ConditionExpressionToken.ClosingParenthesis(index)) }
        }
    }
}

/**
 * Get the text of this conditions expression, such as `((A OR B) AND C) OR D`.
 *
 * @param conditionText the text for a condition.
 * @param andText the text for the AND operator.
 * @param orText the text for the OR operator.
 * @param showImplicitParentheses see [toConditionExpressionTokens].
 */
fun List<Condition>.toConditionExpressionText(
    conditionText: (Condition) -> String,
    andText: String,
    orText: String,
    showImplicitParentheses: Boolean = false,
): String = buildString {
    toConditionExpressionTokens(showImplicitParentheses).forEach { token ->
        when (token) {
            is ConditionExpressionToken.OpeningParenthesis -> append('(')
            is ConditionExpressionToken.ClosingParenthesis -> append(')')
            is ConditionExpressionToken.Operator -> append(' ')
                .append(if (token.operator == OR) orText else andText)
                .append(' ')
            is ConditionExpressionToken.Operand -> append(conditionText(token.condition))
        }
    }
}

private fun ConditionLink.normalizedOperator(): Int =
    if (operator == OR) OR else AND

private fun MutableList<ConditionExpressionToken>.addSyntaxTokens(
    syntax: ConditionSyntax,
    conditions: List<Condition>,
) {
    when (syntax) {
        is ConditionSyntax.Leaf ->
            add(ConditionExpressionToken.Operand(conditions[syntax.index], syntax.index))

        is ConditionSyntax.Group -> {
            add(ConditionExpressionToken.OpeningParenthesis(syntax.firstConditionIndex()))
            addSyntaxTokens(syntax.content, conditions)
            add(ConditionExpressionToken.ClosingParenthesis(syntax.lastConditionIndex()))
        }

        is ConditionSyntax.And -> syntax.operands.forEachIndexed { index, operand ->
            if (index > 0) add(ConditionExpressionToken.Operator(AND, operand.firstConditionIndex()))
            addSyntaxTokens(operand, conditions)
        }

        // An AND sequence directly in an OR is the only grouping not written with parentheses.
        is ConditionSyntax.Or -> syntax.operands.forEachIndexed { index, operand ->
            if (index > 0) add(ConditionExpressionToken.Operator(OR, operand.firstConditionIndex()))
            if (operand is ConditionSyntax.And) {
                add(ConditionExpressionToken.OpeningParenthesis(null))
                addSyntaxTokens(operand, conditions)
                add(ConditionExpressionToken.ClosingParenthesis(null))
            } else {
                addSyntaxTokens(operand, conditions)
            }
        }
    }
}

private fun ConditionSyntax.firstConditionIndex(): Int =
    when (this) {
        is ConditionSyntax.Leaf -> index
        is ConditionSyntax.Group -> content.firstConditionIndex()
        is ConditionSyntax.And -> operands.first().firstConditionIndex()
        is ConditionSyntax.Or -> operands.first().firstConditionIndex()
    }

private fun ConditionSyntax.lastConditionIndex(): Int =
    when (this) {
        is ConditionSyntax.Leaf -> index
        is ConditionSyntax.Group -> content.lastConditionIndex()
        is ConditionSyntax.And -> operands.last().lastConditionIndex()
        is ConditionSyntax.Or -> operands.last().lastConditionIndex()
    }
