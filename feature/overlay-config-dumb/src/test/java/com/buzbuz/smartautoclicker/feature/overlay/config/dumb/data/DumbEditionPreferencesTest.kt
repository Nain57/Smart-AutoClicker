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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data

import android.content.Context
import android.os.Build

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbEditionPreferencesTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
    }

    @Test
    fun noLastValues_defaultsReturned() {
        val preferences = context.getDumbConfigPreferences()

        assertEquals(11L, preferences.getClickPressDurationConfig(11L))
        assertEquals(12, preferences.getClickRepeatCountConfig(12))
        assertEquals(13L, preferences.getClickRepeatDelayConfig(13L))
        assertEquals(14L, preferences.getPauseDurationConfig(14L))
    }

    @Test
    fun lastValues_readBackFromANewPreferencesInstance() {
        context.getDumbConfigPreferences().edit()
            .putClickPressDurationConfig(100L)
            .putClickRepeatCountConfig(5)
            .putClickRepeatDelayConfig(200L)
            .putPauseDurationConfig(300L)
            .commit()

        val preferences = context.getDumbConfigPreferences()

        assertEquals(100L, preferences.getClickPressDurationConfig(11L))
        assertEquals(5, preferences.getClickRepeatCountConfig(12))
        assertEquals(200L, preferences.getClickRepeatDelayConfig(13L))
        assertEquals(300L, preferences.getPauseDurationConfig(14L))
    }

    @Test
    fun lastValues_independentKeys() {
        context.getDumbConfigPreferences().edit()
            .putClickPressDurationConfig(100L)
            .commit()

        val preferences = context.getDumbConfigPreferences()

        assertEquals(100L, preferences.getClickPressDurationConfig(11L))
        assertEquals(13L, preferences.getClickRepeatDelayConfig(13L))
        assertEquals(14L, preferences.getPauseDurationConfig(14L))
    }

    @Test
    fun lastValues_overwritten() {
        context.getDumbConfigPreferences().edit().putPauseDurationConfig(300L).commit()
        context.getDumbConfigPreferences().edit().putPauseDurationConfig(400L).commit()

        assertEquals(400L, context.getDumbConfigPreferences().getPauseDurationConfig(14L))
    }
}
