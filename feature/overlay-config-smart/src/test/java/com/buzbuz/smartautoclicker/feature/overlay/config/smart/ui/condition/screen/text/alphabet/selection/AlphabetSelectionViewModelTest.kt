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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.selection

import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.OCRModelsRepository
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModel
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModelState
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.DownloadAlphabetModelUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.AlphabetModelState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.AlphabetModelUiState

import io.mockk.coVerify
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class AlphabetSelectionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<ScreenCondition>(null, hasChanged = false, canBeSaved = false))
    private val recognitionModelsFlow = MutableStateFlow<Set<OCRModel.Recognition>>(emptySet())

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockOcrModelsRepository: OCRModelsRepository = mockk(relaxed = true)
    private val mockDownloadAlphabetModel: DownloadAlphabetModelUseCase = mockk(relaxed = true)

    private lateinit var viewModel: AlphabetSelectionViewModel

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
        every { mockOcrModelsRepository.recognitionModels } returns recognitionModelsFlow

        viewModel = AlphabetSelectionViewModel(
            ocrModelsRepository = mockOcrModelsRepository,
            editScreenCondition = EditScreenConditionUseCase(mockEditionRepository),
            downloadAlphabetModel = mockDownloadAlphabetModel,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no condition is edited`() = runTest {
        mockModels(installed(OCRAlphabet.LATIN))
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited condition is not a text`() = runTest {
        mockModels(installed(OCRAlphabet.LATIN))
        mockEditedCondition(imageCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `alphabets are displayed with their state`() = runTest {
        mockModels(
            installed(OCRAlphabet.LATIN),
            installed(OCRAlphabet.CYRILLIC),
            recognitionModel(OCRAlphabet.JAPANESE, OCRModelState.Downloading(progress = 42)),
            recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable),
        )
        mockEditedCondition(textCondition(alphabet = OCRAlphabet.LATIN))
        collectUiState()

        assertEquals(
            AlphabetSelectionUiState(
                alphabets = listOf(
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.CYRILLIC,
                        name = R.string.item_alphabet_name_cyrillic,
                        description = R.string.item_alphabet_name_cyrillic_desc,
                        state = AlphabetModelState.Selectable(selected = false),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.LATIN,
                        name = R.string.item_alphabet_name_latin,
                        description = R.string.item_alphabet_name_latin_desc,
                        state = AlphabetModelState.Selectable(selected = true),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.JAPANESE,
                        name = R.string.item_alphabet_name_japanese,
                        description = R.string.item_alphabet_name_japanese_desc,
                        state = AlphabetModelState.Downloading(progress = 42),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.KOREAN,
                        name = R.string.item_alphabet_name_korean,
                        description = R.string.item_alphabet_name_korean_desc,
                        state = AlphabetModelState.Downloadable,
                    ),
                ),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `installed alphabets are displayed first, then sorted by name`() = runTest {
        mockModels(
            recognitionModel(OCRAlphabet.ARABIC, OCRModelState.Downloadable),
            installed(OCRAlphabet.TAMIL),
            recognitionModel(OCRAlphabet.CYRILLIC, OCRModelState.Downloading(progress = 1)),
            installed(OCRAlphabet.KOREAN),
        )
        mockEditedCondition(textCondition(alphabet = OCRAlphabet.TAMIL))
        collectUiState()

        assertEquals(
            listOf(OCRAlphabet.KOREAN, OCRAlphabet.TAMIL, OCRAlphabet.ARABIC, OCRAlphabet.CYRILLIC),
            displayedAlphabets(),
        )
    }

    @Test
    fun `download progress is updated`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloading(progress = 10)))
        mockEditedCondition(textCondition())
        collectUiState()

        mockModels(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloading(progress = 80)))

        assertEquals(AlphabetModelState.Downloading(progress = 80), stateOf(OCRAlphabet.KOREAN))
    }

    @Test
    fun `downloaded alphabet becomes selectable`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloading(progress = 99)))
        mockEditedCondition(textCondition())
        collectUiState()

        mockModels(installed(OCRAlphabet.KOREAN))

        assertEquals(AlphabetModelState.Selectable(selected = false), stateOf(OCRAlphabet.KOREAN))
    }

    @Test
    fun `click on an installed alphabet selects it`() = runTest {
        mockModels(installed(OCRAlphabet.LATIN), installed(OCRAlphabet.KOREAN))
        mockEditedCondition(textCondition(alphabet = OCRAlphabet.LATIN))
        collectUiState()

        viewModel.onAlphabetClicked(OCRAlphabet.KOREAN)

        verify { mockEditionRepository.updateEditedCondition(textCondition(alphabet = OCRAlphabet.KOREAN)) }
        assertEquals(AlphabetModelState.Selectable(selected = true), stateOf(OCRAlphabet.KOREAN))
        assertEquals(AlphabetModelState.Selectable(selected = false), stateOf(OCRAlphabet.LATIN))
        coVerify(exactly = 0) { mockDownloadAlphabetModel(any()) }
    }

    @Test
    fun `click on a downloadable alphabet downloads it`() = runTest {
        mockModels(installed(OCRAlphabet.LATIN), recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable))
        mockEditedCondition(textCondition(alphabet = OCRAlphabet.LATIN))
        collectUiState()

        viewModel.onAlphabetClicked(OCRAlphabet.KOREAN)

        coVerify(exactly = 1) { mockDownloadAlphabetModel(OCRAlphabet.KOREAN) }
        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `click is ignored while loading`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable))
        collectUiState()

        viewModel.onAlphabetClicked(OCRAlphabet.KOREAN)

        coVerify(exactly = 0) { mockDownloadAlphabetModel(any()) }
        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    // region helpers

    private fun mockModels(vararg models: OCRModel.Recognition) {
        recognitionModelsFlow.value = models.toSet()
    }

    private fun mockEditedCondition(condition: ScreenCondition) {
        editedConditionStateFlow.value = EditedElementState(condition, hasChanged = false, canBeSaved = true)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun displayedAlphabets(): List<OCRAlphabet> =
        checkNotNull(viewModel.uiState.value).alphabets.map { it.alphabet }

    private fun stateOf(alphabet: OCRAlphabet): AlphabetModelState =
        checkNotNull(viewModel.uiState.value).alphabets.first { it.alphabet == alphabet }.state

    private fun installed(alphabet: OCRAlphabet): OCRModel.Recognition =
        recognitionModel(alphabet, OCRModelState.Installed("path/${alphabet.name}"))

    private fun recognitionModel(alphabet: OCRAlphabet, state: OCRModelState): OCRModel.Recognition =
        OCRModel.Recognition(state = state, alphabet = alphabet)

    private fun textCondition(alphabet: OCRAlphabet = OCRAlphabet.LATIN) = ScreenCondition.Text(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        text = "GAME OVER",
        detectionArea = Rect(10, 20, 110, 70),
        alphabet = alphabet,
    )

    private fun imageCondition() = ScreenCondition.Image(
        id = Identifier(id = 2L),
        eventId = EVENT_ID,
        name = CONDITION_NAME,
        threshold = 4,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = Rect(0, 0, 10, 10),
        detectionType = EXACT,
    )

    // endregion
}

private val EVENT_ID = Identifier(id = 10L)
private const val CONDITION_NAME = "Condition"
