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
package com.buzbuz.smartautoclicker.scenarios.viewmodel

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityService
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], application = Application::class)
class StartScenarioUseCaseTest {

    private val mockLocalService: LocalAccessibilityService = mockk(relaxed = true)
    private val mockServiceConnection: LocalAccessibilityServiceConnection = mockk()

    private lateinit var application: Application
    private lateinit var useCase: StartScenarioUseCase

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        every { mockServiceConnection.getLocalService() } returns mockLocalService

        useCase = StartScenarioUseCase(application, mockServiceConnection)
    }

    @Test
    fun `startDumbScenario starts the scenario when the permission is granted`() {
        shadowOf(application).grantPermissions(Manifest.permission.FOREGROUND_SERVICE)

        assertTrue(useCase.startDumbScenario(DUMB_SCENARIO))
        verify(exactly = 1) { mockLocalService.startDumbScenario(DUMB_SCENARIO) }
    }

    @Test
    fun `startDumbScenario doesn't start the scenario when the permission is denied`() {
        shadowOf(application).denyPermissions(Manifest.permission.FOREGROUND_SERVICE)

        assertFalse(useCase.startDumbScenario(DUMB_SCENARIO))
        verify(exactly = 0) { mockLocalService.startDumbScenario(any()) }
    }

    @Test
    fun `startSmartScenario starts the scenario when the permission is granted`() {
        shadowOf(application).grantPermissions(Manifest.permission.FOREGROUND_SERVICE)
        val data = Intent()

        assertTrue(useCase.startSmartScenario(RESULT_CODE, data, SMART_SCENARIO))
        verify(exactly = 1) { mockLocalService.startSmartScenario(RESULT_CODE, data, SMART_SCENARIO) }
    }

    @Test
    fun `startSmartScenario doesn't start the scenario when the permission is denied`() {
        shadowOf(application).denyPermissions(Manifest.permission.FOREGROUND_SERVICE)

        assertFalse(useCase.startSmartScenario(RESULT_CODE, Intent(), SMART_SCENARIO))
        verify(exactly = 0) { mockLocalService.startSmartScenario(any(), any(), any()) }
    }

    @Test
    fun `scenario start is reported even when the accessibility service is not running`() {
        shadowOf(application).grantPermissions(Manifest.permission.FOREGROUND_SERVICE)
        every { mockServiceConnection.getLocalService() } returns null

        assertTrue(useCase.startDumbScenario(DUMB_SCENARIO))
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.O_MR1])
    fun `foreground service permission is not required before Android P`() {
        shadowOf(application).denyPermissions(Manifest.permission.FOREGROUND_SERVICE)

        assertTrue(useCase.startDumbScenario(DUMB_SCENARIO))
        verify(exactly = 1) { mockLocalService.startDumbScenario(DUMB_SCENARIO) }
    }
}

private const val RESULT_CODE = 42

private val DUMB_SCENARIO = DumbScenario(
    id = Identifier(databaseId = 1L),
    name = "Dumb",
    repeatCount = 1,
    isRepeatInfinite = false,
    maxDurationMin = 1,
    isDurationInfinite = true,
    randomize = false,
)

private val SMART_SCENARIO = Scenario(
    id = Identifier(databaseId = 2L),
    name = "Smart",
    detectionQuality = 1200,
)
