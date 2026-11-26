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
package com.buzbuz.smartautoclicker.feature.qstile.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.lifecycle.SavedStateHandle

import com.buzbuz.smartautoclicker.core.common.accessibility.domain.ScenarioStartOptions
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding

import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class QSTileLauncherViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private var tileBinding: TileBinding? = binding(isSmart = false)

    private val mockQsTileRepository: QSTileRepository = mockk {
        every { startDumbScenario(any(), any()) } returns Unit
        every { startSmartScenario(any(), any(), any(), any()) } returns Unit
        coEvery { getTileBinding(any()) } answers { tileBinding?.takeIf { it.slot == firstArg<Int>() } }
    }
    private val mockRequestServicePermissions: RequestServicePermissionsUseCase = mockk()
    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk()

    private val onAllGranted = slot<() -> Unit>()
    private val onMandatoryDenied = slot<(() -> Unit)?>()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every {
            mockRequestServicePermissions(any(), any(), capture(onAllGranted), captureNullable(onMandatoryDenied))
        } just runs
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(slot: Int? = SLOT) =
        QSTileLauncherViewModel(
            savedStateHandle = SavedStateHandle(
                buildMap { slot?.let { put(EXTRA_TILE_SLOT, it) } }
            ),
            ioDispatcher = testDispatcher,
            qsTileRepository = mockQsTileRepository,
            requestServicePermissions = mockRequestServicePermissions,
            smartRepository = mockSmartRepository,
            dumbRepository = mockDumbRepository,
            settingsRepository = mockSettingsRepository,
        )

    @Test
    fun `permissions are requested first`() {
        assertEquals(QSTileLauncherUiState.RequestPermissions, createViewModel().uiState.value)
    }

    @Test
    fun `finished without slot`() {
        assertEquals(QSTileLauncherUiState.Finished, createViewModel(slot = null).uiState.value)
    }

    @Test
    fun `finished with an invalid slot`() {
        assertEquals(QSTileLauncherUiState.Finished, createViewModel(slot = 0).uiState.value)
    }

    @Test
    fun `finished when the slot is no longer bound once permissions are granted`() {
        tileBinding = null
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        verify(exactly = 0) { mockQsTileRepository.startDumbScenario(any(), any()) }
        assertEquals(QSTileLauncherUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `permission flow is started from the activity`() {
        val activity: ComponentActivity = mockk()

        createViewModel().startPermissionFlow(activity)

        verify { mockRequestServicePermissions(activity, any(), any(), any()) }
    }

    @Test
    fun `permission flow uses the tile accessibility service state`() {
        val isServiceRunning = slot<() -> Boolean>()
        every { mockRequestServicePermissions(any(), capture(isServiceRunning), any(), any()) } just runs
        createViewModel().startPermissionFlow(mockk())

        every { mockQsTileRepository.isAccessibilityServiceStarted() } returns true
        assertTrue(isServiceRunning.captured())

        every { mockQsTileRepository.isAccessibilityServiceStarted() } returns false
        assertFalse(isServiceRunning.captured())
    }

    @Test
    fun `finished when a mandatory permission is denied`() {
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onMandatoryDenied.captured?.invoke()

        assertEquals(QSTileLauncherUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `dumb scenario is started once permissions are granted`() {
        val scenario: DumbScenario = mockk()
        coEvery { mockDumbRepository.getDumbScenario(SCENARIO_ID) } returns scenario
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        verify { mockQsTileRepository.startDumbScenario(scenario, ScenarioStartOptions()) }
        assertEquals(QSTileLauncherUiState.ScenarioStarted, viewModel.uiState.value)
    }

    @Test
    fun `dumb scenario is started with the tile options`() {
        val scenario: DumbScenario = mockk()
        coEvery { mockDumbRepository.getDumbScenario(SCENARIO_ID) } returns scenario
        tileBinding = binding(isSmart = false, autoStart = true, hideOverlay = true)
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        verify {
            mockQsTileRepository.startDumbScenario(scenario, ScenarioStartOptions(autoStart = true, hideOverlay = true))
        }
    }

    @Test
    fun `dumb scenario is started with auto start only`() {
        val scenario: DumbScenario = mockk()
        coEvery { mockDumbRepository.getDumbScenario(SCENARIO_ID) } returns scenario
        tileBinding = binding(isSmart = false, autoStart = true, hideOverlay = false)
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        verify { mockQsTileRepository.startDumbScenario(scenario, ScenarioStartOptions(autoStart = true)) }
    }

    @Test
    fun `overlay is not hidden without auto start`() {
        val scenario: DumbScenario = mockk()
        coEvery { mockDumbRepository.getDumbScenario(SCENARIO_ID) } returns scenario
        tileBinding = binding(isSmart = false, autoStart = false, hideOverlay = true)
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        verify { mockQsTileRepository.startDumbScenario(scenario, ScenarioStartOptions()) }
    }

    @Test
    fun `finished when the dumb scenario doesn't exist`() {
        coEvery { mockDumbRepository.getDumbScenario(SCENARIO_ID) } returns null
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        verify(exactly = 0) { mockQsTileRepository.startDumbScenario(any(), any()) }
        assertEquals(QSTileLauncherUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `media projection is requested for smart scenario once permissions are granted`() {
        every { mockSettingsRepository.isEntireScreenCaptureForced() } returns true
        tileBinding = binding(isSmart = true)
        val viewModel = createViewModel()
        viewModel.startPermissionFlow(mockk())

        onAllGranted.captured()

        assertEquals(QSTileLauncherUiState.RequestMediaProjection(forceEntireScreen = true), viewModel.uiState.value)
    }

    @Test
    fun `waiting for media projection once requested`() {
        val viewModel = createViewModel()

        viewModel.onMediaProjectionRequested()

        assertEquals(QSTileLauncherUiState.WaitingMediaProjection, viewModel.uiState.value)
    }

    @Test
    fun `smart scenario is started with the media projection result`() {
        val scenario: Scenario = mockk()
        val projectionData: Intent = mockk()
        coEvery { mockSmartRepository.getScenario(SCENARIO_ID) } returns scenario
        tileBinding = binding(isSmart = true)
        val viewModel = createViewModel()

        viewModel.onMediaProjectionResult(Activity.RESULT_OK, projectionData)

        verify {
            mockQsTileRepository.startSmartScenario(Activity.RESULT_OK, projectionData, scenario, ScenarioStartOptions())
        }
        assertEquals(QSTileLauncherUiState.ScenarioStarted, viewModel.uiState.value)
    }

    @Test
    fun `smart scenario is started with the tile options`() {
        val scenario: Scenario = mockk()
        val projectionData: Intent = mockk()
        coEvery { mockSmartRepository.getScenario(SCENARIO_ID) } returns scenario
        tileBinding = binding(isSmart = true, autoStart = true, hideOverlay = true)
        val viewModel = createViewModel()

        viewModel.onMediaProjectionResult(Activity.RESULT_OK, projectionData)

        verify {
            mockQsTileRepository.startSmartScenario(
                Activity.RESULT_OK,
                projectionData,
                scenario,
                ScenarioStartOptions(autoStart = true, hideOverlay = true),
            )
        }
        assertEquals(QSTileLauncherUiState.ScenarioStarted, viewModel.uiState.value)
    }

    @Test
    fun `finished when the smart scenario doesn't exist`() {
        coEvery { mockSmartRepository.getScenario(SCENARIO_ID) } returns null
        tileBinding = binding(isSmart = true)
        val viewModel = createViewModel()

        viewModel.onMediaProjectionResult(Activity.RESULT_OK, mockk())

        verify(exactly = 0) { mockQsTileRepository.startSmartScenario(any(), any(), any(), any()) }
        assertEquals(QSTileLauncherUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `smart scenario is not started when the slot was rebound to a dumb scenario`() {
        tileBinding = binding(isSmart = false)
        val viewModel = createViewModel()

        viewModel.onMediaProjectionResult(Activity.RESULT_OK, mockk())

        verify(exactly = 0) { mockQsTileRepository.startSmartScenario(any(), any(), any(), any()) }
        assertEquals(QSTileLauncherUiState.Finished, viewModel.uiState.value)
    }

    @Test
    fun `media projection denied when canceled`() {
        val viewModel = createViewModel()

        viewModel.onMediaProjectionResult(Activity.RESULT_CANCELED, mockk())

        verify(exactly = 0) { mockQsTileRepository.startSmartScenario(any(), any(), any(), any()) }
        assertEquals(QSTileLauncherUiState.MediaProjectionDenied, viewModel.uiState.value)
    }

    @Test
    fun `media projection denied without result data`() {
        val viewModel = createViewModel()

        viewModel.onMediaProjectionResult(Activity.RESULT_OK, null)

        assertEquals(QSTileLauncherUiState.MediaProjectionDenied, viewModel.uiState.value)
    }

    @Test
    fun `unsupported device when media projection is unavailable`() {
        val viewModel = createViewModel()

        viewModel.onMediaProjectionUnavailable()

        assertEquals(QSTileLauncherUiState.UnsupportedDevice, viewModel.uiState.value)
    }

    @Test
    fun `finished once the unsupported device dialog is dismissed`() {
        val viewModel = createViewModel()
        viewModel.onMediaProjectionUnavailable()

        viewModel.onUnsupportedDeviceDialogDismissed()

        assertEquals(QSTileLauncherUiState.Finished, viewModel.uiState.value)
    }

    private fun binding(isSmart: Boolean, autoStart: Boolean = false, hideOverlay: Boolean = false): TileBinding =
        TileBinding(
            slot = SLOT,
            scenarioId = SCENARIO_ID,
            isSmart = isSmart,
            autoStart = autoStart,
            hideOverlay = hideOverlay,
        )
}

private const val SLOT = 2
private const val SCENARIO_ID = 42L
