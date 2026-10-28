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
package com.buzbuz.smartautoclicker.core.common.overlays.compose.internal.moveto

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.MoveToDialogDestination
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [MoveToScreen]. */
@OverlayViewModel
internal class MoveToViewModel @Inject constructor(
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as MoveToDialogDestination

    private val position: MutableStateFlow<String> = MutableStateFlow((args.currentIndex + 1).toString())

    val uiState: StateFlow<MoveToUiState> = position
        .map(::toUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), toUiState(position.value))

    fun setPosition(value: String) {
        position.value = value
    }

    /** @return the index of the position entered by the user, or null if it isn't valid. */
    fun getSelectedIndex(): Int? =
        position.value.toValidPositionOrNull()?.minus(1)

    private fun toUiState(position: String): MoveToUiState =
        MoveToUiState(
            position = position,
            maxPosition = args.itemCount,
            isPositionValid = position.toValidPositionOrNull() != null,
        )

    private fun String.toValidPositionOrNull(): Int? =
        toIntOrNull()?.takeIf { it in 1..args.itemCount }
}
