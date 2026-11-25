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

import org.junit.Assert.assertEquals
import org.junit.Test

import java.util.Calendar
import java.util.TimeZone

class ScenarioFormattersTest {

    private val paris = TimeZone.getTimeZone("Europe/Paris")
    private val now = timestamp(2026, Calendar.NOVEMBER, 25, hour = 15, minute = 30)

    // region last used

    @Test
    fun `never started`() {
        assertEquals(LastUsed.Never, lastUsed(0L))
    }

    @Test
    fun `less than one hour ago is in minutes`() {
        assertEquals(LastUsed.Minutes(1), lastUsed(now - 60_000L))
        assertEquals(LastUsed.Minutes(59), lastUsed(now - 60 * 60_000L + 1))
    }

    @Test
    fun `less than one minute ago is one minute`() {
        assertEquals(LastUsed.Minutes(1), lastUsed(now))
        assertEquals(LastUsed.Minutes(1), lastUsed(now - 59_999L))
    }

    @Test
    fun `timestamp in the future is one minute`() {
        assertEquals(LastUsed.Minutes(1), lastUsed(now + 1))
        assertEquals(LastUsed.Minutes(1), lastUsed(now + 400L * DAY))
    }

    @Test
    fun `less than one hour ago is in minutes even if on the previous day`() {
        assertEquals(
            LastUsed.Minutes(40),
            lastUsed(
                timestamp = timestamp(2026, Calendar.NOVEMBER, 24, hour = 23, minute = 50),
                now = timestamp(2026, Calendar.NOVEMBER, 25, hour = 0, minute = 30),
            )
        )
    }

    @Test
    fun `same day is in hours`() {
        assertEquals(LastUsed.Hours(1), lastUsed(now - HOUR))
        assertEquals(LastUsed.Hours(15), lastUsed(timestamp(2026, Calendar.NOVEMBER, 25, hour = 0, minute = 0)))
    }

    @Test
    fun `previous day is yesterday, whatever the elapsed hours`() {
        assertEquals(LastUsed.Yesterday, lastUsed(timestamp(2026, Calendar.NOVEMBER, 24, hour = 23, minute = 59)))
        assertEquals(LastUsed.Yesterday, lastUsed(timestamp(2026, Calendar.NOVEMBER, 24, hour = 0, minute = 0)))
    }

    @Test
    fun `older buckets change on calendar days`() {
        assertEquals(LastUsed.Days(2), lastUsedDaysAgo(2))
        assertEquals(LastUsed.Days(6), lastUsedDaysAgo(6))
        assertEquals(LastUsed.LastWeek, lastUsedDaysAgo(7))
        assertEquals(LastUsed.LastWeek, lastUsedDaysAgo(13))
        assertEquals(LastUsed.Weeks(2), lastUsedDaysAgo(14))
        assertEquals(LastUsed.Weeks(4), lastUsedDaysAgo(29))
        assertEquals(LastUsed.LastMonth, lastUsedDaysAgo(30))
        assertEquals(LastUsed.LastMonth, lastUsedDaysAgo(59))
        assertEquals(LastUsed.Months(2), lastUsedDaysAgo(60))
        assertEquals(LastUsed.Months(12), lastUsedDaysAgo(364))
        assertEquals(LastUsed.OverAYear, lastUsedDaysAgo(365))
    }

    @Test
    fun `last used day depends on the time zone`() {
        val timestamp = timestamp(2026, Calendar.NOVEMBER, 24, hour = 23, minute = 0)
        val now = timestamp(2026, Calendar.NOVEMBER, 25, hour = 2, minute = 0)

        assertEquals(LastUsed.Yesterday, getLastUsed(timestamp, now, paris))
        assertEquals(LastUsed.Hours(3), getLastUsed(timestamp, now, TimeZone.getTimeZone("America/Los_Angeles")))
    }

    @Test
    fun `days are counted across daylight saving time changes`() {
        // 25 hours day in Paris
        assertEquals(
            1,
            getDaysBetween(
                start = timestamp(2026, Calendar.OCTOBER, 25, hour = 0, minute = 30),
                end = timestamp(2026, Calendar.OCTOBER, 26, hour = 23, minute = 30),
                timeZone = paris,
            )
        )
        // 23 hours day in Paris
        assertEquals(
            1,
            getDaysBetween(
                start = timestamp(2026, Calendar.MARCH, 29, hour = 23, minute = 30),
                end = timestamp(2026, Calendar.MARCH, 30, hour = 0, minute = 30),
                timeZone = paris,
            )
        )
    }

    // endregion

    // region duration

    @Test
    fun `duration is split in hours and minutes`() {
        assertEquals(DurationParts(hours = 0, minutes = 1), splitDuration(1))
        assertEquals(DurationParts(hours = 0, minutes = 59), splitDuration(59))
        assertEquals(DurationParts(hours = 1, minutes = 0), splitDuration(60))
        assertEquals(DurationParts(hours = 1, minutes = 30), splitDuration(90))
        assertEquals(DurationParts(hours = 24, minutes = 0), splitDuration(1440))
    }

    // endregion

    // region helpers

    private fun lastUsed(timestamp: Long, now: Long = this.now): LastUsed =
        getLastUsed(timestamp, now, paris)

    private fun lastUsedDaysAgo(days: Int): LastUsed =
        lastUsed(
            Calendar.getInstance(paris).run {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, -days)
                timeInMillis
            }
        )

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(paris).run {
            clear()
            set(year, month, day, hour, minute)
            timeInMillis
        }

    // endregion

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY = 86_400_000L
    }
}
