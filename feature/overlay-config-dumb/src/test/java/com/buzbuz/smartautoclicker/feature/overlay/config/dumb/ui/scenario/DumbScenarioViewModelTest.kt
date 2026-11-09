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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario

import android.os.Build

import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario

import io.mockk.every
import io.mockk.mockk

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
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbScenarioViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val editedDumbScenario = MutableStateFlow<DumbScenario?>(null)
    private val mockDumbEditionRepository: DumbEditionRepository = mockk {
        every { editedDumbScenario } returns this@DumbScenarioViewModelTest.editedDumbScenario
    }

    private lateinit var viewModel: DumbScenarioViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = DumbScenarioViewModel(mockDumbEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_validScenario_noErrorsAndCanBeSaved() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario()

        assertEquals(DumbScenarioDialogUiState(pagesInError = emptySet(), canBeSaved = true), viewModel.uiState.value)
    }

    @Test
    fun uiState_noScenario_allPagesInError() = runUiStateTest {
        assertEquals(
            DumbScenarioDialogUiState(
                pagesInError = setOf(DumbScenarioPage.CONFIG, DumbScenarioPage.ACTIONS),
                canBeSaved = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_emptyName_configInError() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(name = "")

        assertEquals(
            DumbScenarioDialogUiState(pagesInError = setOf(DumbScenarioPage.CONFIG), canBeSaved = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_noActions_actionsInError() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(actions = emptyList())

        assertEquals(
            DumbScenarioDialogUiState(pagesInError = setOf(DumbScenarioPage.ACTIONS), canBeSaved = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_invalidAction_actionsInError() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(actions = listOf(testDumbClick(), testDumbPause(name = "")))

        assertEquals(
            DumbScenarioDialogUiState(pagesInError = setOf(DumbScenarioPage.ACTIONS), canBeSaved = false),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_followsEditions() = runUiStateTest {
        editedDumbScenario.value = testDumbScenario(name = "")
        editedDumbScenario.value = testDumbScenario(name = "Fixed")

        assertEquals(DumbScenarioDialogUiState(pagesInError = emptySet(), canBeSaved = true), viewModel.uiState.value)
    }

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }
}
