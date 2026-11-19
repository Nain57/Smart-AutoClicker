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

import com.buzbuz.smartautoclicker.core.domain.model.OR

/** The tree of a conditions expression, built from the [ConditionLink] of each condition. */
sealed interface ConditionExpression {

    data class Leaf(val condition: Condition) : ConditionExpression

    /** All [operands] must be fulfilled. Contains at least two operands. */
    data class And(val operands: List<ConditionExpression>) : ConditionExpression

    /** At least one of the [operands] must be fulfilled. Contains at least two operands. */
    data class Or(val operands: List<ConditionExpression>) : ConditionExpression

    /**
     * Evaluate this expression from left to right. A condition that can't change the result anymore is not verified.
     *
     * @param isFulfilled verify a condition.
     *
     * @return true if the expression is fulfilled, false if not.
     */
    suspend fun evaluate(isFulfilled: suspend (Condition) -> Boolean): Boolean =
        when (this) {
            is Leaf -> isFulfilled(condition)
            is And -> operands.allFulfilled(isFulfilled)
            is Or -> operands.anyFulfilled(isFulfilled)
        }
}

/**
 * Parse this list of conditions into an expression, AND binding tighter than OR.
 *
 * @return the expression, or null if the list is not a valid expression (see [validateConditionExpression]).
 */
fun List<Condition>.toConditionExpression(): ConditionExpression? =
    if (isConditionExpressionValid()) parseConditionSyntax()?.toConditionExpression(this)
    else null

private suspend fun List<ConditionExpression>.allFulfilled(isFulfilled: suspend (Condition) -> Boolean): Boolean {
    for (operand in this) if (!operand.evaluate(isFulfilled)) return false
    return true
}

private suspend fun List<ConditionExpression>.anyFulfilled(isFulfilled: suspend (Condition) -> Boolean): Boolean {
    for (operand in this) if (operand.evaluate(isFulfilled)) return true
    return false
}

private fun ConditionSyntax.toConditionExpression(conditions: List<Condition>): ConditionExpression =
    when (this) {
        is ConditionSyntax.Leaf -> ConditionExpression.Leaf(conditions[index])
        is ConditionSyntax.Group -> content.toConditionExpression(conditions)
        is ConditionSyntax.And -> ConditionExpression.And(operands.map { it.toConditionExpression(conditions) })
        is ConditionSyntax.Or -> ConditionExpression.Or(operands.map { it.toConditionExpression(conditions) })
    }

/** The syntax tree of an expression, keeping the explicit parentheses as [Group]. */
internal sealed interface ConditionSyntax {
    data class Leaf(val index: Int) : ConditionSyntax
    data class Group(val content: ConditionSyntax) : ConditionSyntax
    data class And(val operands: List<ConditionSyntax>) : ConditionSyntax
    data class Or(val operands: List<ConditionSyntax>) : ConditionSyntax
}

/** @return the syntax tree of this list, or null if its parentheses are not balanced. */
internal fun List<Condition>.parseConditionSyntax(): ConditionSyntax? {
    if (isEmpty()) return null
    return ConditionSyntaxParser(toSyntaxTokens()).parse()
}

private sealed interface SyntaxToken {
    data object Open : SyntaxToken
    data object Close : SyntaxToken
    data object And : SyntaxToken
    data object Or : SyntaxToken
    data class Operand(val index: Int) : SyntaxToken
}

private fun List<Condition>.toSyntaxTokens(): List<SyntaxToken> = buildList {
    this@toSyntaxTokens.forEachIndexed { index, condition ->
        if (index > 0) add(if (condition.link.operator == OR) SyntaxToken.Or else SyntaxToken.And)
        repeat(condition.link.openingParentheses) { add(SyntaxToken.Open) }
        add(SyntaxToken.Operand(index))
        repeat(condition.link.closingParentheses) { add(SyntaxToken.Close) }
    }
}

/**
 * Recursive descent parser for:
 * ```
 * or     := and (OR and)*
 * and    := factor (AND factor)*
 * factor := operand | '(' or ')'
 * ```
 */
private class ConditionSyntaxParser(private val tokens: List<SyntaxToken>) {

    private var position = 0

    fun parse(): ConditionSyntax? {
        val result = parseOr() ?: return null
        return if (position == tokens.size) result else null
    }

    private fun parseOr(): ConditionSyntax? =
        parseSequence(SyntaxToken.Or, ::parseAnd, ConditionSyntax::Or)

    private fun parseAnd(): ConditionSyntax? =
        parseSequence(SyntaxToken.And, ::parseFactor, ConditionSyntax::And)

    private inline fun parseSequence(
        separator: SyntaxToken,
        parseOperand: () -> ConditionSyntax?,
        build: (List<ConditionSyntax>) -> ConditionSyntax,
    ): ConditionSyntax? {
        val first = parseOperand() ?: return null
        if (tokens.getOrNull(position) != separator) return first

        val operands = mutableListOf(first)
        while (tokens.getOrNull(position) == separator) {
            position++
            operands.add(parseOperand() ?: return null)
        }
        return build(operands)
    }

    private fun parseFactor(): ConditionSyntax? =
        when (val token = tokens.getOrNull(position++)) {
            is SyntaxToken.Operand -> ConditionSyntax.Leaf(token.index)
            SyntaxToken.Open -> {
                val content = parseOr()
                if (content == null || tokens.getOrNull(position++) != SyntaxToken.Close) null
                else ConditionSyntax.Group(content)
            }
            else -> null
        }
}
