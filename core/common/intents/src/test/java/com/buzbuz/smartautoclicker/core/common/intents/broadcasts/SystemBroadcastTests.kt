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
package com.buzbuz.smartautoclicker.core.common.intents.broadcasts

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Tests the [SystemBroadcast] curated list. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class SystemBroadcastTests {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun actions_areUnique() {
        assertEquals(SystemBroadcast.entries.size, SystemBroadcast.entries.distinctBy { it.action }.size)
    }

    @Test
    fun names_areUniqueAndNotEmpty() {
        val names = SystemBroadcast.entries.map { context.getString(it.nameRes) }

        assertTrue(names.all { it.isNotBlank() })
        assertEquals(names.size, names.distinct().size)
    }

    @Test
    fun categories_haveNameAndBroadcasts() = SystemBroadcastCategory.entries.forEach { category ->
        assertTrue(context.getString(category.nameRes).isNotBlank())
        assertTrue("$category is empty", SystemBroadcast.entries.any { it.category == category })
    }

    @Test
    fun dataScheme_packageAndMediaOnly() = SystemBroadcast.entries.forEach { broadcast ->
        val expectedScheme = when {
            broadcast.action.startsWith("android.intent.action.PACKAGE_") -> "package"
            broadcast.category == SystemBroadcastCategory.STORAGE
                    && broadcast.action.startsWith("android.intent.action.MEDIA_") -> "file"
            else -> null
        }

        assertEquals("Invalid scheme for $broadcast", expectedScheme, broadcast.dataScheme)
    }

    @Test
    fun fromAction_curated() = SystemBroadcast.entries.forEach { broadcast ->
        assertEquals(broadcast, SystemBroadcast.fromAction(broadcast.action))
    }

    @Test
    fun fromAction_notCurated() {
        assertNull(SystemBroadcast.fromAction(""))
        assertNull(SystemBroadcast.fromAction("com.toto.ACTION"))
        assertNull(SystemBroadcast.fromAction(Intent.ACTION_BOOT_COMPLETED))
    }

    @Test
    fun getAvailable_followsMinSdk() {
        val recentBroadcast = SystemBroadcast.fromAction(AudioManager.ACTION_MICROPHONE_MUTE_CHANGED)

        assertFalse(recentBroadcast in SystemBroadcast.getAvailable(Build.VERSION_CODES.O))
        assertTrue(recentBroadcast in SystemBroadcast.getAvailable(Build.VERSION_CODES.P))
        assertEquals(SystemBroadcast.entries, SystemBroadcast.getAvailable())
    }
}
