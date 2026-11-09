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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.OCRModelsRepository
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.DownloadAlphabetModelUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.AlphabetModelState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.AlphabetModelUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.toUiState

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

/** ViewModel for the [AlphabetSelectionScreen]. A text condition must be edited while it is displayed. */
@HiltViewModel
class AlphabetSelectionViewModel @Inject constructor(
    ocrModelsRepository: OCRModelsRepository,
    private val editScreenCondition: EditScreenConditionUseCase,
    private val downloadAlphabetModel: DownloadAlphabetModelUseCase,
) : ViewModel() {

    private val selectedAlphabet: Flow<OCRAlphabet?> = editScreenCondition.editedConditionState
        .map { state -> (state.value as? ScreenCondition.Text)?.alphabet }
        .distinctUntilChanged()

    /** Tells if the user is currently editing a condition. If that's not the case, the sheet should be closed. */
    val isEditingCondition: Flow<Boolean> = editScreenCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<AlphabetSelectionUiState?> = ocrModelsRepository.recognitionModels
        .combine(selectedAlphabet) { models, selected ->
            selected ?: return@combine null
            AlphabetSelectionUiState(
                alphabets = models.map { model -> model.toUiState(selectedAlphabet = selected) }.sortedByState(),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Select the alphabet if it is installed, download it otherwise. */
    fun onAlphabetClicked(alphabet: OCRAlphabet) {
        val item = uiState.value?.alphabets?.find { it.alphabet == alphabet } ?: return

        if (item.state is AlphabetModelState.Selectable) {
            editScreenCondition.updateEditedCondition<ScreenCondition.Text> { condition ->
                condition.copy(alphabet = alphabet)
            }
        } else {
            viewModelScope.launch { downloadAlphabetModel(alphabet) }
        }
    }
}

private fun List<AlphabetModelUiState>.sortedByState(): List<AlphabetModelUiState> =
    sortedWith(
        compareBy<AlphabetModelUiState> { it.state !is AlphabetModelState.Selectable }
            .thenBy { it.alphabet.name }
    )
