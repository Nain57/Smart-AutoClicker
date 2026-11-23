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

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.OR

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ConditionExpressionTests {

    private fun condition(name: String, operator: Int = AND, open: Int = 0, close: Int = 0): Condition =
        TriggerCondition.OnBroadcastReceived(
            id = Identifier(databaseId = name.hashCode().toLong()),
            eventId = Identifier(databaseId = 1L),
            name = name,
            priority = 0,
            source = BroadcastSource.RAW,
            intentAction = "action",
            link = ConditionLink(operator = operator, openingParentheses = open, closingParentheses = close),
        )

    /** start=2, conn1=OR, conn2=`) AND`, conn3=`) OR`, end=0: `((A OR B) AND C) OR D`. */
    private val example = listOf(
        condition("A", open = 2),
        condition("B", operator = OR, close = 1),
        condition("C", operator = AND, close = 1),
        condition("D", operator = OR),
    )

    private fun List<Condition>.text(): String =
        toConditionExpressionText(conditionText = { it.name }, andText = "AND", orText = "OR")

    private suspend fun List<Condition>.evaluate(vararg fulfilled: String, verified: MutableList<String>? = null) =
        toConditionExpression()!!.evaluate { condition ->
            verified?.add(condition.name)
            condition.name in fulfilled
        }

    @Test
    fun `expression text`() {
        assertEquals("((A OR B) AND C) OR D", example.text())
    }

    @Test
    fun `valid expressions`() {
        assertTrue(example.isConditionExpressionValid())
        assertTrue(listOf(condition("A"), condition("B", OR)).isConditionExpressionValid())
        assertTrue(listOf(condition("A", open = 1, close = 1)).isConditionExpressionValid())
    }

    @Test
    fun `invalid expressions`() {
        assertFalse(emptyList<Condition>().isConditionExpressionValid())
        assertFalse(listOf(condition("A", open = 1), condition("B")).isConditionExpressionValid())
        assertFalse(listOf(condition("A", close = 1), condition("B", open = 1)).isConditionExpressionValid())
        assertFalse(listOf(condition("A", open = 4, close = 4)).isConditionExpressionValid())
        assertNull(listOf(condition("A", open = 1)).toConditionExpression())
    }

    @Test
    fun `AND binds tighter than OR`() {
        val conditions = listOf(condition("A"), condition("B", OR), condition("C", AND))
        assertEquals(
            ConditionExpression.Or(
                listOf(
                    ConditionExpression.Leaf(conditions[0]),
                    ConditionExpression.And(listOf(ConditionExpression.Leaf(conditions[1]), ConditionExpression.Leaf(conditions[2]))),
                )
            ),
            conditions.toConditionExpression(),
        )
    }

    @Test
    fun `parentheses override precedence`() = runTest {
        val conditions = listOf(condition("A", open = 1), condition("B", OR, close = 1), condition("C", AND))
        assertTrue(conditions.evaluate("A", "C"))
        assertFalse(conditions.evaluate("A"))
        assertFalse(conditions.evaluate("C"))
    }

    @Test
    fun `example evaluation`() = runTest {
        assertTrue(example.evaluate("D"))
        assertTrue(example.evaluate("B", "C"))
        assertFalse(example.evaluate("A", "B"))
        assertFalse(example.evaluate())
    }

    @Test
    fun `evaluation short circuits`() = runTest {
        val verified = mutableListOf<String>()
        example.evaluate("A", "C", verified = verified)
        assertEquals(listOf("A", "C"), verified)
    }

    @Test
    fun `move keeps the links in place`() {
        val moved = example.moveConditionKeepingLinks(from = 0, to = 3)

        assertEquals(listOf("B", "C", "D", "A"), moved.map { it.name })
        assertEquals(example.map { it.link }, moved.map { it.link })
        assertEquals("((B OR C) AND D) OR A", moved.text())
    }

    @Test
    fun `remove cancels the parentheses surrounding only the removed condition`() {
        val conditions = listOf(condition("A"), condition("B", OR, open = 1, close = 1), condition("C", AND))
        assertEquals("A OR C", conditions.removeConditionMergingLinks(1).text())
    }

    @Test
    fun `remove keeps the expression balanced`() {
        // ((A OR B) AND C) OR D
        assertEquals("((B) AND C) OR D", example.removeConditionMergingLinks(0).text())
        assertEquals("((A) OR C) OR D", example.removeConditionMergingLinks(1).text())
        assertEquals("((A OR B)) AND D", example.removeConditionMergingLinks(2).text())
        assertEquals("((A OR B) AND C)", example.removeConditionMergingLinks(3).text())

        (0..3).forEach { index ->
            assertTrue(example.removeConditionMergingLinks(index).isConditionExpressionValid())
        }
    }

    @Test
    fun `remove can exceed the maximum parentheses`() {
        val conditions = listOf(
            condition("A"),
            condition("B", OR, open = 2),
            condition("C", AND, open = 2, close = 3),
            condition("D", OR, close = 1),
        )
        assertTrue(conditions.isConditionExpressionValid())

        val removed = conditions.removeConditionMergingLinks(1)
        assertEquals(4, removed[1].link.openingParentheses)
        assertFalse(removed.isConditionExpressionValid())
    }

    @Test
    fun `validation reports the first problem and its location`() {
        assertEquals(ConditionExpressionValidity.Empty, emptyList<Condition>().validateConditionExpression())
        assertEquals(ConditionExpressionValidity.Valid, example.validateConditionExpression())

        assertEquals(
            ConditionExpressionValidity.ParenthesesCountOutOfRange(1, ConditionExpressionValidity.ParenthesesSide.OPENING),
            listOf(condition("A"), condition("B", open = 4, close = 4)).validateConditionExpression(),
        )
        assertEquals(
            ConditionExpressionValidity.ParenthesesCountOutOfRange(0, ConditionExpressionValidity.ParenthesesSide.CLOSING),
            listOf(condition("A", open = 3, close = 4)).validateConditionExpression(),
        )
        assertEquals(
            ConditionExpressionValidity.ParenthesesCountOutOfRange(0, ConditionExpressionValidity.ParenthesesSide.OPENING),
            listOf(condition("A", open = -1)).validateConditionExpression(),
        )
        assertEquals(
            ConditionExpressionValidity.UnopenedClosingParenthesis(1),
            listOf(condition("A", open = 1), condition("B", close = 2), condition("C", open = 1)).validateConditionExpression(),
        )
        assertEquals(
            ConditionExpressionValidity.UnclosedOpeningParentheses(conditionIndex = 1, count = 2),
            listOf(condition("A", open = 1, close = 1), condition("B", open = 1), condition("C", open = 1))
                .validateConditionExpression(),
        )
    }

    @Test
    fun `operator of the first condition is ignored`() = runTest {
        val conditions = listOf(condition("A", OR), condition("B", AND))
        assertEquals("A AND B", conditions.text())
        assertFalse(conditions.evaluate("A"))
    }

    @Test
    fun `single condition`() = runTest {
        val conditions = listOf(condition("A", open = 2, close = 2))
        assertEquals(ConditionExpression.Leaf(conditions[0]), conditions.toConditionExpression())
        assertTrue(conditions.evaluate("A"))
        assertFalse(conditions.evaluate())
    }

    @Test
    fun `OR short circuits the remaining AND sequence`() = runTest {
        // A AND B OR C AND D: A not fulfilled skips B, C fulfilled then D is verified.
        val conditions = listOf(condition("A"), condition("B", AND), condition("C", OR), condition("D", AND))
        val verified = mutableListOf<String>()
        assertTrue(conditions.evaluate("C", "D", verified = verified))
        assertEquals(listOf("A", "C", "D"), verified)

        verified.clear()
        assertTrue(conditions.evaluate("A", "B", verified = verified))
        assertEquals(listOf("A", "B"), verified)
    }

    @Test
    fun `implicit parentheses show the AND precedence`() {
        val conditions = listOf(condition("A"), condition("B", AND), condition("C", OR), condition("D", OR, open = 1),
            condition("E", OR, close = 1))
        assertEquals("A AND B OR C OR (D OR E)", conditions.text())
        assertEquals(
            "(A AND B) OR C OR (D OR E)",
            conditions.toConditionExpressionText({ it.name }, "AND", "OR", showImplicitParentheses = true),
        )
    }

    @Test
    fun `implicit parentheses are not added around an explicit group or without OR`() {
        assertEquals(
            "((A OR B) AND C) OR D",
            example.toConditionExpressionText({ it.name }, "AND", "OR", showImplicitParentheses = true),
        )
        val onlyAnd = listOf(condition("A"), condition("B", AND), condition("C", AND))
        assertEquals("A AND B AND C", onlyAnd.toConditionExpressionText({ it.name }, "AND", "OR", true))
        val inGroup = listOf(condition("A", open = 1), condition("B", OR), condition("C", AND, close = 1))
        assertEquals("(A OR (B AND C))", inGroup.toConditionExpressionText({ it.name }, "AND", "OR", true))
    }

    @Test
    fun `implicit parentheses are ignored on an invalid expression`() {
        val conditions = listOf(condition("A", open = 1), condition("B", AND), condition("C", OR))
        assertEquals("(A AND B OR C", conditions.toConditionExpressionText({ it.name }, "AND", "OR", true))
    }

    @Test
    fun `tokens locate the stored parts of the expression`() {
        val conditions = listOf(condition("A", open = 1), condition("B", OR, close = 1), condition("C", AND))
        assertEquals(
            listOf(
                ConditionExpressionToken.OpeningParenthesis(0),
                ConditionExpressionToken.Operand(conditions[0], 0),
                ConditionExpressionToken.Operator(OR, 1),
                ConditionExpressionToken.Operand(conditions[1], 1),
                ConditionExpressionToken.ClosingParenthesis(1),
                ConditionExpressionToken.Operator(AND, 2),
                ConditionExpressionToken.Operand(conditions[2], 2),
            ),
            conditions.toConditionExpressionTokens(),
        )
        assertEquals(conditions.toConditionExpressionTokens(), conditions.toConditionExpressionTokens(true))
    }

    @Test
    fun `implicit parentheses tokens have no condition`() {
        val conditions = listOf(condition("A"), condition("B", AND), condition("C", OR))
        val tokens = conditions.toConditionExpressionTokens(showImplicitParentheses = true)
        assertTrue((tokens.first() as ConditionExpressionToken.OpeningParenthesis).isImplicit)
        assertTrue((tokens[4] as ConditionExpressionToken.ClosingParenthesis).isImplicit)
    }

    @Test
    fun `links are reapplied by position after a reorder`() {
        val reordered = listOf(example[2], example[0], example[3], example[1])
        val relinked = reordered.withLinksByPosition(example)

        assertEquals(listOf("C", "A", "D", "B"), relinked.map { it.name })
        assertEquals(example.map { it.link }, relinked.map { it.link })
        assertEquals(reordered.map { it.id }, relinked.map { it.id })
    }

    @Test
    fun `move toward the start keeps the links in place`() {
        val moved = example.moveConditionKeepingLinks(from = 3, to = 1)
        assertEquals("((A OR D) AND B) OR C", moved.text())
    }

    @Test
    fun `remove the first or last condition`() {
        val conditions = listOf(condition("A", open = 1), condition("B", OR, close = 1), condition("C", AND))
        assertEquals("(B) AND C", conditions.removeConditionMergingLinks(0).text())
        assertEquals("(A OR B)", conditions.removeConditionMergingLinks(2).text())
        assertEquals(emptyList<Condition>(), listOf(condition("A")).removeConditionMergingLinks(0))
    }

    @Test
    fun `remove keeps the operator before the removed condition`() {
        val conditions = listOf(condition("A"), condition("B", OR), condition("C", AND))
        assertEquals("A OR C", conditions.removeConditionMergingLinks(1).text())
    }

    @Test
    fun `invalid indexes are ignored`() {
        assertSame(example, example.removeConditionMergingLinks(4))
        assertSame(example, example.moveConditionKeepingLinks(0, 4))
    }
}
