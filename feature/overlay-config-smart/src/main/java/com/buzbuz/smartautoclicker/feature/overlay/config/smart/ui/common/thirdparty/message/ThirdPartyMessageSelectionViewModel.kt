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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.common.thirdparty.message

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ThirdPartyMessageSelectionScreen]. */
@OverlayViewModel
class ThirdPartyMessageSelectionViewModel @Inject constructor(
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as ThirdPartyMessageSelectionDestination

    private val searchQuery: MutableStateFlow<String> = MutableStateFlow("")

    val uiState: StateFlow<ThirdPartyMessageSelectionUiState?> = searchQuery
        .map { query -> toUiState(query.trim()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    private fun toUiState(query: String): ThirdPartyMessageSelectionUiState =
        ThirdPartyMessageSelectionUiState(
            groups = args.messageGroups
                .map { group -> group.copy(messages = group.messages.filter { it.contains(query, ignoreCase = true) }) }
                .filter { group -> group.messages.isNotEmpty() },
            selectedMessage = args.currentMessage,
        )
}
