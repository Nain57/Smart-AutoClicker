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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.item

import org.junit.Assert.assertEquals
import org.junit.Test

class ConditionAliasTest {

    @Test
    fun `first round is a single letter`() {
        assertEquals("A", conditionAlias(0))
        assertEquals("B", conditionAlias(1))
        assertEquals("Z", conditionAlias(25))
    }

    @Test
    fun `following rounds are suffixed by their number`() {
        assertEquals("A1", conditionAlias(26))
        assertEquals("B1", conditionAlias(27))
        assertEquals("Z1", conditionAlias(51))
        assertEquals("A2", conditionAlias(52))
    }
}
