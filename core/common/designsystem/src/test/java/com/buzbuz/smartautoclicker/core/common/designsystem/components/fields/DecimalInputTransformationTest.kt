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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.fields

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DecimalInputTransformationTest {

    @Test
    fun `accepts numbers and partially typed numbers`() {
        listOf("", "0", "42", "42.", "42.5", ".5", "-", "-3", "-3.5").forEach { input ->
            assertTrue(input, input.isDecimalInput(allowNegative = true))
        }
    }

    @Test
    fun `rejects anything that is not a number`() {
        listOf("a", "1a", "1.2.3", "--1", "1-", " 1", "1,5", "1e5", "NaN", "Infinity").forEach { input ->
            assertFalse(input, input.isDecimalInput(allowNegative = true))
        }
    }

    @Test
    fun `rejects minus sign when negative values are not allowed`() {
        listOf("-", "-3", "-3.5").forEach { input ->
            assertFalse(input, input.isDecimalInput(allowNegative = false))
        }
        assertTrue("3.5".isDecimalInput(allowNegative = false))
    }
}
