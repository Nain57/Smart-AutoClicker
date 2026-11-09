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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text.alphabet

import androidx.annotation.StringRes

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModel
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRModelState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getDescriptionResId
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getDisplayNameResId

/** State of an alphabet in the lists of the [AlphabetActivity]. */
data class AlphabetModelUiState(
    val alphabet: OCRAlphabet,
    @field:StringRes val name: Int,
    @field:StringRes val description: Int,
    val state: AlphabetModelState,
)

sealed interface AlphabetModelState {
    data object Downloadable : AlphabetModelState
    data class Downloading(val progress: Int) : AlphabetModelState
    /** Installed, in a list where the alphabet can't be selected. */
    data object Installed : AlphabetModelState
    /** Installed, in a list where the alphabet can be selected. */
    data class Selectable(val selected: Boolean) : AlphabetModelState
}

/** @param selectedAlphabet the alphabet selected by the user, null if the alphabets can't be selected. */
internal fun OCRModel.Recognition.toUiState(selectedAlphabet: OCRAlphabet? = null): AlphabetModelUiState =
    AlphabetModelUiState(
        alphabet = alphabet,
        name = alphabet.getDisplayNameResId(),
        description = alphabet.getDescriptionResId(),
        state = when (val modelState = state) {
            OCRModelState.Downloadable -> AlphabetModelState.Downloadable
            is OCRModelState.Downloading -> AlphabetModelState.Downloading(modelState.progress)
            is OCRModelState.Installed ->
                if (selectedAlphabet == null) AlphabetModelState.Installed
                else AlphabetModelState.Selectable(selected = alphabet == selectedAlphabet)
        },
    )
