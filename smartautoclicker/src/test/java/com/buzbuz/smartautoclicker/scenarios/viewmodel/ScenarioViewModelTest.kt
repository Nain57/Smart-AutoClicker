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

import android.app.Activity
import android.content.Intent

import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityService
import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase
import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.UserConsentState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioViewModelTest {

    private val userConsentStateFlow = MutableStateFlow(UserConsentState.UNKNOWN)

    private val mockRevenueRepository: IRevenueRepository = mockk(relaxed = true)
    private val mockQualityRepository: QualityRepository = mockk(relaxed = true)
    private val mockRequestServicePermissions: RequestServicePermissionsUseCase = mockk(relaxed = true)
    private val mockSettingsRepository: SettingsRepository = mockk()
    private val mockLocalService: LocalAccessibilityService = mockk(relaxed = true)
    private val mockServiceConnection: LocalAccessibilityServiceConnection = mockk()
    private val mockStartScenario: StartScenarioUseCase = mockk()
    private val mockTutorialRepository: TutorialRepository = mockk()

    private lateinit var viewModel: ScenarioViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockRevenueRepository.userConsentState } returns userConsentStateFlow
        every { mockServiceConnection.getLocalService() } returns mockLocalService
        every { mockTutorialRepository.isTutorialStarted() } returns false

        viewModel = ScenarioViewModel(
            revenueRepository = mockRevenueRepository,
            qualityRepository = mockQualityRepository,
            requestServicePermissions = mockRequestServicePermissions,
            settingsRepository = mockSettingsRepository,
            serviceConnection = mockServiceConnection,
            startScenario = mockStartScenario,
            tutorialRepository = mockTutorialRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `userConsentState follows the revenue repository`() {
        assertEquals(UserConsentState.UNKNOWN, viewModel.userConsentState.value)

        userConsentStateFlow.value = UserConsentState.CAN_REQUEST_ADS

        assertEquals(UserConsentState.CAN_REQUEST_ADS, viewModel.userConsentState.value)
    }

    @Test
    fun `isEntireScreenCaptureForced reads the settings`() {
        every { mockSettingsRepository.isEntireScreenCaptureForced() } returns true

        assertTrue(viewModel.isEntireScreenCaptureForced())
    }

    @Test
    fun `requestUserConsentIfNeeded refreshes the purchases and starts the consent flow`() {
        val activity: Activity = mockk()

        viewModel.requestUserConsentIfNeeded(activity)

        verify(exactly = 1) { mockRevenueRepository.refreshPurchases() }
        verify(exactly = 1) { mockRevenueRepository.startUserConsentRequestUiFlowIfNeeded(activity) }
    }

    @Test
    fun `refreshPurchaseState refreshes the purchases`() {
        viewModel.refreshPurchaseState()

        verify(exactly = 1) { mockRevenueRepository.refreshPurchases() }
    }

    @Test
    fun `loadDumbScenario starts the scenario with the use case`() {
        val scenario: DumbScenario = mockk()
        every { mockStartScenario.startDumbScenario(scenario) } returns true

        assertTrue(viewModel.loadDumbScenario(scenario))
    }

    @Test
    fun `loadSmartScenario reports the failure of the use case`() {
        val scenario: Scenario = mockk()
        val data: Intent = mockk()
        every { mockStartScenario.startSmartScenario(RESULT_CODE, data, scenario) } returns false

        assertFalse(viewModel.loadSmartScenario(RESULT_CODE, data, scenario))
    }

    @Test
    fun `stopScenario stops the scenario in the accessibility service`() {
        viewModel.stopScenario()

        verify(exactly = 1) { mockLocalService.stopScenario() }
    }

    @Test
    fun `stopScenario does nothing when the accessibility service is not running`() {
        every { mockServiceConnection.getLocalService() } returns null

        viewModel.stopScenario()

        verify(exactly = 0) { mockLocalService.stopScenario() }
    }

    @Test
    fun `stopScenario keeps the scenario of a running tutorial game`() {
        every { mockTutorialRepository.isTutorialStarted() } returns true

        viewModel.stopScenario()

        verify(exactly = 0) { mockLocalService.stopScenario() }
    }
}

private const val RESULT_CODE = 42
