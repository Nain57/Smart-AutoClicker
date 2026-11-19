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

import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator

/** The maximum number of parentheses a single side of a connector can hold in a valid expression. */
const val MAX_CONDITION_PARENTHESES = 3

/**
 * The part of the conditions expression stored on a condition.
 *
 * The connector between two consecutive conditions Cₖ and Cₖ₊₁ is made of Cₖ.[closingParentheses],
 * Cₖ₊₁.[operator] and Cₖ₊₁.[openingParentheses]. The [openingParentheses] of the first condition are the start of the
 * expression, and the [closingParentheses] of the last condition are its end.
 *
 * @param operator the operator joining the previous condition to this one. Ignored on the first condition.
 * @param openingParentheses the number of parentheses opened before this condition.
 * @param closingParentheses the number of parentheses closed after this condition.
 */
data class ConditionLink(
    @param:ConditionOperator val operator: Int = AND,
    val openingParentheses: Int = 0,
    val closingParentheses: Int = 0,
)
