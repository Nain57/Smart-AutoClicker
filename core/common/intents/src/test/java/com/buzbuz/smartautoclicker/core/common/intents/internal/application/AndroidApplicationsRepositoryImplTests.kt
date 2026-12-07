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
package com.buzbuz.smartautoclicker.core.common.intents.internal.application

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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class AndroidApplicationsRepositoryImplTests {

    private val mockPackageManager: PackageManager = mockk()
    private val mockContext: Context = mockk()

    private lateinit var repository: AndroidApplicationsRepositoryImpl

    @Before
    fun setUp() {
        every { mockContext.packageManager } returns mockPackageManager
        repository = AndroidApplicationsRepositoryImpl(mockContext)
    }

    @Test
    fun `application label of the intent is resolved`() {
        val intent = Intent(Intent.ACTION_MAIN).setComponent(COMPONENT_NAME)
        every { mockPackageManager.resolveActivity(intent, 0) } returns resolveInfo(COMPONENT_NAME, APP_NAME, mockk())

        assertEquals(APP_NAME, repository.getApplicationLabel(intent))
    }

    @Test
    fun `application label of an unknown activity is null`() {
        every { mockPackageManager.resolveActivity(any(), 0) } returns null

        assertNull(repository.getApplicationLabel(Intent(Intent.ACTION_MAIN).setComponent(COMPONENT_NAME)))
    }

    @Test
    fun `application info of the intent is resolved`() {
        val icon = mockk<Drawable>()
        val intent = Intent(Intent.ACTION_MAIN).setComponent(COMPONENT_NAME)
        every { mockPackageManager.resolveActivity(intent, 0) } returns resolveInfo(COMPONENT_NAME, APP_NAME, icon)

        assertEquals(AndroidApplicationInfo(COMPONENT_NAME, APP_NAME, icon), repository.getApplicationInfo(intent))
    }

    @Test
    fun `application info of an unknown activity is null`() {
        every { mockPackageManager.resolveActivity(any(), 0) } returns null

        assertNull(repository.getApplicationInfo(Intent(Intent.ACTION_MAIN).setComponent(COMPONENT_NAME)))
    }

    @Test
    fun `launcher activities are queried`() {
        val intentSlot = slot<Intent>()
        every { mockPackageManager.queryIntentActivities(capture(intentSlot), 0) } returns mutableListOf()

        repository.getLauncherApplicationsInfo()

        assertEquals(Intent.ACTION_MAIN, intentSlot.captured.action)
        assertEquals(setOf(Intent.CATEGORY_LAUNCHER), intentSlot.captured.categories)
    }

    @Test
    fun `application info of the launcher activities are resolved`() {
        val icon = mockk<Drawable>()
        every { mockPackageManager.queryIntentActivities(any(), 0) } returns
                mutableListOf(resolveInfo(COMPONENT_NAME, APP_NAME, icon))

        assertEquals(
            listOf(AndroidApplicationInfo(COMPONENT_NAME, APP_NAME, icon)),
            repository.getLauncherApplicationsInfo(),
        )
    }

    @Test
    fun `launcher activity without info is ignored`() {
        every { mockPackageManager.queryIntentActivities(any(), 0) } returns mutableListOf(ResolveInfo())

        assertTrue(repository.getLauncherApplicationsInfo().isEmpty())
    }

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
