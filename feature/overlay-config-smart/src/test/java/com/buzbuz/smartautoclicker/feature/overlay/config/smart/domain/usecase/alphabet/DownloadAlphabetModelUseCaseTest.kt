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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.OCRModelsRepository
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModel
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModelState

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

import org.junit.Before
import org.junit.Test

class DownloadAlphabetModelUseCaseTest {

    private val mockOcrModelsRepository: OCRModelsRepository = mockk(relaxed = true)

    private lateinit var useCase: DownloadAlphabetModelUseCase

    @Before
    fun setUp() {
        useCase = DownloadAlphabetModelUseCase(mockOcrModelsRepository)
    }

    @Test
    fun `downloadable model is downloaded`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.LATIN, OCRModelState.Downloadable))

        useCase(OCRAlphabet.LATIN)

        coVerify(exactly = 1) { mockOcrModelsRepository.downloadRecognitionModel(OCRAlphabet.LATIN) }
    }

    @Test
    fun `downloading model is not downloaded again`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.LATIN, OCRModelState.Downloading(progress = 42)))

        useCase(OCRAlphabet.LATIN)

        coVerify(exactly = 0) { mockOcrModelsRepository.downloadRecognitionModel(any()) }
    }

    @Test
    fun `installed model is not downloaded`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.LATIN, OCRModelState.Installed("path/latin")))

        useCase(OCRAlphabet.LATIN)

        coVerify(exactly = 0) { mockOcrModelsRepository.downloadRecognitionModel(any()) }
    }

    @Test
    fun `unknown model is not downloaded`() = runTest {
        mockModels(recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable))

        useCase(OCRAlphabet.LATIN)

        coVerify(exactly = 0) { mockOcrModelsRepository.downloadRecognitionModel(any()) }
    }

    @Test
    fun `only the requested model is downloaded`() = runTest {
        mockModels(
            recognitionModel(OCRAlphabet.LATIN, OCRModelState.Downloadable),
            recognitionModel(OCRAlphabet.KOREAN, OCRModelState.Downloadable),
        )

        useCase(OCRAlphabet.KOREAN)

        coVerify(exactly = 1) { mockOcrModelsRepository.downloadRecognitionModel(OCRAlphabet.KOREAN) }
        coVerify(exactly = 0) { mockOcrModelsRepository.downloadRecognitionModel(OCRAlphabet.LATIN) }
    }

    // region helpers

    private fun mockModels(vararg models: OCRModel.Recognition) {
        every { mockOcrModelsRepository.recognitionModels } returns flowOf(models.toSet())
    }

    private fun recognitionModel(alphabet: OCRAlphabet, state: OCRModelState): OCRModel.Recognition =
        OCRModel.Recognition(state = state, alphabet = alphabet)

    // endregion
}
