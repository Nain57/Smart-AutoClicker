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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color

import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class ColorConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<ScreenCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ColorConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns flowOf(true)
        every { mockEditionState.editedScreenConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<ScreenCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionRepository.updateEditedCondition(any()) } answers {
            editedConditionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no condition is edited`() = runTest {
        createViewModel(editedCondition = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited condition is not a color`() = runTest {
        createViewModel(imageCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `color condition is displayed`() = runTest {
        createViewModel(colorCondition(), canBeSaved = true)
        collectUiState()

        assertEquals(
            ColorConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                color = COLOR,
                colorText = "#C83228FF",
                red = 0xC8,
                green = 0x32,
                blue = 0x28,
                shouldBeDetected = true,
                threshold = THRESHOLD,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `condition that can't be saved is displayed`() = runTest {
        createViewModel(colorCondition(), canBeSaved = false)
        collectUiState()

        assertFalse(uiState().canBeSaved)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(colorCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(colorCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `red channel is updated, keeping the other ones`() = runTest {
        createViewModel(colorCondition())

        viewModel.setColorChannel(ColorChannel.RED, 0x10)

        assertEquals(0xFF103228.toInt(), editedCondition().color)
    }

    @Test
    fun `green channel is updated, keeping the other ones`() = runTest {
        createViewModel(colorCondition())

        viewModel.setColorChannel(ColorChannel.GREEN, 0x10)

        assertEquals(0xFFC81028.toInt(), editedCondition().color)
    }

    @Test
    fun `blue channel is updated, keeping the other ones`() = runTest {
        createViewModel(colorCondition())

        viewModel.setColorChannel(ColorChannel.BLUE, 0x10)

        assertEquals(0xFFC83210.toInt(), editedCondition().color)
    }

    @Test
    fun `channel value is kept between 0 and 255`() = runTest {
        createViewModel(colorCondition())

        viewModel.setColorChannel(ColorChannel.RED, 300)
        assertEquals(0xFFFF3228.toInt(), editedCondition().color)

        viewModel.setColorChannel(ColorChannel.RED, -5)
        assertEquals(0xFF003228.toInt(), editedCondition().color)
    }

    @Test
    fun `channel update is displayed`() = runTest {
        createViewModel(colorCondition())
        collectUiState()

        viewModel.setColorChannel(ColorChannel.GREEN, 0xAB)

        assertEquals(0xAB, uiState().green)
        assertEquals("#C8AB28FF", uiState().colorText)
    }

    @Test
    fun `captured pixel updates the color and the detection area`() = runTest {
        createViewModel(colorCondition())

        viewModel.setCapturedPixel(Point(120, 340), 0xFF00FF00.toInt())

        assertEquals(0xFF00FF00.toInt(), editedCondition().color)
        assertEquals(Rect(120, 340, 121, 341), editedCondition().detectionArea)
    }

    @Test
    fun `should be detected is toggled`() = runTest {
        createViewModel(colorCondition())

        viewModel.toggleShouldBeDetected()
        assertFalse(editedCondition().shouldBeDetected)

        viewModel.toggleShouldBeDetected()
        assertTrue(editedCondition().shouldBeDetected)
    }

    @Test
    fun `threshold is updated`() = runTest {
        createViewModel(colorCondition())

        viewModel.setThreshold(12)

        assertEquals(12, editedCondition().threshold)
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(colorCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setThreshold(12)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `condition referenced by actions is detected`() = runTest {
        createViewModel(colorCondition())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns true
        assertTrue(viewModel.isConditionRelatedToClick())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns false
        assertFalse(viewModel.isConditionRelatedToClick())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(colorCondition())

        viewModel.saveCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        viewModel.deleteCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        viewModel.discardCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    private fun createViewModel(editedCondition: ScreenCondition?, canBeSaved: Boolean = false) {
        editedConditionStateFlow.value =
            EditedElementState(editedCondition, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = ColorConditionViewModel(
            editScreenCondition = EditScreenConditionUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ColorConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): ScreenCondition.Color =
        editedConditionStateFlow.value.value as ScreenCondition.Color

    private fun colorCondition() = ScreenCondition.Color(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        color = COLOR,
        detectionArea = Rect(10, 20, 11, 21),
    )

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private val COLOR = 0xFFC83228.toInt()
private const val CONDITION_NAME = "Condition"
private const val THRESHOLD = 4
