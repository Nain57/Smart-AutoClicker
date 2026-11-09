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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection

import android.content.Context
import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.TEST_SCENARIO_ID
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.GetEditedDumbActionsDetailsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.brief.DumbScenarioBriefViewModel

import io.mockk.coEvery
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The creation of a new action from the type selection, up to its insertion in the edited scenario. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbActionCreationTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockDumbRepository: IDumbRepository = mockk(relaxed = true) {
        every { getAllDumbActionsFlowExcept(any()) } returns MutableStateFlow(emptyList())
    }
    private val mockDisplayConfigManager: DisplayConfigManager = mockk {
        every { displayConfig } returns DisplayConfig(
            sizePx = Point(1080, 2400),
            orientation = 0,
            safeInsetTopPx = 0,
            roundedCorners = emptyMap(),
        )
    }
    private val mockDumbEngine: DumbEngine = mockk(relaxed = true) {
        every { isRunning } returns MutableStateFlow(false)
    }

    private lateinit var context: Context
    private lateinit var dumbEditionRepository: DumbEditionRepository
    private lateinit var briefViewModel: DumbScenarioBriefViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = RuntimeEnvironment.getApplication()
        dumbEditionRepository = DumbEditionRepository(mockDumbRepository, mockDisplayConfigManager)
        briefViewModel = DumbScenarioBriefViewModel(
            dumbEditionRepository = dumbEditionRepository,
            dumbEngine = mockDumbEngine,
            getEditedDumbActionsDetails = GetEditedDumbActionsDetailsUseCase(context, dumbEditionRepository),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun createNewDumbAction_click() = runEditionTest(emptyList()) {
        val action = dumbEditionRepository.dumbActionBuilder.createNewDumbAction(context, DumbActionType.CLICK)

        assertTrue(action is DumbAction.DumbClick)
        assertEquals(dumbEditionRepository.dumbActionBuilder.createNewDumbClick(context).copy(id = action.id), action)
    }

    @Test
    fun createNewDumbAction_gesture() = runEditionTest(emptyList()) {
        val action = dumbEditionRepository.dumbActionBuilder.createNewDumbAction(context, DumbActionType.GESTURE)

        assertTrue(action is DumbAction.DumbGesture)
        assertEquals("Gesture", action.name)
        assertEquals(1, (action as DumbAction.DumbGesture).fingers.size)
    }

    @Test
    fun createNewDumbAction_pause() = runEditionTest(emptyList()) {
        val action = dumbEditionRepository.dumbActionBuilder.createNewDumbAction(context, DumbActionType.PAUSE)

        assertTrue(action is DumbAction.DumbPause)
        assertEquals(dumbEditionRepository.dumbActionBuilder.createNewDumbPause(context).copy(id = action.id), action)
    }

    @Test
    fun createNewDumbAction_notAddedToTheScenario() = runEditionTest(ACTIONS) {
        DumbActionType.entries.forEach { type -> briefViewModel.createNewDumbAction(context, type) }

        assertEquals(ACTIONS, editedActions())
    }

    @Test
    fun briefAdd_noActions_addedFirst() = runEditionTest(emptyList()) {
        val action = briefViewModel.createNewDumbAction(context, DumbActionType.PAUSE)

        briefViewModel.addNewDumbAction(action)

        assertEquals(listOf(action.id), editedActions().map { it.id })
        assertEquals(0, checkNotNull(briefViewModel.uiState.value).focusedIndex)
    }

    @Test
    fun briefAdd_insertedAfterFocusedWithUpdatedPriorities() = runEditionTest(ACTIONS) {
        briefViewModel.setFocusedIndex(0)
        val action = briefViewModel.createNewDumbAction(context, DumbActionType.CLICK)

        briefViewModel.addNewDumbAction(action)

        assertEquals(listOf(CLICK.id, action.id, PAUSE.id), editedActions().map { it.id })
        assertEquals(listOf(0, 1, 2), editedActions().map { it.priority })
        assertEquals(1, checkNotNull(briefViewModel.uiState.value).focusedIndex)
    }

    @Test
    fun briefAdd_lastFocused_addedLast() = runEditionTest(ACTIONS) {
        briefViewModel.setFocusedIndex(1)
        val action = briefViewModel.createNewDumbAction(context, DumbActionType.GESTURE)

        briefViewModel.addNewDumbAction(action)

        assertEquals(listOf(CLICK.id, PAUSE.id, action.id), editedActions().map { it.id })
        assertEquals(listOf(0, 1, 2), editedActions().map { it.priority })
        assertEquals(2, checkNotNull(briefViewModel.uiState.value).focusedIndex)
    }

    @Test
    fun briefAdd_successiveAdditions_eachAfterThePreviousOne() = runEditionTest(ACTIONS) {
        briefViewModel.setFocusedIndex(0)
        val first = briefViewModel.createNewDumbAction(context, DumbActionType.PAUSE)
        val second = briefViewModel.createNewDumbAction(context, DumbActionType.PAUSE)

        briefViewModel.addNewDumbAction(first)
        briefViewModel.addNewDumbAction(second)

        assertEquals(listOf(CLICK.id, first.id, second.id, PAUSE.id), editedActions().map { it.id })
        assertEquals(listOf(0, 1, 2, 3), editedActions().map { it.priority })
    }

    private fun editedActions(): List<DumbAction> =
        checkNotNull(dumbEditionRepository.editedDumbScenario.value).dumbActions

    /** The brief ui state is shared while subscribed: it is collected for the whole test. */
    private fun runEditionTest(actions: List<DumbAction>, testBody: suspend TestScope.() -> Unit) =
        runTest(testDispatcher) {
            coEvery { mockDumbRepository.getDumbScenario(TEST_SCENARIO_ID.databaseId) } returns
                    testDumbScenario(actions = actions)
            assertTrue(dumbEditionRepository.startEdition(TEST_SCENARIO_ID.databaseId))

            backgroundScope.launch { briefViewModel.uiState.collect {} }
            testBody()
        }
}

private val CLICK = testDumbClick(id = 1L).copy(priority = 0)
private val PAUSE = testDumbPause(id = 2L).copy(priority = 1)
private val ACTIONS = listOf(CLICK, PAUSE)
