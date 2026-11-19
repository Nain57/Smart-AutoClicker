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

/**
 * Move a condition while keeping the expression structure in place: only the conditions move, each position keeps its
 * link.
 *
 * @return the new list, or this list if an index is out of bounds.
 */
fun List<Condition>.moveConditionKeepingLinks(from: Int, to: Int): List<Condition> {
    if (from !in indices || to !in indices) return this
    if (from == to) return this

    val moved = toMutableList()
    moved.add(to, moved.removeAt(from))
    return moved.withLinksByPosition(this)
}

/**
 * Apply the links of [previousOrder] to this list, by position. To be used after a reorder of the conditions, so the
 * expression structure stays in place and only the conditions move.
 */
fun List<Condition>.withLinksByPosition(previousOrder: List<Condition>): List<Condition> =
    mapIndexed { index, condition ->
        val link = previousOrder.getOrNull(index)?.link ?: return@mapIndexed condition
        if (condition.link == link) condition else condition.copyWithLink(link)
    }

/**
 * Remove a condition, merging the connector before it with the one after it. The parentheses that were only
 * surrounding the removed condition cancel out.
 *
 * The merged parentheses counts can exceed [MAX_CONDITION_PARENTHESES], making the expression invalid until the user
 * lowers them.
 *
 * @return the new list, or this list if the index is out of bounds.
 */
fun List<Condition>.removeConditionMergingLinks(index: Int): List<Condition> {
    if (index !in indices) return this
    if (size == 1) return emptyList()

    val removed = this[index].link
    val previous = getOrNull(index - 1)
    val next = getOrNull(index + 1)

    // Connector before the removed condition: the start of the expression for the first condition.
    val previousClosing = previous?.link?.closingParentheses ?: 0
    // Connector after the removed condition: the end of the expression for the last condition.
    val nextOpening = next?.link?.openingParentheses ?: 0

    val cancelled = minOf(removed.openingParentheses, removed.closingParentheses).coerceAtLeast(0)
    val mergedClosing = previousClosing + removed.closingParentheses - cancelled
    val mergedOpening = removed.openingParentheses - cancelled + nextOpening

    return buildList(size - 1) {
        this@removeConditionMergingLinks.forEachIndexed { i, condition ->
            when (i) {
                index - 1 -> add(condition.copyWithLink(condition.link.copy(closingParentheses = mergedClosing)))
                index + 1 -> add(
                    condition.copyWithLink(
                        condition.link.copy(operator = removed.operator, openingParentheses = mergedOpening)
                    )
                )
                index -> Unit
                else -> add(condition)
            }
        }
    }
}
