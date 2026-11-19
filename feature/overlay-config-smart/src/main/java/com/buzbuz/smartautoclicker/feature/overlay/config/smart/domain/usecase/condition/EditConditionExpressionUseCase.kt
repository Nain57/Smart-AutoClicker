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
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import javax.inject.Inject

/** Edition of the conditions expression of the edited event: the operators and parentheses between its conditions. */
class EditConditionExpressionUseCase @Inject constructor(
    private val editionRepository: EditionRepository,
) {

    /** Set the number of parentheses opened before the first condition. */
    fun setStartParentheses(opening: Int) {
        updateLinks { conditions ->
            conditions.withLink(0) { link -> link.copy(openingParentheses = opening) }
        }
    }

    /**
     * Set the connector between the conditions at [index] and [index] + 1.
     *
     * @param closing the number of parentheses closed after the condition at [index].
     * @param operator the operator joining both conditions.
     * @param opening the number of parentheses opened before the condition at [index] + 1.
     */
    fun setConnector(index: Int, closing: Int, @ConditionOperator operator: Int, opening: Int) {
        updateLinks { conditions ->
            if (index + 1 !in conditions.indices) return@updateLinks conditions

            conditions
                .withLink(index) { link -> link.copy(closingParentheses = closing) }
                .withLink(index + 1) { link -> link.copy(operator = operator, openingParentheses = opening) }
        }
    }

    /** Set the number of parentheses closed after the last condition. */
    fun setEndParentheses(closing: Int) {
        updateLinks { conditions ->
            conditions.withLink(conditions.lastIndex) { link -> link.copy(closingParentheses = closing) }
        }
    }

    /**
     * Set the same operator between all conditions, keeping the parentheses. It is also set on the first condition,
     * where it is ignored, for the next new conditions to use it.
     */
    fun setAllOperators(@ConditionOperator operator: Int) {
        updateLinks { conditions ->
            conditions.map { condition ->
                if (condition.link.operator == operator) condition
                else condition.copyWithLink(condition.link.copy(operator = operator))
            }
        }
    }

    private fun updateLinks(transform: (List<Condition>) -> List<Condition>) {
        val conditions = editionRepository.editionState.getEditedEventConditions<Condition>() ?: return
        if (conditions.isEmpty()) return

        val newConditions = transform(conditions)
        if (newConditions != conditions) editionRepository.updateEditedEventConditions(newConditions)
    }

    private fun List<Condition>.withLink(index: Int, transform: (ConditionLink) -> ConditionLink): List<Condition> {
        val condition = getOrNull(index) ?: return this
        val newLink = transform(condition.link)
        if (newLink == condition.link) return this

        return toMutableList().apply { set(index, condition.copyWithLink(newLink)) }
    }
}

/**
 * @return the operator used between all conditions, null if they are mixed. With a single condition, the one stored
 * on it, used for the next new conditions.
 */
internal fun List<Condition>.getCommonOperator(): Int? {
    if (size <= 1) return firstOrNull()?.link?.operator ?: AND
    return drop(1).map { it.link.operator }.distinct().singleOrNull()
}
