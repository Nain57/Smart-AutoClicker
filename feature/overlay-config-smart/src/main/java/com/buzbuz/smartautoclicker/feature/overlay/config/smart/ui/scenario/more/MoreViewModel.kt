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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.more

import android.content.ComponentName
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.data.AppComponentsProvider
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject


@OverlayViewModel
class MoreViewModel @Inject constructor(
    @ApplicationContext context: Context,
    editionRepository: EditionRepository,
    private val appComponentsProvider: AppComponentsProvider,
    private val debuggingRepository: DebuggingRepository,
) : ViewModel() {

    /** Null until read from the repository. */
    private val isDebugViewEnabled = MutableStateFlow<Boolean?>(null)
    /** Null until read from the repository. */
    private val isDebugReportEnabled = MutableStateFlow<Boolean?>(null)

    private val countersDescription: Flow<String> = editionRepository.editionState.allEditedCountersFlow
        .map { counters ->
            if (counters.isEmpty()) context.getString(R.string.field_counters_desc_empty)
            else context.getString(R.string.field_counters_desc, counters.size)
        }

    /** Null while loading. */
    val uiState: StateFlow<MoreUiState?> = combine(
        countersDescription,
        isDebugViewEnabled,
        isDebugReportEnabled,
        debuggingRepository.isDebugReportAvailable,
    ) { description, debugViewEnabled, debugReportEnabled, debugReportAvailable ->
        if (debugViewEnabled == null || debugReportEnabled == null) return@combine null

        MoreUiState(
            countersDescription = description,
            isDebugViewEnabled = debugViewEnabled,
            isDebugReportEnabled = debugReportEnabled,
            isDebugReportAvailable = debugReportAvailable && debugReportEnabled,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            isDebugViewEnabled.value = debuggingRepository.isDebugViewEnabled()
            isDebugReportEnabled.value = debuggingRepository.isDebugReportEnabled()
        }
    }

    fun toggleIsDebugViewEnabled() {
        isDebugViewEnabled.update { isEnabled -> isEnabled?.not() }
    }

    fun toggleIsDebugReportEnabled() {
        isDebugReportEnabled.update { isEnabled -> isEnabled?.not() }
    }

    fun saveConfig() {
        val debugView = isDebugViewEnabled.value ?: return
        val debugReport = isDebugReportEnabled.value ?: return

        debuggingRepository.setDebuggingConfig(debugView, debugReport)
    }

    fun getTutorialActivityComponent(): ComponentName =
        appComponentsProvider.tutorialActivityComponentName
}
