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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text

import android.content.Context
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TextConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<ScreenCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var context: Context
    private lateinit var viewModel: TextConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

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
    fun `ui state is null when the edited condition is not a text`() = runTest {
        createViewModel(imageCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `text condition is displayed`() = runTest {
        createViewModel(textCondition(), canBeSaved = true)
        collectUiState()

        assertEquals(
            TextConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                textToDetect = TEXT,
                alphabetDescription = context.getString(R.string.item_alphabet_name_latin),
                shouldBeDetected = true,
                detectionAreaDescription = context.getString(R.string.generic_area_desc, 10, 20, 110, 70),
                detectionAreaError = false,
                threshold = THRESHOLD,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `condition that can't be saved is displayed`() = runTest {
        createViewModel(textCondition(), canBeSaved = false)
        collectUiState()

        assertFalse(uiState().canBeSaved)
    }

    @Test
    fun `alphabet of the condition is displayed`() = runTest {
        createViewModel(textCondition(alphabet = OCRAlphabet.KOREAN))
        collectUiState()

        assertEquals(context.getString(R.string.item_alphabet_name_korean), uiState().alphabetDescription)
    }

    @Test
    fun `alphabet selected out of the dialog is displayed`() = runTest {
        createViewModel(textCondition())
        collectUiState()

        editedConditionStateFlow.value = EditedElementState(
            textCondition(alphabet = OCRAlphabet.CYRILLIC),
            hasChanged = true,
            canBeSaved = true,
        )

        assertEquals(context.getString(R.string.item_alphabet_name_cyrillic), uiState().alphabetDescription)
    }

    @Test
    fun `empty detection area is in error`() = runTest {
        createViewModel(textCondition(detectionArea = Rect()))
        collectUiState()

        assertTrue(uiState().detectionAreaError)
        assertEquals(context.getString(R.string.generic_detection_area_desc_empty), uiState().detectionAreaDescription)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(textCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(textCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `text to detect is updated`() = runTest {
        createViewModel(textCondition())
        collectUiState()

        viewModel.setTextToDetect("Victory")

        assertEquals("Victory", editedCondition().text)
        assertEquals("Victory", uiState().textToDetect)
    }

    @Test
    fun `should be detected is toggled`() = runTest {
        createViewModel(textCondition())
        collectUiState()

        viewModel.toggleShouldBeDetected()
        assertFalse(editedCondition().shouldBeDetected)
        assertFalse(uiState().shouldBeDetected)

        viewModel.toggleShouldBeDetected()
        assertTrue(editedCondition().shouldBeDetected)
    }

    @Test
    fun `detection area is updated`() = runTest {
        createViewModel(textCondition())

        viewModel.setDetectionArea(Rect(1, 2, 300, 400))

        assertEquals(Rect(1, 2, 300, 400), editedCondition().detectionArea)
    }

    @Test
    fun `threshold is updated`() = runTest {
        createViewModel(textCondition())

        viewModel.setThreshold(12)

        assertEquals(12, editedCondition().threshold)
    }

    @Test
    fun `updates are ignored when the edited condition is not a text`() = runTest {
        val condition = imageCondition()
        createViewModel(condition)

        viewModel.setTextToDetect("Victory")
        viewModel.setDetectionArea(Rect(1, 2, 300, 400))

        assertEquals(condition, editedConditionStateFlow.value.value)
        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(textCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setThreshold(12)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `condition referenced by actions is detected`() = runTest {
        createViewModel(textCondition())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns true
        assertTrue(viewModel.isConditionRelatedToClick())

        every { mockEditionState.isEditedConditionReferencedByAction() } returns false
        assertFalse(viewModel.isConditionRelatedToClick())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(textCondition())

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
        viewModel = TextConditionViewModel(
            context = context,
            editScreenCondition = EditScreenConditionUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): TextConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): ScreenCondition.Text =
        editedConditionStateFlow.value.value as ScreenCondition.Text

    private fun textCondition(
        alphabet: OCRAlphabet = OCRAlphabet.LATIN,
        detectionArea: Rect = Rect(10, 20, 110, 70),
    ) = ScreenCondition.Text(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        text = TEXT,
        detectionArea = detectionArea,
        alphabet = alphabet,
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
private const val CONDITION_NAME = "Condition"
private const val TEXT = "Game over"
private const val THRESHOLD = 4
