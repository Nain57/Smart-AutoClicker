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
package com.buzbuz.smartautoclicker.core.common.quality.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.quality.domain.QualityRepository

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
internal class AccessibilityTroubleshootingViewModel @Inject constructor(
    private val qualityRepository: QualityRepository,
) : ViewModel() {

    val uiState: StateFlow<AccessibilityTroubleshootingUiState> = qualityRepository.isTroubleshootingDialogVisible
        .map { isVisible ->
            if (isVisible) AccessibilityTroubleshootingUiState.Visible
            else AccessibilityTroubleshootingUiState.Hidden
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AccessibilityTroubleshootingUiState.Hidden)

    fun onDialogClosed() {
        qualityRepository.onTroubleshootingDialogClosed()
    }

    override fun onCleared() {
        qualityRepository.onTroubleshootingDialogHostCleared()
    }
}
