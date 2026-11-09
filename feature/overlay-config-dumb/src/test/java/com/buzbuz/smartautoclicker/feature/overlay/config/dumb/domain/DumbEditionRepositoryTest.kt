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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain

import android.content.Context
import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.core.display.config.DisplayConfig
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.TEST_SCENARIO_ID
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGesture
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbGestureFinger
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbScenario

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbEditionRepositoryTest {

    private val otherScenariosActions = MutableStateFlow<List<DumbAction>>(emptyList())

    private val mockDumbRepository: IDumbRepository = mockk(relaxed = true) {
        coEvery { getDumbScenario(any()) } returns null
        every { getAllDumbActionsFlowExcept(any()) } returns otherScenariosActions
    }
    private val mockDisplayConfigManager: DisplayConfigManager = mockk {
        every { displayConfig } returns DisplayConfig(
            sizePx = Point(1080, 2400),
            orientation = 0,
            safeInsetTopPx = 0,
            roundedCorners = emptyMap(),
        )
    }

    private lateinit var context: Context
    private lateinit var repository: DumbEditionRepository

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        repository = DumbEditionRepository(mockDumbRepository, mockDisplayConfigManager)
    }

    @Test
    fun startEdition_unknownScenario_notStarted() = runTest {
        assertFalse(repository.startEdition(TEST_SCENARIO_ID.databaseId))

        assertNull(repository.editedDumbScenario.value)
        assertTrue(repository.isEditionSynchronized.first())
    }

    @Test
    fun startEdition_scenarioIsEdited() = runTest {
        val scenario = startEdition(ACTIONS)

        assertEquals(scenario, repository.editedDumbScenario.value)
        assertFalse(repository.isEditionSynchronized.first())
    }

    @Test
    fun startEdition_builderCreatesActionsForTheScenario() = runTest {
        startEdition(ACTIONS)

        assertEquals(TEST_SCENARIO_ID, repository.dumbActionBuilder.createNewDumbPause(context).scenarioId)
    }

    @Test
    fun stopEdition_scenarioIsNoLongerEdited() = runTest {
        startEdition(ACTIONS)

        repository.stopEdition()

        assertNull(repository.editedDumbScenario.value)
        assertTrue(repository.isEditionSynchronized.first())
    }

    @Test(expected = IllegalStateException::class)
    fun stopEdition_builderStateIsCleared() = runTest {
        startEdition(ACTIONS)

        repository.stopEdition()

        repository.dumbActionBuilder.createNewDumbPause(context)
    }

    @Test
    fun saveEditions_editedScenarioIsSavedAndEditionStopped() = runTest {
        startEdition(ACTIONS)
        val editedScenario = testDumbScenario(name = "Edited", actions = ACTIONS)
        repository.updateDumbScenario(editedScenario)

        repository.saveEditions()

        coVerify { mockDumbRepository.updateDumbScenario(editedScenario) }
        assertNull(repository.editedDumbScenario.value)
    }

    @Test
    fun saveEditions_noEdition_nothingSaved() = runTest {
        repository.saveEditions()

        coVerify(exactly = 0) { mockDumbRepository.updateDumbScenario(any()) }
    }

    @Test
    fun updateDumbScenario_scenarioIsReplaced() = runTest {
        startEdition(ACTIONS)
        val editedScenario = testDumbScenario(name = "Edited", actions = ACTIONS, repeatCount = 5)

        repository.updateDumbScenario(editedScenario)

        assertEquals(editedScenario, repository.editedDumbScenario.value)
    }

    @Test
    fun addNewDumbAction_noIndex_addedLast() = runTest {
        startEdition(ACTIONS)

        repository.addNewDumbAction(NEW_PAUSE)

        assertEquals(ACTIONS + NEW_PAUSE.copy(priority = 3), editedActions())
    }

    @Test
    fun addNewDumbAction_indexAfterLast_addedLast() = runTest {
        startEdition(ACTIONS)

        repository.addNewDumbAction(NEW_PAUSE, insertionIndex = 3)

        assertEquals(ACTIONS + NEW_PAUSE.copy(priority = 3), editedActions())
    }

    @Test
    fun addNewDumbAction_noActions_addedFirst() = runTest {
        startEdition(emptyList())

        repository.addNewDumbAction(NEW_PAUSE, insertionIndex = 0)

        assertEquals(listOf(NEW_PAUSE.copy(priority = 0)), editedActions())
    }

    @Test
    fun addNewDumbAction_indexInList_insertedAndFollowingPrioritiesUpdated() = runTest {
        startEdition(ACTIONS)

        repository.addNewDumbAction(NEW_PAUSE, insertionIndex = 1)

        assertEquals(
            listOf(CLICK, NEW_PAUSE.copy(priority = 1), PAUSE.copy(priority = 2), GESTURE.copy(priority = 3)),
            editedActions(),
        )
    }

    @Test
    fun addNewDumbAction_invalidIndex_notAdded() = runTest {
        startEdition(ACTIONS)

        repository.addNewDumbAction(NEW_PAUSE, insertionIndex = 5)
        repository.addNewDumbAction(NEW_PAUSE, insertionIndex = -1)

        assertEquals(ACTIONS, editedActions())
    }

    @Test
    fun addNewDumbAction_noEdition_ignored() {
        repository.addNewDumbAction(NEW_PAUSE)

        assertNull(repository.editedDumbScenario.value)
    }

    @Test
    fun updateDumbAction_actionIsReplaced() = runTest {
        startEdition(ACTIONS)
        val editedPause = PAUSE.copy(name = "Edited", pauseDurationMs = 42)

        repository.updateDumbAction(editedPause)

        assertEquals(listOf(CLICK, editedPause, GESTURE), editedActions())
    }

    @Test
    fun updateDumbAction_unknownAction_ignored() = runTest {
        startEdition(ACTIONS)

        repository.updateDumbAction(NEW_PAUSE)

        assertEquals(ACTIONS, editedActions())
    }

    @Test
    fun deleteDumbAction_removedAndFollowingPrioritiesUpdated() = runTest {
        startEdition(ACTIONS)

        repository.deleteDumbAction(CLICK)

        assertEquals(listOf(PAUSE.copy(priority = 0), GESTURE.copy(priority = 1)), editedActions())
    }

    @Test
    fun deleteDumbAction_last_removed() = runTest {
        startEdition(ACTIONS)

        repository.deleteDumbAction(GESTURE)

        assertEquals(listOf(CLICK, PAUSE), editedActions())
    }

    @Test
    fun deleteDumbAction_unknownAction_ignored() = runTest {
        startEdition(ACTIONS)

        repository.deleteDumbAction(NEW_PAUSE)

        assertEquals(ACTIONS, editedActions())
    }

    @Test
    fun updateDumbActions_listIsReplacedWithItsOrderAsPriorities() = runTest {
        startEdition(ACTIONS)

        repository.updateDumbActions(listOf(GESTURE, CLICK, PAUSE))

        assertEquals(
            listOf(GESTURE.copy(priority = 0), CLICK.copy(priority = 1), PAUSE.copy(priority = 2)),
            editedActions(),
        )
    }

    @Test
    fun actionsToCopy_editedActionsThenOtherScenariosActions() = runTest {
        val otherAction = testDumbClick(id = 100L, name = "Other")
        otherScenariosActions.value = listOf(otherAction)
        startEdition(ACTIONS)

        assertEquals(ACTIONS + otherAction, repository.actionsToCopy.first())
    }

    @Test
    fun actionsToCopy_followsEditedActions() = runTest {
        startEdition(ACTIONS)

        repository.deleteDumbAction(PAUSE)

        assertEquals(listOf(CLICK, GESTURE.copy(priority = 1)), repository.actionsToCopy.first())
    }

    private suspend fun startEdition(actions: List<DumbAction>) =
        testDumbScenario(actions = actions).also { scenario ->
            coEvery { mockDumbRepository.getDumbScenario(TEST_SCENARIO_ID.databaseId) } returns scenario
            assertTrue(repository.startEdition(TEST_SCENARIO_ID.databaseId))
        }

    private fun editedActions(): List<DumbAction> =
        checkNotNull(repository.editedDumbScenario.value).dumbActions
}

private val CLICK = testDumbClick(id = 1L).copy(priority = 0)
private val PAUSE = testDumbPause(id = 2L).copy(priority = 1)
private val GESTURE = testDumbGesture(testDumbGestureFinger(id = 1L), id = 3L).copy(priority = 2)
private val ACTIONS = listOf(CLICK, PAUSE, GESTURE)

private val NEW_PAUSE = testDumbPause(id = 10L, name = "New").copy(priority = 42)
