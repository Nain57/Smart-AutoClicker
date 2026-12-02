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

import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.isConditionExpressionValid
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testLinkedCondition

import kotlinx.coroutines.flow.MutableStateFlow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ConditionsEditorTest {

    private val updatedLists = mutableListOf<List<Condition>>()
    private lateinit var editor: ConditionsEditor

    @Before
    fun setUp() {
        editor = ConditionsEditor(
            onListUpdated = { updatedLists.add(it) },
            parentItem = MutableStateFlow<Event?>(null),
        )
    }

    @Test
    fun `reorder keeps the links in place, only the conditions move`() {
        // (C1 OR C2) AND C3
        val c1 = testLinkedCondition(1L, opening = 1)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        val c3 = testLinkedCondition(3L, operator = AND)
        editor.startEdition(listOf(c1, c2, c3))

        editor.updateOrder(listOf(c3, c1, c2))

        val conditions = editor.editedList.value!!
        assertEquals(listOf(c3.id, c1.id, c2.id), conditions.map { it.id })
        assertEquals(listOf(c1.link, c2.link, c3.link), conditions.map { it.link })
        assertEquals(conditions, updatedLists.last())
    }

    @Test
    fun `deleting a condition merges the connectors around it`() {
        // ((C1 OR C2) AND C3) OR C4, deleting C3 gives ((C1 OR C2)) AND C4
        val c1 = testLinkedCondition(1L, opening = 2)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        val c3 = testLinkedCondition(3L, operator = AND, closing = 1)
        val c4 = testLinkedCondition(4L, operator = OR)
        editor.startEdition(listOf(c1, c2, c3, c4))

        editor.startItemEdition(c3)
        editor.deleteEditedItem()

        val conditions = editor.editedList.value!!
        assertEquals(listOf(c1.id, c2.id, c4.id), conditions.map { it.id })
        assertEquals(
            listOf(
                ConditionLink(AND, openingParentheses = 2, closingParentheses = 0),
                ConditionLink(OR, openingParentheses = 0, closingParentheses = 2),
                ConditionLink(AND, openingParentheses = 0, closingParentheses = 0),
            ),
            conditions.map { it.link },
        )
    }

    @Test
    fun `parentheses only around the deleted condition cancel out`() {
        // C1 AND (C2) OR C3, deleting C2 gives C1 AND C3
        val c1 = testLinkedCondition(1L)
        val c2 = testLinkedCondition(2L, operator = AND, opening = 1, closing = 1)
        val c3 = testLinkedCondition(3L, operator = OR)
        editor.startEdition(listOf(c1, c2, c3))

        editor.startItemEdition(c2)
        editor.deleteEditedItem()

        assertEquals(
            listOf(ConditionLink(AND, 0, 0), ConditionLink(AND, 0, 0)),
            editor.editedList.value!!.map { it.link },
        )
    }

    @Test
    fun `merged counts above the maximum are kept`() {
        val c1 = testLinkedCondition(1L, opening = 3)
        val c2 = testLinkedCondition(2L, opening = 2)
        val c3 = testLinkedCondition(3L, opening = 2, closing = 7)
        editor.startEdition(listOf(c1, c2, c3))

        editor.startItemEdition(c2)
        editor.deleteEditedItem()

        assertEquals(4, editor.editedList.value!![1].link.openingParentheses)
    }

    @Test
    fun `new condition is joined with the operator of the last condition`() {
        editor.startEdition(listOf(testLinkedCondition(1L, operator = OR), testLinkedCondition(2L, operator = OR)))

        editor.startItemEdition(testLinkedCondition(3L, operator = AND))
        editor.upsertEditedItem()

        assertEquals(OR, editor.editedList.value!!.last().link.operator)
    }

    @Test
    fun `new condition is added without parentheses`() {
        // (C1 OR C2), adding a copy of C1 gives (C1 OR C2) OR C3
        val c1 = testLinkedCondition(1L, opening = 1)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        editor.startEdition(listOf(c1, c2))

        editor.startItemEdition(testLinkedCondition(3L, opening = 1, closing = 2))
        editor.upsertEditedItem()

        val conditions = editor.editedList.value!!
        assertEquals(ConditionLink(OR, openingParentheses = 0, closingParentheses = 0), conditions.last().link)
        assertTrue(conditions.isConditionExpressionValid())
    }

    @Test
    fun `inserted condition takes the operator of the connector it splits`() {
        // (C1 OR C2) AND C3, inserting C4 after C2 gives (C1 OR C2) AND C4 AND C3
        val c1 = testLinkedCondition(1L, opening = 1)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        val c3 = testLinkedCondition(3L, operator = AND)
        editor.startEdition(listOf(c1, c2, c3))

        editor.startItemEdition(testLinkedCondition(4L, operator = OR, opening = 1, closing = 1), insertionIndex = 2)
        editor.upsertEditedItem()

        val conditions = editor.editedList.value!!
        assertEquals(listOf(1L, 2L, 4L, 3L), conditions.map { it.id.databaseId })
        assertEquals(listOf(c1.link, c2.link, ConditionLink(AND, 0, 0), c3.link), conditions.map { it.link })
        assertTrue(conditions.isConditionExpressionValid())
    }

    @Test
    fun `condition inserted inside parentheses stays in them`() {
        // (C1 OR C2) AND C3, inserting C4 after C1 gives (C1 OR C4 OR C2) AND C3
        val c1 = testLinkedCondition(1L, opening = 1)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        val c3 = testLinkedCondition(3L, operator = AND)
        editor.startEdition(listOf(c1, c2, c3))

        editor.startItemEdition(testLinkedCondition(4L), insertionIndex = 1)
        editor.upsertEditedItem()

        val conditions = editor.editedList.value!!
        assertEquals(listOf(1L, 4L, 2L, 3L), conditions.map { it.id.databaseId })
        assertEquals(ConditionLink(OR, 0, 0), conditions[1].link)
        assertTrue(conditions.isConditionExpressionValid())
    }

    @Test
    fun `first condition keeps its operator but not its parentheses`() {
        editor.startEdition(emptyList())

        editor.startItemEdition(testLinkedCondition(1L, operator = OR, opening = 2))
        editor.upsertEditedItem()

        assertEquals(ConditionLink(OR, 0, 0), editor.editedList.value!!.single().link)
    }

    @Test
    fun `reorder then delete keeps a valid expression`() {
        // (C1 OR C2) AND C3, moving C3 first gives (C3 OR C1) AND C2, deleting C1 gives (C3) OR C2
        val c1 = testLinkedCondition(1L, opening = 1)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        val c3 = testLinkedCondition(3L, operator = AND)
        editor.startEdition(listOf(c1, c2, c3))
        editor.updateOrder(listOf(c3, c1, c2))

        editor.startItemEdition(editor.editedList.value!![1])
        editor.deleteEditedItem()

        val conditions = editor.editedList.value!!
        assertEquals(listOf(c3.id, c2.id), conditions.map { it.id })
        assertEquals(listOf(ConditionLink(AND, 1, 1), ConditionLink(OR, 0, 0)), conditions.map { it.link })
        assertTrue(conditions.isConditionExpressionValid())
    }

    @Test
    fun `updated condition keeps its link`() {
        val c1 = testLinkedCondition(1L, opening = 1)
        val c2 = testLinkedCondition(2L, operator = OR, closing = 1)
        editor.startEdition(listOf(c1, c2))

        editor.startItemEdition(c2)
        editor.updateEditedItem(c2.copy(name = "renamed"))
        editor.upsertEditedItem()

        assertEquals(c2.link, editor.editedList.value!!.last().link)
    }
}
