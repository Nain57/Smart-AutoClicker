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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.message

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.ThirdPartyMessageGroup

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThirdPartyMessageSelectionViewModelTest {

    private val groups = listOf(
        ThirdPartyMessageGroup(null, listOf("Alone")),
        ThirdPartyMessageGroup("Home", listOf("Morning routine", "Night mode")),
        ThirdPartyMessageGroup("Work", listOf("Silent mode")),
    )

    private lateinit var viewModel: ThirdPartyMessageSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = ThirdPartyMessageSelectionViewModel(
            ThirdPartyMessageSelectionDestination(
                titleRes = 0,
                messageGroups = groups,
                currentMessage = "Night mode",
                onMessageSelected = {},
            )
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `all messages are displayed and the current one is selected`() = runTest {
        collectUiState()

        assertEquals(ThirdPartyMessageSelectionUiState(groups, "Night mode"), viewModel.uiState.value)
    }

    @Test
    fun `messages are searched by name and groups without result are hidden`() = runTest {
        collectUiState()

        viewModel.updateSearchQuery(" MODE ")

        assertEquals(
            listOf(
                ThirdPartyMessageGroup("Home", listOf("Night mode")),
                ThirdPartyMessageGroup("Work", listOf("Silent mode")),
            ),
            displayedGroups(),
        )

        viewModel.updateSearchQuery("")

        assertEquals(groups, displayedGroups())
    }

    @Test
    fun `there is no group when nothing is found`() = runTest {
        collectUiState()

        viewModel.updateSearchQuery("unknown")

        assertTrue(displayedGroups().isEmpty())
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun displayedGroups(): List<ThirdPartyMessageGroup> =
        checkNotNull(viewModel.uiState.value).groups
}
