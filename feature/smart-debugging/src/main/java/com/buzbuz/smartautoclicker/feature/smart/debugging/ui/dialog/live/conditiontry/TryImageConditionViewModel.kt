/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.conditiontry

import android.content.Context

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.utils.formatDebugConfidenceRate
import com.buzbuz.smartautoclicker.feature.smart.debugging.domain.usecase.TryElementUseCase
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState
import com.buzbuz.smartautoclicker.feature.smart.debugging.ui.dialog.live.uistate.mapping.toConditionUiState

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

/**
 * ViewModel for the [TryImageConditionScreen]. The try is started once created, and stopped once cleared.
 *
 * The threshold selected by the user is applied to the displayed results only, the tried condition keeps its own.
 */
@OverlayViewModel
class TryImageConditionViewModel @Inject constructor(
    @ApplicationContext context: Context,
    destination: OverlayDestination,
    private val tryElement: TryElementUseCase,
) : ViewModel() {

    private val args = destination as TryImageConditionDestination

    /** The number conditions are positive when the counter comparison is, whatever their confidence rate. */
    private val isUserThresholdApplied: Boolean = args.condition !is ScreenCondition.Number

    private val userThreshold: MutableStateFlow<Int> =
        MutableStateFlow(args.condition.threshold.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD))
    private val isOverlayVisible: MutableStateFlow<Boolean> = MutableStateFlow(true)

    private val detectionResult: Flow<ScreenConditionResultUiState?> = tryElement.results()
        .map { results ->
            (results?.conditionsResults?.firstOrNull() as? DebugLiveEventConditionResult.Screen)?.toConditionUiState()
        }

    private val initialUiState = userThreshold.value.toUiState()

    val uiState: StateFlow<TryImageConditionUiState> =
        combine(userThreshold, detectionResult, isOverlayVisible) { threshold, result, visible ->
            threshold.toUiState().copy(
                result = result?.let { if (isUserThresholdApplied) it.copy(positive = threshold.accepts(it)) else it },
                isOverlayVisible = visible,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialUiState)

    init {
        viewModelScope.launch { tryElement.tryScreenCondition(context, args.scenario, args.condition) }
    }

    fun setThreshold(newThreshold: Int) {
        userThreshold.value = newThreshold.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD)
    }

    fun getSelectedThreshold(): Int =
        userThreshold.value

    fun stopTry() {
        tryElement.stop()
    }

    fun toggleOverlayVisibility() {
        isOverlayVisible.value = !isOverlayVisible.value
    }

    override fun onCleared() {
        tryElement.stop()
    }

    private fun Int.toUiState(): TryImageConditionUiState =
        TryImageConditionUiState(threshold = this, thresholdText = minConfidenceRate().formatDebugConfidenceRate())

    private fun Int.accepts(result: ScreenConditionResultUiState): Boolean =
        minConfidenceRate() < result.confidenceRate

    private fun Int.minConfidenceRate(): Double =
        1.0 - (this / 100.0)
}

/** The minimum threshold value selectable by the user. */
internal const val MIN_THRESHOLD = 0
/** The maximum threshold value selectable by the user. */
internal const val MAX_THRESHOLD = 20
