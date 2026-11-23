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
