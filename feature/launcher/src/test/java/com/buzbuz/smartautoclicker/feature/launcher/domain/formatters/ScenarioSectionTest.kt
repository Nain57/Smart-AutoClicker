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

import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.ScenarioSection.MostUsed
import com.buzbuz.smartautoclicker.feature.launcher.domain.formatters.ScenarioSection.Recent
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import io.mockk.every
import io.mockk.mockk

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class ScenarioSectionTest {

    private val paris = TimeZone.getTimeZone("Europe/Paris")
    /** A Wednesday. */
    private val now = timestamp(2026, Calendar.NOVEMBER, 25, hour = 15, minute = 30)

    @Test
    fun `section depends on the sort type`() {
        val item = mockk<ScenarioItem.Smart> {
            every { displayName } returns "farm"
            every { lastStartTimestamp } returns now
            every { startCount } returns 42
        }

        fun section(sortType: ScenarioSortType) = getScenarioSection(sortType, item, now, paris, Locale.FRANCE)
        assertEquals(ScenarioSection.Name("F"), section(ScenarioSortType.NAME))
        assertEquals(Recent.TODAY, section(ScenarioSortType.RECENT))
        assertEquals(MostUsed.FROM_10, section(ScenarioSortType.MOST_USED))
    }

    // region name

    @Test
    fun `name starting with a letter`() {
        assertNameSection("A", "Auto")
        assertNameSection("A", "auto")
        assertNameSection("É", "été")
        assertNameSection("Я", "яблоко")
        assertNameSection("中", "中文")
        assertNameSection("ع", "عربي")
    }

    @Test
    fun `uppercase is always one letter`() {
        assertNameSection("ß", "ßeta")
    }

    @Test
    fun `name not starting with a letter`() {
        assertNameSection(null, "")
        assertNameSection(null, " Auto")
        assertNameSection(null, "1st")
        assertNameSection(null, "_test")
        assertNameSection(null, "(new)")
    }

    @Test
    fun `name starting with a surrogate pair`() {
        assertNameSection(null, "😀 smile")
        // Deseret letters, small then capital
        assertNameSection("𐐀", "𐐨")
        // Lone surrogate
        assertNameSection(null, "\uD83D")
    }

    // endregion

    // region recent

    @Test
    fun `never started`() {
        assertEquals(Recent.NEVER, recent(0L))
    }

    @Test
    fun `today starts at midnight`() {
        assertEquals(Recent.TODAY, recent(now))
        assertEquals(Recent.TODAY, recent(now + 400 * DAY))
        assertRecentBoundary(Recent.TODAY, Recent.YESTERDAY, 2026, Calendar.NOVEMBER, 25)
    }

    @Test
    fun `yesterday starts at midnight`() {
        assertRecentBoundary(Recent.YESTERDAY, Recent.THIS_WEEK, 2026, Calendar.NOVEMBER, 24)
    }

    @Test
    fun `week starts on the first day of the locale`() {
        assertRecentBoundary(Recent.THIS_WEEK, Recent.LAST_WEEK, 2026, Calendar.NOVEMBER, 23, Locale.FRANCE)
        assertRecentBoundary(Recent.LAST_WEEK, Recent.THIS_MONTH, 2026, Calendar.NOVEMBER, 16, Locale.FRANCE)

        assertRecentBoundary(Recent.THIS_WEEK, Recent.LAST_WEEK, 2026, Calendar.NOVEMBER, 22, Locale.US)
        assertRecentBoundary(Recent.LAST_WEEK, Recent.THIS_MONTH, 2026, Calendar.NOVEMBER, 15, Locale.US)
    }

    @Test
    fun `yesterday is before the week on its first day`() {
        val monday = timestamp(2026, Calendar.NOVEMBER, 23, hour = 15, minute = 30)

        assertRecentBoundary(Recent.TODAY, Recent.YESTERDAY, 2026, Calendar.NOVEMBER, 23, now = monday)
        assertRecentBoundary(Recent.YESTERDAY, Recent.LAST_WEEK, 2026, Calendar.NOVEMBER, 22, now = monday)
    }

    @Test
    fun `months start on their first day`() {
        assertRecentBoundary(Recent.THIS_MONTH, Recent.LAST_MONTH, 2026, Calendar.NOVEMBER, 1)
        assertRecentBoundary(Recent.LAST_MONTH, Recent.OLDER, 2026, Calendar.OCTOBER, 1)
    }

    @Test
    fun `last month is in the previous year in january`() {
        val january = timestamp(2027, Calendar.JANUARY, 31, hour = 15, minute = 30)

        assertRecentBoundary(Recent.THIS_MONTH, Recent.LAST_MONTH, 2027, Calendar.JANUARY, 1, now = january)
        assertRecentBoundary(Recent.LAST_MONTH, Recent.OLDER, 2026, Calendar.DECEMBER, 1, now = january)
    }

    @Test
    fun `weeks are before the months they are across`() {
        val firstOfMonth = timestamp(2026, Calendar.DECEMBER, 2, hour = 15, minute = 30)

        assertRecentBoundary(Recent.THIS_WEEK, Recent.LAST_WEEK, 2026, Calendar.NOVEMBER, 30, now = firstOfMonth)
        assertRecentBoundary(Recent.LAST_WEEK, Recent.LAST_MONTH, 2026, Calendar.NOVEMBER, 23, now = firstOfMonth)
        assertRecentBoundary(Recent.LAST_MONTH, Recent.OLDER, 2026, Calendar.NOVEMBER, 1, now = firstOfMonth)
    }

    @Test
    fun `sections start at midnight across daylight saving time changes`() {
        val tuesday = timestamp(2026, Calendar.OCTOBER, 27, hour = 15, minute = 30)

        assertRecentBoundary(Recent.THIS_WEEK, Recent.LAST_WEEK, 2026, Calendar.OCTOBER, 25, Locale.US, tuesday)
        assertRecentBoundary(Recent.LAST_WEEK, Recent.THIS_MONTH, 2026, Calendar.OCTOBER, 19, Locale.FRANCE, tuesday)
    }

    @Test
    fun `sections are ordered as the timestamps`() {
        (0L..400L).forEach { dayOfYear ->
            val today = now + dayOfYear * DAY
            val sections = (0L..120L).map { days -> recent(today - days * DAY, now = today) }
            assertTrue("at $dayOfYear", sections.zipWithNext().all { (recent, older) -> recent <= older })
        }
    }

    @Test
    fun `day depends on the time zone`() {
        val timestamp = timestamp(2026, Calendar.NOVEMBER, 24, hour = 23, minute = 0)
        val now = timestamp(2026, Calendar.NOVEMBER, 25, hour = 2, minute = 0)

        assertEquals(Recent.YESTERDAY, getRecentSection(timestamp, now, paris, Locale.US))
        assertEquals(
            Recent.TODAY,
            getRecentSection(timestamp, now, TimeZone.getTimeZone("America/Los_Angeles"), Locale.US),
        )
    }

    // endregion

    // region most used

    @Test
    fun `most used boundaries`() {
        assertEquals(MostUsed.NEVER, getMostUsedSection(0))
        assertEquals(MostUsed.FROM_1, getMostUsedSection(1))
        assertEquals(MostUsed.FROM_1, getMostUsedSection(9))
        assertEquals(MostUsed.FROM_10, getMostUsedSection(10))
        assertEquals(MostUsed.FROM_10, getMostUsedSection(49))
        assertEquals(MostUsed.FROM_50, getMostUsedSection(50))
        assertEquals(MostUsed.FROM_50, getMostUsedSection(99))
        assertEquals(MostUsed.FROM_100, getMostUsedSection(100))
        assertEquals(MostUsed.FROM_100, getMostUsedSection(499))
        assertEquals(MostUsed.FROM_500, getMostUsedSection(500))
        assertEquals(MostUsed.FROM_500, getMostUsedSection(999))
        assertEquals(MostUsed.FROM_1000, getMostUsedSection(1000))
        assertEquals(MostUsed.FROM_1000, getMostUsedSection(Long.MAX_VALUE))
    }

    @Test
    fun `most used sections have no gap`() {
        MostUsed.entries.zipWithNext().forEach { (more, less) ->
            assertEquals(more.minRuns - 1, less.maxRuns)
        }
    }

    // endregion

    // region helpers

    private fun assertNameSection(expectedInitial: String?, name: String) =
        assertEquals(ScenarioSection.Name(expectedInitial), getNameSection(name))

    private fun recent(timestamp: Long, locale: Locale = Locale.FRANCE, now: Long = this.now): Recent =
        getRecentSection(timestamp, now, paris, locale)

    /** Verifies that [section] starts at the midnight of the given day, and is just after [previousSection]. */
    private fun assertRecentBoundary(
        section: Recent,
        previousSection: Recent,
        year: Int,
        month: Int,
        day: Int,
        locale: Locale = Locale.FRANCE,
        now: Long = this.now,
    ) {
        val midnight = timestamp(year, month, day, hour = 0, minute = 0)
        assertEquals(section, recent(midnight, locale, now))
        assertEquals(previousSection, recent(midnight - 1, locale, now))
    }

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(paris).run {
            clear()
            set(year, month, day, hour, minute)
            timeInMillis
        }

    // endregion
}

private const val DAY = 86_400_000L
