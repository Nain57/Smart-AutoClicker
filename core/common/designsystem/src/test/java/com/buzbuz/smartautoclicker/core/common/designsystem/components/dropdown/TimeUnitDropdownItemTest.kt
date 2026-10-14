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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeUnitDropdownItemTest {

    @Test
    fun `appropriate unit is the largest one dividing the duration`() {
        assertEquals(TimeUnitDropdownItem.Milliseconds, 1_500L.findAppropriateTimeUnit())
        assertEquals(TimeUnitDropdownItem.Seconds, 3_000L.findAppropriateTimeUnit())
        assertEquals(TimeUnitDropdownItem.Minutes, 120_000L.findAppropriateTimeUnit())
        assertEquals(TimeUnitDropdownItem.Hours, 7_200_000L.findAppropriateTimeUnit())
    }

    @Test
    fun `appropriate unit of an unset duration is the smallest unit`() {
        assertEquals(TimeUnitDropdownItem.Milliseconds, null.findAppropriateTimeUnit())
        assertEquals(TimeUnitDropdownItem.Milliseconds, 0L.findAppropriateTimeUnit())
        assertEquals(TimeUnitDropdownItem.Seconds, 0L.findAppropriateTimeUnit(listOf(TimeUnitDropdownItem.Seconds)))
    }

    @Test
    fun `appropriate unit is only searched in the visible units`() {
        val units = listOf(TimeUnitDropdownItem.Milliseconds, TimeUnitDropdownItem.Seconds, TimeUnitDropdownItem.Minutes)

        assertEquals(TimeUnitDropdownItem.Minutes, 7_200_000L.findAppropriateTimeUnit(units))
    }

    @Test
    fun `appropriate unit falls back on the smallest visible unit`() {
        val units = listOf(TimeUnitDropdownItem.Minutes, TimeUnitDropdownItem.Seconds)

        assertEquals(TimeUnitDropdownItem.Seconds, 1_500L.findAppropriateTimeUnit(units))
    }

    @Test
    fun `duration is converted to and from each unit`() {
        timeUnitDropdownItems.forEach { unit ->
            val durationMs = 3L.toDurationMs(unit)

            assertEquals(3L * unit.unitMs, durationMs)
            assertEquals("3", unit.formatDuration(durationMs))
        }
    }

    @Test
    fun `unset duration is invalid`() {
        assertEquals(-1L, null.toDurationMs(TimeUnitDropdownItem.Seconds))
    }
}
