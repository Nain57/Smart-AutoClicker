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
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.application.AndroidApplicationInfo
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAndroidApplicationsRepository

import io.mockk.mockk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetActivityApplicationInfoUseCaseTest {

    private val applicationsRepository = TestAndroidApplicationsRepository()

    @Test
    fun `application info of the activity is resolved`() = runTest {
        val info = AndroidApplicationInfo(COMPONENT_NAME, APP_NAME, mockk())
        applicationsRepository.testApplications = listOf(info)

        assertEquals(info, createUseCase().invoke(COMPONENT_NAME))
    }

    @Test
    fun `unknown activity is null`() = runTest {
        assertNull(createUseCase().invoke(COMPONENT_NAME))
    }

    private fun TestScope.createUseCase() =
        GetActivityApplicationInfoUseCase(applicationsRepository, UnconfinedTestDispatcher(testScheduler))
}

private val COMPONENT_NAME = ComponentName("com.example.app", "com.example.app.MainActivity")
private const val APP_NAME = "Example"
