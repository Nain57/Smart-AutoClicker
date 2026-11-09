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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.mainmenu.DumbMainMenuModel
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.mainmenu.DumbMainMenuUiState

import io.mockk.coEvery
import io.mockk.coVerify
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

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
class DumbMainMenuModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val isRunning = MutableStateFlow(false)
    private val dumbScenario = MutableStateFlow<DumbScenario?>(null)
    private val isEditionSynchronized = MutableStateFlow(true)
    private val shouldShowTip = MutableStateFlow(false)

    private val mockDumbEngine: DumbEngine = mockk(relaxed = true) {
        every { isRunning } returns this@DumbMainMenuModelTest.isRunning
        every { dumbScenario } returns this@DumbMainMenuModelTest.dumbScenario
    }
    private val mockDumbEditionRepository: DumbEditionRepository = mockk(relaxed = true) {
        every { isEditionSynchronized } returns this@DumbMainMenuModelTest.isEditionSynchronized
    }
    private val mockTutorialRepository: TutorialRepository = mockk {
        every { shouldShowTip(any()) } returns this@DumbMainMenuModelTest.shouldShowTip
    }

    private lateinit var viewModel: DumbMainMenuModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = DumbMainMenuModel(mockDumbEditionRepository, mockDumbEngine, mockTutorialRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_playButtonEnabled_whenScenarioValidAndSynchronized() {
        dumbScenario.value = mockScenario(isValid = true)

        assertEquals(DumbMainMenuUiState(isPlaying = false, isPlayButtonEnabled = true), viewModel.uiState.value)
    }

    @Test
    fun uiState_playButtonDisabled_whenNoScenario() {
        assertEquals(DumbMainMenuUiState(isPlaying = false, isPlayButtonEnabled = false), viewModel.uiState.value)
    }

    @Test
    fun uiState_playButtonDisabled_whenScenarioInvalid() {
        dumbScenario.value = mockScenario(isValid = false)

        assertFalse(viewModel.uiState.value!!.isPlayButtonEnabled)
    }

    @Test
    fun uiState_playButtonDisabled_whenEditionNotSynchronized() {
        dumbScenario.value = mockScenario(isValid = true)
        isEditionSynchronized.value = false

        assertFalse(viewModel.uiState.value!!.isPlayButtonEnabled)
    }

    @Test
    fun uiState_isPlaying_followsEngine() {
        isRunning.value = true

        assertTrue(viewModel.uiState.value!!.isPlaying)
    }

    @Test
    fun toggleScenarioPlay_startsScenario_whenNotRunning() {
        viewModel.toggleScenarioPlay()

        verify(exactly = 1) { mockDumbEngine.startDumbScenario() }
        verify(exactly = 0) { mockDumbEngine.stopDumbScenario() }
    }

    @Test
    fun toggleScenarioPlay_stopsScenario_whenRunning() {
        isRunning.value = true

        viewModel.toggleScenarioPlay()

        verify(exactly = 1) { mockDumbEngine.stopDumbScenario() }
        verify(exactly = 0) { mockDumbEngine.startDumbScenario() }
    }

    @Test
    fun stopScenarioPlay_stopsAndReturnsTrue_whenRunning() {
        isRunning.value = true

        assertTrue(viewModel.stopScenarioPlay())
        verify(exactly = 1) { mockDumbEngine.stopDumbScenario() }
    }

    @Test
    fun stopScenarioPlay_returnsFalse_whenNotRunning() {
        assertFalse(viewModel.stopScenarioPlay())
        verify(exactly = 0) { mockDumbEngine.stopDumbScenario() }
    }

    @Test
    fun shouldShowStopVolumeDownTutorialDialog_true_whenTipNotDismissedAndNotRunning() {
        shouldShowTip.value = true

        assertTrue(viewModel.shouldShowStopVolumeDownTutorialDialog())
    }

    @Test
    fun shouldShowStopVolumeDownTutorialDialog_false_whenRunning() {
        shouldShowTip.value = true
        isRunning.value = true

        assertFalse(viewModel.shouldShowStopVolumeDownTutorialDialog())
    }

    @Test
    fun shouldShowStopVolumeDownTutorialDialog_false_whenTipDismissed() {
        assertFalse(viewModel.shouldShowStopVolumeDownTutorialDialog())
    }

    @Test
    fun startScenarioEdition_startsEditionOfEngineScenario() {
        dumbScenario.value = mockScenario(isValid = true)
        coEvery { mockDumbEditionRepository.startEdition(SCENARIO_DB_ID) } returns true
        val editionStarted = CountDownLatch(1)

        viewModel.startScenarioEdition { editionStarted.countDown() }

        assertTrue(editionStarted.await(1, TimeUnit.SECONDS))
        coVerify(exactly = 1) { mockDumbEditionRepository.startEdition(SCENARIO_DB_ID) }
    }

    @Test
    fun startScenarioEdition_doesNothing_whenNoScenario() {
        viewModel.startScenarioEdition {}

        coVerify(exactly = 0) { mockDumbEditionRepository.startEdition(any()) }
    }

    @Test
    fun saveScenarioChanges_savesEditions() {
        viewModel.saveScenarioChanges()

        coVerify(exactly = 1, timeout = 1000) { mockDumbEditionRepository.saveEditions() }
    }

    @Test
    fun cancelScenarioChanges_stopsEdition() {
        viewModel.cancelScenarioChanges()

        verify(exactly = 1) { mockDumbEditionRepository.stopEdition() }
    }

    private fun mockScenario(isValid: Boolean): DumbScenario = mockk {
        every { isValid() } returns isValid
        every { id } returns Identifier(databaseId = SCENARIO_DB_ID)
    }
}

private const val SCENARIO_DB_ID = 42L
