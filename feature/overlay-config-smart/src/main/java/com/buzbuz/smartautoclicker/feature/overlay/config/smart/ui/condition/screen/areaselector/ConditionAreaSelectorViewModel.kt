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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.areaselector

import android.graphics.Rect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ConditionAreaSelectorScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class ConditionAreaSelectorViewModel @Inject constructor(
    editionRepository: EditionRepository,
    private val displayConfigManager: DisplayConfigManager,
) : ViewModel() {

    /** Null while loading, or if the edited condition has no detection area. */
    val uiState: StateFlow<ConditionAreaSelectorUiState?> = editionRepository.editionState.editedScreenConditionState
        .map { conditionState -> conditionState.value?.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun ScreenCondition.toUiState(): ConditionAreaSelectorUiState? =
        when (this) {
            is ScreenCondition.Color -> ConditionAreaSelectorUiState(
                initialArea = detectionArea,
                minimalArea = Rect(0, 0, 1, 1),
            )

            is ScreenCondition.Image ->
                if (detectionType != IN_AREA) null
                else ConditionAreaSelectorUiState(
                    initialArea = detectionArea ?: area,
                    minimalArea = area,
                )

            is ScreenCondition.Number -> toTextDetectionUiState(detectionArea)
            is ScreenCondition.Text -> toTextDetectionUiState(detectionArea)
        }

    private fun toTextDetectionUiState(detectionArea: Rect): ConditionAreaSelectorUiState =
        ConditionAreaSelectorUiState(
            initialArea = detectionArea.takeUnless { it.isEmpty } ?: getDefaultTextDetectionArea(),
            minimalArea = Rect(0, 0, MIN_TEXT_DETECTION_WIDTH, MIN_TEXT_DETECTION_HEIGHT),
        )

    /** @return an area centered on the screen. */
    private fun getDefaultTextDetectionArea(): Rect {
        val screenSize = displayConfigManager.displayConfig.sizePx
        val centerX = screenSize.x / 2
        val centerY = screenSize.y / 2

        return Rect(
            centerX - DEFAULT_TEXT_DETECTION_HALF_SIZE,
            centerY - DEFAULT_TEXT_DETECTION_HALF_SIZE,
            centerX + DEFAULT_TEXT_DETECTION_HALF_SIZE,
            centerY + DEFAULT_TEXT_DETECTION_HALF_SIZE,
        )
    }
}

private const val MIN_TEXT_DETECTION_WIDTH = 128
private const val MIN_TEXT_DETECTION_HEIGHT = 64
private const val DEFAULT_TEXT_DETECTION_HALF_SIZE = 64
