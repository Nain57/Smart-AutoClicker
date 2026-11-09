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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.AreRequiredAlphabetModelsInstalledUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.DownloadAlphabetModelUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.alphabet.GetRequiredAlphabetModelsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet.toUiState

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

/** ViewModel for the [RequiredAlphabetScreen], listing the alphabets required by the running scenario. */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class RequiredAlphabetViewModel @Inject constructor(
    smartEngine: SmartProcessingRepository,
    getRequiredAlphabetModels: GetRequiredAlphabetModelsUseCase,
    areRequiredAlphabetModelsInstalled: AreRequiredAlphabetModelsInstalledUseCase,
    private val downloadAlphabetModel: DownloadAlphabetModelUseCase,
) : ViewModel() {

    /** Null while loading. */
    val uiState: StateFlow<RequiredAlphabetUiState?> = smartEngine.scenarioId
        .flatMapLatest { identifier ->
            val scenarioId = identifier?.databaseId
                ?: return@flatMapLatest flowOf(RequiredAlphabetUiState(alphabets = emptyList(), canContinue = true))

            getRequiredAlphabetModels(scenarioId)
                .combine(areRequiredAlphabetModelsInstalled(scenarioId)) { models, allInstalled ->
                    RequiredAlphabetUiState(
                        alphabets = models.map { model -> model.toUiState() },
                        canContinue = allInstalled,
                    )
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onAlphabetClicked(alphabet: OCRAlphabet) {
        viewModelScope.launch { downloadAlphabetModel(alphabet) }
    }
}
