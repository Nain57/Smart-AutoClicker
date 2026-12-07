/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.intent.flags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApi
import com.buzbuz.smartautoclicker.core.common.intents.AndroidIntentApiRepository
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [FlagsSelectionScreen]. */
@OverlayViewModel
class FlagsSelectionViewModel @Inject constructor(
    destination: OverlayDestination,
    intentApiRepository: AndroidIntentApiRepository,
) : ViewModel() {

    private val args = destination as FlagsSelectionDestination

    private val androidFlags: List<AndroidIntentApi<Int>> =
        (if (args.startActivityFlags) intentApiRepository.getStartActivityIntentFlags()
        else intentApiRepository.getBroadcastIntentFlags())
            .sortedBy { flag -> flag.displayName }

    private val selectedFlags: MutableStateFlow<Int> = MutableStateFlow(args.currentFlags)

    val uiState: StateFlow<FlagsSelectionUiState?> = selectedFlags
        .map { selection -> toUiState(selection) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun getSelectedFlags(): Int =
        selectedFlags.value

    fun setFlagState(flag: Int, isSelected: Boolean) {
        selectedFlags.update { selection ->
            if (isSelected) selection or flag
            else selection and flag.inv()
        }
    }

    private fun toUiState(selection: Int): FlagsSelectionUiState =
        FlagsSelectionUiState(
            items = androidFlags.map { flag ->
                FlagUiItem(
                    value = flag.value,
                    name = flag.displayName,
                    helpUri = flag.helpUri,
                    isSelected = (selection and flag.value) != 0,
                )
            }
        )
}
