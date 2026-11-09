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
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModelState

import kotlinx.coroutines.flow.first
import javax.inject.Inject

class DownloadAlphabetModelUseCase @Inject constructor(
    private val ocrModelsRepository: OCRModelsRepository,
) {

    /** Download the recognition model of [alphabet]. Ignored if it is already installed or downloading. */
    suspend operator fun invoke(alphabet: OCRAlphabet) {
        // OCRModelsRepository.getRecognitionModel reports a model being downloaded as Downloadable, use the flow instead
        val model = ocrModelsRepository.recognitionModels.first().find { it.alphabet == alphabet } ?: return
        if (model.state != OCRModelState.Downloadable) return

        ocrModelsRepository.downloadRecognitionModel(alphabet)
    }
}
