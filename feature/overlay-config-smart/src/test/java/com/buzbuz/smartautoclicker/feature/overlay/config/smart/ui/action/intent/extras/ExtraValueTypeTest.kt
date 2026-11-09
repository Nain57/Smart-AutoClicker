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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.extras

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraValueTypeTest {

    @Test
    fun `value types are found`() {
        assertEquals(ExtraValueType.BOOLEAN, true.toExtraValueType())
        assertEquals(ExtraValueType.BYTE, 1.toByte().toExtraValueType())
        assertEquals(ExtraValueType.CHAR, 'a'.toExtraValueType())
        assertEquals(ExtraValueType.DOUBLE, 1.0.toExtraValueType())
        assertEquals(ExtraValueType.FLOAT, 1f.toExtraValueType())
        assertEquals(ExtraValueType.INT, 1.toExtraValueType())
        assertEquals(ExtraValueType.SHORT, 1.toShort().toExtraValueType())
        assertEquals(ExtraValueType.STRING, "a".toExtraValueType())
    }

    @Test
    fun `unsupported value type is not found`() {
        assertNull(1L.toExtraValueType())
    }

    @Test
    fun `default values have their type`() {
        ExtraValueType.entries.forEach { type ->
            assertEquals(type, type.defaultValue.toExtraValueType())
        }
    }

    @Test
    fun `incomplete numbers are valid`() {
        listOf(ExtraValueType.BYTE, ExtraValueType.SHORT, ExtraValueType.INT).forEach { type ->
            assertTrue(type.isValidInput(""))
            assertTrue(type.isValidInput("-"))
        }
        listOf(ExtraValueType.FLOAT, ExtraValueType.DOUBLE).forEach { type ->
            assertTrue(type.isValidInput(""))
            assertTrue(type.isValidInput("-"))
            assertTrue(type.isValidInput("."))
            assertTrue(type.isValidInput("-1."))
        }
    }

    @Test
    fun `integers are valid within their bounds`() {
        assertTrue(ExtraValueType.BYTE.isValidInput("127"))
        assertTrue(ExtraValueType.BYTE.isValidInput("-128"))
        assertFalse(ExtraValueType.BYTE.isValidInput("128"))
        assertFalse(ExtraValueType.BYTE.isValidInput("-129"))

        assertTrue(ExtraValueType.SHORT.isValidInput("32767"))
        assertFalse(ExtraValueType.SHORT.isValidInput("32768"))

        assertTrue(ExtraValueType.INT.isValidInput("-2147483648"))
        assertFalse(ExtraValueType.INT.isValidInput("2147483648"))
        assertFalse(ExtraValueType.INT.isValidInput("99999999999999999999"))
    }

    @Test
    fun `integers are digits only`() {
        listOf(ExtraValueType.BYTE, ExtraValueType.SHORT, ExtraValueType.INT).forEach { type ->
            assertFalse(type.isValidInput("1.5"))
            assertFalse(type.isValidInput("a"))
            assertFalse(type.isValidInput("1-"))
            assertFalse(type.isValidInput("--1"))
        }
    }

    @Test
    fun `decimals are valid within their bounds`() {
        assertTrue(ExtraValueType.FLOAT.isValidInput("-12.5"))
        assertFalse(ExtraValueType.FLOAT.isValidInput("1" + "0".repeat(39)))

        assertTrue(ExtraValueType.DOUBLE.isValidInput("1" + "0".repeat(39)))
        assertFalse(ExtraValueType.DOUBLE.isValidInput("1" + "0".repeat(309)))
    }

    @Test
    fun `decimals are numbers only`() {
        listOf(ExtraValueType.FLOAT, ExtraValueType.DOUBLE).forEach { type ->
            assertFalse(type.isValidInput("1.2.3"))
            assertFalse(type.isValidInput("1e5"))
            assertFalse(type.isValidInput("a"))
        }
    }

    @Test
    fun `char is a single character`() {
        assertTrue(ExtraValueType.CHAR.isValidInput(""))
        assertTrue(ExtraValueType.CHAR.isValidInput("a"))
        assertFalse(ExtraValueType.CHAR.isValidInput("ab"))
    }

    @Test
    fun `string accepts any text`() {
        assertTrue(ExtraValueType.STRING.isValidInput("Any text 1.2 -"))
    }
}
