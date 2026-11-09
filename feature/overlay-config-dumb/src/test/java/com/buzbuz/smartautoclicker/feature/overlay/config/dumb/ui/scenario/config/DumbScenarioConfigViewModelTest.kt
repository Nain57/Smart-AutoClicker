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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.config

import android.os.Build

import com.buzbuz.smartautoclicker.core.dumb.domain.model.DUMB_SCENARIO_MAX_DURATION_MINUTES
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbScenarioConfigViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val editedDumbScenario = MutableStateFlow<DumbScenario?>(null)
    private val mockDumbEditionRepository: DumbEditionRepository = mockk {
        every { editedDumbScenario } returns this@DumbScenarioConfigViewModelTest.editedDumbScenario
        every { updateDumbScenario(any()) } answers {
            this@DumbScenarioConfigViewModelTest.editedDumbScenario.value = firstArg()
        }
    }

    private lateinit var viewModel: DumbScenarioConfigViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = DumbScenarioConfigViewModel(mockDumbEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_noScenario_isNull() = runUiStateTest {
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun uiState_mapsScenario() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(
            name = "My scenario",
            repeatCount = 5,
            isRepeatInfinite = false,
            maxDurationMin = 10,
            isDurationInfinite = true,
            randomize = true,
        )

        assertEquals(
            DumbScenarioConfigUiState(
                name = "My scenario",
                isNameInError = false,
                repeat = InfiniteValueUiState(value = "5", isInError = false, isInfinite = false),
                maxDuration = InfiniteValueUiState(value = "10", isInError = false, isInfinite = true),
                randomizeChecked = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_invalidValues_inError() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(
            name = "",
            repeatCount = 0,
            isRepeatInfinite = false,
            maxDurationMin = 0,
            isDurationInfinite = false,
        )

        val uiState = viewModel.uiState.value!!
        assertTrue(uiState.isNameInError)
        assertTrue(uiState.repeat.isInError)
        assertTrue(uiState.maxDuration.isInError)
    }

    @Test
    fun uiState_invalidInfiniteValues_notInError() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(
            repeatCount = 0,
            isRepeatInfinite = true,
            maxDurationMin = 0,
            isDurationInfinite = true,
        )

        val uiState = viewModel.uiState.value!!
        assertFalse(uiState.repeat.isInError)
        assertFalse(uiState.maxDuration.isInError)
    }

    @Test
    fun setDumbScenarioName_updatesScenario() {
        editedDumbScenario.value = testDumbScenario(name = "Old")

        viewModel.setDumbScenarioName("New")

        assertEquals("New", editedDumbScenario.value?.name)
    }

    @Test
    fun setRepeatCount_updatesScenario() {
        editedDumbScenario.value = testDumbScenario(repeatCount = 1)

        viewModel.setRepeatCount("42")

        assertEquals(42, editedDumbScenario.value?.repeatCount)
    }

    @Test
    fun setRepeatCount_empty_setsZero() {
        editedDumbScenario.value = testDumbScenario(repeatCount = 1)

        viewModel.setRepeatCount("")

        assertEquals(0, editedDumbScenario.value?.repeatCount)
    }

    @Test
    fun setRepeatCount_aboveMax_coercedToMax() {
        editedDumbScenario.value = testDumbScenario(repeatCount = 1)

        viewModel.setRepeatCount("999999")

        assertEquals(REPEAT_COUNT_MAX_VALUE, editedDumbScenario.value?.repeatCount)
    }

    @Test
    fun setMaxDurationMinutes_updatesScenario() {
        editedDumbScenario.value = testDumbScenario(maxDurationMin = 1)

        viewModel.setMaxDurationMinutes("30")

        assertEquals(30, editedDumbScenario.value?.maxDurationMin)
    }

    @Test
    fun setMaxDurationMinutes_aboveMax_coercedToMax() {
        editedDumbScenario.value = testDumbScenario(maxDurationMin = 1)

        viewModel.setMaxDurationMinutes("9999")

        assertEquals(DUMB_SCENARIO_MAX_DURATION_MINUTES, editedDumbScenario.value?.maxDurationMin)
    }

    @Test
    fun toggleInfiniteRepeat_togglesValue() {
        editedDumbScenario.value = testDumbScenario(isRepeatInfinite = false)

        viewModel.toggleInfiniteRepeat()
        assertEquals(true, editedDumbScenario.value?.isRepeatInfinite)

        viewModel.toggleInfiniteRepeat()
        assertEquals(false, editedDumbScenario.value?.isRepeatInfinite)
    }

    @Test
    fun toggleInfiniteMaxDuration_togglesValue() {
        editedDumbScenario.value = testDumbScenario(isDurationInfinite = false)

        viewModel.toggleInfiniteMaxDuration()

        assertEquals(true, editedDumbScenario.value?.isDurationInfinite)
    }

    @Test
    fun toggleRandomization_togglesValue() {
        editedDumbScenario.value = testDumbScenario(randomize = false)

        viewModel.toggleRandomization()

        assertEquals(true, editedDumbScenario.value?.randomize)
    }

    @Test
    fun setters_noScenario_noUpdate() {
        viewModel.setDumbScenarioName("Name")
        viewModel.setRepeatCount("2")
        viewModel.toggleInfiniteRepeat()
        viewModel.setMaxDurationMinutes("2")
        viewModel.toggleInfiniteMaxDuration()
        viewModel.toggleRandomization()

        verify(exactly = 0) { mockDumbEditionRepository.updateDumbScenario(any()) }
    }

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }
}
