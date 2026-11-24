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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.system

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcastCategory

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class SystemEventSelectionViewModelTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    private lateinit var viewModel: SystemEventSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `all available events are displayed by category`() = runTest {
        createViewModel()
        collectUiState()

        val available = SystemBroadcast.getAvailable(Build.VERSION_CODES.Q)
        val categories = SystemBroadcastCategory.entries
            .filter { category -> available.any { it.category == category } }
        assertNull(uiState().selectedCategory)
        assertEquals(categories, uiState().categories)
        assertEquals(categories, uiState().groups.map { it.category })
        assertEquals(available.toSet(), events().toSet())
        uiState().groups.forEach { group -> assertTrue(group.events.all { it.category == group.category }) }
    }

    @Test
    fun `current event is selected`() = runTest {
        createViewModel(currentAction = SystemBroadcast.SCREEN_OFF.action)
        collectUiState()

        assertEquals(SystemBroadcast.SCREEN_OFF, uiState().selectedEvent)
    }

    @Test
    fun `no event is selected for an unknown or missing action`() = runTest {
        listOf(null, "", "com.example.ACTION").forEach { action ->
            createViewModel(currentAction = action)
            collectUiState()

            assertNull(uiState().selectedEvent)
        }
    }

    @Test
    fun `events are filtered by category`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setCategory(SystemBroadcastCategory.POWER)

        assertEquals(SystemBroadcastCategory.POWER, uiState().selectedCategory)
        assertEquals(listOf(SystemBroadcastCategory.POWER), uiState().groups.map { it.category })
        assertTrue(uiState().categories.size > 1)

        viewModel.setCategory(null)

        assertEquals(uiState().categories, uiState().groups.map { it.category })
    }

    @Test
    fun `events are searched by name`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.updateSearchQuery(" ${context.getString(SystemBroadcast.SCREEN_ON.nameRes).uppercase()} ")

        assertTrue(SystemBroadcast.SCREEN_ON in events())
        assertTrue(SystemBroadcast.BATTERY_LOW !in events())
    }

    @Test
    fun `events are searched by short action`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.updateSearchQuery("battery_low")

        assertEquals(listOf(SystemBroadcast.BATTERY_LOW), events())
    }

    @Test
    fun `search applies to the selected category`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.updateSearchQuery("battery_low")
        viewModel.setCategory(SystemBroadcastCategory.SCREEN)

        assertTrue(uiState().groups.isEmpty())
    }

    @Test
    fun `common part of the actions is not searched`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.updateSearchQuery("android.intent")

        assertTrue(uiState().groups.isEmpty())
    }

    private fun createViewModel(currentAction: String? = null) {
        viewModel = SystemEventSelectionViewModel(
            context = context,
            destination = SystemEventSelectionDestination(currentAction = currentAction, onEventSelected = {}),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): SystemEventSelectionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun events(): List<SystemBroadcast> =
        uiState().groups.flatMap { group -> group.events }
}
