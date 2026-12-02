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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events

import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.removeConditionMergingLinks
import com.buzbuz.smartautoclicker.core.domain.model.condition.withLinksByPosition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.base.ListEditor

import kotlinx.coroutines.flow.StateFlow

/**
 * Editor for the conditions of the edited event, keeping the conditions expression structure in place: the links of
 * the conditions (operators and parentheses) are positional.
 */
internal class ConditionsEditor(
    onListUpdated: (List<Condition>) -> Unit,
    parentItem: StateFlow<Event?>,
) : ListEditor<Condition, Event>(
    onListUpdated = onListUpdated,
    canBeEmpty = false,
    parentItem = parentItem,
) {

    /**
     * A new condition is added without parentheses: those it may have, such as from a copied condition, are
     * meaningless at its new position. Inserted before a condition, it takes the operator of the connector it splits,
     * staying at the level of that connector. Added at the end, it takes the operator of the last condition.
     */
    override fun prepareNewItem(item: Condition, items: List<Condition>, index: Int): Condition {
        val operator = items.getOrNull(index)?.link?.operator
            ?: items.lastOrNull()?.link?.operator
            ?: item.link.operator
        val newLink = ConditionLink(operator = operator)
        if (item.link == newLink) return item

        return item.copyWithLink(newLink)
    }

    /** Merge the connectors around the removed condition, the parentheses only around it cancelling out. */
    override fun removeItemAt(items: List<Condition>, index: Int): List<Condition> =
        items.removeConditionMergingLinks(index)

    /**
     * Update the order of the conditions. Only the conditions move: each position keeps the link it had before.
     * @param conditions the conditions, ordered by their new order.
     */
    fun updateOrder(conditions: List<Condition>) {
        val previousOrder = editedList.value ?: return
        updateList(conditions.withLinksByPosition(previousOrder))
    }
}
