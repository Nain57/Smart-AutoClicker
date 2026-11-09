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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.copy

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.EditedDumbActionsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.TEST_SCENARIO_ID
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
class DumbActionCopyViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val editedDumbScenario = MutableStateFlow<DumbScenario?>(null)
    private val actionsToCopy = MutableSharedFlow<List<DumbAction>>(replay = 1)

    private val mockDumbActionBuilder: EditedDumbActionsBuilder = mockk()
    private val mockDumbEditionRepository: DumbEditionRepository = mockk {
        every { editedDumbScenario } returns this@DumbActionCopyViewModelTest.editedDumbScenario
        every { actionsToCopy } returns this@DumbActionCopyViewModelTest.actionsToCopy
        every { dumbActionBuilder } returns mockDumbActionBuilder
    }

    private lateinit var context: Context
    private lateinit var viewModel: DumbActionCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = RuntimeEnvironment.getApplication()
        viewModel = DumbActionCopyViewModel(context, GetCopyListEntriesUseCase(), mockDumbEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_noActions_isNull() = runUiStateTest {
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun uiState_noScenario_isEmpty() = runUiStateTest {
        actionsToCopy.tryEmit(listOf(testDumbClick()))

        assertEquals(DumbActionCopyUiState(items = emptyList()), viewModel.uiState.value)
    }

    @Test
    fun uiState_actionsAreSortedBySections() = runUiStateTest {
        val thisB = testDumbClick(id = 1, name = "B")
        val thisA = testDumbPause(id = 2, name = "A")
        val otherD = testDumbClick(id = 3, name = "D").copy(scenarioId = OTHER_SCENARIO_ID)
        val otherC = testDumbPause(id = 4, name = "C").copy(scenarioId = OTHER_SCENARIO_ID)
        setActionsToCopy(thisB, thisA, otherD, otherC)

        assertEquals(
            listOf(
                DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_this),
                thisA.item(),
                thisB.item(),
                DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_all),
                otherC.item(),
                otherD.item(),
            ),
            viewModel.uiState.value?.items,
        )
    }

    @Test
    fun uiState_emptySectionsAreNotDisplayed() = runUiStateTest {
        val other = testDumbClick(id = 3).copy(scenarioId = OTHER_SCENARIO_ID)
        setActionsToCopy(other)

        assertEquals(
            listOf(DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_all), other.item()),
            viewModel.uiState.value?.items,
        )
    }

    @Test
    fun uiState_identicalActionsAreDisplayedOnce() = runUiStateTest {
        val click = testDumbClick(id = 1)
        val identicalClick = testDumbClick(id = 2)
        val differentClick = testDumbClick(id = 3).copy(pressDurationMs = 500)
        setActionsToCopy(click, identicalClick, differentClick)

        assertEquals(
            listOf(
                DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_this),
                click.item(),
                differentClick.item(),
            ),
            viewModel.uiState.value?.items,
        )
    }

    @Test
    fun uiState_searchQuery_matchingActionsWithoutHeaders() = runUiStateTest {
        val thisClick = testDumbClick(id = 1, name = "Click ad")
        val thisPause = testDumbPause(id = 2, name = "Wait")
        val otherClick = testDumbClick(id = 3, name = "Skip AD").copy(scenarioId = OTHER_SCENARIO_ID)
        setActionsToCopy(thisClick, thisPause, otherClick)

        viewModel.updateSearchQuery("ad")

        assertEquals(listOf(thisClick.item(), otherClick.item()), viewModel.uiState.value?.items)
    }

    @Test
    fun uiState_searchQueryCleared_sectionsAreBack() = runUiStateTest {
        val click = testDumbClick(id = 1, name = "Click")
        setActionsToCopy(click)

        viewModel.updateSearchQuery("nothing")
        assertEquals(emptyList<DumbActionCopyItem>(), viewModel.uiState.value?.items)

        viewModel.updateSearchQuery("")
        assertEquals(
            listOf(DumbActionCopyItem.HeaderItem(R.string.list_header_copy_dumb_action_this), click.item()),
            viewModel.uiState.value?.items,
        )
    }

    @Test
    fun createDumbActionCopy_createsCopyWithBuilder() {
        val click = testDumbClick(id = 3).copy(scenarioId = OTHER_SCENARIO_ID)
        val copy = testDumbClick(id = 10)
        every { mockDumbActionBuilder.createNewDumbActionFrom(click) } returns copy

        assertEquals(copy, viewModel.createDumbActionCopy(click))
    }

    private fun setActionsToCopy(vararg actions: DumbAction) {
        editedDumbScenario.value = testDumbScenario(actions = actions.filter { it.scenarioId == TEST_SCENARIO_ID })
        actionsToCopy.tryEmit(actions.toList())
    }

    private fun DumbAction.item(): DumbActionCopyItem.DumbActionItem =
        DumbActionCopyItem.DumbActionItem(toDumbActionDetails(context))

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }
}

private val OTHER_SCENARIO_ID = Identifier(id = 2L)
