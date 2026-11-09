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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.click

import android.content.Context
import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.core.common.actions.GESTURE_DURATION_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MIN_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getClickPressDurationConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getClickRepeatCountConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getClickRepeatDelayConfig
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.data.getDumbConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.testDumbClick
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.InfiniteValueUiState

import io.mockk.mockk
import io.mockk.verify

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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DumbClickViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val onSaved: (DumbAction.DumbClick) -> Unit = mockk(relaxed = true)
    private val onDeleted: (DumbAction.DumbClick) -> Unit = mockk(relaxed = true)
    private val onDiscarded: () -> Unit = mockk(relaxed = true)

    private lateinit var context: Context
    private lateinit var viewModel: DumbClickViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = RuntimeEnvironment.getApplication()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_clickIsDisplayed() = runUiStateTest {
        assertEquals(
            DumbClickDialogUiState(
                canBeSaved = true,
                name = CLICK_NAME,
                nameError = false,
                pressDuration = "50",
                pressDurationError = false,
                repeatCount = InfiniteValueUiState(value = "3", isInError = false, isInfinite = false),
                repeatDelay = "100",
                repeatDelayError = false,
                positionX = "540",
                positionY = "1200",
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun setName_empty_nameInErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setName("")

        assertEquals("", viewModel.uiState.value.name)
        assertTrue(viewModel.uiState.value.nameError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setPressDuration_isSaved() = runUiStateTest {
        viewModel.setPressDuration("250")
        viewModel.saveDumbClick()

        assertEquals("250", viewModel.uiState.value.pressDuration)
        verify { onSaved(click().copy(pressDurationMs = 250)) }
    }

    @Test
    fun setPressDuration_empty_inErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setPressDuration("")

        assertEquals("0", viewModel.uiState.value.pressDuration)
        assertTrue(viewModel.uiState.value.pressDurationError)
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setPressDuration_aboveMaximum_isCapped() = runUiStateTest {
        viewModel.setPressDuration("99999999")

        assertEquals(GESTURE_DURATION_MAX_VALUE.toString(), viewModel.uiState.value.pressDuration)
    }

    @Test
    fun setRepeatCount_empty_inErrorAndCantBeSaved() = runUiStateTest {
        viewModel.setRepeatCount("")

        assertEquals(
            InfiniteValueUiState(value = "0", isInError = true, isInfinite = false),
            viewModel.uiState.value.repeatCount,
        )
        assertFalse(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setRepeatCount_aboveMaximum_isCapped() = runUiStateTest {
        viewModel.setRepeatCount("999999")

        assertEquals(REPEAT_COUNT_MAX_VALUE.toString(), viewModel.uiState.value.repeatCount.value)
    }

    @Test
    fun toggleInfiniteRepeat_togglesTheInfiniteState() = runUiStateTest {
        viewModel.toggleInfiniteRepeat()
        assertTrue(viewModel.uiState.value.repeatCount.isInfinite)

        viewModel.toggleInfiniteRepeat()
        assertFalse(viewModel.uiState.value.repeatCount.isInfinite)
    }

    @Test
    fun infiniteRepeat_invalidCount_notInErrorAndSavedWithTheMinimumCount() = runUiStateTest {
        viewModel.setRepeatCount("")
        viewModel.toggleInfiniteRepeat()

        assertFalse(viewModel.uiState.value.repeatCount.isInError)
        assertTrue(viewModel.uiState.value.canBeSaved)

        viewModel.saveDumbClick()
        verify { onSaved(click().copy(isRepeatInfinite = true, repeatCount = REPEAT_COUNT_MIN_VALUE)) }
    }

    @Test
    fun setRepeatDelay_empty_isTheMinimumDelay() = runUiStateTest {
        viewModel.setRepeatDelay("")

        assertEquals("0", viewModel.uiState.value.repeatDelay)
        assertFalse(viewModel.uiState.value.repeatDelayError)
        assertTrue(viewModel.uiState.value.canBeSaved)
    }

    @Test
    fun setRepeatDelay_aboveMaximum_isCapped() = runUiStateTest {
        viewModel.setRepeatDelay("99999999")

        assertEquals(REPEAT_DELAY_MAX_MS.toString(), viewModel.uiState.value.repeatDelay)
    }

    @Test
    fun setPosition_updatesEachCoordinate() = runUiStateTest {
        viewModel.setPositionX("10")
        viewModel.setPositionY("20")
        viewModel.saveDumbClick()

        assertEquals("10", viewModel.uiState.value.positionX)
        assertEquals("20", viewModel.uiState.value.positionY)
        verify { onSaved(click().copy(position = Point(10, 20))) }
    }

    @Test
    fun setPosition_empty_isZero() = runUiStateTest {
        viewModel.setPositionX("")

        assertEquals("0", viewModel.uiState.value.positionX)
        assertEquals("1200", viewModel.uiState.value.positionY)
    }

    @Test
    fun saveDumbClick_keepsTheValuesAsDefault() {
        createViewModel(click())

        viewModel.saveDumbClick()

        val preferences = context.getDumbConfigPreferences()
        assertEquals(50L, preferences.getClickPressDurationConfig(default = 0))
        assertEquals(3, preferences.getClickRepeatCountConfig(default = 0))
        assertEquals(100L, preferences.getClickRepeatDelayConfig(default = 0))
        verify { onSaved(click()) }
    }

    @Test
    fun deleteDumbClick_notifiesTheEditedClickWithoutKeepingTheValues() {
        createViewModel(click())

        viewModel.setName("New name")
        viewModel.deleteDumbClick()

        verify { onDeleted(click().copy(name = "New name")) }
        verify(exactly = 0) { onSaved(any()) }
        assertFalse(context.getDumbConfigPreferences().contains(PREF_LAST_CLICK_PRESS_DURATION))
    }

    @Test
    fun discardDumbClick_notifiesWithoutKeepingTheValues() {
        createViewModel(click())

        viewModel.discardDumbClick()

        verify { onDiscarded() }
        verify(exactly = 0) { onSaved(any()) }
        verify(exactly = 0) { onDeleted(any()) }
        assertFalse(context.getDumbConfigPreferences().contains(PREF_LAST_CLICK_PRESS_DURATION))
    }

    private fun createViewModel(click: DumbAction.DumbClick) {
        viewModel = DumbClickViewModel(
            context = context,
            destination = DumbClickDestination(
                dumbClick = click,
                onDumbClickSaved = onSaved,
                onDumbClickDeleted = onDeleted,
                onDumbClickDiscarded = onDiscarded,
            ),
        )
    }

    /** The ui state is shared while subscribed: it is collected for the whole test. */
    private fun runUiStateTest(testBody: suspend TestScope.() -> Unit) = runTest(testDispatcher) {
        createViewModel(click())
        backgroundScope.launch { viewModel.uiState.collect {} }
        testBody()
    }

    private fun click(): DumbAction.DumbClick =
        testDumbClick(name = CLICK_NAME).copy(
            repeatCount = 3,
            repeatDelayMs = 100,
            position = Point(540, 1200),
            pressDurationMs = 50,
        )
}

private const val CLICK_NAME = "Click"
private const val PREF_LAST_CLICK_PRESS_DURATION = "Last_Click_Press_Duration"
