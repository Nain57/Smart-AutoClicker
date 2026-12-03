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
package com.buzbuz.smartautoclicker.feature.launcher.domain.formatters

import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioSection.MostUsed
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioSection.Name
import com.buzbuz.smartautoclicker.core.common.designsystem.components.scenario.ScenarioSection.Recent
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Test

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ScenarioSectionTest {

    private val paris = TimeZone.getTimeZone("Europe/Paris")
    /** A Wednesday. */
    private val now = Calendar.getInstance(paris).run {
        clear()
        set(2026, Calendar.NOVEMBER, 25, 15, 30)
        timeInMillis
    }

    @Test
    fun `section depends on the sort type`() {
        val item = mockk<ScenarioItem.Smart> {
            every { displayName } returns "farm"
            every { lastStartTimestamp } returns now
            every { startCount } returns 42
        }

        fun section(sortType: ScenarioSortType) = getScenarioSection(sortType, item, now, paris, Locale.FRANCE)
        assertEquals(Name("F"), section(ScenarioSortType.NAME))
        assertEquals(Recent.TODAY, section(ScenarioSortType.RECENT))
        assertEquals(MostUsed.FROM_10, section(ScenarioSortType.MOST_USED))
    }
}
