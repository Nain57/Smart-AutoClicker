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
package com.buzbuz.smartautoclicker.core.common.intents.internal

import android.content.Intent
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class AndroidIntentApiRepositoryImplTests {

    private val repository = AndroidIntentApiRepositoryImpl()

    @Test
    fun `start activity action is named without its prefix and documented`() {
        val action = repository.getStartActivityIntentActions().single { it.value == Intent.ACTION_MAIN }

        assertEquals("MAIN", action.displayName)
        assertEquals(
            "https://developer.android.com/reference/android/content/Intent#ACTION_MAIN",
            action.helpUri.toString(),
        )
    }

    @Test
    fun `start activity flag is named without its prefix and documented`() {
        val flag = repository.getStartActivityIntentFlags().single { it.value == Intent.FLAG_ACTIVITY_NEW_TASK }

        assertEquals("ACTIVITY NEW TASK", flag.displayName)
        assertEquals(
            "https://developer.android.com/reference/android/content/Intent#FLAG_ACTIVITY_NEW_TASK",
            flag.helpUri.toString(),
        )
    }

    @Test
    fun `broadcast flags are receiver and common flags`() {
        val names = repository.getBroadcastIntentFlags().map { it.displayName }

        assertTrue("RECEIVER FOREGROUND" in names)
        assertTrue("GRANT READ URI PERMISSION" in names)
        assertTrue(names.none { it.startsWith("ACTIVITY") })
    }

    @Test
    fun `names are unique`() {
        assertUniqueNames(repository.getStartActivityIntentActions())
        assertUniqueNames(repository.getStartActivityIntentFlags())
        assertUniqueNames(repository.getBroadcastIntentFlags())
    }

    private fun assertUniqueNames(apis: List<AndroidIntentApi<*>>) {
        val names = apis.map { it.displayName }
        assertEquals(names.distinct(), names)
    }
}
