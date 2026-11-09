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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.pause

import android.content.Context
import android.content.SharedPreferences

import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbPause

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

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

@OptIn(ExperimentalCoroutinesApi::class)
class DumbPauseViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val mockPreferencesEditor: SharedPreferences.Editor = mockk(relaxed = true)
    private val mockPreferences: SharedPreferences = mockk(relaxed = true)
    private val mockContext: Context = mockk(relaxed = true)

    private val onSaved: (DumbAction.DumbPause) -> Unit = mockk(relaxed = true)
    private val onDeleted: (DumbAction.DumbPause) -> Unit = mockk(relaxed = true)
    private val onDiscarded: () -> Unit = mockk(relaxed = true)

    private lateinit var viewModel: DumbPauseViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { mockContext.getSharedPreferences(any(), any()) } returns mockPreferences
        every { mockPreferences.edit() } returns mockPreferencesEditor
        every { mockPreferencesEditor.putLong(any(), any()) } returns mockPreferencesEditor
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_pauseIsDisplayed() = runUiStateTest(pause(durationMs = 1_500L)) {
        assertEquals(
            DumbPauseUiState(
                canBeSaved = true,
                name = PAUSE_NAME,
                nameError = false,
                duration = "1500",
                durationError = false,
                unit = TimeUnitDropdownItem.Milliseconds,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun uiState_initialUnit_isTheLargestOneExpressingTheDuration() = runUiStateTest(pause(durationMs = 120_000L)) {
        assertEquals(TimeUnitDropdownItem.Minutes, viewModel.uiState.value.unit)
        assertEquals("2", viewModel.uiState.value.duration)
    }

    @Test
    fun setName_empty_nameInErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setName("")

        assertEquals("", viewModel.uiState.value.name)
        assertTrue(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setDuration_isSetInTheSelectedUnit() = runUiStateTest {
        viewModel.setTimeUnit(TimeUnitDropdownItem.Seconds)
        viewModel.setDuration("3")
        viewModel.saveDumbPause()

        assertEquals("3", viewModel.uiState.value.duration)
        assertEquals(TimeUnitDropdownItem.Seconds, viewModel.uiState.value.unit)
        verify { onSaved(pause(durationMs = 3_000L)) }
    }

    @Test
    fun setTimeUnit_keepsTheDurationInMilliseconds() = runUiStateTest(pause(durationMs = 2_000L)) {
        viewModel.setTimeUnit(TimeUnitDropdownItem.Milliseconds)
        viewModel.saveDumbPause()

        assertEquals("2000", viewModel.uiState.value.duration)
        verify { onSaved(pause(durationMs = 2_000L)) }
    }

    @Test
    fun setDuration_empty_durationInErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setDuration("")

        assertEquals("", viewModel.uiState.value.duration)
        assertTrue(viewModel.uiState.value.durationError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setDuration_zero_durationInErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setDuration("0")

        assertEquals("", viewModel.uiState.value.duration)
        assertTrue(viewModel.uiState.value.durationError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setDuration_notANumber_isIgnored() = runUiStateTest(pause(durationMs = 1_500L)) {
        viewModel.setDuration("abc")

        assertEquals("1500", viewModel.uiState.value.duration)
        assertFalse(viewModel.uiState.value.durationError)
    }

    @Test
    fun saveDumbPause_keepsTheDurationAsDefaultBeforeNotifying() {
        createViewModel(pause(durationMs = 750L))

        viewModel.saveDumbPause()

        verifyOrder {
            mockPreferencesEditor.putLong(PREF_LAST_PAUSE_DURATION, 750L)
            mockPreferencesEditor.apply()
            onSaved(pause(durationMs = 750L))
        }
    }

    @Test
    fun deleteDumbPause_notifiesTheEditedPauseWithoutKeepingTheDuration() {
        createViewModel(pause())

        viewModel.setName("New name")
        viewModel.deleteDumbPause()

        verify { onDeleted(pause().copy(name = "New name")) }
        verify(exactly = 0) { onSaved(any()) }
        verify(exactly = 0) { mockPreferences.edit() }
    }

    @Test
    fun discardDumbPause_notifiesWithoutKeepingTheDuration() {
        createViewModel(pause())

        viewModel.discardDumbPause()

        verify { onDiscarded() }
        verify(exactly = 0) { onSaved(any()) }
        verify(exactly = 0) { onDeleted(any()) }
        verify(exactly = 0) { mockPreferences.edit() }
    }

    private fun createViewModel(pause: DumbAction.DumbPause) {
        viewModel = DumbPauseViewModel(
            context = mockContext,
            destination = DumbPauseDestination(
                dumbPause = pause,
                onDumbPauseSaved = onSaved,
                onDumbPauseDeleted = onDeleted,
                onDumbPauseDiscarded = onDiscarded,
            ),
        )
    }

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(
        pause: DumbAction.DumbPause = pause(),
        testBody: suspend TestScope.() -> Unit,
    ) = runTest(testDispatcher) {
        createViewModel(pause)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }

    private fun pause(durationMs: Long = 1_000L): DumbAction.DumbPause =
        testDumbPause(name = PAUSE_NAME).copy(pauseDurationMs = durationMs)
}

private const val PAUSE_NAME = "Pause"
private const val PREF_LAST_PAUSE_DURATION = "Last_Pause_Duration"
