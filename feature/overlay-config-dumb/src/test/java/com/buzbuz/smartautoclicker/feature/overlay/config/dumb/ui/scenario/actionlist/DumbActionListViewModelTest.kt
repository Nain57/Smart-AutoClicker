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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.scenario.actionlist

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.GetEditedDumbActionsDetailsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.DumbActionDetails
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy.toDumbActionDetails
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.DumbActionType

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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbActionListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val actionsDetails = MutableStateFlow<List<DumbActionDetails>?>(null)
    private val actionsToCopy = MutableStateFlow<List<DumbAction>>(emptyList())

    private val mockGetEditedDumbActionsDetails: GetEditedDumbActionsDetailsUseCase = mockk {
        every { invoke(withPositions = true) } returns actionsDetails
    }
    private val mockDumbEditionRepository: DumbEditionRepository = mockk(relaxed = true) {
        every { actionsToCopy } returns this@DumbActionListViewModelTest.actionsToCopy
    }

    private lateinit var context: Context
    private lateinit var viewModel: DumbActionListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = RuntimeEnvironment.getApplication()
        viewModel = DumbActionListViewModel(mockGetEditedDumbActionsDetails, mockDumbEditionRepository)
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
    fun uiState_actionsAndNoCopy() = runUiStateTest {
        val details = listOf(testDumbClick().details(), testDumbPause().details())
        actionsDetails.value = details

        assertEquals(DumbActionListUiState(actions = details, isCopyVisible = false), viewModel.uiState.value)
    }

    @Test
    fun uiState_actionsToCopy_copyVisible() = runUiStateTest {
        actionsDetails.value = emptyList()
        actionsToCopy.value = listOf(testDumbClick())

        assertEquals(DumbActionListUiState(actions = emptyList(), isCopyVisible = true), viewModel.uiState.value)
    }

    @Test
    fun updateDumbActionOrder_updatesRepositoryActions() {
        val click = testDumbClick()
        val pause = testDumbPause()

        viewModel.updateDumbActionOrder(listOf(pause.details(), click.details()))

        verify { mockDumbEditionRepository.updateDumbActions(listOf(pause, click)) }
    }

    @Test
    fun createNewDumbAction_createsActionOfType() {
        val gesture = testDumbGesture()
        every { mockDumbEditionRepository.dumbActionBuilder.createNewDumbGesture(context) } returns gesture

        assertEquals(gesture, viewModel.createNewDumbAction(context, DumbActionType.GESTURE))
    }

    @Test
    fun addDumbAction_addsRepositoryActionAtTheEnd() {
        val pause = testDumbPause()

        viewModel.addDumbAction(pause)

        verify { mockDumbEditionRepository.addNewDumbAction(pause, null) }
    }

    @Test
    fun updateDumbAction_updatesRepositoryAction() {
        val pause = testDumbPause()

        viewModel.updateDumbAction(pause)

        verify { mockDumbEditionRepository.updateDumbAction(pause) }
    }

    @Test
    fun deleteDumbAction_deletesRepositoryAction() {
        val pause = testDumbPause()

        viewModel.deleteDumbAction(pause)

        verify { mockDumbEditionRepository.deleteDumbAction(pause) }
    }

    private fun DumbAction.details(): DumbActionDetails =
        toDumbActionDetails(context)

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }
}
