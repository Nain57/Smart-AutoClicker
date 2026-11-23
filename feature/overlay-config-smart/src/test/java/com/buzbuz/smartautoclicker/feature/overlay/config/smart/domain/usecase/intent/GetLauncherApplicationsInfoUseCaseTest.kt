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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetLauncherApplicationsInfoUseCaseTest {

    private val mockPackageManager: PackageManager = mockk()
    private val mockContext: Context = mockk()

    @Before
    fun setUp() {
        every { mockContext.packageManager } returns mockPackageManager
    }

    @Test
    fun `launcher activities are queried`() = runTest {
        val intentSlot = slot<Intent>()
        every { mockPackageManager.queryIntentActivities(capture(intentSlot), 0) } returns mutableListOf()

        createUseCase().invoke()

        assertEquals(Intent.ACTION_MAIN, intentSlot.captured.action)
        assertEquals(setOf(Intent.CATEGORY_LAUNCHER), intentSlot.captured.categories)
    }

    @Test
    fun `application info of the activities are resolved`() = runTest {
        val icon = mockk<Drawable>()
        every { mockPackageManager.queryIntentActivities(any(), 0) } returns
                mutableListOf(resolveInfo(COMPONENT_NAME, APP_NAME, icon))

        assertEquals(listOf(AndroidApplicationInfo(COMPONENT_NAME, APP_NAME, icon)), createUseCase().invoke())
    }

    @Test
    fun `applications are sorted by name ignoring the case`() = runTest {
        every { mockPackageManager.queryIntentActivities(any(), 0) } returns mutableListOf(
            resolveInfo(ComponentName("com.c", "Main"), "camera", mockk()),
            resolveInfo(ComponentName("com.b", "Main"), "Browser", mockk()),
            resolveInfo(ComponentName("com.a", "Main"), "Agenda", mockk()),
        )

        assertEquals(listOf("Agenda", "Browser", "camera"), createUseCase().invoke().map { it.name })
    }

    @Test
    fun `activity without info is ignored`() = runTest {
        every { mockPackageManager.queryIntentActivities(any(), 0) } returns mutableListOf(ResolveInfo())

        assertTrue(createUseCase().invoke().isEmpty())
    }

    private fun TestScope.createUseCase() =
        GetLauncherApplicationsInfoUseCase(mockContext, UnconfinedTestDispatcher(testScheduler))

    private fun resolveInfo(componentName: ComponentName, appName: String, icon: Drawable): ResolveInfo {
        val activityInfo = mockk<ActivityInfo>().apply {
            packageName = componentName.packageName
            name = componentName.className
            every { loadLabel(mockPackageManager) } returns appName
            every { loadIcon(mockPackageManager) } returns icon
        }

        return ResolveInfo().apply { this.activityInfo = activityInfo }
    }
}

private val COMPONENT_NAME = ComponentName("com.example.app", "com.example.app.MainActivity")
private const val APP_NAME = "Example"
