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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.flags

import android.content.Intent
import android.os.Build

import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAndroidIntentApiRepository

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
class FlagsSelectionViewModelTest {

    private val intentApiRepository = TestAndroidIntentApiRepository()

    private lateinit var viewModel: FlagsSelectionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `start activity flags are sorted by name`() = runTest {
        createViewModel(startActivityFlags = true)
        collectUiState()

        val expected = intentApiRepository.getStartActivityIntentFlags().map { it.displayName }.sorted()
        assertEquals(expected, uiState().items.map { it.name })
    }

    @Test
    fun `broadcast flags are sorted by name`() = runTest {
        createViewModel(startActivityFlags = false)
        collectUiState()

        val expected = intentApiRepository.getBroadcastIntentFlags().map { it.displayName }.sorted()
        assertEquals(expected, uiState().items.map { it.name })
    }

    @Test
    fun `flag item is displayed with its documentation`() = runTest {
        createViewModel(startActivityFlags = true)
        collectUiState()

        val androidFlag = intentApiRepository.getStartActivityIntentFlags()
            .first { it.value == Intent.FLAG_ACTIVITY_NEW_TASK }
        assertEquals(
            FlagUiItem(
                value = androidFlag.value,
                name = androidFlag.displayName,
                helpUri = androidFlag.helpUri,
                isSelected = false,
            ),
            item(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    @Test
    fun `current flags are selected`() = runTest {
        createViewModel(currentFlags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        collectUiState()

        assertEquals(
            setOf(Intent.FLAG_ACTIVITY_NEW_TASK, Intent.FLAG_ACTIVITY_CLEAR_TOP),
            uiState().items.filter { it.isSelected }.map { it.value }.toSet(),
        )
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP, viewModel.getSelectedFlags())
    }

    @Test
    fun `flag is selected`() = runTest {
        createViewModel(currentFlags = Intent.FLAG_ACTIVITY_NEW_TASK)
        collectUiState()

        viewModel.setFlagState(Intent.FLAG_ACTIVITY_CLEAR_TOP, isSelected = true)

        assertTrue(item(Intent.FLAG_ACTIVITY_CLEAR_TOP).isSelected)
        assertTrue(item(Intent.FLAG_ACTIVITY_NEW_TASK).isSelected)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP, viewModel.getSelectedFlags())
    }

    @Test
    fun `flag is unselected`() = runTest {
        createViewModel(currentFlags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        collectUiState()

        viewModel.setFlagState(Intent.FLAG_ACTIVITY_CLEAR_TOP, isSelected = false)

        assertFalse(item(Intent.FLAG_ACTIVITY_CLEAR_TOP).isSelected)
        assertTrue(item(Intent.FLAG_ACTIVITY_NEW_TASK).isSelected)
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, viewModel.getSelectedFlags())
    }

    @Test
    fun `selecting a selected flag keeps it selected`() = runTest {
        createViewModel(currentFlags = Intent.FLAG_ACTIVITY_NEW_TASK)

        viewModel.setFlagState(Intent.FLAG_ACTIVITY_NEW_TASK, isSelected = true)

        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, viewModel.getSelectedFlags())
    }

    @Test
    fun `flags without android flag are kept`() = runTest {
        val androidFlags = intentApiRepository.getStartActivityIntentFlags().fold(0) { acc, flag -> acc or flag.value }
        val unknownFlag = (0 until Int.SIZE_BITS).map { 1 shl it }.first { (it and androidFlags) == 0 }
        createViewModel(currentFlags = unknownFlag or Intent.FLAG_ACTIVITY_NEW_TASK)

        viewModel.setFlagState(Intent.FLAG_ACTIVITY_NEW_TASK, isSelected = false)

        assertEquals(unknownFlag, viewModel.getSelectedFlags())
    }

    private fun createViewModel(currentFlags: Int = 0, startActivityFlags: Boolean = true) {
        viewModel = FlagsSelectionViewModel(
            destination = FlagsSelectionDestination(
                currentFlags = currentFlags,
                startActivityFlags = startActivityFlags,
                onFlagsSelected = {},
            ),
            intentApiRepository = intentApiRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): FlagsSelectionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun item(flag: Int): FlagUiItem =
        uiState().items.single { it.value == flag }
}
