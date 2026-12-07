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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.list

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute

import com.buzbuz.smartautoclicker.core.common.accessibility.domain.LocalAccessibilityServiceConnection
import com.buzbuz.smartautoclicker.core.common.permissions.domain.usecase.RequestServicePermissionsUseCase
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.feature.tutorial.data.mapping.toTutorialItem
import com.buzbuz.smartautoclicker.feature.tutorial.domain.GetTutorialCategoryUseCase
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialCategoryUiState
import com.buzbuz.smartautoclicker.feature.tutorial.domain.model.TutorialItem
import com.buzbuz.smartautoclicker.feature.tutorial.navigation.TutorialListRoute

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [TutorialListScreen]. */
@HiltViewModel
class TutorialListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val accessibilityServiceConnection: LocalAccessibilityServiceConnection,
    private val requestServicePermissions: RequestServicePermissionsUseCase,
    private val tutorialRepository: TutorialRepository,
    getTutorialCategoryUseCase: GetTutorialCategoryUseCase,
) : ViewModel() {

    val uiState: StateFlow<TutorialCategoryUiState> =
        getTutorialCategoryUseCase(savedStateHandle.toRoute<TutorialListRoute>().categoryType)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), TutorialCategoryUiState.Loading)

    fun startPermissionFlowIfNeeded(activity: ComponentActivity, onAllGranted: () -> Unit) {
        requestServicePermissions(
            activity = activity,
            isServiceRunning = { accessibilityServiceConnection.isServiceStarted() },
            onAllGranted = onAllGranted,
        )
    }

    fun startTutorial(type: TutorialItem.Type, resultCode: Int, data: Intent) {
        tutorialRepository.startTutorial(type.toTutorialItem().getTutorial(), resultCode, data)
    }

    fun stopTutorial() {
        tutorialRepository.stopTutorial()
    }
}
