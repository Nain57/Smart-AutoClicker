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
package com.buzbuz.smartautoclicker.core.common.permissions.domain.model

import android.Manifest
import android.content.Context
import android.os.Build

import androidx.activity.result.ActivityResultLauncher
import androidx.test.core.app.ApplicationProvider

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU])
class PermissionPostNotificationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val mockLauncher: ActivityResultLauncher<String> = mockk {
        every { launch(any()) } just runs
    }

    @Test
    fun `first request uses the android permission dialog`() {
        val isStarted = PermissionPostNotification().startRequestFlowIfNeeded(context, mockLauncher)

        assertTrue(isStarted)
        verify { mockLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    @Test
    fun `android permission dialog failure is reported`() {
        every { mockLauncher.launch(any()) } throws IllegalStateException()

        assertFalse(PermissionPostNotification().startRequestFlowIfNeeded(context, mockLauncher))
    }

    @Test
    fun `next requests use the settings of the device`() {
        val permission = PermissionPostNotification()
        permission.startRequestFlowIfNeeded(context, mockLauncher)

        permission.startRequestFlowIfNeeded(context, mockLauncher)

        verify(exactly = 1) { mockLauncher.launch(any()) }
    }

    @Test
    fun `request is saved for optional permissions`() {
        val permission = PermissionPostNotification(optional = true)
        assertFalse(permission.isOptionalAndRequestedBefore(context))

        permission.startRequestFlowIfNeeded(context, mockLauncher)

        assertTrue(permission.isOptionalAndRequestedBefore(context))
    }
}
