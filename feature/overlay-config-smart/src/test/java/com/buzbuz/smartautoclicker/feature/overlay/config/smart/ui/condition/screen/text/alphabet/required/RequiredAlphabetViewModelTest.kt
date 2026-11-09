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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.required

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModel
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModelState
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.AreRequiredAlphabetModelsInstalledUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.DownloadAlphabetModelUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.GetRequiredAlphabetModelsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.AlphabetModelState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.AlphabetModelUiState

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
class RequiredAlphabetViewModelTest {

    private val scenarioIdFlow = MutableStateFlow<Identifier?>(null)
    private val requiredModelsFlow = MutableStateFlow<List<OCRModel.Recognition>>(emptyList())

    // Mocking scenarioId fails, MockK loses the type argument of the StateFlow
    private val fakeSmartEngine: SmartProcessingRepository = object : SmartProcessingRepository by mockk() {
        override val scenarioId: StateFlow<Identifier?> = scenarioIdFlow
    }
    private val mockGetRequiredAlphabetModels: GetRequiredAlphabetModelsUseCase = mockk()
    private val mockDownloadAlphabetModel: DownloadAlphabetModelUseCase = mockk(relaxed = true)

    private lateinit var viewModel: RequiredAlphabetViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetRequiredAlphabetModels(SCENARIO_DB_ID) } returns requiredModelsFlow

        viewModel = RequiredAlphabetViewModel(
            smartEngine = fakeSmartEngine,
            getRequiredAlphabetModels = mockGetRequiredAlphabetModels,
            areRequiredAlphabetModelsInstalled = AreRequiredAlphabetModelsInstalledUseCase(mockGetRequiredAlphabetModels),
            downloadAlphabetModel = mockDownloadAlphabetModel,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `no scenario has no required alphabets and can continue`() = runTest {
        collectUiState()

        assertEquals(RequiredAlphabetUiState(alphabets = emptyList(), canContinue = true), viewModel.uiState.value)
    }

    @Test
    fun `required alphabets are displayed as not selectable`() = runTest {
        scenarioIdFlow.value = Identifier(id = SCENARIO_DB_ID)
        requiredModelsFlow.value = listOf(
            installed(OCRAlphabet.LATIN),
            recognitionModel(OCRAlphabet.ARABIC, OCRModelState.Downloading(progress = 42)),
            recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable),
        )
        collectUiState()

        assertEquals(
            RequiredAlphabetUiState(
                alphabets = listOf(
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.LATIN,
                        name = R.string.item_alphabet_name_latin,
                        description = R.string.item_alphabet_name_latin_desc,
                        state = AlphabetModelState.Installed,
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.ARABIC,
                        name = R.string.item_alphabet_name_arabic,
                        description = R.string.item_alphabet_name_arabic_desc,
                        state = AlphabetModelState.Downloading(progress = 42),
                    ),
                    AlphabetModelUiState(
                        alphabet = OCRAlphabet.KOREAN,
                        name = R.string.item_alphabet_name_korean,
                        description = R.string.item_alphabet_name_korean_desc,
                        state = AlphabetModelState.Downloadable,
                    ),
                ),
                canContinue = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `can continue once all required alphabets are installed`() = runTest {
        scenarioIdFlow.value = Identifier(id = SCENARIO_DB_ID)
        requiredModelsFlow.value = listOf(
            installed(OCRAlphabet.LATIN),
            recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloading(progress = 99)),
        )
        collectUiState()
        assertFalse(uiState().canContinue)

        requiredModelsFlow.value = listOf(installed(OCRAlphabet.LATIN), installed(OCRAlphabet.KOREAN))

        assertTrue(uiState().canContinue)
        assertEquals(AlphabetModelState.Installed, uiState().alphabets[1].state)
    }

    @Test
    fun `scenario change is reflected`() = runTest {
        collectUiState()
        assertTrue(uiState().alphabets.isEmpty())

        requiredModelsFlow.value = listOf(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable))
        scenarioIdFlow.value = Identifier(id = SCENARIO_DB_ID)

        assertEquals(listOf(OCRAlphabet.KOREAN), uiState().alphabets.map { it.alphabet })
        assertFalse(uiState().canContinue)
    }

    @Test
    fun `click on an alphabet downloads it`() = runTest {
        scenarioIdFlow.value = Identifier(id = SCENARIO_DB_ID)
        requiredModelsFlow.value = listOf(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable))
        collectUiState()

        viewModel.onAlphabetClicked(OCRAlphabet.KOREAN)

        coVerify(exactly = 1) { mockDownloadAlphabetModel(OCRAlphabet.KOREAN) }
    }

    // region helpers

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): RequiredAlphabetUiState =
        checkNotNull(viewModel.uiState.value)

    private fun installed(alphabet: OCRAlphabet): OCRModel.Recognition =
        recognitionModel(alphabet, OCRModelState.Installed("path/${alphabet.name}"))

    private fun recognitionModel(alphabet: OCRAlphabet, state: OCRModelState): OCRModel.Recognition =
        OCRModel.Recognition(state = state, alphabet = alphabet)

    // endregion
}

private const val SCENARIO_DB_ID = 42L
