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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.intent

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetActivityApplicationInfoUseCaseTest {

    private val mockPackageManager: PackageManager = mockk()
    private val mockContext: Context = mockk()

    @Before
    fun setUp() {
        every { mockContext.packageManager } returns mockPackageManager
    }

    @Test
    fun `application info of the activity is resolved`() = runTest {
        val icon = mockk<Drawable>()
        val intentSlot = slot<Intent>()
        every { mockPackageManager.resolveActivity(capture(intentSlot), 0) } returns resolveInfo(icon)

        val info = createUseCase().invoke(COMPONENT_NAME)

        assertEquals(AndroidApplicationInfo(COMPONENT_NAME, APP_NAME, icon), info)
        assertEquals(Intent.ACTION_MAIN, intentSlot.captured.action)
        assertEquals(COMPONENT_NAME, intentSlot.captured.component)
    }

    @Test
    fun `unknown activity is null`() = runTest {
        every { mockPackageManager.resolveActivity(any(), 0) } returns null

        assertNull(createUseCase().invoke(COMPONENT_NAME))
    }

    private fun TestScope.createUseCase() =
        GetActivityApplicationInfoUseCase(mockContext, UnconfinedTestDispatcher(testScheduler))

    private fun resolveInfo(icon: Drawable): ResolveInfo {
        val activityInfo = mockk<ActivityInfo>().apply {
            packageName = COMPONENT_NAME.packageName
            name = COMPONENT_NAME.className
            every { loadLabel(mockPackageManager) } returns APP_NAME
            every { loadIcon(mockPackageManager) } returns icon
        }

        return ResolveInfo().apply { this.activityInfo = activityInfo }
    }
}

private val COMPONENT_NAME = ComponentName("com.example.app", "com.example.app.MainActivity")
private const val APP_NAME = "Example"
