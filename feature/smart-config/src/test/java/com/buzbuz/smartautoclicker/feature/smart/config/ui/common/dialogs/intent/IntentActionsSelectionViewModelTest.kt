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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.common.dialogs.intent

import android.content.Intent
import android.os.Build

import com.buzbuz.smartautoclicker.core.android.intent.getBroadcastReceptionIntentActions
import com.buzbuz.smartautoclicker.core.android.intent.getStartActivityIntentActions
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.intent.IntentActionUiItem
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.intent.IntentActionsSelectionDestination
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.intent.IntentActionsSelectionUiState
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.intent.IntentActionsSelectionViewModel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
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
class IntentActionsSelectionViewModelTest {

    private lateinit var viewModel: IntentActionsSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start activity actions are sorted by name`() = runTest {
        createViewModel(forBroadcastReception = false)
        collectUiState()

        val expected = getStartActivityIntentActions().map { it.displayName }.sorted()
        assertEquals(expected, uiState().items.map { it.name })
    }

    @Test
    fun `broadcast reception actions are sorted by name`() = runTest {
        createViewModel(forBroadcastReception = true)
        collectUiState()

        val expected = getBroadcastReceptionIntentActions().map { it.displayName }.sorted()
        assertEquals(expected, uiState().items.map { it.name })
    }

    @Test
    fun `action item is displayed with its documentation`() = runTest {
        createViewModel(forBroadcastReception = true)
        collectUiState()

        val androidAction = getBroadcastReceptionIntentActions().first { it.value == Intent.ACTION_BATTERY_LOW }
        assertEquals(
            IntentActionUiItem(
                value = androidAction.value,
                name = androidAction.displayName,
                helpUri = androidAction.helpUri,
                isSelected = false,
            ),
            item(Intent.ACTION_BATTERY_LOW),
        )
    }

    @Test
    fun `current action is selected`() = runTest {
        createViewModel(currentAction = Intent.ACTION_VIEW)
        collectUiState()

        assertEquals(setOf(Intent.ACTION_VIEW), uiState().items.filter { it.isSelected }.map { it.value }.toSet())
        assertEquals(Intent.ACTION_VIEW, viewModel.getSelectedAction())
    }

    @Test
    fun `action aliases are all selected`() = runTest {
        createViewModel(currentAction = Intent.ACTION_VIEW)
        collectUiState()

        assertEquals(
            setOf("DEFAULT", "VIEW"),
            uiState().items.filter { it.isSelected }.map { it.name }.toSet(),
        )
    }

    @Test
    fun `action names are unique`() = runTest {
        createViewModel(forBroadcastReception = false)
        collectUiState()

        val names = uiState().items.map { it.name }
        assertEquals(names.distinct(), names)
    }

    @Test
    fun `current action is trimmed`() = runTest {
        createViewModel(currentAction = "  ${Intent.ACTION_VIEW} ")
        collectUiState()

        assertTrue(item(Intent.ACTION_VIEW).isSelected)
        assertEquals(Intent.ACTION_VIEW, viewModel.getSelectedAction())
    }

    @Test
    fun `no action is selected when there is no current action`() = runTest {
        createViewModel(currentAction = null)
        collectUiState()

        assertTrue(uiState().items.none { it.isSelected })
        assertEquals("", viewModel.getSelectedAction())
    }

    @Test
    fun `selecting an action replaces the previous selection`() = runTest {
        createViewModel(currentAction = Intent.ACTION_VIEW)
        collectUiState()

        viewModel.setActionState(Intent.ACTION_MAIN, isSelected = true)

        assertTrue(item(Intent.ACTION_MAIN).isSelected)
        assertFalse(item(Intent.ACTION_VIEW).isSelected)
        assertEquals(Intent.ACTION_MAIN, viewModel.getSelectedAction())
    }

    @Test
    fun `action is unselected`() = runTest {
        createViewModel(currentAction = Intent.ACTION_VIEW)
        collectUiState()

        viewModel.setActionState(Intent.ACTION_VIEW, isSelected = false)

        assertTrue(uiState().items.none { it.isSelected })
        assertEquals("", viewModel.getSelectedAction())
    }

    @Test
    fun `custom current action is kept when not changed`() = runTest {
        createViewModel(currentAction = CUSTOM_ACTION)
        collectUiState()

        assertTrue(uiState().items.none { it.isSelected })
        assertEquals(CUSTOM_ACTION, viewModel.getSelectedAction())
    }

    private fun createViewModel(currentAction: String? = null, forBroadcastReception: Boolean = false) {
        viewModel = IntentActionsSelectionViewModel(
            destination = IntentActionsSelectionDestination(
                currentAction = currentAction,
                forBroadcastReception = forBroadcastReception,
                onActionSelected = {},
            ),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): IntentActionsSelectionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun item(action: String): IntentActionUiItem =
        uiState().items.first { it.value == action }
}

private const val CUSTOM_ACTION = "com.example.CUSTOM_ACTION"
